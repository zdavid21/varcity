<?php
require_once 'includes/db.php';
require_once 'includes/auth.php';
require_once 'includes/layout.php';
require_once 'includes/ban_system.php';

ensure_enforcement_tables($pdo);

$restriction_id = isset($_SESSION['restriction_id']) ? (int)$_SESSION['restriction_id'] : 0;
$restriction_type = $_SESSION['restriction_type'] ?? 'restricted';
$restriction_reason = $_SESSION['restriction_reason'] ?? 'Your account access has been restricted.';
$appeal_message = '';
$appeal_result = '';

if ($_SERVER['REQUEST_METHOD'] === 'POST' && isset($_SESSION['user_id'])) {
    $appeal_message = trim((string)($_POST['appeal_message'] ?? ''));
    if ($restriction_id > 0 && $appeal_message !== '') {
        create_appeal($pdo, $restriction_id, (int)$_SESSION['user_id'], $appeal_message);
        $appeal_result = 'Appeal submitted. Support will review it.';
        $appeal_message = '';
    } else {
        $appeal_result = 'Please provide an appeal message.';
    }
}

render_header("Access Restricted - Varcity+");
render_nav();
?>
<div class="center-wrap">
    <div class="auth-card glass-card" style="max-width: 700px;">
        <h2>Access Restricted</h2>
        <p class="lead-text">Access restricted. Contact support.</p>
        <div class="alert alert-error" style="text-align:left;">
            <div>
                <strong>Restriction:</strong> <?= htmlspecialchars((string)$restriction_type) ?><br>
                <strong>Reason:</strong> <?= htmlspecialchars((string)$restriction_reason) ?><br>
                <strong>Reference ID:</strong> <?= (int)$restriction_id ?>
            </div>
        </div>

        <?php if ($appeal_result): ?>
            <div class="alert <?= strpos($appeal_result, 'submitted') !== false ? 'alert-success' : 'alert-error' ?>">
                <?= htmlspecialchars($appeal_result) ?>
            </div>
        <?php endif; ?>

        <?php if (isset($_SESSION['user_id']) && $restriction_id > 0): ?>
            <form method="POST" action="">
                <div class="form-group">
                    <label>Submit Appeal</label>
                    <textarea name="appeal_message" class="form-control" placeholder="Share context and evidence for review." required><?= htmlspecialchars($appeal_message) ?></textarea>
                </div>
                <button type="submit" class="btn btn-solid">Send Appeal</button>
            </form>
        <?php else: ?>
            <p style="color: var(--text-muted);">Log in with a non-restricted account or contact support with your reference ID above.</p>
        <?php endif; ?>
    </div>
</div>
<?php render_footer(); ?>
