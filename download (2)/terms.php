<?php
require_once 'includes/db.php';
require_once 'includes/auth.php';
require_once 'includes/layout.php';

render_header("Terms of Service - Varcity+");
render_nav();
?>
<section class="gc-section">
    <div class="gc-container" style="max-width: 900px;">
        <div class="gc-section-title">
            <h1>Terms of Service</h1>
            <p>Last updated: March 1, 2026</p>
        </div>
        <div class="glass-card" style="padding:1.4rem 1.5rem;">
            <p>By purchasing or using Varcity+, you agree to the following terms. If you do not agree, do not buy or use the product.</p>

            <h3>1. License</h3>
            <p>Your purchase grants you a personal, non-transferable license to use Varcity+ for the duration of your subscription (30 days, 90 days, or lifetime). You are licensed for one account. You may not share, resell, redistribute, or sublicense your access to anyone else.</p>

            <h3>2. Acceptable Use</h3>
            <p>You agree not to:</p>
            <ul class="gc-list">
                <li>Share your loader or account access with others</li>
                <li>Attempt to reverse-engineer, decompile, dump, crack, or extract the software</li>
                <li>Redistribute any part of the software in any form</li>
                <li>Resell or transfer your subscription to another person</li>
                <li>Use the product to disrupt, harass, or defraud others beyond normal gameplay use</li>
                <li>Publicly disclose vulnerabilities, bypasses, or internal details of the software</li>
            </ul>

            <h3>3. Account Responsibility</h3>
            <p>You are responsible for keeping your account secure. If your key or account is compromised due to your own actions (sharing, leaking, etc.), we are not obligated to replace it.</p>

            <h3>4. Availability</h3>
            <p>Varcity+ is provided as-is. We do not guarantee 100% uptime, undetectability, or compatibility with every system or game update. Game updates, anti-cheat changes, or third-party actions may temporarily or permanently affect functionality. We will do our best to maintain and update the software but make no guarantees on timelines.</p>

            <h3>5. Termination</h3>
            <p>We reserve the right to terminate your license at any time if you violate these terms. This includes but is not limited to leaking, cracking, chargebacking, or sharing access. No refund will be issued in cases of termination for violations.</p>

            <h3>6. Liability</h3>
            <p>Varcity+ is third-party software used at your own risk. We are not responsible for any bans, suspensions, or other consequences resulting from the use of this software. You accept full responsibility for how you use it.</p>

            <h3>7. Changes</h3>
            <p>We may update these terms at any time. Continued use of the product after changes means you accept the updated terms.</p>

            <p>For questions, reach out on <a href="https://discord.gg/C3UuS4tb5W" target="_blank" rel="noopener noreferrer">Discord</a>.</p>
        </div>
    </div>
</section>
<?php render_footer(); ?>
