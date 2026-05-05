<?php
require_once '../includes/db.php';
require_once '../includes/auth.php';
require_once '../includes/layout.php';
require_once '../includes/key_store.php';
require_once '../includes/admin_helpers.php';
require_once '../includes/validate.php';
require_once '../includes/hwid_store.php';
require_once '../includes/server_auth.php';
require_once '../includes/csrf.php';

check_admin();
ensure_user_profile_columns($pdo);
ensure_hwid_bindings_table($pdo);
ensure_server_auth_whitelist_table($pdo);

$role_filter = pick_filter($_GET['role'] ?? 'all', ['all', 'admin', 'user'], 'all');
$search = trim((string)($_GET['q'] ?? ''));
$lookup = trim((string)($_GET['lookup'] ?? ''));
$error = '';
$success = '';

if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    if (!csrf_validate_request()) {
        $error = "Invalid request token.";
    } else {
        $action = trim((string)($_POST['action'] ?? ''));

        if ($action === 'create_user') {
            $new_username = trim((string)($_POST['new_username'] ?? ''));
            $new_email = trim((string)($_POST['new_email'] ?? ''));
            $new_password = (string)($_POST['new_password'] ?? '');
            $new_role = v_pick($_POST['new_role'] ?? 'user', ['user', 'admin'], 'user');

            if (!v_username($new_username)) {
                $error = "Username must be 3-20 chars (letters, numbers, _ or -).";
            } elseif (!v_email_optional($new_email)) {
                $error = "Email is invalid.";
            } elseif (!v_password_strong($new_password)) {
                $error = "Password must be at least 8 chars with uppercase, lowercase, and number.";
            } else {
                $dup = $pdo->prepare("SELECT id FROM users WHERE username = ? LIMIT 1");
                $dup->execute([$new_username]);
                if ($dup->fetch()) {
                    $error = "Username already exists.";
                } else {
                    $pass_hash = password_hash($new_password, PASSWORD_DEFAULT);
                    $ins = $pdo->prepare("INSERT INTO users (username, password, email, role, account_type, created_at) VALUES (?, ?, ?, ?, 'basic', NOW())");
                    $ins->execute([$new_username, $pass_hash, ($new_email === '' ? null : $new_email), $new_role]);
                    $success = "Account created for @" . $new_username . ".";
                }
            }
        } elseif ($action === 'reset_password') {
            $target_id = (int)($_POST['target_user_id'] ?? 0);
            $new_password = (string)($_POST['reset_password'] ?? '');

            if ($target_id <= 0) {
                $error = "Invalid user ID for password reset.";
            } elseif (!v_password_strong($new_password)) {
                $error = "New password must be at least 8 chars with uppercase, lowercase, and number.";
            } else {
                $exists = $pdo->prepare("SELECT id, username FROM users WHERE id = ? LIMIT 1");
                $exists->execute([$target_id]);
                $target = $exists->fetch();
                if (!$target) {
                    $error = "Target user not found.";
                } else {
                    $pass_hash = password_hash($new_password, PASSWORD_DEFAULT);
                    $upd = $pdo->prepare("UPDATE users SET password = ? WHERE id = ?");
                    $upd->execute([$pass_hash, $target_id]);
                    $success = "Password reset for @" . (string)$target['username'] . ".";
                }
            }
        } elseif ($action === 'reset_hwid') {
            $target_id = (int)($_POST['target_user_id'] ?? 0);
            if ($target_id <= 0) {
                $error = "Invalid user ID for HWID reset.";
            } else {
                $exists = $pdo->prepare("SELECT id, username FROM users WHERE id = ? LIMIT 1");
                $exists->execute([$target_id]);
                $target = $exists->fetch();
                if (!$target) {
                    $error = "Target user not found.";
                } else {
                    $del = $pdo->prepare("DELETE FROM user_hwid_bindings WHERE user_id = ?");
                    $del->execute([$target_id]);
                    $count = $del->rowCount();
                    $targetUsername = (string)$target['username'];
                    $schema = detect_key_schema($pdo);
                    if ($schema && $schema['redeemed_by_col'] !== null) {
                        $table = $schema['table'];
                        $redeemedBy = $schema['redeemed_by_col'];
                        $columns = $pdo->query("SHOW COLUMNS FROM `{$table}`")->fetchAll(PDO::FETCH_COLUMN, 0);
                        if (in_array('hwid_hash', $columns, true)) {
                            $pdo->prepare("UPDATE `{$table}` SET hwid_hash = NULL WHERE {$redeemedBy} = ?")->execute([$target_id]);
                        }
                    }
                    $pdo->prepare("DELETE FROM auth_whitelist WHERE user_name = ?")->execute([$targetUsername]);
                    $success = "HWID reset for @" . (string)$target['username'] . " (" . $count . " bindings removed).";
                }
            }
        } elseif ($action === 'add_whitelist_entry') {
            $wl_user = trim((string)($_POST['wl_user'] ?? ''));
            $wl_user_id = trim((string)($_POST['wl_user_id'] ?? ''));
            $wl_os = trim((string)($_POST['wl_os'] ?? ''));
            $wl_hwid = trim((string)($_POST['wl_hwid'] ?? ''));
            $wl_cpu = trim((string)($_POST['wl_cpu'] ?? ''));
            if ($wl_user === '' || $wl_os === '' || $wl_hwid === '' || $wl_cpu === '') {
                $error = "Whitelist entry requires USER, OS, HWID and CPU ID.";
            } else {
                upsert_server_auth_whitelist_entry($pdo, $wl_user, $wl_os, $wl_hwid, $wl_cpu, $wl_user_id);
                $success = "Whitelist entry saved for @" . $wl_user . ".";
            }
        } elseif ($action === 'bulk_users') {
            $selected = array_values(array_filter(array_map('intval', (array)($_POST['selected_users'] ?? []))));
            $bulk_action = trim((string)($_POST['bulk_action'] ?? ''));
            if (!$selected) {
                $error = "Select at least one user for bulk actions.";
            } else {
                $placeholders = implode(',', array_fill(0, count($selected), '?'));
                if ($bulk_action === 'bulk_reset_hwid') {
                    $pdo->prepare("DELETE FROM user_hwid_bindings WHERE user_id IN ({$placeholders})")->execute($selected);
                    $nameStmt = $pdo->prepare("SELECT username FROM users WHERE id IN ({$placeholders})");
                    $nameStmt->execute($selected);
                    $targetNames = $nameStmt->fetchAll(PDO::FETCH_COLUMN);
                    $schema = detect_key_schema($pdo);
                    if ($schema && $schema['redeemed_by_col'] !== null) {
                        $table = $schema['table'];
                        $redeemedBy = $schema['redeemed_by_col'];
                        $columns = $pdo->query("SHOW COLUMNS FROM `{$table}`")->fetchAll(PDO::FETCH_COLUMN, 0);
                        if (in_array('hwid_hash', $columns, true)) {
                            $pdo->prepare("UPDATE `{$table}` SET hwid_hash = NULL WHERE {$redeemedBy} IN ({$placeholders})")->execute($selected);
                        }
                    }
                    foreach ($targetNames as $targetName) {
                        $pdo->prepare("DELETE FROM auth_whitelist WHERE user_name = ?")->execute([(string)$targetName]);
                    }
                    $success = "HWID reset applied to selected users.";
                } elseif ($bulk_action === 'bulk_delete_users') {
                    $safeSelected = array_values(array_filter($selected, fn($id) => $id !== (int)$_SESSION['user_id']));
                    if (!$safeSelected) {
                        $error = "No valid users selected for delete.";
                    } else {
                        $safePlaceholders = implode(',', array_fill(0, count($safeSelected), '?'));
                        $pdo->prepare("DELETE FROM user_hwid_bindings WHERE user_id IN ({$safePlaceholders})")->execute($safeSelected);
                        $pdo->prepare("DELETE FROM users WHERE id IN ({$safePlaceholders})")->execute($safeSelected);
                        $success = "Selected users deleted.";
                    }
                } else {
                    $error = "Unknown bulk user action.";
                }
            }
        } elseif ($action === 'bulk_whitelist') {
            $selected = array_values(array_filter(array_map('intval', (array)($_POST['selected_whitelist'] ?? []))));
            $bulk_action = trim((string)($_POST['bulk_whitelist_action'] ?? ''));
            if (!$selected) {
                $error = "Select at least one whitelist entry.";
            } else {
                $placeholders = implode(',', array_fill(0, count($selected), '?'));
                if ($bulk_action === 'activate') {
                    $pdo->prepare("UPDATE auth_whitelist SET is_active = 1 WHERE id IN ({$placeholders})")->execute($selected);
                    $success = "Selected whitelist entries activated.";
                } elseif ($bulk_action === 'deactivate') {
                    $pdo->prepare("UPDATE auth_whitelist SET is_active = 0 WHERE id IN ({$placeholders})")->execute($selected);
                    $success = "Selected whitelist entries deactivated.";
                } elseif ($bulk_action === 'delete') {
                    $pdo->prepare("DELETE FROM auth_whitelist WHERE id IN ({$placeholders})")->execute($selected);
                    $success = "Selected whitelist entries deleted.";
                } else {
                    $error = "Unknown whitelist bulk action.";
                }
            }
        } elseif ($action === 'delete_user') {
            $target_id = (int)($_POST['target_user_id'] ?? 0);
            if ($target_id <= 0) {
                $error = "Invalid user ID for deletion.";
            } elseif ($target_id === (int)$_SESSION['user_id']) {
                $error = "You cannot delete your own admin account.";
            } else {
                $exists = $pdo->prepare("SELECT id, username FROM users WHERE id = ? LIMIT 1");
                $exists->execute([$target_id]);
                $target = $exists->fetch();
                if (!$target) {
                    $error = "Target user not found.";
                } else {
                    $pdo->prepare("DELETE FROM user_hwid_bindings WHERE user_id = ?")->execute([$target_id]);
                    $pdo->prepare("DELETE FROM users WHERE id = ?")->execute([$target_id]);
                    $success = "Deleted user @" . (string)$target['username'] . ".";
                }
            }
        } elseif ($action === 'preview_user') {
            $target_id = (int)($_POST['target_user_id'] ?? 0);
            if ($target_id <= 0) {
                $error = "Invalid user ID for preview mode.";
            } elseif ($target_id === (int)$_SESSION['user_id']) {
                $error = "You are already on this account.";
            } else {
                $lookupStmt = $pdo->prepare("SELECT id, username, role FROM users WHERE id = ? LIMIT 1");
                $lookupStmt->execute([$target_id]);
                $target = $lookupStmt->fetch();
                if (!$target) {
                    $error = "Target user not found.";
                } else {
                    $_SESSION['preview_mode'] = 1;
                    $_SESSION['preview_admin_id'] = (int)$_SESSION['user_id'];
                    $_SESSION['preview_admin_username'] = (string)($_SESSION['username'] ?? '');
                    session_regenerate_id(true);
                    $_SESSION['user_id'] = (int)$target['id'];
                    $_SESSION['username'] = (string)$target['username'];
                    $_SESSION['role'] = (string)($target['role'] ?? 'user');
                    header("Location: /dashboard.php");
                    exit;
                }
            }
        }
    }
}

