<?php
require_once __DIR__ . '/site_config.php';
if (session_status() === PHP_SESSION_NONE) {
    vc_session_bootstrap();
}

function csrf_token() {
    if (empty($_SESSION['_csrf_token'])) {
        $_SESSION['_csrf_token'] = bin2hex(random_bytes(32));
    }
    return $_SESSION['_csrf_token'];
}

function csrf_input() {
    return '<input type="hidden" name="_csrf" value="' . htmlspecialchars(csrf_token(), ENT_QUOTES, 'UTF-8') . '">';
}

function csrf_validate_request() {
    if (($_SERVER['REQUEST_METHOD'] ?? 'GET') !== 'POST') {
        return true;
    }
    $token = $_POST['_csrf'] ?? '';
    $session = $_SESSION['_csrf_token'] ?? '';
    return ($token !== '' && $session !== '' && hash_equals($session, $token));
}
?>
