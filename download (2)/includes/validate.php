<?php
function v_username($value) {
    $value = trim((string)$value);
    return preg_match('/^[a-zA-Z0-9_-]{3,20}$/', $value) === 1;
}

function v_password_strong($value) {
    $value = (string)$value;
    return strlen($value) >= 8
        && preg_match('/[A-Z]/', $value)
        && preg_match('/[a-z]/', $value)
        && preg_match('/[0-9]/', $value);
}

function v_email_optional($value) {
    $value = trim((string)$value);
    return $value === '' || filter_var($value, FILTER_VALIDATE_EMAIL);
}

function v_pick($value, $allowed, $default) {
    $value = strtolower(trim((string)$value));
    return in_array($value, $allowed, true) ? $value : $default;
}

function v_int_range($value, $min, $max, $default) {
    $n = (int)$value;
    if ($n < $min || $n > $max) {
        return (int)$default;
    }
    return $n;
}
?>
