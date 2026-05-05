<?php
require_once '../includes/db.php';
require_once '../includes/auth.php';

header("Content-Type: application/json");

if (!isset($_SESSION['user_id']) || (($_SESSION['role'] ?? '') !== 'admin')) {
    http_response_code(403);
    echo json_encode(['status' => 'error', 'message' => 'Admin access required']);
    exit;
}

$q = trim((string)($_GET['q'] ?? ''));
if ($q === '') {
    http_response_code(422);
    echo json_encode(['status' => 'error', 'message' => 'Missing query q']);
    exit;
}

$stmt = $pdo->prepare("SELECT id, username, email, role, account_type
    FROM users
    WHERE username LIKE ? OR email LIKE ?
    ORDER BY username ASC
    LIMIT 50");
$term = '%' . $q . '%';
$stmt->execute([$term, $term]);

echo json_encode([
    'status' => 'ok',
    'query' => $q,
    'count' => $stmt->rowCount(),
    'players' => $stmt->fetchAll()
]);
?>
