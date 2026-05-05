<?php
/**
 * Session bootstrap. Optional: set VC_COOKIE_DOMAIN (e.g. .example.com) for subdomain SSO.
 * No split auth hosts — single-app relative URLs everywhere.
 */

function vc_cookie_domain() {
    return trim((string)(getenv('VC_COOKIE_DOMAIN') ?: ''));
}

function vc_session_bootstrap() {
    if (session_status() !== PHP_SESSION_NONE) {
        return;
    }
    $domain = vc_cookie_domain();
    $https = (!empty($_SERVER['HTTPS']) && $_SERVER['HTTPS'] !== 'off')
        || (!empty($_SERVER['HTTP_X_FORWARDED_PROTO']) && $_SERVER['HTTP_X_FORWARDED_PROTO'] === 'https');
    $secure = (bool) $https;

    // PHP 7.3+ supports SameSite in session_set_cookie_params array; older versions throw and cause HTTP 500.
    if (PHP_VERSION_ID >= 70300) {
        $params = [
            'lifetime' => 0,
            'path' => '/',
            'secure' => $secure,
            'httponly' => true,
            'samesite' => 'Lax',
        ];
        if ($domain !== '') {
            $params['domain'] = $domain;
        }
        session_set_cookie_params($params);
    } else {
        session_set_cookie_params(0, '/', $domain !== '' ? $domain : '', $secure, true);
    }

    session_start();
}
