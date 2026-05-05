<?php
require_once '../includes/db.php';
require_once '../includes/auth.php';
require_once '../includes/layout.php';
require_once '../includes/community.php';
require_once '../includes/csrf.php';

check_admin();
ensure_community_tables($pdo);
$error = '';
$success = '';

if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    if (!csrf_validate_request()) {
        $error = "Invalid request token.";
    } else {
    $action = $_POST['action'] ?? '';

    if ($action === 'add_marketplace') {
        $title = trim($_POST['title'] ?? '');
        $description = trim($_POST['description'] ?? '');
        $url = trim($_POST['download_url'] ?? '');
        $tier = trim($_POST['tier'] ?? 'basic');
        if ($title === '' || $description === '' || !filter_var($url, FILTER_VALIDATE_URL)) {
            $error = "Marketplace form is invalid.";
        } else {
            $stmt = $pdo->prepare("INSERT INTO marketplace_configs (title, description, download_url, tier) VALUES (?, ?, ?, ?)");
            $stmt->execute([$title, $description, $url, $tier === 'premium' ? 'premium' : 'basic']);
            $success = "Marketplace config added.";
        }
    } elseif ($action === 'add_changelog') {
        $title = trim($_POST['title'] ?? '');
        $body = trim($_POST['body'] ?? '');
        if ($title === '' || $body === '') {
            $error = "Changelog title/body is required.";
        } else {
            $stmt = $pdo->prepare("INSERT INTO changelog_entries (title, body) VALUES (?, ?)");
            $stmt->execute([$title, $body]);
            $success = "Changelog entry created.";
        }
    } elseif ($action === 'update_suggestion') {
        $id = (int)($_POST['id'] ?? 0);
        $status = normalize_review_status($_POST['status'] ?? 'pending');
        $note = trim($_POST['admin_note'] ?? '');
        $stmt = $pdo->prepare("UPDATE suggestions SET status = ?, admin_note = ? WHERE id = ?");
        $stmt->execute([$status, $note, $id]);
        $success = "Suggestion updated.";
    } elseif ($action === 'update_media') {
        $id = (int)($_POST['id'] ?? 0);
        $status = normalize_review_status($_POST['status'] ?? 'pending');
        $note = trim($_POST['admin_note'] ?? '');
        $stmt = $pdo->prepare("UPDATE media_submissions SET status = ?, admin_note = ? WHERE id = ?");
        $stmt->execute([$status, $note, $id]);
        $success = "Media submission updated.";
    } elseif ($action === 'update_hwid') {
        $id = (int)($_POST['id'] ?? 0);
        $status = trim($_POST['status'] ?? 'pending');
        $stmt = $pdo->prepare("UPDATE hwid_resets SET status = ? WHERE id = ?");
        $stmt->execute([$status, $id]);
        $success = "HWID request updated.";
    }
    }
}

$suggestions = $pdo->query("SELECT s.*, u.username FROM suggestions s LEFT JOIN users u ON s.user_id = u.id ORDER BY FIELD(s.status,'pending','accepted','rejected'), s.created_at DESC LIMIT 100")->fetchAll();
$media = $pdo->query("SELECT m.*, u.username FROM media_submissions m LEFT JOIN users u ON m.user_id = u.id ORDER BY FIELD(m.status,'pending','accepted','rejected'), m.created_at DESC LIMIT 100")->fetchAll();
$hwid = $pdo->query("SELECT h.*, u.username FROM hwid_resets h LEFT JOIN users u ON h.user_id = u.id ORDER BY h.created_at DESC LIMIT 100")->fetchAll();

$suggestions_pending = 0;
foreach ($suggestions as $row) {
    if (normalize_review_status($row['status'] ?? 'pending') === 'pending') {
        $suggestions_pending++;
    }
}
$media_pending = 0;
foreach ($media as $row) {
    if (normalize_review_status($row['status'] ?? 'pending') === 'pending') {
        $media_pending++;
    }
}

