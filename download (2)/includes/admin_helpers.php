<?php
function pick_filter($value, $allowed, $default = 'all') {
    $value = strtolower(trim((string)$value));
    return in_array($value, $allowed, true) ? $value : $default;
}

function selected_attr($current, $value) {
    return ((string)$current === (string)$value) ? 'selected' : '';
}

function badge_class_by_status($status) {
    $status = strtolower(trim((string)$status));
    if (in_array($status, ['accepted', 'active', 'success'], true)) {
        return 'badge-success';
    }
    if (in_array($status, ['rejected', 'danger', 'deleted'], true)) {
        return 'badge-danger';
    }
    return 'badge-warning';
}
?>
