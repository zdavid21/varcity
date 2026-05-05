<?php
require_once 'includes/db.php';
require_once 'includes/auth.php';
require_once 'includes/layout.php';
require_once 'includes/key_store.php';
require_once 'includes/csrf.php';
require_once 'includes/validate.php';
require_once 'includes/stripe.php';

ensure_user_profile_columns($pdo);

$error = '';
$success = '';
$username = '';
$selected_plan = strtolower(trim((string)($_GET['plan'] ?? $_POST['plan'] ?? '')));
$plan_options = [
    'premium' => [
        'name' => 'Premium Lifetime',
        'price' => '&euro;14.99',
        'billing' => 'one-time'
    ],
    'basic' => [
        'name' => 'Basic Lifetime',
        'price' => '&euro;9.99',
        'billing' => 'one-time'
    ],
    'monthly' => [
        'name' => 'Monthly Premium',
        'price' => '&euro;4.99',
        'billing' => 'per month'
    ]
];
if (!isset($plan_options[$selected_plan])) {
    $selected_plan = '';
}

if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    if (!csrf_validate_request()) {
        $error = "Invalid request token. Please refresh and try again.";
    } else {
    $username = trim($_POST['username'] ?? '');
    $password = $_POST['password'] ?? '';

    $username_valid = v_username($username);
    $password_valid = v_password_strong($password);

    if ($username === '' || $password === '') {
        $error = "Please complete all fields.";
    } elseif (!$username_valid) {
        $error = "Username must be 3-20 chars using letters, numbers, _ or -.";
    } elseif (!$password_valid) {
        $error = "Password must be at least 8 chars and include upper, lower, and number.";
    } else {
        try {
            $stmt = $pdo->prepare("SELECT id FROM users WHERE username = ?");
            $stmt->execute([$username]);
            if ($stmt->fetch()) {
                $error = "Username is already taken.";
            } else {
                $hashed_password = password_hash($password, PASSWORD_DEFAULT);
                try {
                    $stmt = $pdo->prepare("INSERT INTO users (username, password, role, email, account_type) VALUES (?, ?, 'user', NULL, 'basic')");
                    $stmt->execute([$username, $hashed_password]);
                } catch (PDOException $insEx) {
                    $msg = $insEx->getMessage();
                    if (stripos($msg, 'Unknown column') !== false || stripos($msg, 'unknown column') !== false) {
                        $stmt = $pdo->prepare("INSERT INTO users (username, password, role) VALUES (?, ?, 'user')");
                        $stmt->execute([$username, $hashed_password]);
                    } else {
                        throw $insEx;
                    }
                }

                $user_id = (int)$pdo->lastInsertId();
                session_regenerate_id(true);
                $_SESSION['user_id'] = $user_id;
                $_SESSION['username'] = $username;
                $_SESSION['role'] = 'user';
                unset($_SESSION['restriction_id'], $_SESSION['restriction_reason'], $_SESSION['restriction_type']);
                if ($selected_plan !== '' && stripe_plan_config($pdo, $selected_plan)) {
                    header('Location: api/stripe-checkout.php?plan=' . urlencode($selected_plan));
                    exit;
                }
                header('Location: dashboard.php');
                exit;
            }
        } catch (PDOException $e) {
            if (stripos($e->getMessage(), 'duplicate') !== false) {
                $error = "Username is already taken.";
            } else {
                $error = "Registration failed. Please try again in a moment.";
            }
        } catch (Throwable $e) {
            $error = "Something went wrong during registration. Please try again.";
        }
    }
    }
}

render_header("Create Account - Varcity+");
render_nav();
?>
<div class="center-wrap auth-shell">
    <div class="auth-card glass-card auth-card-wide" style="max-width: 980px;">
        <div class="auth-split">
            <div class="auth-intro">
                <span class="gc-brand-chip">varcity+</span>
                <h2>Create Account</h2>
                <p class="lead-text">Create your account once, pick your plan, and we'll take you straight to checkout. After that, you can finish your device setup yourself from the dashboard.</p>

                <div class="auth-feature-list">
                    <div class="auth-feature-item">
                        <strong>Fast checkout</strong>
                        <span>Pick a plan and we'll open payment automatically after signup.</span>
                    </div>
                    <div class="auth-feature-item">
                        <strong>Set up your device</strong>
                        <span>Enter your OS, HWID, and CPU details yourself in the dashboard.</span>
                    </div>
                    <div class="auth-feature-item">
                        <strong>No waiting around</strong>
                        <span>You can complete everything without needing someone online to help.</span>
                    </div>
                </div>

                <?php if ($selected_plan !== '' && isset($plan_options[$selected_plan])): ?>
                    <div class="auth-plan-badge">
                        <span class="auth-plan-label">Selected plan</span>
                        <strong><?= htmlspecialchars($plan_options[$selected_plan]['name']) ?></strong>
                        <small><?= $plan_options[$selected_plan]['price'] ?> | <?= htmlspecialchars($plan_options[$selected_plan]['billing']) ?></small>
                    </div>
                <?php endif; ?>
            </div>

            <div class="auth-form-pane">
                <?php if ($error): ?>
                    <div class="alert alert-error"><?= htmlspecialchars($error) ?></div>
                <?php endif; ?>
                <?php if ($success): ?>
                    <div class="alert alert-success"><?= htmlspecialchars($success) ?></div>
                <?php endif; ?>

                <form method="POST" action="">
                    <?= csrf_input() ?>
                    <?php if ($selected_plan !== ''): ?>
                        <input type="hidden" name="plan" value="<?= htmlspecialchars($selected_plan) ?>">
                    <?php endif; ?>
                    <div class="form-group">
                        <label>Choose a username</label>
                        <input type="text" name="username" class="form-control" autocomplete="off" value="<?= htmlspecialchars($username) ?>" required>
                    </div>
                    <div class="form-group">
                        <label>Create a password</label>
                        <input type="password" name="password" class="form-control" required>
                    </div>
                    <button type="submit" class="btn btn-solid" style="width: 100%; padding: 1rem; font-size: 1rem; margin-top: 0.8rem;">
                        <?= $selected_plan !== '' ? 'Create Account and Continue' : 'Create Account' ?>
                    </button>
                </form>

                <p class="mt-2" style="color: var(--text-muted);">
                    Already have an account? <a href="login.php" style="color: #fff; font-weight: 600;">Log in here</a>
                </p>
            </div>
        </div>
    </div>
</div>
<?php render_footer(); ?>
