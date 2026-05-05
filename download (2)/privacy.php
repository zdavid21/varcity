<?php
require_once 'includes/db.php';
require_once 'includes/auth.php';
require_once 'includes/layout.php';

render_header("Privacy Policy - Varcity+");
render_nav();
?>
<section class="gc-section">
    <div class="gc-container" style="max-width: 900px;">
        <div class="gc-section-title">
            <h1>Privacy Policy</h1>
            <p>Last updated: March 1, 2026</p>
        </div>
        <div class="glass-card" style="padding:1.4rem 1.5rem;">
            <h3>What we collect</h3>
            <ul class="gc-list">
                <li><strong>Purchase information:</strong> Email address and payment details as processed by SellAuth and its payment providers. We do not directly store your payment card information.</li>
                <li><strong>License data:</strong> Your license key, subscription status, and session information.</li>
                <li><strong>Hardware identifiers:</strong> Your hardware ID (HWID) is collected through KeyAuth for license binding to prevent unauthorized sharing.</li>
                <li><strong>IP address:</strong> Your IP address may be logged by authentication systems when you authenticate or use the loader.</li>
                <li><strong>Discord information:</strong> If you join our Discord or link your account, your Discord username and ID may be associated with your license.</li>
            </ul>

            <h3>What we do not collect</h3>
            <ul class="gc-list">
                <li>We do not log your gameplay, keystrokes, screenshots, or personal files.</li>
                <li>We do not sell or share your personal information with third parties for marketing purposes.</li>
            </ul>

            <h3>How we use your data</h3>
            <ul class="gc-list">
                <li>To verify and manage your license/subscription</li>
                <li>To bind your license to your hardware and prevent sharing</li>
                <li>To provide customer support</li>
                <li>To detect and prevent abuse (cracking, leaking, chargebacks, account sharing)</li>
                <li>To enforce our Terms of Service</li>
            </ul>

            <h3>Changes</h3>
            <p>We may update this policy at any time. Continued use of the product means you accept the updated policy.</p>

            <p>For questions, reach out on <a href="https://discord.gg/C3UuS4tb5W" target="_blank" rel="noopener noreferrer">Discord</a>.</p>
        </div>
    </div>
</section>
<?php render_footer(); ?>
