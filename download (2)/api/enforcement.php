<?php
require_once '../includes/db.php';
require_once '../includes/ban_system.php';

if (session_status() === PHP_SESSION_NONE) {
    session_start();
}

header("Content-Type: application/json");
ensure_enforcement_tables($pdo);

if (!isset($_SESSION['user_id']) || (($_SESSION['role'] ?? '') !== 'admin')) {
    http_response_code(403);
    echo json_encode(['status' => 'error', 'message' => 'Admin access required']);
    exit;
}

$method = $_SERVER['REQUEST_METHOD'];
$admin_id = (int)$_SESSION['user_id'];

if ($method === 'GET') {
    $stmt = $pdo->query("SELECT id, user_id, account_identifier, device_fingerprint, action_type, status, reason, issued_at, expires_at, lifted_at
        FROM enforcement_actions
        ORDER BY issued_at DESC
        LIMIT 200");
    echo json_encode(['status' => 'ok', 'items' => $stmt->fetchAll()]);
    exit;
}

if ($method !== 'POST') {
    http_response_code(405);
    echo json_encode(['status' => 'error', 'message' => 'Method not allowed']);
    exit;
}

$body = json_decode(file_get_contents('php://input'), true);
if (!is_array($body)) {
    $body = $_POST;
}

$action = $body['action'] ?? '';

if ($action === 'create') {
    $action_type = $body['action_type'] ?? '';
    $reason = trim($body['reason'] ?? '');
    $expires_at = $body['expires_at'] ?? null;

    if (!in_array($action_type, ['warning', 'temp_suspension', 'permanent_ban'], true) || $reason === '') {
        http_response_code(422);
        echo json_encode(['status' => 'error', 'message' => 'Invalid action_type or missing reason']);
        exit;
    }

    if ($action_type !== 'temp_suspension') {
        $expires_at = null;
    }

    $enforcement_id = create_enforcement_action($pdo, [
        'user_id' => isset($body['user_id']) && $body['user_id'] !== '' ? (int)$body['user_id'] : null,
        'account_identifier' => isset($body['account_identifier']) ? trim((string)$body['account_identifier']) : null,
        'device_fingerprint' => isset($body['device_fingerprint']) ? trim((string)$body['device_fingerprint']) : null,
        'action_type' => $action_type,
        'reason' => $reason,
        'evidence' => isset($body['evidence']) ? $body['evidence'] : null,
        'issued_by' => $admin_id,
        'expires_at' => $expires_at
    ]);

    echo json_encode(['status' => 'ok', 'enforcement_id' => $enforcement_id]);
    exit;
}

if ($action === 'lift') {
    $enforcement_id = isset($body['enforcement_id']) ? (int)$body['enforcement_id'] : 0;
    if ($enforcement_id <= 0) {
        http_response_code(422);
        echo json_encode(['status' => 'error', 'message' => 'Missing enforcement_id']);
        exit;
    }

    $lifted = lift_enforcement_action($pdo, $enforcement_id, $admin_id, trim((string)($body['lift_reason'] ?? '')));
    echo json_encode(['status' => 'ok', 'lifted' => $lifted]);
    exit;
}

http_response_code(422);
echo json_encode(['status' => 'error', 'message' => 'Unknown action']);
?>
