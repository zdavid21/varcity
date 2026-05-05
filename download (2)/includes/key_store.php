<?php
function ensure_user_profile_columns($pdo) {
    try {
        $columns = $pdo->query("SHOW COLUMNS FROM users")->fetchAll(PDO::FETCH_COLUMN, 0);
        if (!$columns) {
            return;
        }
        if (!in_array('email', $columns, true)) {
            $pdo->exec("ALTER TABLE users ADD COLUMN email VARCHAR(191) NULL");
        }
        if (!in_array('account_type', $columns, true)) {
            $pdo->exec("ALTER TABLE users ADD COLUMN account_type VARCHAR(20) NOT NULL DEFAULT 'basic'");
        }
        if (!in_array('account_expires_at', $columns, true)) {
            $pdo->exec("ALTER TABLE users ADD COLUMN account_expires_at DATETIME NULL");
        }
        if (!in_array('minecraft_uuid', $columns, true)) {
            $pdo->exec("ALTER TABLE users ADD COLUMN minecraft_uuid VARCHAR(32) NULL");
        }
        try {
            $pdo->exec("CREATE UNIQUE INDEX uk_users_minecraft_uuid ON users (minecraft_uuid)");
        } catch (PDOException $e) {
            // Index may already exist.
        }
    } catch (PDOException $e) {
        // Best effort for legacy schemas.
    }
}

/** 32 uppercase hex, no dashes, or null if invalid. */
function normalize_minecraft_uuid_string($raw) {
    $s = strtolower(preg_replace('/[^a-f0-9]/', '', (string)$raw));
    if (strlen($s) !== 32) {
        return null;
    }
    return strtoupper($s);
}

/**
 * @return array|null Error shape ['http'=>int,'payload'=>array] or null if OK to proceed.
 */
function assert_minecraft_uuid_claim_for_user($pdo, $userId, $incomingRaw) {
    $trimmed = trim((string)$incomingRaw);
    if ($trimmed === '') {
        return null;
    }
    $incoming = normalize_minecraft_uuid_string($incomingRaw);
    if ($incoming === null) {
        return ['http' => 422, 'payload' => ['status' => 'error', 'message' => 'Invalid Minecraft UUID format']];
    }
    $stmt = $pdo->prepare("SELECT minecraft_uuid FROM users WHERE id = ?");
    $stmt->execute([(int)$userId]);
    $row = $stmt->fetch();
    $existingRaw = $row['minecraft_uuid'] ?? null;
    $existing = ($existingRaw !== null && $existingRaw !== '')
        ? normalize_minecraft_uuid_string((string)$existingRaw)
        : null;
    if ($existing !== null && $existing !== $incoming) {
        return ['http' => 403, 'payload' => ['status' => 'uuid_mismatch', 'message' => 'This license is linked to a different Minecraft account']];
    }
    if ($existing === null) {
        $dup = $pdo->prepare("SELECT id FROM users WHERE minecraft_uuid = ? AND id <> ? LIMIT 1");
        $dup->execute([$incoming, (int)$userId]);
        if ($dup->fetch()) {
            return ['http' => 403, 'payload' => ['status' => 'uuid_taken', 'message' => 'This Minecraft account is already linked to another user']];
        }
    }
    return null;
}

function apply_minecraft_uuid_claim_for_user($pdo, $userId, $incomingRaw) {
    $incoming = normalize_minecraft_uuid_string(trim((string)$incomingRaw));
    if ($incoming === null) {
        return;
    }
    $stmt = $pdo->prepare("UPDATE users SET minecraft_uuid = ? WHERE id = ? AND (minecraft_uuid IS NULL OR minecraft_uuid = '' OR minecraft_uuid = ?)");
    $stmt->execute([$incoming, (int)$userId, $incoming]);
}

function get_user_active_license_key($pdo, $user_id) {
    $hit = find_active_license_key_for_user_any_table($pdo, (int)$user_id);
    return $hit ? $hit['license_key'] : null;
}

/**
 * Whether a license row counts as "redeemed / active" for client login.
 * Hosts use tinyint 1, bool, or string enums.
 */
function license_status_cell_is_active($cell): bool {
    if ($cell === null) {
        return false;
    }
    if (is_bool($cell)) {
        return $cell;
    }
    if (is_numeric($cell)) {
        return (int)$cell === 1;
    }
    $v = strtolower(trim((string)$cell));
    return in_array($v, ['1', 'yes', 'y', 'true', 'used', 'redeemed', 'active'], true);
}

/**
 * Column that stores the user id after redeem (varies by migration).
 * @return array|null { table, status_col, redeemed_by_col }
 */
