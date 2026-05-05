<?php
function ensure_user_sessions_table($pdo) {
    $pdo->exec("CREATE TABLE IF NOT EXISTS user_sessions (
        id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
        user_id BIGINT UNSIGNED NOT NULL,
        session_id VARCHAR(128) NOT NULL,
        ip_address VARCHAR(64) NULL,
        user_agent VARCHAR(255) NULL,
        last_seen_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
        revoked_at DATETIME NULL,
        created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
        UNIQUE KEY uk_session_id (session_id),
        KEY idx_user_sessions_user (user_id),
        KEY idx_user_sessions_last_seen (last_seen_at)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
}

function register_user_session($pdo, $user_id) {
    ensure_user_sessions_table($pdo);
    $session_id = session_id();
    $ip = $_SERVER['REMOTE_ADDR'] ?? null;
    $ua = $_SERVER['HTTP_USER_AGENT'] ?? null;
    $stmt = $pdo->prepare(
        "INSERT INTO user_sessions (user_id, session_id, ip_address, user_agent, last_seen_at, revoked_at)
         VALUES (?, ?, ?, ?, NOW(), NULL)
         ON DUPLICATE KEY UPDATE user_id = VALUES(user_id), ip_address = VALUES(ip_address), user_agent = VALUES(user_agent), last_seen_at = NOW(), revoked_at = NULL"
    );
    $stmt->execute([$user_id, $session_id, $ip, $ua]);
}

function touch_user_session($pdo, $user_id) {
    ensure_user_sessions_table($pdo);
    $stmt = $pdo->prepare("UPDATE user_sessions SET last_seen_at = NOW() WHERE session_id = ? AND user_id = ? AND revoked_at IS NULL");
    $stmt->execute([session_id(), $user_id]);
}

function is_current_session_revoked($pdo, $user_id) {
    ensure_user_sessions_table($pdo);
    $stmt = $pdo->prepare("SELECT revoked_at FROM user_sessions WHERE session_id = ? AND user_id = ? LIMIT 1");
    $stmt->execute([session_id(), $user_id]);
    $row = $stmt->fetch();
    if (!$row) {
        return false;
    }
    return !empty($row['revoked_at']);
}

function revoke_session_by_id($pdo, $session_id) {
    ensure_user_sessions_table($pdo);
    $stmt = $pdo->prepare("UPDATE user_sessions SET revoked_at = NOW() WHERE session_id = ?");
    $stmt->execute([$session_id]);
}

function remove_current_session($pdo, $user_id) {
    ensure_user_sessions_table($pdo);
    $stmt = $pdo->prepare("DELETE FROM user_sessions WHERE session_id = ? AND user_id = ?");
    $stmt->execute([session_id(), $user_id]);
}
?>
