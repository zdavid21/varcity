<?php
require_once '../includes/db.php';
require_once '../includes/auth.php';
require_once '../includes/layout.php';
require_once '../includes/key_store.php';
require_once '../includes/csrf.php';
require_once '../includes/flash.php';
require_once '../includes/admin_helpers.php';
require_once '../includes/validate.php';
require_once '../includes/server_auth.php';

check_admin();
$schema = detect_key_schema($pdo);
if (!$schema) {
    die("License key table schema missing.");
}
ensure_key_schema_extensions($pdo, $schema);
$table = $schema['table'];
$status_col = $schema['status_col'];
$redeemed_by_col = $schema['redeemed_by_col'];
$users = $pdo->query("SELECT id, username FROM users ORDER BY username ASC")->fetchAll();
$filter_status = pick_filter($_GET['status'] ?? 'all', ['all', 'active', 'redeemed'], 'all');
$filter_type = pick_filter($_GET['type'] ?? 'all', ['all', 'basic', 'premium'], 'all');
$search = trim((string)($_GET['q'] ?? ''));

$flash = flash_get();

if (isset($_POST['generate'])) {
    if (!csrf_validate_request()) {
        flash_set('error', 'Invalid request token.');
        header("Location: keys.php");
        exit;
    }
    $amount = v_int_range($_POST['amount'] ?? 1, 1, 50, 1);
    $duration_days = v_int_range($_POST['duration_days'] ?? 30, 1, 3650, 30);
    $key_type = v_pick($_POST['key_type'] ?? 'basic', ['basic', 'premium'], 'basic');
    $assigned_user_id = (int)($_POST['assigned_user_id'] ?? 0);
    if ($assigned_user_id <= 0) {
        $assigned_user_id = null;
    }

    if ($assigned_user_id !== null) {
        $check = $pdo->prepare("SELECT id FROM users WHERE id = ?");
        $check->execute([$assigned_user_id]);
        if (!$check->fetch()) {
            $assigned_user_id = null;
        }
    }

    for($i=0; $i<$amount; $i++) {
        $key = sprintf('%04X-%04X-%04X-%04X', mt_rand(0, 65535), mt_rand(0, 65535), mt_rand(0, 65535), mt_rand(0, 65535));
        if ($redeemed_by_col !== null) {
            $pdo->prepare("INSERT INTO `{$table}` (license_key, {$status_col}, {$redeemed_by_col}, key_type, duration_days, assigned_user_id) VALUES (?, 0, NULL, ?, ?, ?)")
                ->execute([$key, $key_type, $duration_days, $assigned_user_id]);
        } else {
            $pdo->prepare("INSERT INTO `{$table}` (license_key, {$status_col}, key_type, duration_days, assigned_user_id) VALUES (?, 0, ?, ?, ?)")
                ->execute([$key, $key_type, $duration_days, $assigned_user_id]);
        }
    }
    flash_set('success', "Generated {$amount} key(s).");
    header("Location: keys.php");
    exit;
}

if (isset($_POST['bulk_keys_apply'])) {
    if (!csrf_validate_request()) {
        flash_set('error', 'Invalid request token.');
        header("Location: keys.php");
        exit;
    }
    $selected = array_values(array_filter(array_map('intval', (array)($_POST['selected_keys'] ?? []))));
    $bulk_action = trim((string)($_POST['bulk_keys_action'] ?? ''));
    if (!$selected) {
        flash_set('error', 'Select at least one key for mass editing.');
        header("Location: keys.php");
        exit;
    }
    $placeholders = implode(',', array_fill(0, count($selected), '?'));
    if ($bulk_action === 'toggle') {
        if ($redeemed_by_col !== null) {
            $pdo->prepare("UPDATE `{$table}` SET {$status_col} = NOT {$status_col}, {$redeemed_by_col} = CASE WHEN {$status_col} = 1 THEN NULL ELSE {$redeemed_by_col} END WHERE id IN ({$placeholders})")->execute($selected);
        } else {
            $pdo->prepare("UPDATE `{$table}` SET {$status_col} = NOT {$status_col} WHERE id IN ({$placeholders})")->execute($selected);
        }
        flash_set('success', 'Selected keys toggled.');
    } elseif ($bulk_action === 'delete') {
        $pdo->prepare("DELETE FROM `{$table}` WHERE id IN ({$placeholders})")->execute($selected);
        flash_set('success', 'Selected keys deleted.');
    } else {
        flash_set('error', 'Unknown key bulk action.');
    }
    header("Location: keys.php");
    exit;
}

