<?php
declare(strict_types=1);
require_once __DIR__ . '/config.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    json_out(['ok' => false], 405);
}

$in = read_input();
$token = trim((string)($in['token'] ?? ''));

try {
    ensure_client_auth_tables($pdo);
    if ($token !== '') {
        $pdo->prepare("DELETE FROM client_sessions WHERE token = ?")->execute([$token]);
    }
    json_out(['ok' => true]);
} catch (Throwable $e) {
    json_out(['ok' => false], 500);
}

