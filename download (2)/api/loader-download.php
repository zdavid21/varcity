<?php
/**
 * POST JSON { "hwid": "..." } — used by Fabric PreLaunch before the game session exists.
 * Auth: header X-Varcity-Loader-Key must match app_settings loader_download_key (required).
 * Body: serves htdocs/downloads/loader.jar bytes.
 * Optional: app_settings loader_chain_b64 → response header Chain: <value> (for your client decryption).
 */
require_once __DIR__ . '/../includes/db.php';
require_once __DIR__ . '/../includes/app_settings.php';

if (($_SERVER['REQUEST_METHOD'] ?? '') !== 'POST') {
    http_response_code(405);
    header('Content-Type: text/plain; charset=utf-8');
    echo 'Method not allowed';
    exit;
}

$expected = trim(get_setting($pdo, 'loader_download_key', ''));
$provided = trim($_SERVER['HTTP_X_VARCITY_LOADER_KEY'] ?? '');
if ($expected === '' || $provided === '' || !hash_equals($expected, $provided)) {
    http_response_code(403);
    header('Content-Type: text/plain; charset=utf-8');
    echo 'Forbidden';
    exit;
}

$jar = realpath(__DIR__ . '/../downloads/loader.jar');
if ($jar === false || !is_readable($jar)) {
    http_response_code(404);
    header('Content-Type: text/plain; charset=utf-8');
    echo 'loader.jar not found on server';
    exit;
}

$chain = trim(get_setting($pdo, 'loader_chain_b64', ''));
if ($chain !== '') {
    header('Chain: ' . $chain);
}

header('Content-Type: application/java-archive');
header('X-Content-Type-Options: nosniff');
header('Cache-Control: no-store');

readfile($jar);
