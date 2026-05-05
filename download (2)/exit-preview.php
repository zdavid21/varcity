<?php
require_once 'includes/db.php';
require_once 'includes/auth.php';

$admin_id = (int)($_SESSION['preview_admin_id'] ?? 0);
if (empty($_SESSION['preview_mode']) || $admin_id <= 0) {
    header('Location: /dashboard.php');
    exit;
}

$stmt = $pdo->prepare("SELECT id, username, role FROM users WHERE id = ? LIMIT 1");
$stmt->execute([$admin_id]);
$admin = $stmt->fetch();

unset($_SESSION['preview_mode'], $_SESSION['preview_admin_id'], $_SESSION['preview_admin_username']);

if ($admin) {
    session_regenerate_id(true);
    $_SESSION['user_id'] = (int)$admin['id'];
    $_SESSION['username'] = (string)$admin['username'];
    $_SESSION['role'] = (string)($admin['role'] ?? 'admin');
    header('Location: /admin/users.php');
    exit;
}

session_destroy();
header('Location: /login.php');
exit;
?>