function inspect_key_schema_for_table(PDO $pdo, string $table): ?array {
    try {
        $stmt = $pdo->query("SHOW COLUMNS FROM `{$table}`");
        $columns = $stmt->fetchAll(PDO::FETCH_COLUMN, 0);
        if (!$columns) {
            return null;
        }

        if (!in_array('id', $columns, true) || !in_array('license_key', $columns, true)) {
            return null;
        }

        $status_col = null;
        foreach (['redeemed', 'used', 'is_used', 'status', 'is_active', 'active'] as $candidate) {
            if (in_array($candidate, $columns, true)) {
                $status_col = $candidate;
                break;
            }
        }

        if ($status_col === null) {
            return null;
        }

        $owner_col = null;
        foreach (['redeemed_by', 'owner_user_id', 'owner_id', 'user_id'] as $candidate) {
            if (in_array($candidate, $columns, true)) {
                $owner_col = $candidate;
                break;
            }
        }

        return [
            'table' => $table,
            'status_col' => $status_col,
            'redeemed_by_col' => $owner_col,
        ];
    } catch (PDOException $e) {
        return null;
    }
}

/**
 * Typical dashboard format XXXX-XXXX-XXXX-XXXX plus compact / spacing variants so client login finds the DB row.
 */
function license_key_lookup_variants(string $raw): array {
    $s = strtoupper(trim($raw));
    $s = preg_replace('/\s+/', '', $s);
    if ($s === '') {
        return [];
    }
    $hexOnly = preg_replace('/[^A-F0-9]/', '', $s);
    $out = [];
    $add = static function (string $v) use (&$out) {
        $v = trim($v);
        if ($v !== '') {
            $out[$v] = true;
        }
    };
    $add($s);
    $add(preg_replace('/-+/', '', $s));
    if ($hexOnly !== '') {
        $add($hexOnly);
    }
    if (strlen($hexOnly) === 16) {
        $add(sprintf(
            '%s-%s-%s-%s',
            substr($hexOnly, 0, 4),
            substr($hexOnly, 4, 4),
            substr($hexOnly, 8, 4),
            substr($hexOnly, 12, 4)
        ));
    }
    return array_keys($out);
}

/**
 * Schemas on both license_keys and keys that can tie a redeemed key to a user.
 */
function all_redeemer_key_schemas(PDO $pdo): array {
    $list = [];
    foreach (['license_keys', 'keys'] as $table) {
        $sch = inspect_key_schema_for_table($pdo, $table);
        if ($sch && !empty($sch['redeemed_by_col'])) {
            $list[] = $sch;
        }
    }
    return $list;
}

/**
 * Find redeemed (active) license row across tables and normalized key variants.
 * @return array{owner_user_id:int, matched_license_key:string, schema:array}|null
 */
