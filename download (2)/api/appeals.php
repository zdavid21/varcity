<?php
require_once '../includes/db.php';
require_once '../includes/ban_system.php';

if (session_status() === PHP_SESSION_NONE) {
    session_start();
}

header("Content-Type: application/json");
ensure_enforcement_tables($pdo);

$method = $_SERVER['REQUEST_METHOD'];
$body = json_decode(file_get_contents('php://input'), true);
if (!is_array($body)) {
    $body = $_POST;
}

if ($method === 'POST') {
    if (!isset($_SESSION['user_id'])) {
        http_response_code(401);
        echo json_encode(['status' => 'error', 'message' => 'Authentication required']);
        exit;
    }

    $enforcement_id = isset($body['enforcement_id']) ? (int)$body['enforcement_id'] : 0;
    $message = trim((string)($body['message'] ?? ''));
    if ($enforcement_id <= 0 || $message === '') {
        http_response_code(422);
        echo json_encode(['status' => 'error', 'message' => 'enforcement_id and message are required']);
        exit;
    }

    $appeal_id = create_appeal($pdo, $enforcement_id, (int)$_SESSION['user_id'], $message);
    echo json_encode(['status' => 'ok', 'appeal_id' => $appeal_id]);
    exit;
}

if ($method === 'PATCH') {
    if (!isset($_SESSION['user_id']) || (($_SESSION['role'] ?? '') !== 'admin')) {
        http_response_code(403);
        echo json_encode(['status' => 'error', 'message' => 'Admin access required']);
        exit;
    }

    $appeal_id = isset($body['appeal_id']) ? (int)$body['appeal_id'] : 0;
    $status = $body['status'] ?? '';
    $response = trim((string)($body['response'] ?? ''));

    if ($appeal_id <= 0 || !in_array($status, ['under_review', 'accepted', 'rejected'], true)) {
        http_response_code(422);
        echo json_encode(['status' => 'error', 'message' => 'Invalid appeal update payload']);
        exit;
    }

    $updated = resolve_appeal($pdo, $appeal_id, $status, $response, (int)$_SESSION['user_id']);
    echo json_encode(['status' => 'ok', 'updated' => $updated]);
    exit;
}

if ($method === 'GET') {
    if (!isset($_SESSION['user_id'])) {
        http_response_code(401);
        echo json_encode(['status' => 'error', 'message' => 'Authentication required']);
        exit;
    }

    if (($_SESSION['role'] ?? '') === 'admin') {
        $stmt = $pdo->query("SELECT id, enforcement_id, user_id, status, message, response, created_at, resolved_at, resolved_by FROM ban_appeals ORDER BY created_at DESC LIMIT 200");
        echo json_encode(['status' => 'ok', 'items' => $stmt->fetchAll()]);
        exit;
    }

    $stmt = $pdo->prepare("SELECT id, enforcement_id, status, message, response, created_at, resolved_at FROM ban_appeals WHERE user_id = ? ORDER BY created_at DESC LIMIT 100");
    $stmt->execute([(int)$_SESSION['user_id']]);
    echo json_encode(['status' => 'ok', 'items' => $stmt->fetchAll()]);
    exit;
}

http_response_code(405);
echo json_encode(['status' => 'error', 'message' => 'Method not allowed']);
?>
