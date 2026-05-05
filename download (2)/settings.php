<?php
require_once 'includes/db.php';
require_once 'includes/auth.php';
require_once 'includes/layout.php';

check_auth();
$error = '';
$success = '';

$stmt = $pdo->prepare("SELECT id, username, password FROM users WHERE id = ?");
$stmt->execute([$_SESSION['user_id']]);
$me = $stmt->fetch();

if (!$me) {
    session_destroy();
    header('Location: login.php');
    exit;
}

if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    $new_username = trim($_POST['username'] ?? '');
    $current_password = $_POST['current_password'] ?? '';
    $new_password = $_POST['password'] ?? '';

    if (!preg_match('/^[a-zA-Z0-9_-]{3,20}$/', $new_username)) {
        $error = "Username must be 3-20 chars using letters, numbers, _ or -.";
    } elseif ($new_password !== '' && !(strlen($new_password) >= 8 && preg_match('/[A-Z]/', $new_password) && preg_match('/[a-z]/', $new_password) && preg_match('/[0-9]/', $new_password))) {
        $error = "Password must be at least 8 chars and include upper, lower, and number.";
    } elseif ($new_password !== '' && !password_verify($current_password, $me['password'])) {
        $error = "Current password is incorrect.";
    } else {
        $stmt = $pdo->prepare("SELECT id FROM users WHERE username = ? AND id <> ?");
        $stmt->execute([$new_username, $me['id']]);
        if ($stmt->fetch()) {
            $error = "Username is already taken.";
        } else {
            if ($new_password !== '') {
                $hash = password_hash($new_password, PASSWORD_DEFAULT);
                $stmt = $pdo->prepare("UPDATE users SET username = ?, password = ? WHERE id = ?");
                $stmt->execute([$new_username, $hash, $me['id']]);
            } else {
                $stmt = $pdo->prepare("UPDATE users SET username = ? WHERE id = ?");
                $stmt->execute([$new_username, $me['id']]);
            }
            $_SESSION['username'] = $new_username;
            $success = "Settings updated successfully.";
            $me['username'] = $new_username;
        }
    }
}

render_header("Settings - Varcity+");
render_nav();
?>
<div class="gc-container" style="padding-top: 2.2rem; padding-bottom: 2.5rem;">
    <div class="gc-grid-3" style="margin-bottom:1rem;">
        <a href="dashboard.php" class="btn btn-solid" style="text-align:center;">Overview</a>
        <a href="downloads.php" class="btn btn-solid" style="text-align:center;">Downloads</a>
        <a href="settings.php" class="btn btn-solid" style="text-align:center;">Settings</a>
    </div>

    <div class="glass-card">
                <h2>Account Settings</h2>
                <p class="lead-text">Change your username and optionally set a new password.</p>

                <?php if ($error): ?><div class="alert alert-error"><?= htmlspecialchars($error) ?></div><?php endif; ?>
                <?php if ($success): ?><div class="alert alert-success"><?= htmlspecialchars($success) ?></div><?php endif; ?>

                <form method="POST">
                    <div class="form-group">
                        <label>Username</label>
                        <input type="text" name="username" class="form-control" value="<?= htmlspecialchars($me['username']) ?>" required>
                    </div>
                    <div class="form-group">
                        <label>Current Password (required to change password)</label>
                        <input type="password" name="current_password" class="form-control" placeholder="Enter current password">
                    </div>
                    <div class="form-group">
                        <label>New Password (optional)</label>
                        <input type="password" name="password" class="form-control" placeholder="Leave empty to keep current password">
                    </div>
                    <button class="btn btn-solid" type="submit">Save Settings</button>
                </form>
    </div>
</div>
<?php render_footer(); ?>
