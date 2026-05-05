<?php
require_once __DIR__ . '/key_store.php';

function ensure_community_tables($pdo) {
    $pdo->exec("CREATE TABLE IF NOT EXISTS marketplace_configs (
        id INT AUTO_INCREMENT PRIMARY KEY,
        title VARCHAR(255) NOT NULL,
        description TEXT NOT NULL,
        download_url TEXT NOT NULL,
        tier VARCHAR(20) NOT NULL DEFAULT 'basic',
        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");

    $pdo->exec("CREATE TABLE IF NOT EXISTS changelog_entries (
        id INT AUTO_INCREMENT PRIMARY KEY,
        title VARCHAR(255) NOT NULL,
        body TEXT NOT NULL,
        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");

    $pdo->exec("CREATE TABLE IF NOT EXISTS suggestions (
        id INT AUTO_INCREMENT PRIMARY KEY,
        user_id INT NULL,
        suggestion TEXT NOT NULL,
        status VARCHAR(30) NOT NULL DEFAULT 'open',
        admin_note TEXT NULL,
        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");

    $pdo->exec("CREATE TABLE IF NOT EXISTS media_submissions (
        id INT AUTO_INCREMENT PRIMARY KEY,
        user_id INT NULL,
        media_url TEXT NOT NULL,
        description TEXT NOT NULL,
        status VARCHAR(30) NOT NULL DEFAULT 'pending',
        admin_note TEXT NULL,
        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");

    $pdo->exec("CREATE TABLE IF NOT EXISTS hwid_resets (
        id INT AUTO_INCREMENT PRIMARY KEY,
        user_id INT NOT NULL,
        reason TEXT NOT NULL,
        status VARCHAR(30) NOT NULL DEFAULT 'pending',
        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");

    // Best-effort upgrades for legacy schemas.
    try {
        $suggestionCols = $pdo->query("SHOW COLUMNS FROM suggestions")->fetchAll(PDO::FETCH_COLUMN, 0);
        if ($suggestionCols) {
            if (!in_array('admin_note', $suggestionCols, true)) {
                $pdo->exec("ALTER TABLE suggestions ADD COLUMN admin_note TEXT NULL");
            }
        }
    } catch (PDOException $e) {
        // Ignore migration failures in legacy environments.
    }

    try {
        $mediaCols = $pdo->query("SHOW COLUMNS FROM media_submissions")->fetchAll(PDO::FETCH_COLUMN, 0);
        if ($mediaCols) {
            if (!in_array('admin_note', $mediaCols, true)) {
                $pdo->exec("ALTER TABLE media_submissions ADD COLUMN admin_note TEXT NULL");
            }
        }
    } catch (PDOException $e) {
        // Ignore migration failures in legacy environments.
    }
}

function normalize_review_status($status, $default = 'pending') {
    $value = strtolower(trim((string)$status));
    if (!in_array($value, ['pending', 'accepted', 'rejected'], true)) {
        return $default;
    }
    return $value;
}

function get_user_license_tier($pdo, $user_id) {
    ensure_user_profile_columns($pdo);
    try {
        $stmt = $pdo->prepare("SELECT account_type, account_expires_at FROM users WHERE id = ? LIMIT 1");
        $stmt->execute([$user_id]);
        $row = $stmt->fetch();
        if (
            $row &&
            isset($row['account_type']) &&
            in_array($row['account_type'], ['basic', 'premium'], true) &&
            (
                $row['account_type'] !== 'premium' ||
                empty($row['account_expires_at']) ||
                strtotime((string)$row['account_expires_at']) > time()
            )
        ) {
            return $row['account_type'];
        }
    } catch (PDOException $e) {
        // Fallback to key-based tier detection.
    }

    $schema = detect_key_schema($pdo);
    if (!$schema) {
        return 'basic';
    }
    $table = $schema['table'];
    $status = $schema['status_col'];
    $redeemedBy = $schema['redeemed_by_col'];

    if ($redeemedBy) {
        $stmt = $pdo->prepare("SELECT license_key FROM `{$table}` WHERE {$redeemedBy} = ? AND {$status} = 1");
        $stmt->execute([$user_id]);
        $keys = $stmt->fetchAll(PDO::FETCH_COLUMN);
    } else {
        $keys = [];
    }

    foreach ($keys as $key) {
        if (stripos((string)$key, 'PREMIUM') !== false) {
            return 'premium';
        }
    }
    return 'basic';
}
?>
