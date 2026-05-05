<?php
/**
 * ONE-TIME migration: seeds user_hwid_bindings from the most recent
 * client_sessions row per user that has a non-empty hwid_hash.
 *
 * Run this ONCE from the admin panel, then DELETE this file.
 * Access: /admin/seed_hwid_from_sessions.php
 */
declare(strict_types=1);
require_once '../includes/db.php';
require_once '../includes/auth.php';
require_once '../includes/hwid_store.php';

check_admin();

$seeded  = 0;
$skipped = 0;
$errors  = [];

if ($_SERVER['REQUEST_METHOD'] === 'POST' && ($_POST['confirm'] ?? '') === 'yes') {
    ensure_hwid_bindings_table($pdo);

    // Get the most recent session per username that has a real hwid_hash stored.
    $rows = $pdo->query("
        SELECT cs.user_name, cs.hwid_hash
        FROM client_sessions cs
        INNER JOIN (
            SELECT user_name, MAX(id) AS max_id
            FROM client_sessions
            WHERE hwid_hash IS NOT NULL AND hwid_hash <> ''
            GROUP BY user_name
        ) latest ON latest.user_name = cs.user_name AND latest.max_id = cs.id
    ")->fetchAll(PDO::FETCH_ASSOC);

    foreach ($rows as $row) {
        $username  = (string)$row['user_name'];
        $hwidHash  = (string)$row['hwid_hash'];   // already double-hashed by login.php

        // Look up user id.
        $u = $pdo->prepare("SELECT id FROM users WHERE username = ? LIMIT 1");
        $u->execute([$username]);
        $user = $u->fetch();
        if (!$user) { $skipped++; continue; }
        $userId = (int)$user['id'];

        // Skip if already has a binding.
        $chk = $pdo->prepare("SELECT COUNT(*) FROM user_hwid_bindings WHERE user_id = ?");
        $chk->execute([$userId]);
        if ((int)$chk->fetchColumn() > 0) { $skipped++; continue; }

        // Insert the hash directly — it's already double-hashed, store as-is.
        try {
            $ins = $pdo->prepare(
                "INSERT IGNORE INTO user_hwid_bindings (user_id, hwid_hash, hwid_preview)
                 VALUES (?, ?, ?)"
            );
            $ins->execute([$userId, $hwidHash, substr($hwidHash, 0, 32)]);
            $seeded++;
        } catch (Throwable $e) {
            $errors[] = $username . ': ' . $e->getMessage();
        }
    }
}

$totalBindings = 0;
try {
    $totalBindings = (int)$pdo->query("SELECT COUNT(*) FROM user_hwid_bindings")->fetchColumn();
} catch (Throwable $e) {}
?>
<!DOCTYPE html>
<html>
<head><title>Seed HWID Bindings</title></head>
<body style="font-family:monospace;padding:2rem;background:#111;color:#eee;">
<h2>Seed HWID Bindings from Sessions</h2>
<p>This reads each user's most recent <code>client_sessions</code> row and seeds their HWID binding.<br>
   Users who already have a binding are skipped.<br>
   Run once, then <strong>delete this file</strong>.</p>
<p>Current bindings in DB: <strong><?= $totalBindings ?></strong></p>

<?php if ($seeded > 0 || $skipped > 0): ?>
    <p style="color:#4f4;">✓ Seeded: <?= $seeded ?> &nbsp;|&nbsp; Skipped (already bound or no user): <?= $skipped ?></p>
    <?php if ($errors): ?>
        <p style="color:#f55;">Errors:</p>
        <ul><?php foreach ($errors as $e): ?><li><?= htmlspecialchars($e) ?></li><?php endforeach; ?></ul>
    <?php endif; ?>
    <p style="color:#fa0;"><strong>Delete this file now.</strong></p>
<?php else: ?>
    <form method="POST">
        <input type="hidden" name="confirm" value="yes">
        <button type="submit"
                style="background:#1a6b3a;color:#fff;padding:.5rem 1.5rem;border:none;cursor:pointer;font-size:1rem;border-radius:6px;">
            Seed HWID bindings from sessions
        </button>
    </form>
<?php endif; ?>
</body>
</html>
