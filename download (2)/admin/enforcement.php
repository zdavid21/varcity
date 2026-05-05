<?php
require_once '../includes/db.php';
require_once '../includes/auth.php';
require_once '../includes/layout.php';
require_once '../includes/ban_system.php';
require_once '../includes/csrf.php';
require_once '../includes/flash.php';
require_once '../includes/admin_helpers.php';

check_admin();
ensure_enforcement_tables($pdo);

$error = '';
$success = '';
$filter_status = pick_filter($_GET['status'] ?? 'all', ['all', 'active', 'lifted'], 'all');
$filter_type = pick_filter($_GET['type'] ?? 'all', ['all', 'warning', 'temp_suspension', 'permanent_ban'], 'all');
$flash = flash_get();

if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    if (!csrf_validate_request()) {
        flash_set('error', 'Invalid request token.');
        header("Location: enforcement.php");
        exit;
    }
    $action = $_POST['form_action'] ?? '';
    try {
        if ($action === 'create') {
            $type = $_POST['action_type'] ?? '';
            $reason = trim((string)($_POST['reason'] ?? ''));
            $target_user = trim((string)($_POST['user_id'] ?? ''));
            $target_account = trim((string)($_POST['account_identifier'] ?? ''));
            $expires_at = trim((string)($_POST['expires_at'] ?? ''));

            if (!in_array($type, ['warning', 'temp_suspension', 'permanent_ban'], true) || $reason === '') {
                $error = 'Action type and reason are required.';
            } else {
                create_enforcement_action($pdo, [
                    'user_id' => $target_user !== '' ? (int)$target_user : null,
                    'account_identifier' => $target_account !== '' ? $target_account : null,
                    'device_fingerprint' => null,
                    'action_type' => $type,
                    'reason' => $reason,
                    'issued_by' => (int)$_SESSION['user_id'],
                    'expires_at' => ($type === 'temp_suspension' && $expires_at !== '') ? $expires_at : null
                ]);
                flash_set('success', 'Enforcement action created.');
                header("Location: enforcement.php");
                exit;
            }
        } elseif ($action === 'lift') {
            $enforcement_id = (int)($_POST['enforcement_id'] ?? 0);
            if ($enforcement_id <= 0) {
                $error = 'Invalid enforcement ID.';
            } else {
                $lifted = lift_enforcement_action($pdo, $enforcement_id, (int)$_SESSION['user_id'], trim((string)($_POST['lift_reason'] ?? '')));
                flash_set('success', $lifted ? 'Enforcement lifted.' : 'No active enforcement found for that ID.');
                header("Location: enforcement.php");
                exit;
            }
        } elseif ($action === 'resolve_appeal') {
            $appeal_id = (int)($_POST['appeal_id'] ?? 0);
            $status = $_POST['status'] ?? '';
            $response = trim((string)($_POST['response'] ?? ''));
            if ($appeal_id <= 0 || !in_array($status, ['under_review', 'accepted', 'rejected'], true)) {
                $error = 'Invalid appeal resolution payload.';
            } else {
                resolve_appeal($pdo, $appeal_id, $status, $response, (int)$_SESSION['user_id']);
                flash_set('success', $status === 'accepted' ? 'Appeal accepted and linked enforcement removed.' : 'Appeal updated.');
                header("Location: enforcement.php");
                exit;
            }
        } elseif ($action === 'remove') {
            $enforcement_id = (int)($_POST['enforcement_id'] ?? 0);
            if ($enforcement_id <= 0) {
                $error = 'Invalid enforcement ID.';
            } else {
                $removed = remove_enforcement_action($pdo, $enforcement_id, (int)$_SESSION['user_id'], trim((string)($_POST['remove_reason'] ?? 'Manual removal')));
                flash_set('success', $removed ? 'Enforcement action removed.' : 'No enforcement action found for that ID.');
                header("Location: enforcement.php");
                exit;
            }
        }
    } catch (Throwable $e) {
        $error = 'Operation failed.';
    }
}

$where = [];
$params = [];
if (in_array($filter_status, ['active', 'lifted'], true)) {
    $where[] = "status = ?";
    $params[] = $filter_status;
}
if (in_array($filter_type, ['warning', 'temp_suspension', 'permanent_ban'], true)) {
    $where[] = "action_type = ?";
    $params[] = $filter_type;
}
$sql = "SELECT id, user_id, account_identifier, action_type, status, reason, issued_at, expires_at, lifted_at
    FROM enforcement_actions";
