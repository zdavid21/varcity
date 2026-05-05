<?php
require_once 'includes/db.php';
require_once 'includes/auth.php';
require_once 'includes/layout.php';
require_once 'includes/key_store.php';
require_once 'includes/community.php';
require_once 'includes/csrf.php';
require_once 'includes/server_auth.php';

check_auth();
ensure_community_tables($pdo);
ensure_user_profile_columns($pdo);
ensure_server_auth_whitelist_table($pdo);
$schema = detect_key_schema($pdo);
if ($schema) {
    ensure_key_schema_extensions($pdo, $schema);
}

$stmt = $pdo->prepare("SELECT * FROM users WHERE id = ?");
$stmt->execute([$_SESSION['user_id']]);
$user = $stmt->fetch();
if (!$user) {
    session_destroy();
    header('Location: /login.php');
    exit;
}

$error = '';
$success = '';

$latestRedeemedKey = null;
$hasHwidColumn = false;
if ($schema && !empty($schema['redeemed_by_col'])) {
    $table = $schema['table'];
    $redeemedBy = $schema['redeemed_by_col'];
    try {
        $columns = $pdo->query("SHOW COLUMNS FROM `{$table}`")->fetchAll(PDO::FETCH_COLUMN, 0);
        $hasHwidColumn = in_array('hwid_hash', $columns, true);
    } catch (PDOException $e) {
        $hasHwidColumn = false;
    }
    $selectCols = $hasHwidColumn ? 'id, license_key, hwid_hash' : 'id, license_key';
    $keyStateStmt = $pdo->prepare("SELECT {$selectCols} FROM `{$table}` WHERE {$redeemedBy} = ? AND {$schema['status_col']} = 1 ORDER BY id DESC LIMIT 1");
    $keyStateStmt->execute([(int)$user['id']]);
    $latestRedeemedKey = $keyStateStmt->fetch();
}

