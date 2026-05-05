<?php
require_once '../includes/db.php';
require_once '../includes/ban_system.php';

if (session_status() === PHP_SESSION_NONE) {
    session_start();
}

header("Content-Type: application/json");
ensure_enforcement_tables($pdo);

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    http_response_code(405);
    echo json_encode(['status' => 'error', 'message' => 'Method not allowed']);
    exit;
}

$body = json_decode(file_get_contents('php://input'), true);
if (!is_array($body)) {
    $body = $_POST;
}

$api_key = trim((string)($body['api_key'] ?? ''));
$expected_api_key = 'replace-with-secure-signal-key';
if ($api_key === '' || !hash_equals($expected_api_key, $api_key)) {
    http_response_code(403);
    echo json_encode(['status' => 'error', 'message' => 'Invalid API key']);
    exit;
}

$user_id = isset($body['user_id']) ? (int)$body['user_id'] : 0;
$signal_type = trim((string)($body['signal_type'] ?? ''));
$signal_value = isset($body['signal_value']) ? (float)$body['signal_value'] : null;
$metadata = isset($body['metadata']) ? $body['metadata'] : null;

if ($user_id <= 0 || $signal_type === '' || $signal_value === null) {
    http_response_code(422);
    echo json_encode(['status' => 'error', 'message' => 'user_id, signal_type, signal_value are required']);
    exit;
}

ingest_fraud_signal($pdo, $user_id, $signal_type, $signal_value, $metadata);
$score = recompute_fraud_score($pdo, $user_id);

enforcement_audit($pdo, 'fraud_signal_ingested', null, $user_id, null, [
    'signal_type' => $signal_type,
    'signal_value' => $signal_value
]);

echo json_encode(['status' => 'ok', 'risk' => $score]);
?>
