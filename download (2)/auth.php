<?php
declare(strict_types=1);

header('Content-Type: application/json; charset=utf-8');

require_once __DIR__ . '/config.php';

function respond(array $payload, int $status = 200): void {
    http_response_code($status);
    echo json_encode($payload, JSON_UNESCAPED_SLASHES);
    exit;
}

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    respond(['ok' => false, 'message' => 'Method not allowed'], 405);
}

$raw = file_get_contents('php://input');
if ($raw === false || $raw === '') {
    respond(['ok' => false, 'message' => 'Empty body'], 400);
}

$data = json_decode($raw, true);
if (!is_array($data)) {
    respond(['ok' => false, 'message' => 'Invalid JSON'], 400);
}

$action = (string)($data['action'] ?? '');
if ($action !== 'login') {
    respond(['ok' => false, 'message' => 'Invalid action'], 400);
}

$username = trim((string)($data['username'] ?? ''));
$password = (string)($data['password'] ?? '');
if ($username === '' || $password === '') {
    respond(['ok' => false, 'message' => 'Missing credentials'], 400);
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

$stmt = $pdo->prepare('SELECT id, username, password_hash, plan FROM users WHERE username = :username LIMIT 1');
$stmt->execute(['username' => $username]);
$user = $stmt->fetch();
if (!$user || !password_verify($password, (string)$user['password_hash'])) {
    respond(['ok' => false, 'message' => 'Invalid username or password'], 401);
}

$token = bin2hex(random_bytes(32));
$expiresAt = (new DateTimeImmutable('+7 days'))->format('Y-m-d H:i:s');

$sessionStmt = $pdo->prepare(
    'INSERT INTO sessions (user_id, token, expires_at, created_at) VALUES (:user_id, :token, :expires_at, NOW())'
);
$sessionStmt->execute([
    'user_id' => (int)$user['id'],
    'token' => $token,
    'expires_at' => $expiresAt,
]);

respond([
    'ok' => true,
    'token' => $token,
    'userId' => (string)$user['id'],
    'plan' => (string)$user['plan'],
    'message' => 'Login successful',
]);
