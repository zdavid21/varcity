<?php
if (session_status() === PHP_SESSION_NONE) {
    session_start();
}

function flash_set($type, $message) {
    $_SESSION['_flash'] = [
        'type' => $type,
        'message' => $message
    ];
}

function flash_get() {
    $flash = $_SESSION['_flash'] ?? null;
    unset($_SESSION['_flash']);
    return $flash;
}
?>
