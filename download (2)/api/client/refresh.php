<?php
declare(strict_types=1);
require_once __DIR__ . '/config.php';
require_once __DIR__ . '/../../includes/hwid_store.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    json_out(['ok' => false], 405);
}

$in      = read_input();
$token   = trim((string)($in['token'] ?? ''));
$hwidRaw = trim((string)($in['hwid'] ?? ''));

if ($token === '') {
    json_out(['ok' => false], 422);
}

// HWID must be present on refresh too.
if ($hwidRaw === '') {
    json_out(['ok' => false, 'msg' => 'hwid_required'], 422);
}

try {
    ensure_client_auth_tables($pdo);

    $stmt = $pdo->prepare("SELECT id, user_name, hwid_hash, expires_at
        FROM client_sessions WHERE token = ? LIMIT 1");
    $stmt->execute([$token]);
    $row = $stmt->fetch();

    if (!$row) json_out(['ok' => false], 403);
    if ((int)$row['expires_at'] < time()) json_out(['ok' => false], 403);

    // The hwid_hash stored in client_sessions is hash(hash(raw_hwid)).
    // Recompute from the incoming raw value and compare.
    $incomingHash = hwid_hash_value($hwidRaw);
    $storedHash   = (string)($row['hwid_hash'] ?? '');

    if ($storedHash !== '' && !hash_equals($storedHash, $incomingHash)) {
        // HWID changed — kill the session.
        $pdo->prepare("DELETE FROM client_sessions WHERE token = ?")->execute([$token]);
        json_out(['ok' => false, 'msg' => 'hwid_mismatch'], 403);
    }

    $newExp = time() + 900;
    $pdo->prepare("UPDATE client_sessions SET expires_at = ? WHERE id = ?")
        ->execute([$newExp, (int)$row['id']]);

    json_out([
        'ok'       => true,
        'expires'  => $newExp,
        'features' => features_for_user((string)$row['user_name']),
    ]);
} catch (Throwable $e) {
    json_out(['ok' => false], 500);
}
