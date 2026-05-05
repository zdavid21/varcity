<?php
require_once 'includes/db.php';
require_once 'includes/auth.php';

if (isset($_SESSION['user_id'])) {
    revoke_remember_tokens_for_user($pdo, (int)$_SESSION['user_id']);
}
clear_remember_me_cookie();
session_destroy();
header('Location: index.php');
exit;
?>
