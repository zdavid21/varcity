<?php
declare(strict_types=1);

if ($argc < 3) {
    echo "Usage: php create_user.php <username> <password> [plan]\n";
    exit(1);
}

require_once __DIR__ . '/config.php';

$username = trim((string)$argv[1]);
$password = (string)$argv[2];
$plan = isset($argv[3]) ? trim((string)$argv[3]) : 'free';

if ($username === '' || $password === '') {
    echo "Username/password cannot be empty.\n";
    exit(1);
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

    $hash = password_hash($password, PASSWORD_BCRYPT);
    $stmt = $pdo->prepare('INSERT INTO users (username, password_hash, plan) VALUES (:username, :password_hash, :plan)');
    $stmt->execute([
        'username' => $username,
        'password_hash' => $hash,
        'plan' => $plan,
    ]);

    echo "User created: {$username}\n";
} catch (Throwable $e) {
    echo "Error: " . $e->getMessage() . "\n";
    exit(1);
}
