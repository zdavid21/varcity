<?php
declare(strict_types=1);
require_once __DIR__ . '/config.php';
require_once __DIR__ . '/../../includes/community.php';
require_once __DIR__ . '/../../includes/hwid_store.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    json_out(['ok' => false, 'msg' => 'method_not_allowed'], 405);
}

$in = read_input();
$rawKeyInput = trim((string)($in['key'] ?? $in['license'] ?? ''));
$username    = trim((string)($in['username'] ?? ''));
$hwidRaw     = trim((string)($in['hwid'] ?? ''));

if ($rawKeyInput === '' && $username === '') {
    json_out(['ok' => false, 'msg' => 'missing_credentials'], 422);
}

// HWID is mandatory — the client always sends it.
if ($hwidRaw === '') {
    json_out(['ok' => false, 'msg' => 'hwid_required'], 422);
}

try {
    ensure_client_auth_tables($pdo);
    ensure_server_auth_whitelist_table($pdo);

    $redeemerSchemas = all_redeemer_key_schemas($pdo);
    if (!$redeemerSchemas) {
        json_out(['ok' => false, 'msg' => 'server_misconfigured'], 500);
    }

    $ownerUserId = 0;
    $canonicalKeyForSession = '';

    if ($rawKeyInput !== '') {
        $hit = lookup_redeemed_license_for_login($pdo, $rawKeyInput);
        if (!$hit) {
            json_out(['ok' => false, 'msg' => 'bad_key_or_unredeemed'], 403);
        }
        $ownerUserId = $hit['owner_user_id'];
        $canonicalKeyForSession = $hit['matched_license_key'];
    } else {
        $userStmt = $pdo->prepare("SELECT id FROM users WHERE username = ? LIMIT 1");
        $userStmt->execute([$username]);
        $user = $userStmt->fetch(PDO::FETCH_ASSOC);
        if (!$user) {
            json_out(['ok' => false, 'msg' => 'user_not_found'], 403);
        }
        $ownerUserId = (int)$user['id'];
        $activeLic = find_active_license_key_for_user_any_table($pdo, $ownerUserId);
        if (!$activeLic) {
            json_out(['ok' => false, 'msg' => 'no_active_license'], 403);
        }
        $canonicalKeyForSession = $activeLic['license_key'];
    }

    $u = $pdo->prepare("SELECT username FROM users WHERE id = ? LIMIT 1");
    $u->execute([$ownerUserId]);
    $userRow = $u->fetch();
    $userName = (string)($userRow['username'] ?? '');
    if ($userName === '') {
        json_out(['ok' => false, 'msg' => 'inactive'], 403);
    }

    // ── HWID enforcement ────────────────────────────────────────────────────
    // On first login the HWID is bound to the account (1 slot by default).
    // On subsequent logins the stored hash must match — different machine = rejected.
    $hwidResult = validate_or_bind_hwid_for_user($pdo, $ownerUserId, $userName, $hwidRaw);
    if (!$hwidResult['ok']) {
        $msgMap = [
            'hwid_not_allowed' => 'hwid_not_allowed',
            'limit_reached'    => 'hwid_limit_reached',
        ];
        $clientMsg = $msgMap[$hwidResult['status']] ?? 'hwid_rejected';
        json_out(['ok' => false, 'msg' => $clientMsg], 403);
    }
    // ────────────────────────────────────────────────────────────────────────

    $plan = get_user_license_tier($pdo, $ownerUserId);
    if ($plan !== 'basic' && $plan !== 'premium') {
        $plan = 'basic';
    }

    $hwidHash = hwid_hash_value($hwidRaw);
    $token = make_token();
    $exp   = time() + 900;
    $ins = $pdo->prepare("INSERT INTO client_sessions
        (token, license_key, user_name, os_name, hwid_hash, cpu_id_hash, expires_at)
        VALUES (?, ?, ?, '', ?, '', ?)");
    $ins->execute([$token, $canonicalKeyForSession, $userName, $hwidHash, $exp]);

    json_out([
        'ok'       => true,
        'token'    => $token,
        'expires'  => $exp,
        'id'       => (string)$ownerUserId,
        'userId'   => (string)$ownerUserId,
        'username' => $userName,
        'plan'     => $plan,
        'features' => features_for_user($userName),
    ]);
} catch (Throwable $e) {
    json_out(['ok' => false, 'msg' => 'server_error'], 500);
}