if ($where) {
    $sql .= " WHERE " . implode(" AND ", $where);
}
$sql .= " ORDER BY issued_at DESC LIMIT 150";
$stmt = $pdo->prepare($sql);
$stmt->execute($params);
$enforcements = $stmt->fetchAll();
$appeals = $pdo->query("SELECT id, enforcement_id, user_id, status, message, response, created_at, resolved_at
    FROM ban_appeals
    ORDER BY FIELD(status,'open','under_review','accepted','rejected'), created_at DESC
    LIMIT 150")->fetchAll();
$active_count = 0;
foreach ($enforcements as $item) {
    if (($item['status'] ?? '') === 'active') {
        $active_count++;
    }
}

render_header("Enforcement - Varcity+");
render_nav();
?>
<div class="main-container">
    <div class="sidebar">
        <a href="index.php">Admin Home</a>
        <a href="users.php">Manage Users</a>
        <a href="keys.php">Manage Keys</a>
        <a href="settings.php">Build Settings</a>
        <a href="enforcement.php" class="active">Enforcement</a>
        <a href="community.php">Community</a>
    </div>
    <div class="content">
        <div class="content-inner">
            <h2>Enforcement Console</h2>
            <p class="lead-text">Apply warnings, suspensions, permanent bans, and resolve appeals with auditability.</p>
            <p class="small-muted"><span class="pill">Visible actions <?= count($enforcements) ?></span> <span class="pill">Active <?= (int)$active_count ?></span> <span class="pill">Appeals <?= count($appeals) ?></span></p>

            <?php if ($flash): ?><div class="alert <?= $flash['type'] === 'error' ? 'alert-error' : 'alert-success' ?>"><?= htmlspecialchars($flash['message']) ?></div><?php endif; ?>
            <?php if ($error): ?><div class="alert alert-error"><?= htmlspecialchars($error) ?></div><?php endif; ?>
            <?php if ($success): ?><div class="alert alert-success"><?= htmlspecialchars($success) ?></div><?php endif; ?>

            <div class="glass-card mb-2">
                <h3>Create Enforcement</h3>
                <form method="POST">
                    <?= csrf_input() ?>
                    <input type="hidden" name="form_action" value="create">
                    <div class="form-group"><label>User ID (optional)</label><input class="form-control" type="number" name="user_id"></div>
                    <div class="form-group"><label>Account Identifier (optional username/email)</label><input class="form-control" type="text" name="account_identifier"></div>
                    <div class="form-group">
                        <label>Action Type</label>
                        <select class="form-control" name="action_type" required>
                            <option value="warning">Warning</option>
                            <option value="temp_suspension">Temporary Suspension</option>
                            <option value="permanent_ban">Permanent Ban</option>
                        </select>
                    </div>
                    <div class="form-group"><label>Reason</label><textarea class="form-control" name="reason" required></textarea></div>
                    <div class="form-group"><label>Expires At (temp suspension only, UTC)</label><input class="form-control" type="datetime-local" name="expires_at"></div>
                    <button class="btn btn-solid" type="submit">Create</button>
                </form>
            </div>

            <div class="glass-card mb-2">
                <h3>Lift Enforcement</h3>
                <form method="POST">
                    <?= csrf_input() ?>
                    <input type="hidden" name="form_action" value="lift">
                    <div class="form-group"><label>Enforcement ID</label><input class="form-control" type="number" name="enforcement_id" required></div>
                    <div class="form-group"><label>Lift Reason</label><textarea class="form-control" name="lift_reason"></textarea></div>
                    <button class="btn" type="submit">Lift</button>
                </form>
            </div>

            <div class="glass-card mb-2">
                <h3>Recent Enforcement Actions</h3>
                <form method="GET" class="admin-grid-two" style="margin-bottom:1rem;">
                    <div class="form-group" style="margin-bottom:0;">
                        <label>Status</label>
                        <select class="form-control" name="status">
                            <option value="all" <?= $filter_status === 'all' ? 'selected' : '' ?>>all</option>
                            <option value="active" <?= $filter_status === 'active' ? 'selected' : '' ?>>active</option>
                            <option value="lifted" <?= $filter_status === 'lifted' ? 'selected' : '' ?>>lifted</option>
                        </select>
                    </div>
                    <div class="form-group" style="margin-bottom:0;">
                        <label>Type</label>
                        <select class="form-control" name="type">
                            <option value="all" <?= $filter_type === 'all' ? 'selected' : '' ?>>all</option>
                            <option value="warning" <?= $filter_type === 'warning' ? 'selected' : '' ?>>warning</option>
                            <option value="temp_suspension" <?= $filter_type === 'temp_suspension' ? 'selected' : '' ?>>temp_suspension</option>
                            <option value="permanent_ban" <?= $filter_type === 'permanent_ban' ? 'selected' : '' ?>>permanent_ban</option>
                        </select>
                    </div>
                    <div class="form-group" style="margin-bottom:0;">
                        <button class="btn" type="submit">Apply</button>
                    </div>
                </form>
                <div class="table-responsive">
                    <table>
                        <thead><tr><th>ID</th><th>User</th><th>Account</th><th>Type</th><th>Status</th><th>Issued</th><th>Expires</th><th>Reason</th><th>Actions</th></tr></thead>
                        <tbody>
                            <?php if (!$enforcements): ?>
                                <tr><td colspan="9" class="small-muted">No enforcement actions match filters.</td></tr>
                            <?php endif; ?>
                            <?php foreach ($enforcements as $item): ?>
                                <tr>
                                    <td>#<?= (int)$item['id'] ?></td>
                                    <td><?= htmlspecialchars((string)$item['user_id']) ?></td>
                                    <td><?= htmlspecialchars((string)$item['account_identifier']) ?></td>
                                    <td><span class="badge <?= ($item['action_type'] === 'permanent_ban') ? 'badge-danger' : (($item['action_type'] === 'temp_suspension') ? 'badge-warning' : 'badge-success') ?>"><?= htmlspecialchars($item['action_type']) ?></span></td>
                                    <td><span class="badge <?= ($item['status'] === 'active') ? 'badge-warning' : 'badge-success' ?>"><?= htmlspecialchars($item['status']) ?></span></td>
                                    <td><?= htmlspecialchars($item['issued_at']) ?></td>
                                    <td><?= htmlspecialchars((string)$item['expires_at']) ?></td>
                                    <td><?= htmlspecialchars($item['reason']) ?></td>
                                    <td>
                                        <form method="POST" style="display:inline;">
                                            <?= csrf_input() ?>
                                            <input type="hidden" name="form_action" value="remove">
                                            <input type="hidden" name="enforcement_id" value="<?= (int)$item['id'] ?>">
                                            <input type="hidden" name="remove_reason" value="Admin removed from enforcement table">
                                            <button type="submit" class="badge badge-danger js-inline-confirm" data-confirm-text="Click again to remove" style="border:none; cursor:pointer;">Remove</button>
                                        </form>
                                    </td>
                                </tr>
                            <?php endforeach; ?>
                        </tbody>
                    </table>
                </div>
            </div>

            <div class="glass-card">
                <h3>Appeals</h3>
                <form method="POST">
                    <?= csrf_input() ?>
                    <input type="hidden" name="form_action" value="resolve_appeal">
                    <div class="form-group"><label>Appeal ID</label><input class="form-control" type="number" name="appeal_id" required></div>
                    <div class="form-group">
                        <label>Status</label>
                        <select class="form-control" name="status" required>
                            <option value="under_review">Under Review</option>
                            <option value="accepted">Accepted</option>
                            <option value="rejected">Rejected</option>
                        </select>
                    </div>
                    <div class="form-group"><label>Response</label><textarea class="form-control" name="response"></textarea></div>
                    <button class="btn" type="submit">Update Appeal</button>
                </form>

                <div class="table-responsive mt-2">
                    <table>
                        <thead><tr><th>ID</th><th>Enforcement</th><th>User</th><th>Status</th><th>Message</th><th>Response</th><th>Created</th></tr></thead>
                        <tbody>
                            <?php if (!$appeals): ?>
                                <tr><td colspan="7" class="small-muted">No appeals yet.</td></tr>
                            <?php endif; ?>
                            <?php foreach ($appeals as $item): ?>
                                <tr>
                                    <td>#<?= (int)$item['id'] ?></td>
                                    <td>#<?= (int)$item['enforcement_id'] ?></td>
                                    <td><?= htmlspecialchars((string)$item['user_id']) ?></td>
                                    <td><span class="badge <?= ($item['status'] === 'accepted') ? 'badge-success' : (($item['status'] === 'rejected') ? 'badge-danger' : 'badge-warning') ?>"><?= htmlspecialchars($item['status']) ?></span></td>
                                    <td><?= htmlspecialchars($item['message']) ?></td>
                                    <td><?= htmlspecialchars((string)$item['response']) ?></td>
                                    <td><?= htmlspecialchars($item['created_at']) ?></td>
                                </tr>
                            <?php endforeach; ?>
                        </tbody>
                    </table>
                </div>
            </div>
        </div>
    </div>
</div>
<?php render_footer(); ?>
