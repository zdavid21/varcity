<?php
require_once 'includes/db.php';
require_once 'includes/auth.php';
require_once 'includes/layout.php';
require_once 'includes/app_settings.php';
require_once 'includes/key_store.php';

check_auth();
$has_access = user_can_download_mod($pdo, (int)$_SESSION['user_id']);
$download_url = trim(get_setting($pdo, 'customer_download_url', ''));
$release_notes = trim(get_setting($pdo, 'customer_release_notes', ''));
$active_license = get_user_active_license_key($pdo, (int)$_SESSION['user_id']);

render_header("Downloads - Varcity+");
render_nav();
?>
<div class="gc-container" style="padding-top: 2.2rem; padding-bottom: 2.5rem;">
    <div class="gc-grid-3" style="margin-bottom:1rem;">
        <a href="dashboard.php" class="btn btn-solid" style="text-align:center;">Overview</a>
        <a href="downloads.php" class="btn btn-solid" style="text-align:center;">Downloads</a>
        <a href="settings.php" class="btn btn-solid" style="text-align:center;">Settings</a>
    </div>

    <div class="glass-card">
                <h2>Customer Downloads</h2>
                <p class="lead-text">Latest private release link configured by administrators.</p>

                <?php if (!$has_access): ?>
                    <div class="alert alert-error">You need an active redeemed key (or active paid access) before downloading.</div>
                    <a class="btn" href="dashboard.php">Go to Dashboard to Redeem Key</a>
                <?php elseif ($download_url !== ''): ?>
                    <a class="btn btn-solid" href="<?= htmlspecialchars($download_url) ?>" target="_blank" rel="noopener noreferrer">Open Latest Download</a>
                <?php else: ?>
                    <div class="alert alert-error">No download link configured yet. Please contact an admin.</div>
                <?php endif; ?>

                <?php if ($has_access && $active_license): ?>
                    <div class="mt-2">
                        <h3>Client Auth Setup</h3>
                        <p style="color: var(--text-muted); margin-top: 0.5rem;">Put this key into <code>config/skate-license.txt</code> (one line only):</p>
                        <div style="display:flex; gap:0.6rem; align-items:center; flex-wrap:wrap; margin-top: 0.7rem;">
                            <code id="license-key-value" style="padding:0.45rem 0.6rem; background: rgba(0,0,0,0.25); border-radius: 6px;"><?= htmlspecialchars($active_license) ?></code>
                            <button class="btn" type="button" onclick="navigator.clipboard.writeText(document.getElementById('license-key-value').textContent); this.textContent='Copied'; setTimeout(() => this.textContent='Copy key', 1500);">Copy key</button>
                        </div>
                        <p style="color: var(--text-muted); margin-top: 0.8rem; font-size:0.92rem;">Your first successful launch binds this key to your HWID automatically.</p>
                    </div>
                <?php endif; ?>


                <?php if ($release_notes !== ''): ?>
                    <div class="mt-2">
                        <h3>Release Notes</h3>
                        <p style="color: var(--text-muted); margin-top: 0.8rem; white-space: pre-wrap;"><?= htmlspecialchars($release_notes) ?></p>
                    </div>
                <?php endif; ?>
    </div>
</div>
<?php render_footer(); ?>
