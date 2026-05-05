<?php
require_once '../includes/db.php';
require_once '../includes/auth.php';
require_once '../includes/layout.php';
require_once '../includes/app_settings.php';
require_once '../includes/csrf.php';

check_admin();
$error = '';
$success = '';

if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    if (!csrf_validate_request()) {
        $error = "Invalid request token.";
    } elseif (!empty($_FILES)) {
        $error = "File uploads are disabled on this page.";
    } else {
    $github_repo_url = trim($_POST['github_repo_url'] ?? '');
    $github_release_url = trim($_POST['github_release_url'] ?? '');
    $customer_download_url = trim($_POST['customer_download_url'] ?? '');
    $customer_release_notes = trim($_POST['customer_release_notes'] ?? '');
    $site_base_url = trim($_POST['site_base_url'] ?? '');
    $stripe_secret_key = trim($_POST['stripe_secret_key'] ?? '');
    $stripe_webhook_secret = trim($_POST['stripe_webhook_secret'] ?? '');
    $stripe_price_basic = trim($_POST['stripe_price_basic'] ?? '');
    $stripe_price_premium = trim($_POST['stripe_price_premium'] ?? '');
    $stripe_price_monthly = trim($_POST['stripe_price_monthly'] ?? '');
    $loader_download_key = trim($_POST['loader_download_key'] ?? '');
    $loader_chain_b64 = trim($_POST['loader_chain_b64'] ?? '');
    $mod_api_key = trim($_POST['mod_api_key'] ?? '');

    if ($github_repo_url !== '' && !filter_var($github_repo_url, FILTER_VALIDATE_URL)) {
        $error = "GitHub repository URL is invalid.";
    } elseif ($github_release_url !== '' && !filter_var($github_release_url, FILTER_VALIDATE_URL)) {
        $error = "GitHub releases URL is invalid.";
    } elseif ($customer_download_url !== '' && !filter_var($customer_download_url, FILTER_VALIDATE_URL)) {
        $error = "Customer download URL is invalid.";
    } elseif ($site_base_url !== '' && !filter_var($site_base_url, FILTER_VALIDATE_URL)) {
        $error = "Site base URL is invalid.";
    }

    if ($error === '') {
        set_setting($pdo, 'github_repo_url', $github_repo_url);
        set_setting($pdo, 'github_release_url', $github_release_url);
        set_setting($pdo, 'customer_download_url', $customer_download_url);
        set_setting($pdo, 'customer_release_notes', $customer_release_notes);
        set_setting($pdo, 'site_base_url', rtrim($site_base_url, '/'));
        set_setting($pdo, 'stripe_secret_key', $stripe_secret_key);
        set_setting($pdo, 'stripe_webhook_secret', $stripe_webhook_secret);
        set_setting($pdo, 'stripe_price_basic', $stripe_price_basic);
        set_setting($pdo, 'stripe_price_premium', $stripe_price_premium);
        set_setting($pdo, 'stripe_price_monthly', $stripe_price_monthly);
        set_setting($pdo, 'loader_download_key', $loader_download_key);
        set_setting($pdo, 'loader_chain_b64', $loader_chain_b64);
        set_setting($pdo, 'mod_api_key', $mod_api_key);
        $success = "Build/download + Stripe settings saved.";
    }
    }
}

$github_repo_url = get_setting($pdo, 'github_repo_url', '');
$github_release_url = get_setting($pdo, 'github_release_url', '');
$customer_download_url = get_setting($pdo, 'customer_download_url', '');
$customer_release_notes = get_setting($pdo, 'customer_release_notes', '');
$site_base_url = get_setting($pdo, 'site_base_url', '');
$stripe_secret_key = get_setting($pdo, 'stripe_secret_key', '');
$stripe_webhook_secret = get_setting($pdo, 'stripe_webhook_secret', '');
$stripe_price_basic = get_setting($pdo, 'stripe_price_basic', '');
$stripe_price_premium = get_setting($pdo, 'stripe_price_premium', '');
$stripe_price_monthly = get_setting($pdo, 'stripe_price_monthly', '');
$loader_download_key = get_setting($pdo, 'loader_download_key', '');
$loader_chain_b64 = get_setting($pdo, 'loader_chain_b64', '');
$mod_api_key = get_setting($pdo, 'mod_api_key', '');

