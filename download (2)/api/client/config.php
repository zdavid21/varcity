<?php
declare(strict_types=1);

require_once __DIR__ . '/../../includes/db.php';
require_once __DIR__ . '/../../includes/key_store.php';
require_once __DIR__ . '/../../includes/server_auth.php';

header('Content-Type: application/json; charset=utf-8');

function json_out(array $arr, int $code = 200): void {
    http_response_code($code);
    echo json_encode($arr);
    exit;
}

function make_token(): string {
    return bin2hex(random_bytes(32));
}

function read_input(): array {
    $raw = file_get_contents('php://input');
    $data = json_decode($raw, true);
    if (!is_array($data)) {
        $data = $_POST;
    }
    return is_array($data) ? $data : [];
}

function ensure_client_auth_tables(PDO $pdo): void {
    $pdo->exec("CREATE TABLE IF NOT EXISTS client_sessions (
        id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
        token VARCHAR(128) NOT NULL,
        license_key VARCHAR(64) NOT NULL,
        user_name VARCHAR(191) NOT NULL,
        os_name VARCHAR(120) NOT NULL,
        hwid_hash VARCHAR(191) NOT NULL,
        cpu_id_hash VARCHAR(191) NOT NULL,
        expires_at BIGINT NOT NULL,
        created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
        updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
        UNIQUE KEY uk_client_sessions_token (token),
        KEY idx_client_sessions_license (license_key),
        KEY idx_client_sessions_expires (expires_at)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
}

function features_for_user(string $userName): array {
    return [
        'esp' => true,
        'killaura' => true,
        'fly' => false,
    ];
}