function lookup_redeemed_license_for_login(PDO $pdo, string $rawKeyInput): ?array {
    $variants = license_key_lookup_variants($rawKeyInput);
    if (!$variants) {
        return null;
    }
    $schemas = all_redeemer_key_schemas($pdo);
    if (!$schemas) {
        return null;
    }

    foreach ($variants as $keyTry) {
        foreach ($schemas as $schema) {
            $table = $schema['table'];
            $statusCol = $schema['status_col'];
            $redeemedByCol = $schema['redeemed_by_col'];
            try {
                $stmt = $pdo->prepare("SELECT id, `{$statusCol}` AS key_status, `{$redeemedByCol}` AS redeemed_by
                    FROM `{$table}` WHERE license_key = ? LIMIT 1");
                $stmt->execute([$keyTry]);
                $lic = $stmt->fetch(PDO::FETCH_ASSOC);
            } catch (PDOException $e) {
                continue;
            }
            if (!$lic) {
                continue;
            }
            if (!license_status_cell_is_active($lic['key_status'] ?? null)) {
                continue;
            }
            $ownerUserId = (int)($lic['redeemed_by'] ?? 0);
            if ($ownerUserId <= 0) {
                continue;
            }
            return [
                'owner_user_id' => $ownerUserId,
                'matched_license_key' => $keyTry,
                'schema' => $schema,
            ];
        }
    }
    return null;
}

/**
 * User's newest active redeemed license key across tables (dashboard + client username login).
 * @return array{license_key:string}|null
 */
function find_active_license_key_for_user_any_table(PDO $pdo, int $userId): ?array {
    $schemas = all_redeemer_key_schemas($pdo);
    foreach ($schemas as $schema) {
        $table = $schema['table'];
        $statusCol = $schema['status_col'];
        $redeemedByCol = $schema['redeemed_by_col'];
        try {
            $stmt = $pdo->prepare("SELECT license_key, `{$statusCol}` AS st FROM `{$table}`
                WHERE `{$redeemedByCol}` = ?
                ORDER BY id DESC
                LIMIT 25");
            $stmt->execute([$userId]);
            $rows = $stmt->fetchAll(PDO::FETCH_ASSOC);
            foreach ($rows as $row) {
                if (empty($row['license_key'])) {
                    continue;
                }
                if (!license_status_cell_is_active($row['st'] ?? null)) {
                    continue;
                }
                return ['license_key' => (string)$row['license_key']];
            }
        } catch (PDOException $e) {
            continue;
        }
    }
    return null;
}

function detect_key_schema($pdo) {
    $schemas = [];
    foreach (['license_keys', 'keys'] as $table) {
        $s = inspect_key_schema_for_table($pdo, $table);
        if ($s !== null) {
            $schemas[] = $s;
        }
    }
    if (!$schemas) {
        return null;
    }
    usort($schemas, static function ($a, $b) {
        $aw = ($a['redeemed_by_col'] !== null) ? 2 : 0;
        $bw = ($b['redeemed_by_col'] !== null) ? 2 : 0;
        if ($aw !== $bw) {
            return $bw <=> $aw;
        }
        if (($a['table'] ?? '') === 'license_keys' && ($b['table'] ?? '') !== 'license_keys') {
            return -1;
        }
        if (($b['table'] ?? '') === 'license_keys' && ($a['table'] ?? '') !== 'license_keys') {
            return 1;
        }
        return 0;
    });
    return $schemas[0];
}

function ensure_key_schema_extensions($pdo, $schema) {
    if (!$schema) {
        return;
    }
    $table = $schema['table'];
    try {
        $columns = $pdo->query("SHOW COLUMNS FROM `{$table}`")->fetchAll(PDO::FETCH_COLUMN, 0);
        if (!$columns) {
            return;
        }
        if (!in_array('key_type', $columns, true)) {
            $pdo->exec("ALTER TABLE `{$table}` ADD COLUMN key_type VARCHAR(20) NOT NULL DEFAULT 'basic'");
        }
        if (!in_array('duration_days', $columns, true)) {
            $pdo->exec("ALTER TABLE `{$table}` ADD COLUMN duration_days INT NOT NULL DEFAULT 30");
        }
        if (!in_array('assigned_user_id', $columns, true)) {
            $pdo->exec("ALTER TABLE `{$table}` ADD COLUMN assigned_user_id BIGINT UNSIGNED NULL");
        }
    } catch (PDOException $e) {
        // Best effort for legacy schemas.
    }
}

function key_stats($pdo, $schema) {
    if (!$schema) {
        return ['total' => 0, 'used' => 0];
    }
    $table = $schema['table'];
    $status_col = $schema['status_col'];
    $total = (int)$pdo->query("SELECT COUNT(*) FROM `{$table}`")->fetchColumn();
    $used = (int)$pdo->query("SELECT COUNT(*) FROM `{$table}` WHERE {$status_col} = 1")->fetchColumn();
    return ['total' => $total, 'used' => $used];
}

function generate_license_key_string() {
    return sprintf('%04X-%04X-%04X-%04X', mt_rand(0, 65535), mt_rand(0, 65535), mt_rand(0, 65535), mt_rand(0, 65535));
}

function create_license_key($pdo, $key_type = 'basic', $duration_days = 30, $assigned_user_id = null) {
    $schema = detect_key_schema($pdo);
    if (!$schema) {
        return null;
    }
    ensure_key_schema_extensions($pdo, $schema);
    $table = $schema['table'];
    $status_col = $schema['status_col'];
    $redeemed_by_col = $schema['redeemed_by_col'];
    $key_type = ($key_type === 'premium') ? 'premium' : 'basic';
    $duration_days = max(1, (int)$duration_days);
    $license_key = generate_license_key_string();

    if ($redeemed_by_col !== null) {
        $stmt = $pdo->prepare("INSERT INTO `{$table}` (license_key, {$status_col}, {$redeemed_by_col}, key_type, duration_days, assigned_user_id)
            VALUES (?, 0, NULL, ?, ?, ?)");
        $stmt->execute([$license_key, $key_type, $duration_days, $assigned_user_id]);
    } else {
        $stmt = $pdo->prepare("INSERT INTO `{$table}` (license_key, {$status_col}, key_type, duration_days, assigned_user_id)
            VALUES (?, 0, ?, ?, ?)");
        $stmt->execute([$license_key, $key_type, $duration_days, $assigned_user_id]);
    }

    return $license_key;
}

function user_has_redeemed_key($pdo, $user_id) {
    return find_active_license_key_for_user_any_table($pdo, (int)$user_id) !== null;
}

function user_has_active_paid_window($pdo, $user_id) {
    ensure_user_profile_columns($pdo);
    $stmt = $pdo->prepare("SELECT account_expires_at FROM users WHERE id = ? LIMIT 1");
    $stmt->execute([(int)$user_id]);
    $row = $stmt->fetch();
    if (!$row || empty($row['account_expires_at'])) {
        return false;
    }
    return strtotime((string)$row['account_expires_at']) > time();
}

function user_can_download_mod($pdo, $user_id) {
    return user_has_redeemed_key($pdo, $user_id) || user_has_active_paid_window($pdo, $user_id);
}
