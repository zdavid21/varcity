<?php
require_once __DIR__ . '/site_config.php';

vc_session_bootstrap();

function check_auth() {
    if (!isset($_SESSION['user_id'])) {
        header('Location: /login.php', true, 302);
        exit;
    }
}

function check_admin() {
    check_auth();
    if (!isset($_SESSION['role']) || $_SESSION['role'] !== 'admin') {
        header('Location: /dashboard.php', true, 302);
        exit;
    }
}