// Auto-claim one assigned key for this user (if any) so assigned keys work without manual redeem confusion.
if ($schema) {
    $table = $schema['table'];
    $status = $schema['status_col'];
    $redeemedBy = $schema['redeemed_by_col'];
    if ($redeemedBy !== null) {
        $assignedStmt = $pdo->prepare("SELECT id, key_type, duration_days FROM `{$table}`
            WHERE assigned_user_id = ? AND {$status} = 0
            ORDER BY id ASC
            LIMIT 1");
        $assignedStmt->execute([(int)$user['id']]);
        $assignedKey = $assignedStmt->fetch();
        if ($assignedKey) {
            $claim = $pdo->prepare("UPDATE `{$table}` SET {$status} = 1, {$redeemedBy} = ? WHERE id = ? AND {$status} = 0");
            $claim->execute([(int)$user['id'], (int)$assignedKey['id']]);
            if ($claim->rowCount() > 0) {
                $new_tier = (($assignedKey['key_type'] ?? 'basic') === 'premium') ? 'premium' : 'basic';
                $duration_days = max(1, (int)($assignedKey['duration_days'] ?? 30));
                $expires_at = date('Y-m-d H:i:s', time() + ($duration_days * 86400));
                $profile_update = $pdo->prepare("UPDATE users SET account_type = ?, account_expires_at = ? WHERE id = ?");
                $profile_update->execute([$new_tier, $expires_at, $user['id']]);
                $success = "Assigned key activated automatically.";
            }
        }
    }
}

if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    if (!csrf_validate_request()) {
        $error = "Invalid request token. Please refresh and try again.";
    } else {
    $action = $_POST['action'] ?? '';

    if ($action === 'redeem_key') {
        $redeem_key = strtoupper(trim($_POST['license_key'] ?? ''));
        $redeem_key = preg_replace('/\s+/', '', $redeem_key);
        if ($redeem_key === '') {
            $error = "Enter a license key to redeem.";
        } elseif (!$schema) {
            $error = "License table schema not found.";
        } else {
            $table = $schema['table'];
            $status = $schema['status_col'];
            $redeemedBy = $schema['redeemed_by_col'];
            $stmt = $pdo->prepare("SELECT id, {$status} AS key_status, assigned_user_id, key_type, duration_days FROM `{$table}` WHERE license_key = ?");
            $stmt->execute([$redeem_key]);
            $key = $stmt->fetch();
            if (!$key) {
                $error = "Invalid license key.";
            } elseif ((int)$key['key_status'] === 1) {
                $error = "License key has already been used.";
            } elseif (!empty($key['assigned_user_id']) && (int)$key['assigned_user_id'] !== (int)$user['id']) {
                $error = "This key is assigned to another user.";
            } else {
                if ($redeemedBy !== null) {
                    $stmt = $pdo->prepare("UPDATE `{$table}` SET {$status} = 1, {$redeemedBy} = ? WHERE id = ? AND {$status} = 0");
                    $stmt->execute([$user['id'], $key['id']]);
                } else {
                    $stmt = $pdo->prepare("UPDATE `{$table}` SET {$status} = 1 WHERE id = ? AND {$status} = 0");
                    $stmt->execute([$key['id']]);
                }
                if ($stmt->rowCount() === 0) {
                    $error = "License key has already been used.";
                } else {
                    $new_tier = (($key['key_type'] ?? 'basic') === 'premium') ? 'premium' : 'basic';
                    $duration_days = max(1, (int)($key['duration_days'] ?? 30));
                    $expires_at = date('Y-m-d H:i:s', time() + ($duration_days * 86400));
                    $profile_update = $pdo->prepare("UPDATE users SET account_type = ?, account_expires_at = ? WHERE id = ?");
                    $profile_update->execute([$new_tier, $expires_at, $user['id']]);
                    $success = "Key redeemed successfully.";
                }
            }
        }
    } elseif ($action === 'submit_suggestion') {
        $text = trim($_POST['suggestion'] ?? '');
        if (strlen($text) < 10) {
            $error = "Suggestion must be at least 10 characters.";
        } else {
            $stmt = $pdo->prepare("INSERT INTO suggestions (user_id, suggestion, status) VALUES (?, ?, 'pending')");
            $stmt->execute([$user['id'], $text]);
            $success = "Suggestion submitted.";
        }
    } elseif ($action === 'submit_media') {
        $url = trim($_POST['media_url'] ?? '');
        $desc = trim($_POST['media_description'] ?? '');
        if (!filter_var($url, FILTER_VALIDATE_URL)) {
            $error = "Media URL is invalid.";
        } elseif (strlen($desc) < 5) {
            $error = "Media description is too short.";
        } else {
            $stmt = $pdo->prepare("INSERT INTO media_submissions (user_id, media_url, description, status) VALUES (?, ?, ?, 'pending')");
            $stmt->execute([$user['id'], $url, $desc]);
            $success = "Media application submitted.";
        }
    } elseif ($action === 'link_minecraft_uuid') {
        $raw_mc = trim($_POST['minecraft_uuid'] ?? '');
        $norm = normalize_minecraft_uuid_string($raw_mc);
        if ($norm === null) {
            $error = "Enter a valid Minecraft UUID (with or without dashes).";
        } else {
            $currentNorm = normalize_minecraft_uuid_string((string)($user['minecraft_uuid'] ?? ''));
            if ($currentNorm !== null && $currentNorm !== $norm) {
                $error = "Your account already has a different Minecraft profile linked. Contact support to change it.";
            } else {
                $dup = $pdo->prepare("SELECT id FROM users WHERE minecraft_uuid = ? AND id <> ? LIMIT 1");
                $dup->execute([$norm, (int)$user['id']]);
                if ($dup->fetch()) {
                    $error = "That Minecraft account is already linked to another user.";
                } else {
                    $pdo->prepare("UPDATE users SET minecraft_uuid = ? WHERE id = ?")->execute([$norm, (int)$user['id']]);
                    $success = "Minecraft profile linked. The mod can authenticate automatically on linked PCs.";
                    $stmt = $pdo->prepare("SELECT * FROM users WHERE id = ?");
                    $stmt->execute([$_SESSION['user_id']]);
                    $user = $stmt->fetch();
                }
            }
        }
    } elseif ($action === 'request_hwid_reset') {
        $tier = get_user_license_tier($pdo, (int)$user['id']);
        $reason = trim($_POST['hwid_reason'] ?? '');
        if ($tier !== 'premium') {
            $error = "HWID reset is available only for premium users.";
        } elseif (strlen($reason) < 8) {
            $error = "Please provide a short reason (min 8 chars).";
        } else {
            $stmt = $pdo->prepare("INSERT INTO hwid_resets (user_id, reason) VALUES (?, ?)");
            $stmt->execute([$user['id'], $reason]);
            $success = "HWID reset request sent to admins.";
        }
    }
    }
}