$where = [];
$params = [];
if ($role_filter !== 'all') {
    $where[] = "role = ?";
    $params[] = $role_filter;
}
if ($search !== '') {
    $where[] = "(username LIKE ? OR email LIKE ?)";
    $params[] = '%' . $search . '%';
    $params[] = '%' . $search . '%';
}

$sql = "SELECT id, username, email, role, account_type, account_expires_at, created_at FROM users";
if ($where) {
    $sql .= " WHERE " . implode(' AND ', $where);
}
$sql .= " ORDER BY created_at DESC";
$stmt = $pdo->prepare($sql);
$stmt->execute($params);
$users = $stmt->fetchAll();

$hwidSummary = [];
try {
    $hwidRows = $pdo->query("SELECT user_id, COUNT(*) AS total_hwids, MAX(last_seen_at) AS last_seen
        FROM user_hwid_bindings
        GROUP BY user_id")->fetchAll();
    foreach ($hwidRows as $row) {
        $uid = (int)$row['user_id'];
        $hwidSummary[$uid] = [
            'total' => (int)$row['total_hwids'],
            'last_seen' => (string)$row['last_seen'],
            'latest_preview' => '-'
        ];
    }

    $latestRows = $pdo->query("SELECT b.user_id, b.hwid_preview
        FROM user_hwid_bindings b
        INNER JOIN (
            SELECT user_id, MAX(last_seen_at) AS max_seen
            FROM user_hwid_bindings
            GROUP BY user_id
        ) x ON x.user_id = b.user_id AND x.max_seen = b.last_seen_at")->fetchAll();
    foreach ($latestRows as $row) {
        $uid = (int)$row['user_id'];
        if (isset($hwidSummary[$uid])) {
            $hwidSummary[$uid]['latest_preview'] = (string)($row['hwid_preview'] ?? '-');
        }
    }
} catch (Throwable $e) {
    // Keep page usable if HWID table query fails.
}

$lookup_results = [];
if ($lookup !== '') {
    $lookupSql = "SELECT id, username, email, role, account_type FROM users WHERE username LIKE ? OR email LIKE ? ORDER BY username ASC LIMIT 25";
    $lookupStmt = $pdo->prepare($lookupSql);
    $lookupStmt->execute(['%' . $lookup . '%', '%' . $lookup . '%']);
    $lookup_results = $lookupStmt->fetchAll();
}

$whitelistRows = $pdo->query("SELECT id, user_name, user_public_id, os_name, hwid_hash, cpu_id_hash, is_active, updated_at
    FROM auth_whitelist
    ORDER BY updated_at DESC
    LIMIT 250")->fetchAll();

render_header("Manage Users - Varcity+");
render_nav();
?>
<div class="main-container">
    <div class="sidebar">
        <a href="index.php">Admin Home</a>
        <a href="users.php" class="active">Manage Users</a>
        <a href="keys.php">Manage Keys</a>
        <a href="settings.php">Build Settings</a>
        <a href="enforcement.php">Enforcement</a>
        <a href="community.php">Community</a>
    </div>
    <div class="content">
        <div class="content-inner">
        <div class="glass-card">
            <h2>User Management</h2>
            <p class="lead-text">View and manage registered accounts.</p>
            <?php if ($error): ?><div class="alert alert-error"><?= htmlspecialchars($error) ?></div><?php endif; ?>
            <?php if ($success): ?><div class="alert alert-success"><?= htmlspecialchars($success) ?></div><?php endif; ?>
            <div class="glass-card" style="padding:1rem; margin-bottom:1rem;">
                <h3 style="margin-bottom:0.4rem;">Create Account</h3>
                <form method="POST" class="admin-grid-two">
                    <?= csrf_input() ?>
                    <input type="hidden" name="action" value="create_user">
                    <div class="form-group" style="margin-bottom:0;">
                        <label>Username</label>
                        <input class="form-control" name="new_username" placeholder="newuser123" required>
                    </div>
                    <div class="form-group" style="margin-bottom:0;">
                        <label>Email (optional)</label>
                        <input class="form-control" name="new_email" placeholder="name@example.com">
                    </div>
                    <div class="form-group" style="margin-bottom:0;">
                        <label>Password</label>
                        <input type="text" class="form-control" name="new_password" placeholder="StrongPass123" required>
                    </div>
                    <div class="form-group" style="margin-bottom:0;">
                        <label>Role</label>
                        <select class="form-control" name="new_role">
                            <option value="user">user</option>
                            <option value="admin">admin</option>
                        </select>
                    </div>
                    <div class="form-group" style="margin-bottom:0;">
                        <button class="btn btn-solid" type="submit">Create Account</button>
                    </div>
                </form>
            </div>
            <div class="glass-card" style="padding:1rem; margin-bottom:1rem;">
                <h3 style="margin-bottom:0.4rem;">Server Auth Whitelist</h3>
                <form method="POST" class="admin-grid-two" style="margin-bottom:0.8rem;">
                    <?= csrf_input() ?>
                    <input type="hidden" name="action" value="add_whitelist_entry">
                    <div class="form-group" style="margin-bottom:0;">
                        <label>USER</label>
                        <input class="form-control" name="wl_user" placeholder="username" required>
                    </div>
                    <div class="form-group" style="margin-bottom:0;">
                        <label>ID (optional random if empty)</label>
                        <input class="form-control" name="wl_user_id" placeholder="A1B2C3D4E5F6">
                    </div>
                    <div class="form-group" style="margin-bottom:0;">
                        <label>OS</label>
                        <input class="form-control" name="wl_os" placeholder="Windows 10">
                    </div>
                    <div class="form-group" style="margin-bottom:0;">
                        <label>HWID</label>
                        <input class="form-control" name="wl_hwid" placeholder="Machine/HWID value">
                    </div>
                    <div class="form-group" style="margin-bottom:0;">
                        <label>CPU ID</label>
                        <input class="form-control" name="wl_cpu" placeholder="CPU ID value">
                    </div>
                    <div class="form-group" style="margin-bottom:0; display:flex; gap:0.5rem; align-items:flex-end;">
                        <button class="btn btn-solid" type="submit">Save Entry</button>
                        <button type="button" class="btn" onclick="document.getElementById('auth-tutorial').open = true;">Tutorial</button>
                    </div>
                </form>
                <details id="auth-tutorial" class="dropdown-panel">
                    <summary>How to collect OS, HWID and CPU ID</summary>
                    <div class="dropdown-body">
                        <p class="small-muted">Ask users to run commands and send values exactly as shown by their machine.</p>
                        <div class="small-muted"><strong>Windows (PowerShell)</strong>: <code>(Get-CimInstance Win32_OperatingSystem).Caption</code>, <code>(Get-ItemProperty HKLM:\SOFTWARE\Microsoft\Cryptography).MachineGuid</code>, <code>(Get-CimInstance Win32_Processor).ProcessorId</code></div>
                        <div class="small-muted" style="margin-top:0.4rem;"><strong>Linux</strong>: <code>cat /etc/os-release</code>, <code>cat /etc/machine-id</code>, <code>lscpu | grep ID</code></div>
                        <div class="small-muted" style="margin-top:0.4rem;"><strong>macOS</strong>: <code>sw_vers -productVersion</code>, <code>ioreg -rd1 -c IOPlatformExpertDevice | awk '/IOPlatformUUID/{print $3}'</code>, <code>sysctl -n machdep.cpu.brand_string</code></div>
                        <hr class="hub-divider">
                        <p class="small-muted" style="margin-bottom:0.3rem;">Optional manual SQL (only if your DB did not auto-create):</p>
                        <pre class="small-muted" style="white-space:pre-wrap; margin:0;"><code>CREATE TABLE IF NOT EXISTS auth_whitelist (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
  user_name VARCHAR(191) NOT NULL,
  user_public_id VARCHAR(64) NOT NULL,
  os_name VARCHAR(120) NOT NULL,
  hwid_hash VARCHAR(191) NOT NULL,
  cpu_id_hash VARCHAR(191) NOT NULL,
  is_active TINYINT(1) NOT NULL DEFAULT 1,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_auth_whitelist_match (os_name, hwid_hash, cpu_id_hash),
  UNIQUE KEY uk_auth_whitelist_public_id (user_public_id),
  KEY idx_auth_whitelist_user (user_name),
  KEY idx_auth_whitelist_active (is_active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;</code></pre>
                    </div>
                </details>
                <form method="POST">
                    <?= csrf_input() ?>
                    <input type="hidden" name="action" value="bulk_whitelist">
                    <div class="form-group" style="margin:0.8rem 0;">
                        <label>Mass edit selected whitelist entries</label>
                        <div style="display:flex; gap:0.5rem; align-items:center; flex-wrap:wrap;">
                            <select class="form-control" name="bulk_whitelist_action" style="max-width:220px;">
                                <option value="activate">Activate</option>
                                <option value="deactivate">Deactivate</option>
                                <option value="delete">Delete</option>
                            </select>
                            <button class="btn" type="submit">Apply to selected</button>
                        </div>
                    </div>
                    <div class="table-responsive" style="margin-bottom:0.4rem;">
                        <table>
                            <thead><tr><th><input type="checkbox" onclick="document.querySelectorAll('.wl-check').forEach(c => c.checked = this.checked)"></th><th>USER</th><th>ID</th><th>OS</th><th>HWID</th><th>CPU ID</th><th>Status</th></tr></thead>
                            <tbody>
                            <?php foreach ($whitelistRows as $w): ?>
                                <tr>
                                    <td><input class="wl-check" type="checkbox" name="selected_whitelist[]" value="<?= (int)$w['id'] ?>"></td>
                                    <td><?= htmlspecialchars($w['user_name']) ?></td>
                                    <td style="font-family:monospace;"><?= htmlspecialchars($w['user_public_id']) ?></td>
                                    <td><?= htmlspecialchars($w['os_name']) ?></td>
                                    <td style="font-family:monospace;"><?= htmlspecialchars(substr((string)$w['hwid_hash'], 0, 28)) ?>...</td>
                                    <td style="font-family:monospace;"><?= htmlspecialchars(substr((string)$w['cpu_id_hash'], 0, 28)) ?>...</td>
                                    <td><span class="badge <?= (int)$w['is_active'] === 1 ? 'badge-success' : 'badge-danger' ?>"><?= (int)$w['is_active'] === 1 ? 'active' : 'disabled' ?></span></td>
                                </tr>
                            <?php endforeach; ?>
                            </tbody>
                        </table>
                    </div>
                </form>
            </div>
            <div class="glass-card" style="padding:1rem; margin-bottom:1rem;">
                <h3 style="margin-bottom:0.4rem;">Player ID Lookup</h3>
                <form method="GET" class="admin-grid-two" style="margin-bottom:0.8rem;">
                    <div class="form-group" style="margin-bottom:0;">
                        <label>Username or email</label>
                        <input class="form-control" name="lookup" value="<?= htmlspecialchars($lookup) ?>" placeholder="testaccount">
                    </div>
                    <div class="form-group" style="margin-bottom:0;">
                        <button class="btn btn-solid" type="submit">Find IDs</button>
                    </div>
                </form>
                <?php if ($lookup !== ''): ?>
                    <?php if (!$lookup_results): ?>
                        <div class="empty-muted">No players found for that lookup.</div>
                    <?php else: ?>
                        <div class="status-list">
                            <?php foreach ($lookup_results as $row): ?>
                                <div class="status-item">
                                    <span class="badge badge-warning">ID <?= (int)$row['id'] ?></span>
                                    <span class="meta">@<?= htmlspecialchars($row['username']) ?></span>
                                    <span class="meta"><?= htmlspecialchars((string)($row['email'] ?: '-')) ?></span>
                                    <button class="btn" type="button" onclick="navigator.clipboard.writeText('<?= (int)$row['id'] ?>')">Copy ID</button>
                                </div>
                            <?php endforeach; ?>
                        </div>
                    <?php endif; ?>
                <?php endif; ?>
            </div>
            <form method="GET" class="admin-grid-two" style="margin-bottom:1rem;">
                <div class="form-group" style="margin-bottom:0;">
                    <label>Role</label>
                    <select class="form-control" name="role">
                        <option value="all" <?= $role_filter === 'all' ? 'selected' : '' ?>>all</option>
                        <option value="admin" <?= $role_filter === 'admin' ? 'selected' : '' ?>>admin</option>
                        <option value="user" <?= $role_filter === 'user' ? 'selected' : '' ?>>user</option>
                    </select>
                </div>
                <div class="form-group" style="margin-bottom:0;">
                    <label>Search username/email</label>
                    <input class="form-control" name="q" value="<?= htmlspecialchars($search) ?>" placeholder="search...">
                </div>
                <div class="form-group" style="margin-bottom:0;">
                    <button class="btn" type="submit">Apply</button>
                </div>
            </form>
            <form method="POST">
                <?= csrf_input() ?>
                <input type="hidden" name="action" value="bulk_users">
                <div class="form-group" style="margin-bottom:0.8rem;">
                    <label>Mass edit selected users</label>
                    <div style="display:flex; gap:0.5rem; align-items:center; flex-wrap:wrap;">
                        <select class="form-control" name="bulk_action" style="max-width:220px;">
                            <option value="bulk_reset_hwid">Reset HWID</option>
                            <option value="bulk_delete_users">Delete users</option>
                        </select>
                        <button class="btn" type="submit">Apply to selected users</button>
                    </div>
                </div>
            <div class="table-responsive">
                <table>
                    <thead>
                        <tr>
                            <th><input type="checkbox" onclick="document.querySelectorAll('.user-check').forEach(c => c.checked = this.checked)"></th>
                            <th>ID</th>
                            <th>Username</th>
                            <th>Email</th>
                            <th>Role</th>
                            <th>Plan</th>
                            <th>Plan Expires</th>
                            <th>HWID</th>
                            <th>HWID Count</th>
                            <th>Created At</th>
                            <th>Actions</th>
                        </tr>
                    </thead>
                    <tbody>
                        <?php if (!$users): ?>
                            <tr><td colspan="11" class="small-muted">No users match the current filters.</td></tr>
                        <?php endif; ?>
                        <?php foreach($users as $u): ?>
                        <?php
                            $uid = (int)$u['id'];
                            $hwidInfo = $hwidSummary[$uid] ?? ['total' => 0, 'latest_preview' => '-', 'last_seen' => ''];
                        ?>
                        <tr>
                            <td><input class="user-check" type="checkbox" name="selected_users[]" value="<?= (int)$u['id'] ?>"></td>
                            <td>#<?= str_pad($u['id'], 4, '0', STR_PAD_LEFT) ?></td>
                            <td style="font-weight: 600; color: #fff;"><?= htmlspecialchars($u['username']) ?></td>
                            <td style="color: var(--text-muted);"><?= htmlspecialchars((string)($u['email'] ?? '-')) ?></td>
                            <td><span class="badge <?= $u['role'] == 'admin' ? 'badge-warning' : 'badge-success' ?>"><?= $u['role'] ?></span></td>
                            <td><span class="badge <?= ($u['account_type'] ?? 'basic') === 'premium' ? 'badge-warning' : 'badge-success' ?>"><?= htmlspecialchars((string)($u['account_type'] ?? 'basic')) ?></span></td>
                            <td style="color: var(--text-muted);"><?= htmlspecialchars((string)($u['account_expires_at'] ?? '-')) ?></td>
                            <td style="font-family: monospace; color: var(--text-muted);"><?= htmlspecialchars($hwidInfo['latest_preview']) ?></td>
                            <td style="color: var(--text-muted);">
                                <?= (int)$hwidInfo['total'] ?>
                                <?php if (!empty($hwidInfo['last_seen'])): ?>
                                    <span class="small-muted" style="display:block;">Last: <?= htmlspecialchars($hwidInfo['last_seen']) ?></span>
                                <?php endif; ?>
                            </td>
                            <td style="color: var(--text-muted);"><?= $u['created_at'] ?></td>
                            <td>
                                <?php if($u['id'] != $_SESSION['user_id']): ?>
                                <form method="POST" style="display:flex; flex-wrap:wrap; gap:0.4rem; align-items:center;">
                                    <?= csrf_input() ?>
                                    <input type="hidden" name="target_user_id" value="<?= (int)$u['id'] ?>">
                                    <input type="text" name="reset_password" class="form-control" placeholder="NewPass123" style="min-width:150px; max-width:170px; padding:0.45rem 0.6rem;" required>
                                    <button class="badge badge-warning js-inline-confirm" data-confirm-enabled="1" type="submit" name="action" value="reset_password" style="border:none; cursor:pointer;" data-confirm-text="Click again to confirm password reset">Reset Password</button>
                                    <button class="badge badge-success" type="submit" name="action" value="reset_hwid" style="border:none; cursor:pointer;">Reset HWID</button>
                                    <button class="badge badge-warning" type="submit" name="action" value="preview_user" style="border:none; cursor:pointer;">Preview</button>
                                    <button class="badge badge-danger" type="submit" name="action" value="delete_user" style="border:none; cursor:pointer;">Delete</button>
                                </form>
                                <?php endif; ?>
                            </td>
                        </tr>
                        <?php endforeach; ?>
                    </tbody>
                </table>
            </div>
            </form>
        </div>
        </div>
    </div>
</div>
<?php render_footer(); ?>
