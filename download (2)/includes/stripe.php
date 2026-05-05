<?php
require_once __DIR__ . '/app_settings.php';
require_once __DIR__ . '/key_store.php';

function ensure_stripe_tables($pdo) {
    $pdo->exec("CREATE TABLE IF NOT EXISTS stripe_orders (
        id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
        stripe_session_id VARCHAR(191) NOT NULL,
        stripe_payment_intent_id VARCHAR(191) NULL,
        user_id BIGINT UNSIGNED NULL,
        email VARCHAR(191) NULL,
        plan_code VARCHAR(64) NOT NULL,
        payment_status VARCHAR(64) NOT NULL DEFAULT 'pending',
        amount_total BIGINT NULL,
        currency VARCHAR(16) NULL,
        raw_event_json MEDIUMTEXT NULL,
        created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
        updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
        UNIQUE KEY uk_stripe_session_id (stripe_session_id),
        KEY idx_stripe_orders_user (user_id),
        KEY idx_stripe_orders_email (email)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
}

function stripe_api_request($method, $path, $secret_key, $params = []) {
    $ch = curl_init();
    $url = "https://api.stripe.com/v1/" . ltrim($path, '/');
    if ($method === 'GET' && !empty($params)) {
        $url .= '?' . http_build_query($params);
    }

    curl_setopt($ch, CURLOPT_URL, $url);
    curl_setopt($ch, CURLOPT_RETURNTRANSFER, true);
    curl_setopt($ch, CURLOPT_TIMEOUT, 30);
    curl_setopt($ch, CURLOPT_HTTPHEADER, [
        "Authorization: Bearer {$secret_key}"
    ]);

    if ($method === 'POST') {
        curl_setopt($ch, CURLOPT_POST, true);
        curl_setopt($ch, CURLOPT_POSTFIELDS, http_build_query($params));
    }

    $raw = curl_exec($ch);
    $http_code = curl_getinfo($ch, CURLINFO_HTTP_CODE);
    $err = curl_error($ch);
    curl_close($ch);

    if ($raw === false) {
        return ['ok' => false, 'error' => $err !== '' ? $err : 'Stripe request failed'];
    }

    $decoded = json_decode($raw, true);
    if (!is_array($decoded)) {
        return ['ok' => false, 'error' => 'Invalid Stripe response'];
    }

    if ($http_code >= 400) {
        $message = $decoded['error']['message'] ?? "Stripe API error ({$http_code})";
        return ['ok' => false, 'error' => $message, 'response' => $decoded];
    }

    return ['ok' => true, 'response' => $decoded];
}

function stripe_plan_config($pdo, $plan) {
    $plan = strtolower(trim((string)$plan));
    $configs = [
        'basic' => [
            'price_key' => 'stripe_price_basic',
            'duration_days' => 36500,
            'account_type' => 'basic'
        ],
        'premium' => [
            'price_key' => 'stripe_price_premium',
            'duration_days' => 36500,
            'account_type' => 'premium'
        ],
        'monthly' => [
            'price_key' => 'stripe_price_monthly',
            'duration_days' => 30,
            'account_type' => 'premium'
        ]
    ];

    if (!isset($configs[$plan])) {
        return null;
    }

    $cfg = $configs[$plan];
    $price_id = trim(get_setting($pdo, $cfg['price_key'], ''));
    if ($price_id === '') {
        return null;
    }

    $cfg['plan_code'] = $plan;
    $cfg['price_id'] = $price_id;
    return $cfg;
}

function grant_plan_to_user($pdo, $user_id, $account_type, $duration_days) {
    ensure_user_profile_columns($pdo);
    $duration_days = max(1, (int)$duration_days);
    $expires_at = date('Y-m-d H:i:s', time() + ($duration_days * 86400));
    $stmt = $pdo->prepare("UPDATE users SET account_type = ?, account_expires_at = ? WHERE id = ?");
    $stmt->execute([$account_type, $expires_at, (int)$user_id]);
}

function upsert_stripe_order($pdo, $payload) {
    ensure_stripe_tables($pdo);
    $stmt = $pdo->prepare("INSERT INTO stripe_orders
        (stripe_session_id, stripe_payment_intent_id, user_id, email, plan_code, payment_status, amount_total, currency, raw_event_json)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
        ON DUPLICATE KEY UPDATE
            stripe_payment_intent_id = VALUES(stripe_payment_intent_id),
            user_id = VALUES(user_id),
            email = VALUES(email),
            plan_code = VALUES(plan_code),
            payment_status = VALUES(payment_status),
            amount_total = VALUES(amount_total),
            currency = VALUES(currency),
            raw_event_json = VALUES(raw_event_json)");
    $stmt->execute([
        $payload['stripe_session_id'],
        $payload['stripe_payment_intent_id'] ?? null,
        $payload['user_id'] ?? null,
        $payload['email'] ?? null,
        $payload['plan_code'],
        $payload['payment_status'] ?? 'pending',
        $payload['amount_total'] ?? null,
        $payload['currency'] ?? null,
        isset($payload['raw_event']) ? json_encode($payload['raw_event'], JSON_UNESCAPED_UNICODE) : null
    ]);
}

?>
