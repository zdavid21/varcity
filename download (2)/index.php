<?php
require_once 'includes/db.php';
require_once 'includes/auth.php';
require_once 'includes/layout.php';

$is_logged_in = isset($_SESSION['user_id']) || isset($_SESSION['username']);
$primary_cta = $is_logged_in ? 'dashboard.php' : 'login.php';
$primary_label = $is_logged_in ? 'Go to Dashboard' : 'Get Started';
$secondary_cta = $is_logged_in ? 'dashboard.php' : 'register.php';
$secondary_label = $is_logged_in ? 'Open Dashboard' : 'Create Account';

render_header("varcity+ | cheat more, stay secure");
render_nav();
?>
<?php if (isset($_GET['checkout']) && $_GET['checkout'] === 'cancelled'): ?>
<div style="max-width:900px; margin:1.2rem auto 0 auto; padding:0 1rem;">
    <div class="alert alert-error">Checkout cancelled. You can try again anytime.</div>
</div>
<?php endif; ?>

<section class="gc-hero" id="home">
    <div class="gc-hero-grid"></div>
    <div class="gc-container gc-hero-split">
        <div>
            <span class="gc-brand-chip">varcity+</span>
            <h1>dominate clean, stay secure.</h1>
            <p>The most advanced ghost-style workflow for your private client release flow. Fast onboarding, polished UX, and account-aware licensing from one panel.</p>
            <div class="hero-actions gc-hero-actions-slick">
                <a href="<?= htmlspecialchars($primary_cta) ?>" class="btn gc-btn-primary">
                    <?= htmlspecialchars($primary_label) ?>
                </a>
                <a href="<?= htmlspecialchars($secondary_cta) ?>" class="btn gc-btn-secondary">
                    <?= htmlspecialchars($secondary_label) ?>
                </a>
            </div>
        </div>
        <div class="gc-hero-visual" id="gc-hero-3d">
            <img src="https://images.unsplash.com/photo-1484417894907-623942c8ee29?auto=format&fit=crop&w=1400&q=80" alt="Varcity interface preview">
        </div>
    </div>
</section>

<section class="gc-section" id="features">
    <div class="gc-container">
        <div class="gc-section-title">
            <h2>Why choose us?</h2>
            <p>Reliable, lightweight, and built for clean private delivery.</p>
        </div>
        <div class="gc-grid-3">
            <div class="gc-feature"><h4>Undetected Focus</h4><p>Designed for stable usage patterns and cleaner integration points.</p></div>
            <div class="gc-feature"><h4>Simple Injection</h4><p>Easy user flow so customers can launch and use features fast.</p></div>
            <div class="gc-feature"><h4>Modern Dashboard</h4><p>Manage accounts, keys, HWID, and restrictions in one panel.</p></div>
            <div class="gc-feature"><h4>Lightweight Runtime</h4><p>Minimal overhead and reduced clutter for daily usage.</p></div>
            <div class="gc-feature"><h4>Config Marketplace</h4><p>Drop-in configs and shared setups with quick access.</p></div>
            <div class="gc-feature"><h4>Fast Support</h4><p>Community + direct support flow through Discord.</p></div>
        </div>
    </div>
</section>

<section class="gc-section" id="products">
    <div class="gc-container">
        <div class="gc-section-title">
            <h2>Pricing</h2>
            <p>All plans include core modules and updates.</p>
        </div>
        <div class="gc-pricing">
            <div class="gc-price-card">
                <div class="gc-pricing-label">Monthly Premium</div>
                <div class="gc-price">
                    &euro;4.99 <small>/mo</small>
                </div>
                <ul class="gc-list">
                    <li>Full module access</li>
                    <li>Auto updates</li>
                    <li>Community support</li>
                </ul>
                <a href="register.php" class="btn gc-btn-primary" style="width:100%;">Buy now</a>
            </div>
            <div class="gc-price-card highlight">
                <span class="gc-badge-top">Best Value</span>
                <div class="gc-pricing-label">Premium Lifetime</div>
                <div class="gc-price">
                    &euro;14.99 <small>once</small>
                </div>
                <ul class="gc-list">
                    <li>Full module access</li>
                    <li>Auto updates</li>
                    <li>Priority support</li>
                </ul>
                <a href="register.php" class="btn gc-btn-primary" style="width:100%;">Buy now</a>
            </div>
            <div class="gc-price-card">
                <div class="gc-pricing-label">Basic Lifetime</div>
                <div class="gc-price">
                    &euro;9.99 <small>once</small>
                </div>
                <ul class="gc-list">
                    <li>Full module access</li>
                    <li>All future features</li>
                    <li>Priority support</li>
                    <li>Unlimited updates</li>
                </ul>
                <a href="register.php" class="btn gc-btn-primary" style="width:100%;">Buy now</a>
            </div>
        </div>
    </div>
</section>

<section class="gc-section" id="faq">
    <div class="gc-container">
        <div class="gc-section-title">
            <h2>Frequently asked questions</h2>
        </div>
        <div class="gc-faq">
            <details><summary>How do I start using the client?</summary><p>Create your account, redeem your key in dashboard, download the latest build, and launch.</p></details>
            <details><summary>What systems are supported?</summary><p>Currently tested for Windows 10/11 with active support updates.</p></details>
            <details><summary>Can I move to another PC?</summary><p>Yes, request an HWID reset in your dashboard if you switch devices.</p></details>
            <details><summary>Do you offer refunds?</summary><p>All purchases are considered final. Ask questions before purchasing in Discord.</p></details>
        </div>
    </div>
</section>

<footer class="gc-footer">
    <div class="gc-container gc-footer-grid">
        <div>
            <h3 style="margin-bottom:0.5rem;">varcity+</h3>
            <p style="margin:0;">&copy; <?= date('Y') ?> varcity+. All rights reserved.</p>
        </div>
        <div>
            <h4 style="margin-bottom:0.5rem;">Navigation</h4>
            <a href="#home">Home</a>
            <a href="#features">Features</a>
            <a href="#products">Pricing</a>
            <a href="#faq">FAQ</a>
        </div>
        <div>
            <h4 style="margin-bottom:0.5rem;">Legal</h4>
            <a href="terms.php">Terms</a>
            <a href="privacy.php">Privacy</a>
            <a href="refund.php">Refunds</a>
        </div>
        <div>
            <h4 style="margin-bottom:0.5rem;">Social</h4>
            <a href="https://discord.gg/n7vSJMwCQ6" target="_blank" rel="noopener noreferrer">Discord</a>
        </div>
    </div>
</footer>
<?php render_footer(); ?>
