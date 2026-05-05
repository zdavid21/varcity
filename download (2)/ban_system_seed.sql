-- Enforcment system bootstrap + sample seed data
-- Run this in your MySQL database after deployment.

CREATE TABLE IF NOT EXISTS enforcement_actions (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT UNSIGNED NULL,
    account_identifier VARCHAR(191) NULL,
    device_fingerprint VARCHAR(191) NULL,
    action_type ENUM('warning','temp_suspension','permanent_ban') NOT NULL,
    status ENUM('active','lifted') NOT NULL DEFAULT 'active',
    reason TEXT NOT NULL,
    evidence_json MEDIUMTEXT NULL,
    issued_by BIGINT UNSIGNED NULL,
    issued_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at DATETIME NULL,
    lifted_at DATETIME NULL,
    lifted_by BIGINT UNSIGNED NULL,
    lift_reason TEXT NULL,
    KEY idx_enforcement_user (user_id),
    KEY idx_enforcement_account (account_identifier),
    KEY idx_enforcement_device (device_fingerprint),
    KEY idx_enforcement_status (status),
    KEY idx_enforcement_expires (expires_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS ban_appeals (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    enforcement_id BIGINT UNSIGNED NOT NULL,
    user_id BIGINT UNSIGNED NULL,
    status ENUM('open','under_review','accepted','rejected') NOT NULL DEFAULT 'open',
    message TEXT NOT NULL,
    response TEXT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    resolved_at DATETIME NULL,
    resolved_by BIGINT UNSIGNED NULL,
    KEY idx_appeals_enforcement (enforcement_id),
    KEY idx_appeals_user (user_id),
    KEY idx_appeals_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS enforcement_audit (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    actor_user_id BIGINT UNSIGNED NULL,
    target_user_id BIGINT UNSIGNED NULL,
    enforcement_id BIGINT UNSIGNED NULL,
    event_type VARCHAR(64) NOT NULL,
    details_json MEDIUMTEXT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_audit_actor (actor_user_id),
    KEY idx_audit_target (target_user_id),
    KEY idx_audit_enforcement (enforcement_id),
    KEY idx_audit_event (event_type),
    KEY idx_audit_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS fraud_signals (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT UNSIGNED NULL,
    signal_type VARCHAR(64) NOT NULL,
    signal_value DECIMAL(10,4) NOT NULL DEFAULT 0,
    metadata_json MEDIUMTEXT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_signals_user (user_id),
    KEY idx_signals_type (signal_type),
    KEY idx_signals_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS fraud_scores (
    user_id BIGINT UNSIGNED NOT NULL PRIMARY KEY,
    score DECIMAL(10,4) NOT NULL DEFAULT 0,
    risk_level ENUM('low','medium','high') NOT NULL DEFAULT 'low',
    flags_json MEDIUMTEXT NULL,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 1) Warning for user id 2
INSERT INTO enforcement_actions
    (user_id, account_identifier, action_type, status, reason, issued_by, issued_at)
VALUES
    (2, 'demo-user', 'warning', 'active', 'First policy breach: suspicious trading pattern.', 1, NOW());

-- 2) Temporary suspension for user id 3
INSERT INTO enforcement_actions
    (user_id, account_identifier, action_type, status, reason, issued_by, issued_at, expires_at)
VALUES
    (3, 'temp-user', 'temp_suspension', 'active', 'Chargeback and multi-account abuse detected.', 1, NOW(), DATE_ADD(NOW(), INTERVAL 7 DAY));

-- 3) Permanent ban for user id 4
INSERT INTO enforcement_actions
    (user_id, account_identifier, action_type, status, reason, issued_by, issued_at)
VALUES
    (4, 'perma-user', 'permanent_ban', 'active', 'Repeated fraud after prior suspension.', 1, NOW());

-- 4) Fraud signal samples
INSERT INTO fraud_signals (user_id, signal_type, signal_value, metadata_json, created_at) VALUES
    (3, 'chargeback', 45.0, '{"chargeback_count":1}', NOW()),
    (3, 'alt_account_link', 20.0, '{"linked_accounts":2}', NOW()),
    (4, 'suspicious_trade_pattern', 50.0, '{"pattern":"rapid_asset_drain"}', NOW());
