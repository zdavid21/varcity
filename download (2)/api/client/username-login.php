<?php
declare(strict_types=1);
require_once __DIR__ . '/config.php';
require_once __DIR__ . '/../../includes/community.php';
require_once __DIR__ . '/../../includes/hwid_store.php';

if (($_SERVER['REQUEST_METHOD'] ?? '') !== 'POST') {
    json_out(['ok' => false, 'message' => 'method_not_allowed'], 405);
}

$in       = read_input();
$username = trim((string)($in['username'] ?? ''));
$hwidRaw  = trim((string)($in['hwid'] ?? ''));

if ($username === '') {
    json_out(['ok' => false, 'message' => 'missing_fields'], 422);
}

if ($hwidRaw === '') {
    json_out(['ok' => false, 'message' => 'hwid_required'], 422);
}

try {
    ensure_client_auth_tables($pdo);
    ensure_server_auth_whitelist_table($pdo);
    ensure_hwid_bindings_table($pdo);

    $userStmt = $pdo->prepare("SELECT id, username FROM users WHERE username = ? LIMIT 1");
    $userStmt->execute([$username]);
    $user = $userStmt->fetch();
    if (!$user) {
        json_out(['ok' => false, 'message' => 'user_not_found'], 403);
    }

    $userId = (int)$user['id'];

    $schema = detect_key_schema($pdo);
    if (!$schema || empty($schema['redeemed_by_col'])) {
        json_out(['ok' => false, 'message' => 'schema_missing'], 500);
    }

    $table        = $schema['table'];
    $statusCol    = $schema['status_col'];
    $redeemedByCol = $schema['redeemed_by_col'];

    $keyStmt = $pdo->prepare("SELECT license_key FROM `{$table}`
        WHERE {$redeemedByCol} = ? AND {$statusCol} = 1
        ORDER BY id DESC LIMIT 1");
    $keyStmt->execute([$userId]);
    $license = $keyStmt->fetch();
    if (!$license) {
        json_out(['ok' => false, 'message' => 'no_active_license'], 403);
    }

    // ── HWID enforcement ────────────────────────────────────────────────────
    $hwidResult = validate_or_bind_hwid_for_user($pdo, $userId, (string)$user['username'], $hwidRaw);
    if (!$hwidResult['ok']) {
        $msgMap = [
            'hwid_not_allowed' => 'hwid_not_allowed',
            'limit_reached'    => 'hwid_limit_reached',
        ];
        json_out(['ok' => false, 'message' => $msgMap[$hwidResult['status']] ?? 'hwid_rejected'], 403);
    }
    // ────────────────────────────────────────────────────────────────────────

    $plan = get_user_license_tier($pdo, $userId);
    if ($plan !== 'basic' && $plan !== 'premium') {
        $plan = 'basic';
    }

    $hwidHash = hwid_hash_value($hwidRaw);
    $token    = make_token();
    $exp      = time() + 900;

    $ins = $pdo->prepare("INSERT INTO client_sessions
        (token, license_key, user_name, os_name, hwid_hash, cpu_id_hash, expires_at)
        VALUES (?, ?, ?, '', ?, '', ?)");
    $ins->execute([$token, (string)$license['license_key'], (string)$user['username'], $hwidHash, $exp]);

    json_out([
        'ok'       => true,
        'token'    => $token,
        'userId'   => (string)$userId,
        'plan'     => $plan,
        'message'  => 'authorized',
        'expires'  => $exp,
        'publicId' => (string)$userId,
        'features' => features_for_user((string)$user['username']),
    ]);
} catch (Throwable $e) {
    json_out(['ok' => false, 'message' => 'server_error'], 500);
}
