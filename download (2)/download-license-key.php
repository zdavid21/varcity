<?php
require_once 'includes/db.php';
require_once 'includes/auth.php';
require_once 'includes/key_store.php';

check_auth();

if (!user_can_download_mod($pdo, (int)$_SESSION['user_id'])) {
    http_response_code(403);
    header('Content-Type: text/plain; charset=utf-8');
    echo 'You need an active redeemed license (or paid access) to download this file.';
    exit;
}

ensure_user_profile_columns($pdo);
$key = get_user_active_license_key($pdo, (int)$_SESSION['user_id']);
if ($key === null || $key === '') {
    http_response_code(404);
    header('Content-Type: text/plain; charset=utf-8');
    echo 'No active license key found for your account.';
    exit;
}

header('Content-Type: text/plain; charset=utf-8');
header('Content-Disposition: attachment; filename="license.key"');
echo $key;
