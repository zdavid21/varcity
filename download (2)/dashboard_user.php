<?php
declare(strict_types=1);

header('Content-Type: application/json; charset=utf-8');
require_once __DIR__ . '/config.php';

function respond(array $payload, int $status = 200): void {
    http_response_code($status);
    echo json_encode($payload, JSON_UNESCAPED_SLASHES);
    exit;
}

$username = trim((string)($_GET['username'] ?? ''));
if ($username === '') {
    respond(['ok' => false, 'message' => 'Missing username'], 400);
}

try {
    $pdo = new PDO(
        'mysql:host=' . DB_HOST . ';dbname=' . DB_NAME . ';charset=utf8mb4',
        DB_USER,
        DB_PASS,
        [
            PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION,
            PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,
        ]
    );
} catch (Throwable $e) {
    respond(['ok' => false, 'message' => 'Database unavailable'], 500);
}

$userStmt = $pdo->prepare('SELECT id, username, plan, created_at FROM users WHERE username = :username LIMIT 1');
$userStmt->execute(['username' => $username]);
$user = $userStmt->fetch();
if (!$user) {
    respond(['ok' => false, 'message' => 'User not found'], 404);
}

$statsStmt = $pdo->prepare(
    'SELECT COUNT(*) AS total_sessions,
            SUM(CASE WHEN expires_at > NOW() THEN 1 ELSE 0 END) AS active_sessions,
            MAX(created_at) AS last_login
     FROM sessions
     WHERE user_id = :user_id'
);
$statsStmt->execute(['user_id' => (int)$user['id']]);
$stats = $statsStmt->fetch();

respond([
    'ok' => true,
    'user' => [
        'id' => (string)$user['id'],
        'username' => (string)$user['username'],
        'plan' => (string)$user['plan'],
        'createdAt' => (string)$user['created_at'],
    ],
    'stats' => [
        'totalSessions' => (int)($stats['total_sessions'] ?? 0),
        'activeSessions' => (int)($stats['active_sessions'] ?? 0),
        'lastLogin' => $stats['last_login'],
    ],
]);
