<?php
require_once 'includes/db.php';
require_once 'includes/auth.php';
require_once 'includes/layout.php';

render_header("Refund Policy - Varcity+");
render_nav();
?>
<section class="gc-section">
    <div class="gc-container" style="max-width: 900px;">
        <div class="gc-section-title">
            <h1>Refund Policy</h1>
            <p>Last updated: March 1, 2026</p>
        </div>
        <div class="glass-card" style="padding:1.4rem 1.5rem;">
            <h3>All sales are final. We do not offer refunds.</h3>
            <p>Varcity+ is a digital product. Once your license is activated, it cannot be returned. By purchasing, you acknowledge and accept this.</p>

            <h3>No refunds will be issued for:</h3>
            <ul class="gc-list">
                <li>Changing your mind after purchase</li>
                <li>Getting banned in-game</li>
                <li>Game updates that temporarily break functionality</li>
                <li>Not reading the product description or system requirements</li>
                <li>Hardware or software incompatibility on your end</li>
                <li>Being unable to use the product due to your own system configuration</li>
            </ul>

            <h3>Chargebacks</h3>
            <p>If you initiate a chargeback or payment dispute, your license may be immediately and permanently revoked. We reserve the right to blacklist your account, HWID, and associated information.</p>

            <h3>Exceptions</h3>
            <p>If the product is completely non-functional and we are unable to resolve the issue through support within a reasonable timeframe, we may consider a refund or extension at our discretion.</p>

            <h3>Before you buy</h3>
            <p>If you have questions about compatibility, features, or anything else, ask in the <a href="https://discord.gg/C3UuS4tb5W" target="_blank" rel="noopener noreferrer">Discord</a> before purchasing.</p>
            <p>We are happy to help you decide if Varcity+ is right for you.</p>
        </div>
    </div>
</section>
<?php render_footer(); ?>
