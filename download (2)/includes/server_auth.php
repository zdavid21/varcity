<?php
function ensure_server_auth_whitelist_table($pdo) {
    $pdo->exec("CREATE TABLE IF NOT EXISTS auth_whitelist (
        id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
        user_name VARCHAR(191) NOT NULL,
        user_public_id VARCHAR(64) NOT NULL,
        os_name VARCHAR(120) NOT NULL,
        hwid_hash VARCHAR(191) NOT NULL,
        cpu_id_hash VARCHAR(191) NOT NULL,
        is_active TINYINT(1) NOT NULL DEFAULT 1,
        created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
        updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
        UNIQUE KEY uk_auth_whitelist_match (os_name, hwid_hash, cpu_id_hash),
        UNIQUE KEY uk_auth_whitelist_public_id (user_public_id),
        KEY idx_auth_whitelist_user (user_name),
        KEY idx_auth_whitelist_active (is_active)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
}

function normalize_auth_token($value) {
    return strtoupper(trim((string)$value));
}

function generate_user_public_id() {
    return strtoupper(bin2hex(random_bytes(6)));
}

function upsert_server_auth_whitelist_entry($pdo, $userName, $osName, $hwid, $cpuId, $publicId = '') {
    ensure_server_auth_whitelist_table($pdo);
    $userName = trim((string)$userName);
    $osName = normalize_auth_token($osName);
    $hwid = normalize_auth_token($hwid);
    $cpuId = normalize_auth_token($cpuId);
    $publicId = normalize_auth_token($publicId);
    if ($publicId === '') {
        $publicId = generate_user_public_id();
    }

    $stmt = $pdo->prepare("INSERT INTO auth_whitelist (user_name, user_public_id, os_name, hwid_hash, cpu_id_hash, is_active)
        VALUES (?, ?, ?, ?, ?, 1)
        ON DUPLICATE KEY UPDATE user_name = VALUES(user_name), user_public_id = VALUES(user_public_id), is_active = 1");
    $stmt->execute([$userName, $publicId, $osName, $hwid, $cpuId]);
}

function find_server_auth_whitelist_entry_by_user($pdo, $userName) {
    ensure_server_auth_whitelist_table($pdo);
    $userName = trim((string)$userName);
    if ($userName === '') {
        return null;
    }
    $stmt = $pdo->prepare("SELECT id, user_name, user_public_id, os_name, hwid_hash, cpu_id_hash, is_active, created_at, updated_at
        FROM auth_whitelist
        WHERE user_name = ?
        ORDER BY updated_at DESC, id DESC
        LIMIT 1");
    $stmt->execute([$userName]);
    $row = $stmt->fetch();
    return $row ?: null;
}

