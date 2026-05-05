<?php
function ensure_hwid_bindings_table($pdo) {
    $pdo->exec("CREATE TABLE IF NOT EXISTS user_hwid_bindings (
        id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
        user_id BIGINT UNSIGNED NOT NULL,
        hwid_hash VARCHAR(191) NOT NULL,
        hwid_preview VARCHAR(64) NULL,
        first_seen_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
        last_seen_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
        UNIQUE KEY uk_user_hwid (user_id, hwid_hash),
        KEY idx_hwid_user (user_id),
        KEY idx_hwid_hash (hwid_hash)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
}

function hwid_limit_for_username($username) {
    $name = strtolower(trim((string)$username));
    // Give yourself 2 slots so you can use 2 machines.
    if ($name === 'varcitydevs') {
        return 2;
    }
    return 1;
}

function normalize_hwid($hwid_raw) {
    // The Java client already sends a lowercase SHA-256 hex string.
    // Normalise to uppercase so comparisons are case-insensitive.
    return strtoupper(trim((string)$hwid_raw));
}

// No per-user HWID allowlists — binding handles everything.
function allowed_hwids_for_username($username) {
    return [];
}

function hwid_hash_value($hwid_raw) {
    // The client sends an already-hashed value; we hash it once more so
    // the raw machine fingerprint is never stored in the database.
    return hash('sha256', normalize_hwid($hwid_raw));
}

function validate_or_bind_hwid_for_user($pdo, $user_id, $username, $hwid_raw) {
    ensure_hwid_bindings_table($pdo);
    $normalized = normalize_hwid($hwid_raw);
    $allowed = allowed_hwids_for_username($username);
    if (!empty($allowed) && !in_array($normalized, $allowed, true)) {
        return [
            'ok' => false,
            'status' => 'hwid_not_allowed',
            'message' => 'This HWID is not allowed for this account'
        ];
    }

    $hash    = hwid_hash_value($normalized);
    $preview = substr($normalized, 0, 32);

    // Check if this exact HWID is already bound to this user — fast path.
    $existing = $pdo->prepare("SELECT id FROM user_hwid_bindings WHERE user_id = ? AND hwid_hash = ? LIMIT 1");
    $existing->execute([(int)$user_id, $hash]);
    if ($existing->fetch()) {
        $pdo->prepare("UPDATE user_hwid_bindings SET last_seen_at = NOW() WHERE user_id = ? AND hwid_hash = ?")
            ->execute([(int)$user_id, $hash]);
        return ['ok' => true, 'status' => 'valid', 'message' => 'HWID already authorized'];
    }

    // How many HWIDs does this user already have bound?
    $countStmt = $pdo->prepare("SELECT COUNT(*) FROM user_hwid_bindings WHERE user_id = ?");
    $countStmt->execute([(int)$user_id]);
    $count = (int)$countStmt->fetchColumn();
    $limit = hwid_limit_for_username($username);

    if ($count >= $limit) {
        // Slot full — this is a different machine trying to log in.
        return [
            'ok'      => false,
            'status'  => 'limit_reached',
            'message' => 'HWID slot limit reached',
            'allowed' => $limit,
        ];
    }

    // First login ever for this user — bind the HWID.
    $insert = $pdo->prepare("INSERT IGNORE INTO user_hwid_bindings (user_id, hwid_hash, hwid_preview) VALUES (?, ?, ?)");
    $insert->execute([(int)$user_id, $hash, $preview]);
    return ['ok' => true, 'status' => 'bound', 'message' => 'HWID bound successfully'];
}