if (isset($_GET['toggle'])) {
    $id = $_GET['toggle'];
    if ($redeemed_by_col !== null) {
        $pdo->prepare("UPDATE `{$table}` SET {$status_col} = NOT {$status_col}, {$redeemed_by_col} = CASE WHEN {$status_col} = 1 THEN NULL ELSE {$redeemed_by_col} END WHERE id = ?")->execute([$id]);
    } else {
        $pdo->prepare("UPDATE `{$table}` SET {$status_col} = NOT {$status_col} WHERE id = ?")->execute([$id]);
    }
    header("Location: keys.php");
    exit;
}

if (isset($_GET['delete'])) {
    $id = $_GET['delete'];
    $pdo->prepare("DELETE FROM `{$table}` WHERE id = ?")->execute([$id]);
    header("Location: keys.php");
    exit;
}

if (isset($_GET['clear_hwid'])) {
    $id = $_GET['clear_hwid'];
    try {
        if ($redeemed_by_col !== null) {
            $ownerStmt = $pdo->prepare("SELECT {$redeemed_by_col} AS owner_user_id FROM `{$table}` WHERE id = ? LIMIT 1");
            $ownerStmt->execute([$id]);
            $ownerRow = $ownerStmt->fetch();
            $ownerUserId = (int)($ownerRow['owner_user_id'] ?? 0);
            if ($ownerUserId > 0) {
                $userStmt = $pdo->prepare("SELECT username FROM users WHERE id = ? LIMIT 1");
                $userStmt->execute([$ownerUserId]);
                $userRow = $userStmt->fetch();
                if ($userRow && !empty($userRow['username'])) {
                    $pdo->prepare("DELETE FROM auth_whitelist WHERE user_name = ?")->execute([(string)$userRow['username']]);
                }
            }
        }
        $pdo->prepare("UPDATE `{$table}` SET hwid_hash = NULL WHERE id = ?")->execute([$id]);
        flash_set('success', 'HWID binding cleared. User can now bind to a new PC.');
    } catch (PDOException $e) {
        flash_set('error', 'Failed to clear HWID: ' . $e->getMessage());
    }
    header("Location: keys.php");
    exit;
}

$where = [];
$params = [];
if ($filter_status === 'active') {
    $where[] = "{$status_col} = 0";
} elseif ($filter_status === 'redeemed') {
    $where[] = "{$status_col} = 1";
}
if (in_array($filter_type, ['basic', 'premium'], true)) {
    $where[] = "key_type = ?";
    $params[] = $filter_type;
}
if ($search !== '') {
    $where[] = "license_key LIKE ?";
    $params[] = '%' . $search . '%';
}
$sql = "SELECT k.*, u.username as redeemed_username FROM `{$table}` k LEFT JOIN users u ON k.{$redeemed_by_col} = u.id";
if ($where) {
    $sql .= " WHERE " . implode(' AND ', $where);
}
$sql .= " ORDER BY k.created_at DESC";
$stmt = $pdo->prepare($sql);
$stmt->execute($params);
$keys = $stmt->fetchAll();

// Ensure hwid_hash column exists for display
$hasHwidColumn = false;
try {
    $columns = $pdo->query("SHOW COLUMNS FROM `{$table}`")->fetchAll(PDO::FETCH_COLUMN, 0);
    $hasHwidColumn = in_array('hwid_hash', $columns, true);
} catch (PDOException $e) {
    // Ignore
}
$stats = key_stats($pdo, $schema);
$active_count = max(0, $stats['total'] - $stats['used']);

