<?php
require_once '../includes/db.php';
require_once '../includes/auth.php';
require_once '../includes/stripe.php';

$plan = strtolower(trim((string)($_GET['plan'] ?? $_POST['plan'] ?? '')));
if ($plan === '') {
    http_response_code(422);
    echo "Missing plan.";
    exit;
}

$secret_key = trim(get_setting($pdo, 'stripe_secret_key', ''));
$site_url = rtrim(trim(get_setting($pdo, 'site_base_url', '')), '/');
if ($secret_key === '' || $site_url === '') {
    http_response_code(500);
    echo "Stripe is not configured yet. Ask admin to set Stripe keys and site URL.";
    exit;
}

$plan_cfg = stripe_plan_config($pdo, $plan);
if (!$plan_cfg) {
    http_response_code(422);
    echo "Plan is invalid or Stripe price not configured.";
    exit;
}

$metadata = [
    'plan_code' => $plan_cfg['plan_code'],
    'duration_days' => (string)$plan_cfg['duration_days'],
    'account_type' => $plan_cfg['account_type']
];

if (isset($_SESSION['user_id'])) {
    $metadata['user_id'] = (string)$_SESSION['user_id'];
}
if (isset($_SESSION['username'])) {
    $metadata['username'] = (string)$_SESSION['username'];
}

$params = [
    'mode' => 'payment',
    'success_url' => $site_url . '/dashboard.php?checkout=success&plan=' . urlencode($plan_cfg['plan_code']),
    'cancel_url' => $site_url . '/index.php?checkout=cancelled',
    'line_items[0][price]' => $plan_cfg['price_id'],
    'line_items[0][quantity]' => 1,
    'metadata[plan_code]' => $metadata['plan_code'],
    'metadata[duration_days]' => $metadata['duration_days'],
    'metadata[account_type]' => $metadata['account_type']
];

if (isset($metadata['user_id'])) {
    $params['metadata[user_id]'] = $metadata['user_id'];
}
if (isset($metadata['username'])) {
    $params['metadata[username]'] = $metadata['username'];
}

$result = stripe_api_request('POST', 'checkout/sessions', $secret_key, $params);
if (!$result['ok']) {
    http_response_code(500);
    echo "Stripe checkout error: " . htmlspecialchars($result['error']);
    exit;
}

$session = $result['response'];
if (empty($session['url'])) {
    http_response_code(500);
    echo "Stripe checkout session URL missing.";
    exit;
}

header("Location: " . $session['url']);
exit;
?>