render_header("Community Admin - Varcity+");
render_nav();
?>
<div class="main-container">
    <div class="sidebar">
        <a href="index.php">Admin Home</a>
        <a href="users.php">Manage Users</a>
        <a href="keys.php">Manage Keys</a>
        <a href="settings.php">Build Settings</a>
        <a href="enforcement.php">Enforcement</a>
        <a href="community.php" class="active">Community</a>
    </div>
    <div class="content">
        <div class="content-inner">
            <h2>Community Control</h2>
            <p class="small-muted">Pending reviews: <span class="pill">Suggestions <?= (int)$suggestions_pending ?></span> <span class="pill">Media <?= (int)$media_pending ?></span></p>
            <?php if ($error): ?><div class="alert alert-error"><?= htmlspecialchars($error) ?></div><?php endif; ?>
            <?php if ($success): ?><div class="alert alert-success"><?= htmlspecialchars($success) ?></div><?php endif; ?>

            <details class="dropdown-panel" open>
                <summary>Marketplace Publisher</summary>
                <div class="dropdown-body">
                    <form method="POST">
                        <?= csrf_input() ?>
                        <input type="hidden" name="action" value="add_marketplace">
                        <div class="form-group"><label>Title</label><input class="form-control" name="title" required></div>
                        <div class="form-group"><label>Description</label><textarea class="form-control" name="description" rows="3" required></textarea></div>
                        <div class="form-group"><label>Download URL</label><input class="form-control" type="url" name="download_url" required></div>
                        <div class="form-group"><label>Tier</label><select class="form-control" name="tier"><option value="basic">basic</option><option value="premium">premium</option></select></div>
                        <button class="btn btn-solid">Add Config</button>
                    </form>
                </div>
            </details>

            <details class="dropdown-panel">
                <summary>Changelog Publisher</summary>
                <div class="dropdown-body">
                    <form method="POST">
                        <?= csrf_input() ?>
                        <input type="hidden" name="action" value="add_changelog">
                        <div class="form-group"><label>Title</label><input class="form-control" name="title" required></div>
                        <div class="form-group"><label>Body</label><textarea class="form-control" name="body" rows="4" required></textarea></div>
                        <button class="btn btn-solid">Publish Changelog</button>
                    </form>
                </div>
            </details>

            <details class="dropdown-panel">
                <summary>Suggestions Review</summary>
                <div class="dropdown-body">
                    <?php foreach ($suggestions as $row): ?>
                        <form method="POST" class="glass-card" style="padding:1rem; margin-bottom:0.7rem;">
                            <?= csrf_input() ?>
                            <input type="hidden" name="action" value="update_suggestion">
                            <input type="hidden" name="id" value="<?= (int)$row['id'] ?>">
                            <?php $status = normalize_review_status($row['status'] ?? 'pending'); ?>
                            <p>
                                <strong><?= htmlspecialchars($row['username'] ?? 'Unknown') ?>:</strong>
                                <?= htmlspecialchars($row['suggestion']) ?>
                                <span class="badge <?= $status === 'accepted' ? 'badge-success' : ($status === 'rejected' ? 'badge-danger' : 'badge-warning') ?>"><?= htmlspecialchars($status) ?></span>
                            </p>
                            <div class="admin-grid-two">
                                <div class="form-group">
                                    <label>Status</label>
                                    <select class="form-control" name="status">
                                        <option value="pending" <?= $status === 'pending' ? 'selected' : '' ?>>pending</option>
                                        <option value="accepted" <?= $status === 'accepted' ? 'selected' : '' ?>>accepted</option>
                                        <option value="rejected" <?= $status === 'rejected' ? 'selected' : '' ?>>rejected</option>
                                    </select>
                                </div>
                                <div class="form-group"><label>Admin Note</label><input class="form-control" name="admin_note" value="<?= htmlspecialchars((string)($row['admin_note'] ?? '')) ?>"></div>
                            </div>
                            <button class="btn">Update</button>
                        </form>
                    <?php endforeach; ?>
                </div>
            </details>

            <details class="dropdown-panel">
                <summary>Media Applications</summary>
                <div class="dropdown-body">
                    <?php foreach ($media as $row): ?>
                        <form method="POST" class="glass-card" style="padding:1rem; margin-bottom:0.7rem;">
                            <?= csrf_input() ?>
                            <input type="hidden" name="action" value="update_media">
                            <input type="hidden" name="id" value="<?= (int)$row['id'] ?>">
                            <?php $status = normalize_review_status($row['status'] ?? 'pending'); ?>
                            <p><strong><?= htmlspecialchars($row['username'] ?? 'Unknown') ?></strong> | <a href="<?= htmlspecialchars($row['media_url']) ?>" target="_blank">open media</a> <span class="badge <?= $status === 'accepted' ? 'badge-success' : ($status === 'rejected' ? 'badge-danger' : 'badge-warning') ?>"><?= htmlspecialchars($status) ?></span></p>
                            <p class="small-muted"><?= htmlspecialchars($row['description']) ?></p>
                            <div class="admin-grid-two">
                                <div class="form-group">
                                    <label>Status</label>
                                    <select class="form-control" name="status">
                                        <option value="pending" <?= $status === 'pending' ? 'selected' : '' ?>>pending</option>
                                        <option value="accepted" <?= $status === 'accepted' ? 'selected' : '' ?>>accepted</option>
                                        <option value="rejected" <?= $status === 'rejected' ? 'selected' : '' ?>>rejected</option>
                                    </select>
                                </div>
                                <div class="form-group"><label>Admin Note</label><input class="form-control" name="admin_note" value="<?= htmlspecialchars((string)($row['admin_note'] ?? '')) ?>"></div>
                            </div>
                            <button class="btn">Update</button>
                        </form>
                    <?php endforeach; ?>
                </div>
            </details>

            <details class="dropdown-panel">
                <summary>HWID Reset Requests</summary>
                <div class="dropdown-body">
                    <?php foreach ($hwid as $row): ?>
                        <form method="POST" class="glass-card" style="padding:1rem; margin-bottom:0.7rem;">
                            <?= csrf_input() ?>
                            <input type="hidden" name="action" value="update_hwid">
                            <input type="hidden" name="id" value="<?= (int)$row['id'] ?>">
                            <p><strong><?= htmlspecialchars($row['username'] ?? 'Unknown') ?></strong> requested reset</p>
                            <p class="small-muted"><?= htmlspecialchars($row['reason']) ?></p>
                            <div class="form-group"><label>Status</label><input class="form-control" name="status" value="<?= htmlspecialchars($row['status']) ?>"></div>
                            <button class="btn">Update</button>
                        </form>
                    <?php endforeach; ?>
                </div>
            </details>
        </div>
    </div>
</div>
<?php render_footer(); ?>
