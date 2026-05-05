<?php
require_once '../includes/db.php';
require_once '../includes/stripe.php';
require_once '../includes/auth.php';

header("Content-Type: application/json");

$secret_key = trim(get_setting($pdo, 'stripe_secret_key', ''));
$webhook_secret = trim(get_setting($pdo, 'stripe_webhook_secret', ''));
if ($secret_key === '' || $webhook_secret === '') {
    http_response_code(500);
    echo json_encode(['status' => 'error', 'message' => 'Stripe webhook not configured']);
    exit;
}

$payload = file_get_contents('php://input');
$sig_header = $_SERVER['HTTP_STRIPE_SIGNATURE'] ?? '';
if ($payload === false || $sig_header === '') {
    http_response_code(400);
    echo json_encode(['status' => 'error', 'message' => 'Missing payload/signature']);
    exit;
}

function stripe_extract_signature($header, $key) {
    $parts = explode(',', (string)$header);
    foreach ($parts as $part) {
        $pair = explode('=', trim($part), 2);
        if (count($pair) === 2 && trim($pair[0]) === $key) {
            return trim($pair[1]);
        }
    }
    return null;
}

$timestamp = stripe_extract_signature($sig_header, 't');
$signature = stripe_extract_signature($sig_header, 'v1');
if ($timestamp === null || $signature === null) {
    http_response_code(400);
    echo json_encode(['status' => 'error', 'message' => 'Invalid signature header']);
    exit;
}

$signed_payload = $timestamp . '.' . $payload;
$expected = hash_hmac('sha256', $signed_payload, $webhook_secret);
if (!hash_equals($expected, $signature)) {
    http_response_code(400);
    echo json_encode(['status' => 'error', 'message' => 'Signature mismatch']);
    exit;
}

$event = json_decode($payload, true);
if (!is_array($event)) {
    http_response_code(400);
    echo json_encode(['status' => 'error', 'message' => 'Invalid JSON payload']);
    exit;
}

if (($event['type'] ?? '') === 'checkout.session.completed') {
    $session = $event['data']['object'] ?? [];
    $metadata = $session['metadata'] ?? [];
    $plan_code = strtolower(trim((string)($metadata['plan_code'] ?? '')));
    $plan_cfg = stripe_plan_config($pdo, $plan_code);
    if ($plan_cfg) {
        $user_id = isset($metadata['user_id']) ? (int)$metadata['user_id'] : null;
        if ($user_id !== null && $user_id <= 0) {
            $user_id = null;
        }
        upsert_stripe_order($pdo, [
            'stripe_session_id' => (string)($session['id'] ?? ''),
            'stripe_payment_intent_id' => (string)($session['payment_intent'] ?? ''),
            'user_id' => $user_id,
            'email' => (string)($session['customer_details']['email'] ?? ''),
            'plan_code' => $plan_code,
            'payment_status' => (string)($session['payment_status'] ?? 'paid'),
            'amount_total' => isset($session['amount_total']) ? (int)$session['amount_total'] : null,
            'currency' => (string)($session['currency'] ?? ''),
            'raw_event' => $event
        ]);

        create_license_key($pdo, $plan_cfg['account_type'], $plan_cfg['duration_days'], $user_id);
        if ($user_id !== null) {
            grant_plan_to_user($pdo, $user_id, $plan_cfg['account_type'], $plan_cfg['duration_days']);
        }
    }
}

echo json_encode(['status' => 'ok']);
?>