render_header("Manage Keys - Varcity+");
render_nav();
?>
<div class="main-container">
    <div class="sidebar">
        <a href="index.php">Admin Home</a>
        <a href="users.php">Manage Users</a>
        <a href="keys.php" class="active">Manage Keys</a>
        <a href="settings.php">Build Settings</a>
        <a href="enforcement.php">Enforcement</a>
        <a href="community.php">Community</a>
    </div>
    <div class="content">
        <div class="content-inner">
        <?php if ($flash): ?><div class="alert <?= $flash['type'] === 'error' ? 'alert-error' : 'alert-success' ?>"><?= htmlspecialchars($flash['message']) ?></div><?php endif; ?>
        <div class="glass-card mb-2" style="padding: 2rem;">
            <div class="stats-grid" style="margin-bottom:1.2rem;">
                <div class="stat-card glass-card" style="padding:1rem 1.2rem;">
                    <h3 style="font-size:0.85rem; color:var(--text-muted); text-transform:uppercase;">Total Keys</h3>
                    <div class="stat-value" style="font-size:1.8rem;"><?= (int)$stats['total'] ?></div>
                </div>
                <div class="stat-card glass-card" style="padding:1rem 1.2rem;">
                    <h3 style="font-size:0.85rem; color:var(--text-muted); text-transform:uppercase;">Active</h3>
                    <div class="stat-value" style="font-size:1.8rem;"><?= (int)$active_count ?></div>
                </div>
                <div class="stat-card glass-card" style="padding:1rem 1.2rem;">
                    <h3 style="font-size:0.85rem; color:var(--text-muted); text-transform:uppercase;">Redeemed</h3>
                    <div class="stat-value" style="font-size:1.8rem;"><?= (int)$stats['used'] ?></div>
                </div>
            </div>
            <div style="display:flex; justify-content:space-between; align-items:center; gap: 1rem; flex-wrap: wrap;">
                <div>
                    <h2>Generate Licenses</h2>
                    <p style="color: var(--text-muted);">Create keys with type, duration, and optional assigned user.</p>
                </div>
                <form method="POST" style="display:flex; gap:1rem; align-items:flex-end; flex-wrap: wrap;">
                    <?= csrf_input() ?>
                    <div class="form-group" style="margin-bottom:0;">
                        <label>Amount</label>
                        <input type="number" name="amount" min="1" max="50" value="1" class="form-control" style="width: 100px;">
                    </div>
                    <div class="form-group" style="margin-bottom:0;">
                        <label>Duration (days)</label>
                        <input type="number" name="duration_days" min="1" max="3650" value="30" class="form-control" style="width: 130px;">
                    </div>
                    <div class="form-group" style="margin-bottom:0;">
                        <label>Type</label>
                        <select name="key_type" class="form-control" style="width: 130px;">
                            <option value="basic">Basic</option>
                            <option value="premium">Premium</option>
                        </select>
                    </div>
                    <div class="form-group" style="margin-bottom:0; min-width: 220px;">
                        <label>Assign to user (optional)</label>
                        <select name="assigned_user_id" class="form-control">
                            <option value="0">Unassigned</option>
                            <?php foreach ($users as $u): ?>
                                <option value="<?= (int)$u['id'] ?>">#<?= (int)$u['id'] ?> - <?= htmlspecialchars($u['username']) ?></option>
                            <?php endforeach; ?>
                        </select>
                    </div>
                    <button type="submit" name="generate" class="btn btn-solid" style="padding: 1rem 2rem;">Build Keys</button>
                </form>
            </div>
        </div>

        <div class="glass-card">
            <h2>License Keys</h2>
            <form method="GET" class="admin-grid-two" style="margin-bottom:1rem;">
                <div class="form-group" style="margin-bottom:0;">
                    <label>Status</label>
                    <select class="form-control" name="status">
                        <option value="all" <?= $filter_status === 'all' ? 'selected' : '' ?>>all</option>
                        <option value="active" <?= selected_attr($filter_status, 'active') ?>>active</option>
                        <option value="redeemed" <?= selected_attr($filter_status, 'redeemed') ?>>redeemed</option>
                    </select>
                </div>
                <div class="form-group" style="margin-bottom:0;">
                    <label>Type</label>
                    <select class="form-control" name="type">
                        <option value="all" <?= selected_attr($filter_type, 'all') ?>>all</option>
                        <option value="basic" <?= selected_attr($filter_type, 'basic') ?>>basic</option>
                        <option value="premium" <?= selected_attr($filter_type, 'premium') ?>>premium</option>
                    </select>
                </div>
                <div class="form-group" style="margin-bottom:0;">
                    <label>Search key</label>
                    <input class="form-control" name="q" value="<?= htmlspecialchars($search) ?>" placeholder="ABCD-1234...">
                </div>
                <div class="form-group" style="margin-bottom:0;">
                    <button class="btn" type="submit">Apply</button>
                </div>
            </form>
            <form method="POST">
                <?= csrf_input() ?>
                <div class="form-group" style="margin-bottom:0.8rem;">
                    <label>Mass edit selected keys</label>
                    <div style="display:flex; gap:0.5rem; align-items:center; flex-wrap:wrap;">
                        <select class="form-control" name="bulk_keys_action" style="max-width:220px;">
                            <option value="toggle">Toggle status</option>
                            <option value="delete">Delete keys</option>
                        </select>
                        <button class="btn" type="submit" name="bulk_keys_apply" value="1">Apply to selected keys</button>
                    </div>
                </div>
            <div class="table-responsive">
                <table>
                    <thead>
                        <tr>
                            <th><input type="checkbox" onclick="document.querySelectorAll('.key-check').forEach(c => c.checked = this.checked)"></th>
                            <th>Key</th>
                            <th>Type</th>
                            <th>Duration</th>
                            <th>User</th>
                            <th>Status</th>
                            <th>PC Binding</th>
                            <th>Created</th>
                            <th>Actions</th>
                        </tr>
                    </thead>
                    <tbody>
                        <?php if (!$keys): ?>
                            <tr><td colspan="9" class="small-muted">No keys match the current filters.</td></tr>
                        <?php endif; ?>
                        <?php foreach($keys as $k): 
                            $isRedeemed = (int)$k[$status_col] === 1;
                            $hasHwid = $hasHwidColumn && !empty($k['hwid_hash']);
                            $hwidShort = $hasHwid ? substr($k['hwid_hash'], 0, 8) . '...' : null;
                        ?>
                        <tr>
                            <td><input class="key-check" type="checkbox" name="selected_keys[]" value="<?= (int)$k['id'] ?>"></td>
                            <td style="font-family: monospace; font-size: 1.1rem; color: var(--primary); letter-spacing: 2px;">
                                <?= htmlspecialchars($k['license_key']) ?>
                            </td>
                            <td>
                                <span class="badge <?= (($k['key_type'] ?? 'basic') === 'premium') ? 'badge-warning' : 'badge-success' ?>">
                                    <?= htmlspecialchars($k['key_type'] ?? 'basic') ?>
                                </span>
                            </td>
                            <td><?= (int)($k['duration_days'] ?? 30) ?> days</td>
                            <td>
                                <?php if (!empty($k['redeemed_username'])): ?>
                                    <span style="color: var(--primary); font-weight: 500;">
                                        <?= htmlspecialchars($k['redeemed_username']) ?>
                                    </span>
                                <?php elseif ((int)($k['assigned_user_id'] ?? 0) > 0): ?>
                                    <span class="small-muted">#<?= (int)$k['assigned_user_id'] ?></span>
                                <?php else: ?>
                                    <span class="small-muted">-</span>
                                <?php endif; ?>
                            </td>
                            <td>
                                <?php if ($isRedeemed): ?>
                                    <span class="badge badge-danger">🔴 Redeemed</span>
                                <?php else: ?>
                                    <span class="badge badge-success">🟢 Active</span>
                                <?php endif; ?>
                            </td>
                            <td>
                                <?php if ($isRedeemed && $hasHwid): ?>
                                    <div style="display: flex; align-items: center; gap: 0.5rem; flex-wrap: wrap;">
                                        <span class="badge badge-success">🔒 Bound</span>
                                        <code style="font-size: 0.75rem; background: rgba(0,0,0,0.3); padding: 0.2rem 0.4rem; border-radius: 4px;" 
                                              title="Full HWID: <?= htmlspecialchars($k['hwid_hash']) ?>">
                                            <?= $hwidShort ?>
                                        </code>
                                        <button type="button" class="btn" style="padding: 0.2rem 0.5rem; font-size: 0.7rem;" 
                                                onclick="navigator.clipboard.writeText('<?= htmlspecialchars($k['hwid_hash']) ?>')"
                                                title="Copy full HWID">📋</button>
                                    </div>
                                <?php elseif ($isRedeemed && !$hasHwid): ?>
                                    <span class="badge badge-warning" title="Waiting for first launch">
                                        ⏳ Unbound
                                    </span>
                                <?php else: ?>
                                    <span class="small-muted">-</span>
                                <?php endif; ?>
                            </td>
                            <td style="color: var(--text-muted); font-size: 0.9rem;"><?= $k['created_at'] ?></td>
                            <td>
                                <?php if ($isRedeemed && $hasHwid): ?>
                                    <a href="?clear_hwid=<?= $k['id'] ?>" class="badge" style="text-decoration:none; background: #6366F1;" title="Clear HWID binding">🔓 Unbind</a>
                                <?php endif; ?>
                                <a href="?toggle=<?= $k['id'] ?>" class="badge badge-warning" style="text-decoration:none;">Toggle</a>
                                <a href="?delete=<?= $k['id'] ?>" class="badge badge-danger" style="text-decoration:none;">Wipe</a>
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