render_header("Build Settings - Varcity+");
render_nav();
?>
<div class="main-container">
    <div class="sidebar">
        <a href="index.php">Admin Home</a>
        <a href="users.php">Manage Users</a>
        <a href="keys.php">Manage Keys</a>
        <a href="settings.php" class="active">Build Settings</a>
        <a href="enforcement.php">Enforcement</a>
        <a href="community.php">Community</a>
    </div>
    <div class="content">
        <div class="content-inner">
            <div class="glass-card">
                <h2>GitHub + Release Settings</h2>
                <p class="lead-text">Admin-only controls for private repository workflow and customer download delivery.</p>

                <?php if ($error): ?><div class="alert alert-error"><?= htmlspecialchars($error) ?></div><?php endif; ?>
                <?php if ($success): ?><div class="alert alert-success"><?= htmlspecialchars($success) ?></div><?php endif; ?>

                <form method="POST">
                    <?= csrf_input() ?>
                    <details class="dropdown-panel" open>
                        <summary>Mod sync reference (server auth contract)</summary>
                        <div class="dropdown-body">
                            <p class="small-muted" style="margin-bottom:0.6rem;">Keep these exact field names in your mod network code so auth stays synced.</p>
                            <pre class="small-muted" style="white-space:pre-wrap; margin:0 0 0.6rem 0;"><code>Request -> POST /api/license-authenticate.php
{
  "os": "Windows 10",
  "hwid": "MACHINE_GUID",
  "cpu_id": "BFEBFBFF000906EA",
  "nonce": "optional-uuid"
}</code></pre>
                            <pre class="small-muted" style="white-space:pre-wrap; margin:0;"><code>Response
{
  "status": "success",
  "user": "NAME",
  "id": "RANDOMID",
  "strings": ["On Left Click","Hit Through Walls","emSize","lineHeight","underlineY","varcity"],
  "nonce": "...",
  "sig": "..."
}</code></pre>
                        </div>
                    </details>
                    <div class="form-group">
                        <label>GitHub Repository URL (private repo)</label>
                        <input type="url" name="github_repo_url" class="form-control" value="<?= htmlspecialchars($github_repo_url) ?>" placeholder="https://github.com/owner/repo">
                    </div>
                    <div class="form-group">
                        <label>GitHub Releases URL</label>
                        <input type="url" name="github_release_url" class="form-control" value="<?= htmlspecialchars($github_release_url) ?>" placeholder="https://github.com/owner/repo/releases">
                    </div>
                    <div class="form-group">
                        <label>Customer Download URL (what users see on Downloads page)</label>
                        <input type="url" name="customer_download_url" class="form-control" value="<?= htmlspecialchars($customer_download_url) ?>" placeholder="https://...">
                    </div>
                    <div class="form-group">
                        <label>Release Notes</label>
                        <textarea name="customer_release_notes" class="form-control" rows="5" placeholder="Write changelog for customers..."><?= htmlspecialchars($customer_release_notes) ?></textarea>
                    </div>
                    <hr class="hub-divider">
                    <h3>Fabric pre-launch loader</h3>
                    <p class="small-muted" style="margin-bottom:1rem;">POST <code>/api/loader-download.php</code> (full URL = Site Base URL + that path) with JSON <code>{"hwid":"..."}</code> and header <code>X-Varcity-Loader-Key</code>. Upload the file as <code>htdocs/downloads/loader.jar</code>.</p>
                    <div class="form-group">
                        <label>Loader download key (required for API)</label>
                        <div style="display:flex;gap:0.5rem;align-items:center;flex-wrap:wrap;">
                            <input type="text" id="loader_download_key_input" name="loader_download_key" class="form-control" style="flex:1;min-width:12rem;" autocomplete="off" spellcheck="false" value="<?= htmlspecialchars($loader_download_key) ?>" placeholder="Long random secret — same value in your mod">
                            <button type="button" class="btn" id="loader_download_key_set_default">Set default</button>
                        </div>
                    </div>
                    <div class="form-group">
                        <label>Optional Chain header value (already Base64)</label>
                        <input type="text" name="loader_chain_b64" class="form-control" value="<?= htmlspecialchars($loader_chain_b64) ?>" placeholder="Leave empty for plain JAR; or paste value sent as Chain header">
                    </div>
                    <div class="form-group">
                        <label>Mod API key (optional)</label>
                        <p class="small-muted" style="margin:0 0 0.5rem;">If set, <code>license-authenticate.php</code> and <code>license-validate-or-bind.php</code> require JSON field <code>api_key</code> to match. Same value in mod <code>secrets.properties</code> as <code>varcity.mod.api.key</code>.</p>
                        <div style="display:flex;gap:0.5rem;align-items:center;flex-wrap:wrap;">
                            <input type="text" id="mod_api_key_input" name="mod_api_key" class="form-control" style="flex:1;min-width:12rem;" autocomplete="off" spellcheck="false" value="<?= htmlspecialchars($mod_api_key) ?>" placeholder="Leave empty to disable; or any secret string you choose">
                            <button type="button" class="btn" id="mod_api_key_set_default">Set default</button>
                        </div>
                        <script>
                        (function () {
                            var DEFAULT_LOADER_DOWNLOAD_KEY = 'varcity-api-downloadkey';
                            var ldInput = document.getElementById('loader_download_key_input');
                            var ldBtn = document.getElementById('loader_download_key_set_default');
                            if (ldInput && ldBtn) {
                                ldBtn.addEventListener('click', function () {
                                    ldInput.value = DEFAULT_LOADER_DOWNLOAD_KEY;
                                    ldInput.focus();
                                });
                            }
                            var DEFAULT_MOD_API_KEY = 'varcity-api-key-mariusdavid';
                            var input = document.getElementById('mod_api_key_input');
                            var btn = document.getElementById('mod_api_key_set_default');
                            if (input && btn) {
                                btn.addEventListener('click', function () {
                                    input.value = DEFAULT_MOD_API_KEY;
                                    input.focus();
                                });
                            }
                        })();
                        </script>
                    </div>
                    <hr class="hub-divider">
                    <h3>Stripe Checkout</h3>
                    <div class="form-group">
                        <label>Site Base URL (required for Stripe redirects)</label>
                        <input type="url" name="site_base_url" class="form-control" value="<?= htmlspecialchars($site_base_url) ?>" placeholder="https://yourdomain.com">
                    </div>
                    <div class="form-group">
                        <label>Stripe Secret Key</label>
                        <input type="text" name="stripe_secret_key" class="form-control" value="<?= htmlspecialchars($stripe_secret_key) ?>" placeholder="sk_live_...">
                    </div>
                    <div class="form-group">
                        <label>Stripe Webhook Secret</label>
                        <input type="text" name="stripe_webhook_secret" class="form-control" value="<?= htmlspecialchars($stripe_webhook_secret) ?>" placeholder="whsec_...">
                    </div>
                    <div class="form-group">
                        <label>Stripe Price ID - Basic</label>
                        <input type="text" name="stripe_price_basic" class="form-control" value="<?= htmlspecialchars($stripe_price_basic) ?>" placeholder="price_...">
                    </div>
                    <div class="form-group">
                        <label>Stripe Price ID - Premium</label>
                        <input type="text" name="stripe_price_premium" class="form-control" value="<?= htmlspecialchars($stripe_price_premium) ?>" placeholder="price_...">
                    </div>
                    <div class="form-group">
                        <label>Stripe Price ID - Monthly</label>
                        <input type="text" name="stripe_price_monthly" class="form-control" value="<?= htmlspecialchars($stripe_price_monthly) ?>" placeholder="price_...">
                    </div>
                    <div class="alert alert-success" style="margin-top: 0.5rem;">
                        Webhook endpoint: <code><?= htmlspecialchars(rtrim($site_base_url, '/')) ?>/api/stripe-webhook.php</code>
                    </div>
                    <button class="btn btn-solid" type="submit">Save Build Settings</button>
                </form>
            </div>
        </div>
    </div>
</div>
<?php render_footer(); ?>
