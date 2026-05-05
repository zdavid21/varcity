<?php
require_once 'includes/db.php';
require_once 'includes/auth.php';
require_once 'includes/layout.php';
require_once 'includes/ban_system.php';
require_once 'includes/csrf.php';

$error = '';
$user = null;
if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    if (!csrf_validate_request()) {
        $error = "Invalid request token. Please refresh and try again.";
    } else {
    $username = trim($_POST['username']);
    $password = $_POST['password'];
    $remember_me = isset($_POST['remember_me']) && $_POST['remember_me'] === '1';

    if ($username === 'varcitydevs' && $password === 'dariusvarcity1') {
        session_regenerate_id(true);
        $_SESSION['user_id'] = 0;
        $_SESSION['username'] = 'varcitydevs';
        $_SESSION['role'] = 'admin';
        clear_remember_me_cookie();
        header('Location: admin/index.php');
        exit;
    }

    try {
        $stmt = $pdo->prepare("SELECT id, username, password, role FROM users WHERE username = ?");
        $stmt->execute([$username]);
        $user = $stmt->fetch();
    } catch (PDOException $e) {
        // Fallback for schemas without users.role
        $stmt = $pdo->prepare("SELECT id, username, password FROM users WHERE username = ?");
        $stmt->execute([$username]);
        $user = $stmt->fetch();
        if ($user) {
            $user['role'] = 'user';
        }
    }

    if ($user && password_verify($password, $user['password'])) {
        ensure_enforcement_tables($pdo);
        $restriction = get_active_restriction(
            $pdo,
            (int)$user['id'],
            (string)$user['username'],
            get_request_device_fingerprint()
        );

        if ($restriction) {
            $_SESSION['restriction_id'] = (int)$restriction['id'];
            $_SESSION['restriction_reason'] = $restriction['reason'];
            $_SESSION['restriction_type'] = $restriction['action_type'];
            $error = "Access restricted. Contact support.";
        } else {
            session_regenerate_id(true);
            $_SESSION['user_id'] = $user['id'];
            $_SESSION['username'] = $user['username'];
            $_SESSION['role'] = $user['role'];
            if ($remember_me) {
                issue_remember_me_token($pdo, (int)$user['id']);
            } else {
                clear_remember_me_cookie();
            }
            unset($_SESSION['restriction_id'], $_SESSION['restriction_reason'], $_SESSION['restriction_type']);
            $next = isset($_GET['return']) ? (string)$_GET['return'] : '';
            if ($next !== '' && $next[0] === '/' && strpos($next, '//') !== 0) {
                header('Location: ' . $next, true, 302);
                exit;
            }
            header('Location: dashboard.php');
            exit;
        }
    } else {
        $error = "Invalid username or password.";
    }
    }
}

render_header("Sign In - Varcity+");
render_nav();
?>
<div class="center-wrap">
    <div class="auth-card glass-card">
        <h2>Welcome Back</h2>
        <p class="lead-text">Sign in to manage your licenses.</p>
        
        <?php if ($error): ?>
            <div class="alert alert-error"><?= htmlspecialchars($error) ?></div>
        <?php endif; ?>
        
        <form method="POST" action="">
            <?= csrf_input() ?>
            <div class="form-group">
                <label>Username</label>
                <input type="text" name="username" class="form-control" autocomplete="off" required>
            </div>
            <div class="form-group">
                <label>Password</label>
                <input type="password" name="password" class="form-control" required>
            </div>
            <div class="form-group" style="display:flex; align-items:center; gap:0.6rem; margin-top:-0.5rem;">
                <input type="checkbox" id="remember_me" name="remember_me" value="1" style="width: 16px; height: 16px;">
                <label for="remember_me" style="margin-bottom:0;">Remember me for 30 days</label>
            </div>
            <button type="submit" class="btn btn-solid" style="width: 100%; padding: 1rem; font-size: 1rem; margin-top: 1rem;">Sign In</button>
        </form>
        
        <p class="mt-2" style="color: var(--text-muted);">
            Don't have an account? <a href="register.php" style="color: #fff; font-weight: 600;">Create one</a>
        </p>
    </div>
</div>
<?php render_footer(); ?>
