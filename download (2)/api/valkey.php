<?php
header("Content-Type: application/json");

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    http_response_code(405);
    echo json_encode(["status" => "error", "message" => "Method not allowed"]);
    exit;
}

$host = 'sql113.infinityfree.com';
$dbname = 'if0_41626555_varcity';
$user = 'if0_41626555';
$pass = 'FAvxKn5gsgB';

try {
    $pdo = new PDO("mysql:host=$host;dbname=$dbname;charset=utf8", $user, $pass);
    $pdo->setAttribute(PDO::ATTR_ERRMODE, PDO::ERRMODE_EXCEPTION);
    $pdo->setAttribute(PDO::ATTR_DEFAULT_FETCH_MODE, PDO::FETCH_ASSOC);
} catch (PDOException $e) {
    echo json_encode(["status" => "error", "message" => "Database connection failed"]);
    exit;
}

$inputJSON = file_get_contents('php://input');
$input = json_decode($inputJSON, TRUE);

if (!$input && isset($_POST['key'])) {
    $input = ['key' => $_POST['key']];
}

if (!isset($input['key'])) {
    echo json_encode(["status" => "error", "message" => "Missing key parameter"]);
    exit;
}

$license_key = trim($input['key']);

$stmt = $pdo->prepare("SELECT id, used FROM `keys` WHERE license_key = ?");
$stmt->execute([$license_key]);
$keyData = $stmt->fetch();

if (!$keyData) {
    echo json_encode([
        "status" => "invalid",
        "message" => "License key does not exist."
    ]);
} else {
    echo json_encode([
        "status" => "valid",
        "used" => $keyData['used'] == 1 ? true : false,
        "message" => $keyData['used'] == 1 ? "Key has been used." : "Key is active and unused."
    ]);
}
