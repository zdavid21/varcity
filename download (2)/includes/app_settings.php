<?php
function ensure_settings_table($pdo) {
    $pdo->exec("CREATE TABLE IF NOT EXISTS app_settings (
        setting_key varchar(191) NOT NULL PRIMARY KEY,
        setting_value text DEFAULT NULL,
        updated_at timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
}

function get_setting($pdo, $key, $default = '') {
    ensure_settings_table($pdo);
    $stmt = $pdo->prepare("SELECT setting_value FROM app_settings WHERE setting_key = ?");
    $stmt->execute([$key]);
    $value = $stmt->fetchColumn();
    return $value === false ? $default : $value;
}

function set_setting($pdo, $key, $value) {
    ensure_settings_table($pdo);
    $stmt = $pdo->prepare(
        "INSERT INTO app_settings (setting_key, setting_value) VALUES (?, ?)
         ON DUPLICATE KEY UPDATE setting_value = VALUES(setting_value)"
    );
    $stmt->execute([$key, $value]);
}
