<?php
require_once '../includes/db.php';
require_once '../includes/auth.php';
require_once '../includes/layout.php';
require_once '../includes/key_store.php';

check_admin();

$users_count = $pdo->query("SELECT COUNT(*) FROM users")->fetchColumn();
$key_schema = detect_key_schema($pdo);
$stats = key_stats($pdo, $key_schema);
$keys_total = $stats['total'];
$keys_used = $stats['used'];

render_header("Admin Dashboard - Varcity+");
render_nav();
?>
<div class="main-container">
    <div class="sidebar">
        <a href="index.php" class="active">
            <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" style="margin-right: 10px;"><rect x="3" y="3" width="7" height="7"></rect><rect x="14" y="3" width="7" height="7"></rect><rect x="14" y="14" width="7" height="7"></rect><rect x="3" y="14" width="7" height="7"></rect></svg>
            Admin Home
        </a>
        <a href="users.php">
            <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" style="margin-right: 10px;"><path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"></path><circle cx="9" cy="7" r="4"></circle><path d="M23 21v-2a4 4 0 0 0-3-3.87"></path><path d="M16 3.13a4 4 0 0 1 0 7.75"></path></svg>
            Manage Users
        </a>
        <a href="keys.php">
            <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" style="margin-right: 10px;"><path d="M21 2l-2 2m-7.61 7.61a5.5 5.5 0 1 1-7.778 7.778 5.5 5.5 0 0 1 7.777-7.777zm0 0L15.5 7.5m0 0l3 3L22 7l-3-3m-3.5 3.5L19 4"></path></svg>
            Manage Keys
        </a>
        <a href="settings.php">Build Settings</a>
        <a href="enforcement.php">Enforcement</a>
        <a href="community.php">Community</a>
    </div>
    <div class="content">
        <div class="content-inner">
        <div style="margin-bottom: 2.5rem;">
            <h2>Admin Control Panel</h2>
            <p style="color: var(--text-muted); font-size: 1.1rem;">Manage your SaaS platform.</p>
        </div>
        
        <div class="stats-grid">
            <div class="glass-card stat-card">
                <h3 style="color: var(--text-muted); font-size: 1rem; text-transform: uppercase;">Total Users</h3>
                <div class="stat-value"><?= $users_count ?></div>
            </div>
            <div class="glass-card stat-card">
                <h3 style="color: var(--text-muted); font-size: 1rem; text-transform: uppercase;">Keys Used</h3>
                <div class="stat-value"><?= $keys_used ?> <span style="font-size:1.5rem; color:var(--text-muted);">/ <?= $keys_total ?></span></div>
            </div>
        </div>

        <div class="glass-card" style="margin-top:1rem; padding:1.4rem;">
            <h3 style="margin-bottom:0.4rem;">Server Auth Instruction Hub</h3>
            <p class="small-muted" style="margin-bottom:0.9rem;">Use this flow so website data and mod auth stay synced.</p>
            <div class="admin-grid-two">
                <div class="hub-wrap" style="margin:0;">
                    <div class="hub-title"><h3 style="font-size:1rem;">1) User sends identifiers</h3><span class="hub-chip">Client</span></div>
                    <p class="small-muted">Collect 3 values from the user machine: <code>os</code>, <code>hwid</code>, <code>cpu_id</code>.</p>
                    <div class="small-muted" style="margin-top:0.5rem;"><strong>Windows (PowerShell)</strong><br><code>(Get-CimInstance Win32_OperatingSystem).Caption</code><br><code>(Get-ItemProperty HKLM:\SOFTWARE\Microsoft\Cryptography).MachineGuid</code><br><code>(Get-CimInstance Win32_Processor).ProcessorId</code></div>
                </div>
                <div class="hub-wrap" style="margin:0;">
                    <div class="hub-title"><h3 style="font-size:1rem;">2) Add whitelist entry</h3><span class="hub-chip">Admin</span></div>
                    <p class="small-muted">Go to <a href="users.php">Manage Users</a> → <strong>Server Auth Whitelist</strong>.</p>
                    <p class="small-muted">Fill <code>USER</code>, optional <code>ID</code>, and the 3 machine values, then save.</p>
                </div>
                <div class="hub-wrap" style="margin:0;">
                    <div class="hub-title"><h3 style="font-size:1rem;">3) Mod request format</h3><span class="hub-chip">API</span></div>
                    <p class="small-muted">POST JSON to <code>/api/license-authenticate.php</code>:</p>
                    <pre class="small-muted" style="white-space:pre-wrap; margin:0;"><code>{
  "os": "Windows 10",
  "hwid": "MACHINE_GUID",
  "cpu_id": "BFEBFBFF000906EA",
  "nonce": "optional-uuid"
}</code></pre>
                </div>
                <div class="hub-wrap" style="margin:0;">
                    <div class="hub-title"><h3 style="font-size:1rem;">4) Expected response</h3><span class="hub-chip">Result</span></div>
                    <pre class="small-muted" style="white-space:pre-wrap; margin:0;"><code>{
  "status": "success",
  "user": "NAME",
  "id": "RANDOMID",
  "strings": ["On Left Click","Hit Through Walls","emSize","lineHeight","underlineY","varcity"],
  "nonce": "...",
  "sig": "..."
}</code></pre>
                </div>
            </div>
        </div>
        </div>
    </div>
</div>
<?php render_footer(); ?>
