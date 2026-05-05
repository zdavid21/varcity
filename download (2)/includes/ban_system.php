<?php
function ban_device_fingerprint_enabled() {
    // Keep disabled by default. Enable only when you have user consent and legal basis.
    return false;
}

function get_request_device_fingerprint() {
    if (!ban_device_fingerprint_enabled()) {
        return null;
    }

    $ip = $_SERVER['REMOTE_ADDR'] ?? '';
    $ua = $_SERVER['HTTP_USER_AGENT'] ?? '';
    if ($ip === '' && $ua === '') {
        return null;
    }

    return hash('sha256', $ip . '|' . $ua);
}

function ensure_enforcement_tables($pdo) {
    $pdo->exec("CREATE TABLE IF NOT EXISTS enforcement_actions (
        id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
        user_id BIGINT UNSIGNED NULL,
        account_identifier VARCHAR(191) NULL,
        device_fingerprint VARCHAR(191) NULL,
        action_type ENUM('warning','temp_suspension','permanent_ban') NOT NULL,
        status ENUM('active','lifted') NOT NULL DEFAULT 'active',
        reason TEXT NOT NULL,
        evidence_json MEDIUMTEXT NULL,
        issued_by BIGINT UNSIGNED NULL,
        issued_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
        expires_at DATETIME NULL,
        lifted_at DATETIME NULL,
        lifted_by BIGINT UNSIGNED NULL,
        lift_reason TEXT NULL,
        KEY idx_enforcement_user (user_id),
        KEY idx_enforcement_account (account_identifier),
        KEY idx_enforcement_device (device_fingerprint),
        KEY idx_enforcement_status (status),
        KEY idx_enforcement_expires (expires_at)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");

    $pdo->exec("CREATE TABLE IF NOT EXISTS ban_appeals (
        id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
        enforcement_id BIGINT UNSIGNED NOT NULL,
        user_id BIGINT UNSIGNED NULL,
        status ENUM('open','under_review','accepted','rejected') NOT NULL DEFAULT 'open',
        message TEXT NOT NULL,
        response TEXT NULL,
        created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
        resolved_at DATETIME NULL,
        resolved_by BIGINT UNSIGNED NULL,
        KEY idx_appeals_enforcement (enforcement_id),
        KEY idx_appeals_user (user_id),
        KEY idx_appeals_status (status)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");

    $pdo->exec("CREATE TABLE IF NOT EXISTS enforcement_audit (
        id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
        actor_user_id BIGINT UNSIGNED NULL,
        target_user_id BIGINT UNSIGNED NULL,
        enforcement_id BIGINT UNSIGNED NULL,
        event_type VARCHAR(64) NOT NULL,
        details_json MEDIUMTEXT NULL,
        created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
        KEY idx_audit_actor (actor_user_id),
        KEY idx_audit_target (target_user_id),
        KEY idx_audit_enforcement (enforcement_id),
        KEY idx_audit_event (event_type),
        KEY idx_audit_created (created_at)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");

    $pdo->exec("CREATE TABLE IF NOT EXISTS fraud_signals (
        id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
        user_id BIGINT UNSIGNED NULL,
        signal_type VARCHAR(64) NOT NULL,
        signal_value DECIMAL(10,4) NOT NULL DEFAULT 0,
        metadata_json MEDIUMTEXT NULL,
        created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
        KEY idx_signals_user (user_id),
        KEY idx_signals_type (signal_type),
        KEY idx_signals_created (created_at)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");

    $pdo->exec("CREATE TABLE IF NOT EXISTS fraud_scores (
        user_id BIGINT UNSIGNED NOT NULL PRIMARY KEY,
        score DECIMAL(10,4) NOT NULL DEFAULT 0,
        risk_level ENUM('low','medium','high') NOT NULL DEFAULT 'low',
        flags_json MEDIUMTEXT NULL,
        updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
}

function enforcement_audit($pdo, $event_type, $actor_user_id = null, $target_user_id = null, $enforcement_id = null, $details = null) {
    ensure_enforcement_tables($pdo);
    $details_json = $details !== null ? json_encode($details, JSON_UNESCAPED_UNICODE) : null;
    $stmt = $pdo->prepare("INSERT INTO enforcement_audit (actor_user_id, target_user_id, enforcement_id, event_type, details_json) VALUES (?, ?, ?, ?, ?)");
    $stmt->execute([$actor_user_id, $target_user_id, $enforcement_id, $event_type, $details_json]);
}

function create_enforcement_action($pdo, $payload) {
    ensure_enforcement_tables($pdo);
    $stmt = $pdo->prepare("INSERT INTO enforcement_actions (
        user_id, account_identifier, device_fingerprint, action_type, reason, evidence_json, issued_by, expires_at
    ) VALUES (?, ?, ?, ?, ?, ?, ?, ?)");
    $stmt->execute([
        $payload['user_id'] ?? null,
        $payload['account_identifier'] ?? null,
        $payload['device_fingerprint'] ?? null,
        $payload['action_type'],
        $payload['reason'],
        isset($payload['evidence']) ? json_encode($payload['evidence'], JSON_UNESCAPED_UNICODE) : null,
        $payload['issued_by'] ?? null,
        $payload['expires_at'] ?? null
    ]);

    $enforcement_id = (int)$pdo->lastInsertId();
    enforcement_audit(
        $pdo,
        'enforcement_created',
        $payload['issued_by'] ?? null,
        $payload['user_id'] ?? null,
        $enforcement_id,
        [
            'action_type' => $payload['action_type'],
            'reason' => $payload['reason'],
            'expires_at' => $payload['expires_at'] ?? null
        ]
    );

    return $enforcement_id;
}

function lift_enforcement_action($pdo, $enforcement_id, $actor_user_id = null, $lift_reason = null) {
    ensure_enforcement_tables($pdo);
    $stmt = $pdo->prepare("UPDATE enforcement_actions
        SET status = 'lifted', lifted_at = NOW(), lifted_by = ?, lift_reason = ?
        WHERE id = ? AND status = 'active'");
    $stmt->execute([$actor_user_id, $lift_reason, $enforcement_id]);
    $updated = $stmt->rowCount() > 0;

    if ($updated) {
        enforcement_audit($pdo, 'enforcement_lifted', $actor_user_id, null, $enforcement_id, ['lift_reason' => $lift_reason]);
    }

    return $updated;
}

function remove_enforcement_action($pdo, $enforcement_id, $actor_user_id = null, $remove_reason = null) {
    ensure_enforcement_tables($pdo);
    $stmt = $pdo->prepare("DELETE FROM enforcement_actions WHERE id = ?");
    $stmt->execute([$enforcement_id]);
    $deleted = $stmt->rowCount() > 0;
    if ($deleted) {
        enforcement_audit($pdo, 'enforcement_removed', $actor_user_id, null, $enforcement_id, ['remove_reason' => $remove_reason]);
    }
    return $deleted;
}

function get_active_restriction($pdo, $user_id = null, $account_identifier = null, $device_fingerprint = null) {
    ensure_enforcement_tables($pdo);
    $filters = [];
    $params = [];

    if ($user_id !== null) {
        $filters[] = "user_id = ?";
        $params[] = $user_id;
    }
    if ($account_identifier !== null && $account_identifier !== '') {
        $filters[] = "account_identifier = ?";
        $params[] = $account_identifier;
    }
    if ($device_fingerprint !== null && $device_fingerprint !== '') {
        $filters[] = "device_fingerprint = ?";
        $params[] = $device_fingerprint;
    }

    if (count($filters) === 0) {
        return null;
    }

    $sql = "SELECT * FROM enforcement_actions
        WHERE status = 'active'
          AND action_type IN ('temp_suspension', 'permanent_ban')
          AND (expires_at IS NULL OR expires_at > NOW())
          AND (" . implode(' OR ', $filters) . ")
        ORDER BY issued_at DESC
        LIMIT 1";

    $stmt = $pdo->prepare($sql);
    $stmt->execute($params);
    return $stmt->fetch() ?: null;
}

function create_appeal($pdo, $enforcement_id, $user_id, $message) {
    ensure_enforcement_tables($pdo);
    $stmt = $pdo->prepare("INSERT INTO ban_appeals (enforcement_id, user_id, message) VALUES (?, ?, ?)");
    $stmt->execute([$enforcement_id, $user_id, $message]);
    $appeal_id = (int)$pdo->lastInsertId();
    enforcement_audit($pdo, 'appeal_created', $user_id, $user_id, $enforcement_id, ['appeal_id' => $appeal_id]);
    return $appeal_id;
}

function resolve_appeal($pdo, $appeal_id, $status, $response, $resolved_by) {
    ensure_enforcement_tables($pdo);
    $lookup = $pdo->prepare("SELECT enforcement_id FROM ban_appeals WHERE id = ? LIMIT 1");
    $lookup->execute([$appeal_id]);
    $appeal_row = $lookup->fetch();
    $enforcement_id = $appeal_row ? (int)$appeal_row['enforcement_id'] : null;

    $stmt = $pdo->prepare("UPDATE ban_appeals SET status = ?, response = ?, resolved_at = NOW(), resolved_by = ? WHERE id = ?");
    $stmt->execute([$status, $response, $resolved_by, $appeal_id]);
    enforcement_audit($pdo, 'appeal_resolved', $resolved_by, null, null, ['appeal_id' => $appeal_id, 'status' => $status]);

    if ($status === 'accepted' && $enforcement_id !== null) {
        remove_enforcement_action($pdo, $enforcement_id, $resolved_by, 'Accepted appeal');
    }

    return $stmt->rowCount() > 0;
}

function ingest_fraud_signal($pdo, $user_id, $signal_type, $signal_value, $metadata = null) {
    ensure_enforcement_tables($pdo);
    $stmt = $pdo->prepare("INSERT INTO fraud_signals (user_id, signal_type, signal_value, metadata_json) VALUES (?, ?, ?, ?)");
    $stmt->execute([
        $user_id,
        $signal_type,
        $signal_value,
        $metadata !== null ? json_encode($metadata, JSON_UNESCAPED_UNICODE) : null
    ]);

    recompute_fraud_score($pdo, $user_id);
}

function recompute_fraud_score($pdo, $user_id) {
    ensure_enforcement_tables($pdo);
    $stmt = $pdo->prepare("SELECT signal_type, signal_value FROM fraud_signals WHERE user_id = ? AND created_at >= DATE_SUB(NOW(), INTERVAL 30 DAY)");
    $stmt->execute([$user_id]);
    $signals = $stmt->fetchAll();

    $score = 0.0;
    $flags = [];
    foreach ($signals as $signal) {
        $type = $signal['signal_type'];
        $value = (float)$signal['signal_value'];
        $score += $value;
        if ($value >= 30) {
            $flags[] = $type;
        }
    }

    $risk = 'low';
    if ($score >= 80) {
        $risk = 'high';
    } elseif ($score >= 40) {
        $risk = 'medium';
    }

    $upsert = $pdo->prepare("INSERT INTO fraud_scores (user_id, score, risk_level, flags_json) VALUES (?, ?, ?, ?)
        ON DUPLICATE KEY UPDATE score = VALUES(score), risk_level = VALUES(risk_level), flags_json = VALUES(flags_json)");
    $upsert->execute([$user_id, $score, $risk, json_encode(array_values(array_unique($flags)), JSON_UNESCAPED_UNICODE)]);

    return ['score' => $score, 'risk_level' => $risk, 'flags' => array_values(array_unique($flags))];
}
?>