$tier = get_user_license_tier($pdo, (int)$user['id']);
$lastClientSession = null;
try {
    $csStmt = $pdo->prepare("SELECT created_at, updated_at, expires_at,
        CASE WHEN hwid_hash IS NULL OR hwid_hash = '' THEN 0 ELSE 1 END AS has_hwid
        FROM client_sessions WHERE user_name = ? ORDER BY id DESC LIMIT 1");
    $csStmt->execute([(string)$user['username']]);
    $lastClientSession = $csStmt->fetch();
} catch (PDOException $e) {
    $lastClientSession = null;
}
$marketplace = $pdo->query("SELECT * FROM marketplace_configs ORDER BY created_at DESC LIMIT 20")->fetchAll();
$changelog = $pdo->query("SELECT * FROM changelog_entries ORDER BY created_at DESC LIMIT 20")->fetchAll();
$mySuggestions = $pdo->prepare("SELECT * FROM suggestions WHERE user_id = ? ORDER BY created_at DESC LIMIT 10");
$mySuggestions->execute([$user['id']]);
$mySuggestions = $mySuggestions->fetchAll();
$myMedia = $pdo->prepare("SELECT * FROM media_submissions WHERE user_id = ? ORDER BY created_at DESC LIMIT 10");
$myMedia->execute([$user['id']]);
$myMedia = $myMedia->fetchAll();
$myHwid = $pdo->prepare("SELECT * FROM hwid_resets WHERE user_id = ? ORDER BY created_at DESC LIMIT 10");
$myHwid->execute([$user['id']]);
$myHwid = $myHwid->fetchAll();
$machineProfile = find_server_auth_whitelist_entry_by_user($pdo, (string)$user['username']);
$machineOsValue = (string)($machineProfile['os_name'] ?? '');

// Load HWID bindings for the auth section.
$hwidBindings = [];
try {
    require_once __DIR__ . '/includes/hwid_store.php';
    ensure_hwid_bindings_table($pdo);
    $hwidBindStmt = $pdo->prepare("SELECT hwid_preview, first_seen_at, last_seen_at FROM user_hwid_bindings WHERE user_id = ? ORDER BY id ASC");
    $hwidBindStmt->execute([(int)$user['id']]);
    $hwidBindings = $hwidBindStmt->fetchAll();
} catch (PDOException $e) {
    $hwidBindings = [];
}
$hwidSlotLimit = hwid_limit_for_username((string)$user['username']);

// Get user's license key and PC binding info
$userKey = null;
if ($schema) {
    $table = $schema['table'];
    $redeemedBy = $schema['redeemed_by_col'];
    if ($redeemedBy !== null) {
        // Build query based on available columns
        $selectCols = $hasHwidColumn ? 'license_key, hwid_hash' : 'license_key';
        $keyStmt = $pdo->prepare("SELECT {$selectCols} FROM `{$table}` WHERE {$redeemedBy} = ? ORDER BY id DESC LIMIT 1");
        $keyStmt->execute([$user['id']]);
        $userKey = $keyStmt->fetch();
    }
}

render_header("Dashboard - Varcity+");
render_nav();
?>
<div class="gc-container" style="padding-top: 2.2rem; padding-bottom: 2.5rem;">
    <?php if (isset($_GET['checkout']) && $_GET['checkout'] === 'success'): ?>
        <div class="alert alert-success">Payment completed successfully. Your plan should be active and your license key is ready below.</div>
    <?php endif; ?>
    <div class="glass-card" style="padding:1.2rem 1.25rem; margin-bottom:1rem;">
        <span class="gc-brand-chip">varcity+</span>
        <h2 style="margin-top:0.6rem;">Welcome, <?= htmlspecialchars($user['username']) ?></h2>
        <p class="small-muted">
            Role: <?= htmlspecialchars($user['role'] ?? 'user') ?> |
            License tier: <?= htmlspecialchars($tier) ?>
            <?php if (!empty($user['account_expires_at']) && strtotime((string)$user['account_expires_at']) > time()): ?>
                | Expires: <?= htmlspecialchars($user['account_expires_at']) ?>
            <?php endif; ?>
        </p>
        <?php if ($lastClientSession): ?>
            <p class="small-muted" style="margin-top:0.5rem;">
                Last mod login: <?= htmlspecialchars((string)($lastClientSession['updated_at'] ?? $lastClientSession['created_at'] ?? '')) ?>
                <?php if (!empty($lastClientSession['expires_at']) && (int)$lastClientSession['expires_at'] > time()): ?>
                    · Session active until <?= htmlspecialchars(date('Y-m-d H:i', (int)$lastClientSession['expires_at'])) ?>
                <?php endif; ?>
                <?php if (!empty($lastClientSession['has_hwid'])): ?>
                    · HWID recorded for support
                <?php endif; ?>
            </p>
        <?php else: ?>
            <p class="small-muted" style="margin-top:0.5rem;">No mod client session yet — sign in from the client with this username after redeeming a key.</p>
        <?php endif; ?>
    </div>

    <?php if ($userKey): ?>
    <div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(280px, 1fr)); gap: 1rem; margin-bottom: 1rem;">
        <div class="glass-card" style="padding:1.2rem; display: flex; align-items: center; gap: 1rem;">
            <div style="font-size: 2.5rem;">🎮</div>
            <div>
                <h3 style="margin:0; font-size: 1rem;">Your License</h3>
                <p style="margin:0.3rem 0 0; font-size: 0.9rem; font-family: monospace; letter-spacing: 1px;" class="small-muted">
                    <?= htmlspecialchars($userKey['license_key']) ?>
                </p>
                <p style="margin:0.5rem 0 0; font-size: 0.75rem; color: var(--text-muted);">
                    Save this to: <code style="color: var(--primary);">%APPDATA%/varcity/license.key</code>
                </p>
            </div>
        </div>
    </div>
    <?php endif; ?>

    <?php if ($error): ?><div class="alert alert-error"><?= htmlspecialchars($error) ?></div><?php endif; ?>
    <?php if ($success): ?><div class="alert alert-success"><?= htmlspecialchars($success) ?></div><?php endif; ?>

    <div class="gc-grid-3" style="margin-bottom:1rem;">
        <a href="dashboard.php" class="btn btn-solid" style="text-align:center;">Overview</a>
        <a href="downloads.php" class="btn btn-solid" style="text-align:center;">Downloads</a>
        <a href="settings.php" class="btn btn-solid" style="text-align:center;">Settings</a>
    </div>

    <details class="dropdown-panel" open>
        <summary>Customer Hub (All Sections)</summary>
        <div class="dropdown-body">
            <div class="hub-wrap">
                <div class="hub-title"><h3>Redeem License Key</h3><span class="hub-chip">Account</span></div>
                <form method="POST">
                    <?= csrf_input() ?>
                    <input type="hidden" name="action" value="redeem_key">
                    <div class="form-group">
                        <label>License Key</label>
                        <input type="text" name="license_key" class="form-control" placeholder="XXXX-XXXX-XXXX-XXXX" required>
                    </div>
                    <button class="btn gc-btn-primary" type="submit">Redeem</button>
                </form>
            </div>

            <hr class="hub-divider">
            <div class="hub-wrap">
                <div class="hub-title"><h3>Authentication</h3><span class="hub-chip">Session</span></div>
                <?php if (count($hwidBindings) === 0): ?>
                    <p class="small-muted">
                        No PC locked yet. Your account will lock to your machine automatically on first login from the mod.
                    </p>
                <?php else: ?>
                    <p class="small-muted" style="margin-bottom:0.5rem;">
                        Account locked to <?= count($hwidBindings) ?>/<?= $hwidSlotLimit ?> machine(s). Only your registered PC(s) can log in.
                    </p>
                    <div class="table-responsive">
                        <table>
                            <thead><tr><th>Machine</th><th>First Seen</th><th>Last Seen</th></tr></thead>
                            <tbody>
                            <?php foreach ($hwidBindings as $i => $b): ?>
                                <tr>
                                    <td style="font-family:monospace;font-size:0.85rem;">PC #<?= $i + 1 ?></td>
                                    <td class="small-muted"><?= htmlspecialchars((string)($b['first_seen_at'] ?? '')) ?></td>
                                    <td class="small-muted"><?= htmlspecialchars((string)($b['last_seen_at'] ?? '')) ?></td>
                                </tr>
                            <?php endforeach; ?>
                            </tbody>
                        </table>
                    </div>
                <?php endif; ?>
            </div>

            <hr class="hub-divider">
            <div class="hub-wrap">
                <div class="hub-title"><h3>Config Marketplace</h3><span class="hub-chip">Library</span></div>
                <?php if (!$marketplace): ?>
                    <p class="small-muted">No configs published yet.</p>
                <?php endif; ?>
                <?php foreach ($marketplace as $item): ?>
                    <div class="glass-card" style="padding:1.2rem; margin-bottom:0.8rem;">
                        <h3><?= htmlspecialchars($item['title']) ?></h3>
                        <p class="small-muted"><?= htmlspecialchars($item['description']) ?></p>
                        <p class="small-muted">Tier: <?= htmlspecialchars($item['tier']) ?></p>
                        <a class="btn" href="<?= htmlspecialchars($item['download_url']) ?>" target="_blank" rel="noopener noreferrer">Open Config</a>
                    </div>
                <?php endforeach; ?>
            </div>

            <hr class="hub-divider">
            <div class="hub-wrap">
                <div class="hub-title"><h3>Changelog</h3><span class="hub-chip">Updates</span></div>
                <?php if (!$changelog): ?><p class="small-muted">No changelog entries yet.</p><?php endif; ?>
                <?php foreach ($changelog as $entry): ?>
                    <div class="glass-card" style="padding:1.2rem; margin-bottom:0.8rem;">
                        <h3><?= htmlspecialchars($entry['title']) ?></h3>
                        <p class="small-muted" style="white-space: pre-wrap;"><?= htmlspecialchars($entry['body']) ?></p>
                    </div>
                <?php endforeach; ?>
            </div>

            <hr class="hub-divider">
            <div class="hub-wrap">
                <div class="hub-title"><h3>Media Apply</h3><span class="hub-chip">Community</span></div>
                <form method="POST">
                    <?= csrf_input() ?>
                    <input type="hidden" name="action" value="submit_media">
                    <div class="form-group">
                        <label>Media Link</label>
                        <input type="url" name="media_url" class="form-control" placeholder="https://..." required>
                    </div>
                    <div class="form-group">
                        <label>Description</label>
                        <textarea name="media_description" class="form-control" rows="3" required></textarea>
                    </div>
                    <button class="btn gc-btn-primary" type="submit">Submit Media</button>
                </form>
                <p class="small-muted mt-1">Your recent submissions:</p>
                <?php if (!$myMedia): ?>
                    <div class="empty-muted">No media submissions yet.</div>
                <?php else: ?>
                    <div class="status-list">
                        <?php foreach ($myMedia as $m): ?>
                            <?php $mediaStatus = normalize_review_status($m['status'] ?? 'pending'); ?>
                            <div class="status-item">
                                <span class="badge <?= $mediaStatus === 'accepted' ? 'badge-success' : ($mediaStatus === 'rejected' ? 'badge-danger' : 'badge-warning') ?>"><?= htmlspecialchars(strtoupper($mediaStatus)) ?></span>
                                <span class="meta"><?= htmlspecialchars($m['media_url']) ?></span>
                                <?php if (!empty($m['admin_note'])): ?><span class="note">Admin: <?= htmlspecialchars($m['admin_note']) ?></span><?php endif; ?>
                            </div>
                        <?php endforeach; ?>
                    </div>
                <?php endif; ?>
            </div>

            <hr class="hub-divider">
            <div class="hub-wrap">
                <div class="hub-title"><h3>Suggestions</h3><span class="hub-chip">Feedback</span></div>
                <form method="POST">
                    <?= csrf_input() ?>
                    <input type="hidden" name="action" value="submit_suggestion">
                    <div class="form-group">
                        <label>Suggestion</label>
                        <textarea name="suggestion" class="form-control" rows="3" required></textarea>
                    </div>
                    <button class="btn gc-btn-primary" type="submit">Send Suggestion</button>
                </form>
                <p class="small-muted mt-1">Your recent suggestions:</p>
                <?php if (!$mySuggestions): ?>
                    <div class="empty-muted">No suggestions sent yet.</div>
                <?php else: ?>
                    <div class="status-list">
                        <?php foreach ($mySuggestions as $s): ?>
                            <?php $suggestionStatus = normalize_review_status($s['status'] ?? 'pending'); ?>
                            <div class="status-item">
                                <span class="badge <?= $suggestionStatus === 'accepted' ? 'badge-success' : ($suggestionStatus === 'rejected' ? 'badge-danger' : 'badge-warning') ?>"><?= htmlspecialchars(strtoupper($suggestionStatus)) ?></span>
                                <span class="meta"><?= htmlspecialchars(substr($s['suggestion'], 0, 90)) ?></span>
                                <?php if (!empty($s['admin_note'])): ?><span class="note">Admin: <?= htmlspecialchars($s['admin_note']) ?></span><?php endif; ?>
                            </div>
                        <?php endforeach; ?>
                    </div>
                <?php endif; ?>
            </div>

            <hr class="hub-divider">
            <div class="hub-wrap">
                <div class="hub-title"><h3>HWID Reset (Premium Only)</h3><span class="hub-chip">Premium</span></div>
                <?php if ($tier !== 'premium'): ?>
                    <div class="alert alert-error">This section is premium only. Redeem a premium key first.</div>
                <?php else: ?>
                    <form method="POST">
                        <?= csrf_input() ?>
                        <input type="hidden" name="action" value="request_hwid_reset">
                        <div class="form-group">
                            <label>Reason</label>
                            <textarea name="hwid_reason" class="form-control" rows="3" required></textarea>
                        </div>
                        <button class="btn gc-btn-primary" type="submit">Request HWID Reset</button>
                    </form>
                <?php endif; ?>
                <p class="small-muted mt-1">Your reset requests:</p>
                <?php if (!$myHwid): ?>
                    <div class="empty-muted">No HWID reset requests yet.</div>
                <?php else: ?>
                    <div class="status-list">
                        <?php foreach ($myHwid as $r): ?>
                            <div class="status-item">
                                <span class="badge badge-warning"><?= htmlspecialchars(strtoupper((string)$r['status'])) ?></span>
                                <span class="meta"><?= htmlspecialchars(substr($r['reason'], 0, 90)) ?></span>
                            </div>
                        <?php endforeach; ?>
                    </div>
                <?php endif; ?>
            </div>
        </div>
    </details>
</div>
<?php render_footer(); ?>
