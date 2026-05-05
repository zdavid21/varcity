<?php
declare(strict_types=1);

require_once '../includes/db.php';
require_once '../includes/key_store.php';
require_once '../includes/server_auth.php';
require_once '../includes/hwid_store.php';

header('Content-Type: application/json; charset=utf-8');

function out(array $data, int $status = 200): void {
    http_response_code($status);
    echo json_encode($data);
    exit;
}

$raw  = file_get_contents('php://input');
$data = json_decode($raw, true);
if (!is_array($data)) {
    $data = $_GET + $_POST;
}

$license  = trim((string)($data['license'] ?? $data['key'] ?? ''));
$nonce    = trim((string)($data['nonce'] ?? ''));
$issuedAt = (int)($data['issuedAt'] ?? 0);
$hwidRaw  = trim((string)($data['hwid'] ?? ''));

if ($license === '') {
    out(['success' => false, 'message' => 'missing_fields'], 422);
}

// HWID is mandatory.
if ($hwidRaw === '') {
    out(['success' => false, 'message' => 'hwid_required'], 422);
}

if ($issuedAt > 0 && abs(time() - $issuedAt) > 180) {
    out(['success' => false, 'message' => 'timestamp_invalid'], 403);
}

try {
    $schema = detect_key_schema($pdo);
    if (!$schema || empty($schema['redeemed_by_col'])) {
        out(['success' => false, 'message' => 'schema_missing'], 500);
    }

    $table        = $schema['table'];
    $statusCol    = $schema['status_col'];
    $redeemedByCol = $schema['redeemed_by_col'];

    $stmt = $pdo->prepare("SELECT id, {$statusCol} AS key_status, {$redeemedByCol} AS redeemed_by
        FROM `{$table}` WHERE license_key = ? LIMIT 1");
    $stmt->execute([$license]);
    $key = $stmt->fetch();
    if (!$key) out(['success' => false, 'message' => 'bad_key'], 403);
    if ((int)$key['key_status'] !== 1) out(['success' => false, 'message' => 'inactive'], 403);

    $ownerId = (int)($key['redeemed_by'] ?? 0);
    if ($ownerId <= 0) out(['success' => false, 'message' => 'not_redeemed'], 403);

    $u = $pdo->prepare("SELECT username FROM users WHERE id = ? LIMIT 1");
    $u->execute([$ownerId]);
    $user     = $u->fetch();
    $username = (string)($user['username'] ?? '');
    if ($username === '') out(['success' => false, 'message' => 'owner_missing'], 403);

    // ── HWID enforcement ────────────────────────────────────────────────────
    ensure_hwid_bindings_table($pdo);
    $hwidResult = validate_or_bind_hwid_for_user($pdo, $ownerId, $username, $hwidRaw);
    if (!$hwidResult['ok']) {
        $msgMap = [
            'hwid_not_allowed' => 'hwid_not_allowed',
            'limit_reached'    => 'hwid_limit_reached',
        ];
        out(['success' => false, 'message' => $msgMap[$hwidResult['status']] ?? 'hwid_rejected'], 403);
    }
    // ────────────────────────────────────────────────────────────────────────

    out([
        'success'   => true,
        'status'    => 'success',
        'message'   => 'authorized',
        'user'      => $username,
        'id'        => (string)$ownerId,
        'expiresAt' => time() + 900,
        'nonce'     => $nonce,
    ]);
} catch (Throwable $e) {
    out(['success' => false, 'message' => 'server_error'], 500);
}
