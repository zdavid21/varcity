<?php
/**
 * ONE-TIME USE: Wipes all HWID bindings so every user re-binds on next login.
 * DELETE THIS FILE after running it once.
 * Access: /admin/reset_all_hwids.php
 */
declare(strict_types=1);
require_once '../includes/db.php';
require_once '../includes/auth.php';

check_admin();

$deleted = 0;
if ($_SERVER['REQUEST_METHOD'] === 'POST' && ($_POST['confirm'] ?? '') === 'yes') {
    $stmt = $pdo->query("DELETE FROM user_hwid_bindings");
    $deleted = $stmt->rowCount();
    // Also wipe hwid_hash from client_sessions so refresh can't be used to bypass.
    try {
        $pdo->exec("UPDATE client_sessions SET hwid_hash = ''");
    } catch (Throwable $e) {}
}
?>
<!DOCTYPE html>
<html>
<head><title>Reset All HWIDs</title></head>
<body style="font-family:monospace;padding:2rem;background:#111;color:#eee;">
<h2 style="color:#f55;">⚠ Reset All HWID Bindings</h2>
<p>This wipes every HWID binding. Every user will re-bind their machine on next login.</p>
<p>Run this <strong>once</strong>, then <strong>delete this file</strong>.</p>
<?php if ($deleted > 0): ?>
    <p style="color:#4f4;">✓ Done — <?= $deleted ?> binding(s) removed. Delete this file now.</p>
<?php else: ?>
    <form method="POST">
        <input type="hidden" name="confirm" value="yes">
        <button type="submit" style="background:#c00;color:#fff;padding:.5rem 1.5rem;border:none;cursor:pointer;font-size:1rem;">
            Wipe all HWID bindings
        </button>
    </form>
<?php endif; ?>
</body>
</html>
