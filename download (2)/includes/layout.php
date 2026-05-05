<?php
function render_header($title = "Varcity+") {
    $page_title = $title;
    $requestPath = (string)($_SERVER['REQUEST_URI'] ?? '');
    $perfLite = (strpos($requestPath, '/dashboard.php') !== false) || (strpos($requestPath, '/admin/') !== false);
?>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title><?= htmlspecialchars((string)$page_title, ENT_QUOTES, 'UTF-8') ?></title>
    <link rel="icon" type="image/svg+xml" href="data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 64 64'%3E%3Crect width='64' height='64' rx='16' fill='%230b130b'/%3E%3Ccircle cx='24' cy='24' r='10' fill='%2300ff66'/%3E%3Cpath d='M38 14l-8 18h10l-6 18 18-24H40l6-12z' fill='%23ffffff'/%3E%3C/svg%3E">
    <link href="https://fonts.googleapis.com/css2?family=Outfit:wght@300;400;600;800&family=Inter:wght@400;600&display=swap" rel="stylesheet">
    <style>
        :root {
            --bg-base: #060d08;
            --surface: rgba(14, 28, 20, 0.72);
            --surface-hover: rgba(22, 42, 28, 0.9);
            --primary: #4ae084;
            --primary-glow: rgba(74, 224, 132, 0.38);
            --secondary: #32b86a;
            --text-main: #f0faf2;
            --text-muted: #9eb8a4;
            --danger: #ff3d6a;
            --success: #3ee097;
            --border: rgba(74, 224, 132, 0.22);
            --border-glow: rgba(74, 224, 132, 0.32);
            --shadow-soft: 0 12px 48px rgba(0, 0, 0, 0.5);
            --shadow-strong: 0 24px 72px rgba(0, 0, 0, 0.62);
            --radius-xl: 26px;
            --radius-lg: 20px;
            --radius-md: 16px;
            --radius-sm: 12px;
            --radius-pill: 999px;
        }

        * {
            margin: 0;
            padding: 0;
            box-sizing: border-box;
            font-family: 'Inter', sans-serif;
        }

        body {
            background-color: var(--bg-base);
            background-image:
                radial-gradient(circle at 20% 10%, rgba(74, 224, 132, 0.11), transparent 36%),
                radial-gradient(circle at 80% 90%, rgba(50, 184, 106, 0.11), transparent 32%);
            color: var(--text-main);
            min-height: 100vh;
            display: flex;
            flex-direction: column;
            overflow-x: hidden;
            position: relative;
            line-height: 1.55;
            -webkit-font-smoothing: antialiased;
            animation: pageFadeIn 0.08s ease-out both;
        }
        body.perf-lite {
            background-image: none;
        }

        body::before {
            content: "";
            position: fixed;
            inset: 0;
            background:
                radial-gradient(circle at 15% 25%, rgba(66, 217, 122, 0.14), transparent 30%),
                radial-gradient(circle at 85% 35%, rgba(46, 168, 93, 0.12), transparent 32%),
                radial-gradient(circle at 55% 85%, rgba(35, 139, 78, 0.14), transparent 34%);
            filter: blur(2px);
            pointer-events: none;
            z-index: -2;
            animation: meshShift 6.5s ease-in-out infinite alternate;
        }

        @keyframes meshShift {
            0% { transform: translate3d(0, 0, 0) scale(1); }
            100% { transform: translate3d(1.5%, -1.5%, 0) scale(1.05); }
        }

        @keyframes pageFadeIn {
            from { opacity: 0; }
            to { opacity: 1; }
        }

        /* Animated Background Orbs */
        .ambient-light {
            position: fixed;
            width: 70vw;
            height: 70vw;
            border-radius: 50%;
            filter: blur(90px);
            opacity: 0.15;
            z-index: -1;
            pointer-events: none;
            animation: float 18s infinite ease-in-out alternate;
        }
        .orb-1 {
            top: -20%;
            left: -10%;
            background: var(--primary);
        }
        .orb-2 {
            bottom: -20%;
            right: -10%;
            background: var(--secondary);
            animation-delay: -3.5s;
        }

        @keyframes float {
            0% { transform: translate(0, 0) scale(1); }
            100% { transform: translate(10%, 10%) scale(1.1); }
        }

        .app-loader {
            position: fixed;
            inset: 0;
            z-index: 9999;
            display: flex;
            align-items: center;
            justify-content: center;
            background: rgba(5, 8, 5, 0.86);
            backdrop-filter: blur(10px);
            -webkit-backdrop-filter: blur(10px);
            opacity: 1;
            transition: opacity 0.1s ease;
        }
        .app-loader.hidden {
            opacity: 0;
            pointer-events: none;
        }
        .app-loader-card {
            min-width: 320px;
            max-width: 92vw;
            background: rgba(16, 25, 16, 0.9);
            border: 1px solid var(--border);
            border-radius: var(--radius-xl);
            box-shadow: var(--shadow-strong);
            padding: 1.1rem 1.2rem;
        }
        .app-loader-title {
            font-family: 'Outfit', sans-serif;
            font-weight: 700;
            color: #e9ffe9;
            letter-spacing: 0.2px;
            margin-bottom: 0.55rem;
        }
        .app-loader-bar {
            width: 100%;
            height: 9px;
            border-radius: var(--radius-pill);
            background: rgba(255,255,255,0.06);
            overflow: hidden;
            border: 1px solid rgba(0,255,102,0.18);
        }
        .app-loader-bar > span {
            display: block;
            height: 100%;
            width: 38%;
            background: linear-gradient(90deg, rgba(0,255,102,0.25), rgba(0,255,102,0.9), rgba(0,200,255,0.8));
            border-radius: var(--radius-pill);
            animation: loaderSlide 0.28s ease-in-out infinite;
        }
        @keyframes loaderSlide {
            0% { transform: translateX(-120%); }
            100% { transform: translateX(320%); }
        }
        .app-loader-sub {
            margin-top: 0.55rem;
            color: var(--text-muted);
            font-size: 0.84rem;
        }

        h1, h2, h3, h4, .logo {
            font-family: 'Outfit', sans-serif;
        }

        /* Nav */
        nav.top-nav {
            background: rgba(8, 14, 10, 0.82);
            backdrop-filter: blur(20px);
            -webkit-backdrop-filter: blur(20px);
            border-bottom: 1px solid var(--border);
            box-shadow: 0 1px 0 rgba(255, 255, 255, 0.04);
            padding: 0.95rem 0;
            position: sticky;
            top: 0;
            z-index: 100;
            animation: slideDownFade 0.12s ease-out both;
        }
        body.perf-lite nav.top-nav {
            backdrop-filter: none;
            -webkit-backdrop-filter: none;
            background: rgba(8, 14, 10, 0.95);
        }

        @keyframes slideDownFade {
            from { transform: translateY(-6px); opacity: 0; }
            to { transform: translateY(0); opacity: 1; }
        }

        .nav-container {
            max-width: 1600px;
            margin: 0 auto;
            width: 100%;
            display: flex;
            justify-content: space-between;
            align-items: center;
            padding: 0 2rem;
        }
        .nav-links {
            display: flex;
            align-items: center;
            flex-wrap: wrap;
            justify-content: center;
            gap: 0.35rem;
        }
        
        .logo {
            font-weight: 800;
            font-size: 1.8rem;
            color: var(--text-main);
            text-decoration: none;
            letter-spacing: -0.5px;
            text-shadow: 0 0 20px rgba(255,255,255,0.2);
            position: relative;
            display: inline-flex;
            align-items: center;
            gap: 0.45rem;
            padding: 0.2rem 0.45rem 0.2rem 0.2rem;
            border-radius: var(--radius-pill);
            transition: transform 0.14s ease, text-shadow 0.14s ease;
            line-height: 1;
            overflow: hidden;
            isolation: isolate;
        }

        .logo span {
            color: var(--primary);
            text-shadow: 0 0 15px var(--primary-glow);
        }
        .logo::before {
            content: "";
            width: 24px;
            height: 24px;
            border-radius: 9px;
            background:
                radial-gradient(circle at 30% 30%, rgba(255,255,255,0.85), rgba(255,255,255,0.08) 40%),
                linear-gradient(135deg, rgba(0,255,102,0.95), rgba(0,170,255,0.85));
            box-shadow: 0 0 16px rgba(0,255,102,0.35), inset 0 0 12px rgba(255,255,255,0.2);
            flex: 0 0 auto;
        }
        .logo::after {
            content: "";
            position: absolute;
            inset: 0;
            border-radius: var(--radius-pill);
            background: linear-gradient(120deg, transparent 20%, rgba(255,255,255,0.14), transparent 80%);
            transform: translateX(-130%);
            transition: transform 0.38s ease;
            pointer-events: none;
        }
        .logo:hover {
            transform: translateY(-1px);
            text-shadow: 0 0 24px rgba(255,255,255,0.35);
        }
        .logo:hover::after {
            transform: translateX(130%);
        }

        .nav-links a {
            color: var(--text-muted);
            text-decoration: none;
            margin-left: 1.2rem;
            font-weight: 600;
            transition: 0.16s;
            font-family: 'Outfit', sans-serif;
        }

        .nav-links a:hover {
            color: #fff;
            text-shadow: 0 0 10px rgba(255,255,255,0.5);
        }
        .preview-banner {
            width: min(1180px, calc(100% - 2rem));
            margin: 0.85rem auto 0 auto;
            border: 1px solid rgba(255, 204, 0, 0.35);
            background: rgba(255, 204, 0, 0.12);
            color: #ffefbf;
            border-radius: var(--radius-md);
            padding: 0.6rem 0.9rem;
            display: flex;
            align-items: center;
            justify-content: space-between;
            gap: 0.6rem;
            font-size: 0.92rem;
        }
        .preview-banner a {
            color: #111;
            background: #ffd95c;
            border-radius: 10px;
            padding: 0.36rem 0.65rem;
            text-decoration: none;
            font-weight: 700;
            white-space: nowrap;
        }
        .preview-banner a:hover {
            filter: brightness(1.04);
        }

        .btn {
            background: transparent;
            color: var(--text-main);
            border: 1px solid var(--border);
            padding: 0.7rem 1.8rem;
            border-radius: var(--radius-sm);
            cursor: pointer;
            font-weight: 600;
            font-family: 'Outfit', sans-serif;
            transition: all 0.16s ease;
            text-decoration: none;
            display: inline-block;
            position: relative;
            overflow: hidden;
            backdrop-filter: blur(6px);
        }

        .btn::after {
            content: "";
            position: absolute;
            inset: 0;
            background: linear-gradient(120deg, transparent 20%, rgba(255,255,255,0.14), transparent 80%);
            transform: translateX(-120%);
            transition: transform 0.32s ease;
            pointer-events: none;
        }

        .btn:hover {
            border-color: var(--primary);
            background: rgba(0, 240, 255, 0.05);
            box-shadow: 0 0 20px var(--border-glow);
            transform: translateY(-2px);
        }
        .btn:hover::after {
            transform: translateX(120%);
        }
        .btn:active {
            transform: translateY(0) scale(0.98);
        }

        .btn-solid {
            background: linear-gradient(135deg, var(--primary), var(--secondary));
            color: #000;
            border: none;
            box-shadow: 0 4px 15px var(--primary-glow);
            font-weight: 700;
        }
        
        .btn-solid:hover {
            background: linear-gradient(135deg, #33ff85, #00e65c);
            color: #000;
            border: none;
            box-shadow: 0 6px 25px rgba(0, 255, 102, 0.6);
            transform: translateY(-2px);
        }

        /* Glass Cards */
        .glass-card {
            background: var(--surface);
            backdrop-filter: blur(20px);
            -webkit-backdrop-filter: blur(20px);
            border: 1px solid var(--border);
            border-radius: var(--radius-xl);
            padding: 3rem;
            box-shadow: var(--shadow-soft);
            transition: border-color 0.14s ease, box-shadow 0.14s ease;
            position: relative;
            overflow: hidden;
        }
        body.perf-lite .glass-card {
            backdrop-filter: none;
            -webkit-backdrop-filter: none;
            background: rgba(14, 28, 20, 0.92);
        }
        .glass-card::before {
            content: "";
            position: absolute;
            inset: 0;
            background: linear-gradient(130deg, rgba(255,255,255,0.08), transparent 42%);
            pointer-events: none;
        }

        @keyframes cardIn {
            from { opacity: 0; transform: translateY(6px); }
            to { opacity: 1; transform: translateY(0); }
        }

        .glass-card:hover {
            border-color: rgba(255, 255, 255, 0.15);
            box-shadow: var(--shadow-strong);
        }

        /* Form Elements */
        .form-group {
            margin-bottom: 1.8rem;
            text-align: left;
            position: relative;
        }

        .form-group label {
            display: block;
            margin-bottom: 0.6rem;
            color: var(--text-muted);
            font-size: 0.9rem;
            font-weight: 600;
            font-family: 'Outfit', sans-serif;
        }

        .form-control {
            width: 100%;
            padding: 1rem 1.2rem;
            background: rgba(0, 0, 0, 0.4);
            border: 1px solid var(--border);
            border-radius: var(--radius-md);
            color: var(--text-main);
            font-family: 'Inter', sans-serif;
            transition: all 0.16s ease;
            box-shadow: inset 0 1px 0 rgba(255,255,255,0.04);
        }

        .form-control:focus {
            outline: none;
            border-color: var(--primary);
            box-shadow: 0 0 0 4px rgba(0, 255, 102, 0.15);
            background: rgba(0, 0, 0, 0.6);
        }
        select.form-control {
            appearance: none;
            background-image:
                linear-gradient(45deg, transparent 50%, var(--text-muted) 50%),
                linear-gradient(135deg, var(--text-muted) 50%, transparent 50%);
            background-position:
                calc(100% - 18px) calc(1.15em + 2px),
                calc(100% - 13px) calc(1.15em + 2px);
            background-size: 5px 5px, 5px 5px;
            background-repeat: no-repeat;
            padding-right: 2.3rem;
        }

        /* Layout wrappers */
        .main-container {
            display: flex;
            flex: 1;
            max-width: 1700px;
            margin: 2rem auto 3rem auto;
            width: 100%;
            border: 1px solid var(--border);
            border-radius: var(--radius-xl);
            background: rgba(12, 18, 12, 0.72);
            backdrop-filter: blur(12px);
            -webkit-backdrop-filter: blur(12px);
        }
        body.perf-lite .main-container {
            backdrop-filter: none;
            -webkit-backdrop-filter: none;
            background: rgba(12, 18, 12, 0.94);
        }

        .sidebar {
            width: 280px;
            padding: 2.5rem 1rem;
            display: flex;
            flex-direction: column;
            gap: 0.5rem;
            border-right: 1px solid var(--border);
        }

        .sidebar a {
            padding: 1rem 1.5rem;
            color: var(--text-muted);
            text-decoration: none;
            font-weight: 600;
            font-family: 'Outfit', sans-serif;
            border-radius: var(--radius-md);
            transition: 0.16s;
            display: flex;
            align-items: center;
            position: relative;
        }

        .sidebar a::before {
            content: "";
            position: absolute;
            left: 0.35rem;
            top: 50%;
            width: 6px;
            height: 6px;
            border-radius: 50%;
            background: var(--primary);
            opacity: 0;
            transform: translateY(-50%) scale(0.6);
            transition: opacity 0.25s ease, transform 0.25s ease;
        }

        .sidebar a:hover, .sidebar a.active {
            background: rgba(255, 255, 255, 0.03);
            color: var(--text-main);
        }
        .sidebar a:hover::before, .sidebar a.active::before {
            opacity: 1;
            transform: translateY(-50%) scale(1);
        }
        
        .sidebar a.active {
            background: rgba(0, 255, 102, 0.1);
            color: var(--primary);
            box-shadow: inset 3px 0 0 var(--primary);
        }

        .content {
            flex: 1;
            padding: 2.5rem 3rem;
            display: flex;
            flex-direction: column;
            align-items: stretch;
        }
        .content-inner {
            width: 100%;
            max-width: none;
        }

        .center-wrap {
            display: flex;
            justify-content: center;
            align-items: center;
            flex: 1;
            padding: 2rem;
            position: relative;
            z-index: 2;
        }

        .auth-card {
            max-width: 440px;
            width: 100%;
            text-align: center;
            padding: 3rem 2.5rem;
        }
        .lead-text {
            color: var(--text-muted);
            font-size: 1.05rem;
            margin-bottom: 2rem;
        }
        .hero {
            display: flex;
            flex-direction: column;
            align-items: center;
            justify-content: center;
            text-align: center;
            padding: 6rem 2rem 4rem;
        }
        .hero-title {
            font-size: clamp(2.4rem, 7vw, 4.5rem);
            font-weight: 800;
            letter-spacing: -2px;
            margin-bottom: 1rem;
            text-shadow: 0 0 40px rgba(0, 255, 102, 0.3);
        }
        .hero-subtitle {
            font-size: 1.2rem;
            color: var(--text-muted);
            max-width: 680px;
            margin: 0 auto 3rem auto;
        }
        .hero-actions {
            display: flex;
            flex-wrap: wrap;
            justify-content: center;
            gap: 1rem;
        }
        .hero-actions .btn {
            padding: 1rem 2.5rem;
            font-size: 1.05rem;
        }
        .section-heading {
            text-align: center;
            margin-bottom: 2rem;
        }
        .section-heading p {
            color: var(--text-muted);
            margin-top: 0.4rem;
        }
        .feature-grid {
            display: grid;
            grid-template-columns: repeat(auto-fit, minmax(230px, 1fr));
            gap: 1.2rem;
            max-width: 1200px;
            margin: 0 auto 4rem auto;
            padding: 0 2rem;
        }
        .feature-card {
            text-align: center;
            padding: 1.6rem;
        }
        .feature-card h3 {
            margin-bottom: 0.5rem;
        }
        .feature-card p {
            color: var(--text-muted);
        }
        .testimonial-section {
            max-width: 1200px;
            margin: 0 auto 4rem auto;
            padding: 0 2rem;
        }
        .testimonial-grid {
            display: grid;
            grid-template-columns: repeat(auto-fit, minmax(280px, 1fr));
            gap: 1.2rem;
        }
        .testimonial-card {
            padding: 1.8rem;
            text-align: left;
            min-height: 250px;
            display: flex;
            flex-direction: column;
            justify-content: space-between;
        }
        .testimonial-quote {
            color: #d8e8d8;
            font-size: 0.98rem;
        }
        .testimonial-author {
            margin-top: 1.2rem;
            color: var(--primary);
            font-weight: 700;
            font-family: 'Outfit', sans-serif;
        }
        .cta-band {
            max-width: 1000px;
            margin: 0 auto 5rem auto;
            padding: 0 2rem;
        }
        .cta-band .glass-card {
            text-align: center;
            padding: 2.2rem;
        }

        h1, h2, h3 {
            margin-bottom: 1rem;
            letter-spacing: -0.5px;
        }
        
        h2 {
            font-size: 2rem;
            background: linear-gradient(135deg, #ffffff, #cde8d1);
            -webkit-background-clip: text;
            -webkit-text-fill-color: transparent;
        }

        .text-center { text-align: center; }
        .mt-1 { margin-top: 1rem; }
        .mt-2 { margin-top: 2rem; }
        .mb-2 { margin-bottom: 2rem; }
        
        .alert {
            padding: 1rem 1.2rem;
            border-radius: 12px;
            margin-bottom: 2rem;
            font-weight: 600;
            font-size: 0.95rem;
            display: flex;
            align-items: center;
        }
        .alert-error {
            background: rgba(255, 42, 95, 0.1);
            border: 1px solid rgba(255, 42, 95, 0.3);
            color: var(--danger);
        }
        .alert-success {
            background: rgba(0, 250, 154, 0.1);
            border: 1px solid rgba(0, 250, 154, 0.3);
            color: var(--success);
        }

        /* Tables */
        .table-responsive {
            overflow-x: auto;
            border-radius: var(--radius-md);
            border: 1px solid var(--border);
            background: rgba(0, 0, 0, 0.2);
        }
        table {
            width: 100%;
            border-collapse: collapse;
        }

        th, td {
            padding: 1.2rem;
            text-align: left;
            border-bottom: 1px solid var(--border);
        }
        
        tr:last-child td {
            border-bottom: none;
        }

        th {
            color: var(--text-muted);
            font-weight: 600;
            font-family: 'Outfit', sans-serif;
            text-transform: uppercase;
            font-size: 0.8rem;
            letter-spacing: 1px;
            background: rgba(255, 255, 255, 0.02);
        }

        tr:hover td {
            background: rgba(255, 255, 255, 0.03);
        }
        tbody tr {
            transition: background-color 0.18s ease;
        }

        .badge {
            padding: 0.4rem 0.8rem;
            border-radius: var(--radius-pill);
            font-size: 0.75rem;
            font-weight: 700;
            text-transform: uppercase;
            letter-spacing: 0.5px;
            display: inline-block;
            animation: badgePop 0.16s ease-out both;
        }
        @keyframes badgePop {
            from { transform: scale(0.94); opacity: 0.75; }
            to { transform: scale(1); opacity: 1; }
        }
        .badge-success { background: rgba(0, 250, 154, 0.15); color: var(--success); }
        .badge-danger { background: rgba(255, 42, 95, 0.15); color: var(--danger); }
        .badge-warning { background: rgba(255, 204, 0, 0.15); color: #ffcc00; }
        
        /* Stats grid */
        .stats-grid {
            display: grid;
            grid-template-columns: repeat(auto-fit, minmax(280px, 1fr));
            gap: 1.5rem;
            margin-bottom: 2.5rem;
        }
        .stat-card {
            padding: 2rem;
            background: linear-gradient(180deg, rgba(255,255,255,0.03) 0%, rgba(255,255,255,0) 100%);
        }
        .stat-value {
            font-size: 3rem;
            font-weight: 800;
            font-family: 'Outfit', sans-serif;
            color: var(--text-main);
            margin-top: 0.5rem;
            background: linear-gradient(135deg, #fff, var(--text-muted));
            -webkit-background-clip: text;
            -webkit-text-fill-color: transparent;
        }

        /* Pricing Section */
        .pricing-section {
            display: flex;
            justify-content: center;
            align-items: stretch;
            gap: 2rem;
            max-width: 1200px;
            margin: 0 auto 6rem auto;
            padding: 0 2rem;
            flex-wrap: wrap;
        }

        .pricing-card {
            background: #0f1015;
            border-radius: var(--radius-lg);
            padding: 2.5rem 2rem;
            flex: 1;
            min-width: 300px;
            max-width: 350px;
            display: flex;
            flex-direction: column;
            border: 1px solid rgba(255, 255, 255, 0.05);
            position: relative;
            text-align: center;
        }

        .pricing-card.popular {
            border: 1px solid var(--primary);
            box-shadow: 0 0 30px rgba(0, 255, 102, 0.15);
        }

        .popular-badge {
            position: absolute;
            top: -14px;
            left: 50%;
            transform: translateX(-50%);
            background: linear-gradient(90deg, var(--secondary), var(--primary));
            color: #000;
            padding: 6px 16px;
            border-radius: var(--radius-sm);
            font-size: 0.75rem;
            font-weight: 800;
            text-transform: uppercase;
            letter-spacing: 1px;
            box-shadow: 0 0 15px var(--primary-glow);
            font-family: 'Outfit', sans-serif;
        }

        .pricing-tier {
            color: var(--secondary);
            font-size: 1rem;
            font-weight: 700;
            text-transform: uppercase;
            letter-spacing: 1px;
            margin-bottom: 0.5rem;
            font-family: 'Outfit', sans-serif;
        }

        .pricing-price {
            font-size: 4.5rem;
            font-weight: 900;
            color: #fff;
            display: flex;
            align-items: center;
            letter-spacing: -3px;
            margin-bottom: 1.5rem;
            font-family: 'Outfit', sans-serif;
        }
        
        .pricing-price span {
            font-size: 1rem;
            color: #888;
            font-weight: 600;
            letter-spacing: 0;
            margin-left: 0.5rem;
            font-family: 'Inter', sans-serif;
        }

        .pricing-desc {
            color: #888;
            font-size: 0.95rem;
            line-height: 1.5;
            margin-bottom: 2rem;
            height: 3rem;
        }

        .pricing-features {
            list-style: none;
            margin-bottom: 2.5rem;
            flex: 1;
            text-align: left;
        }

        .pricing-features li {
            position: relative;
            padding-left: 2rem;
            margin-bottom: 1.2rem;
            color: #ccc;
            font-size: 0.95rem;
        }

        .pricing-features li::before {
            content: '✓';
            position: absolute;
            left: 0;
            top: 2px;
            background: var(--border);
            color: var(--primary);
            width: 20px;
            height: 20px;
            border-radius: 50%;
            display: flex;
            align-items: center;
            justify-content: center;
            font-size: 0.7rem;
            font-weight: bold;
        }

        .btn-white {
            background: #eaeaea;
            color: #000;
            text-decoration: none;
            width: 100%;
            text-align: center;
            padding: 1rem;
            border-radius: var(--radius-md);
            font-weight: 700;
            display: flex;
            justify-content: center;
            align-items: center;
            gap: 0.5rem;
            transition: all 0.16s ease;
            font-family: 'Inter', sans-serif;
        }

        .btn-white:hover {
            background: #ffffff;
            transform: translateY(-2px);
        }
        
        .btn-white svg {
            width: 18px;
            height: 18px;
        }
        .dropdown-panel {
            border: 1px solid var(--border);
            border-radius: var(--radius-lg);
            margin-bottom: 1rem;
            background: rgba(0, 0, 0, 0.22);
            overflow: hidden;
        }
        .dropdown-panel summary {
            list-style: none;
            cursor: pointer;
            padding: 1rem 1.2rem;
            font-family: 'Outfit', sans-serif;
            font-weight: 700;
            color: var(--text-main);
            user-select: none;
        }
        .dropdown-panel summary::-webkit-details-marker {
            display: none;
        }
        .dropdown-panel[open] summary {
            border-bottom: 1px solid var(--border);
            background: rgba(255, 255, 255, 0.03);
        }
        .dropdown-body {
            padding: 1rem 1.2rem 1.2rem;
            animation: panelExpand 0.14s ease-out both;
        }
        @keyframes panelExpand {
            from { opacity: 0; transform: translateY(-4px); }
            to { opacity: 1; transform: translateY(0); }
        }
        .small-muted {
            color: var(--text-muted);
            font-size: 0.92rem;
        }
        .hub-wrap {
            background: linear-gradient(180deg, rgba(255,255,255,0.03), rgba(255,255,255,0.01));
            border: 1px solid var(--border);
            border-radius: var(--radius-lg);
            padding: 1rem;
            margin-bottom: 1rem;
        }
        .hub-title {
            display: flex;
            align-items: center;
            justify-content: space-between;
            gap: 0.75rem;
            margin-bottom: 0.6rem;
        }
        .hub-title h3 {
            margin-bottom: 0;
            font-size: 1.15rem;
        }
        .hub-chip {
            font-size: 0.72rem;
            text-transform: uppercase;
            letter-spacing: 0.8px;
            font-weight: 700;
            color: var(--primary);
            background: rgba(0, 255, 102, 0.12);
            border: 1px solid rgba(0, 255, 102, 0.25);
            border-radius: 999px;
            padding: 0.2rem 0.55rem;
        }
        .hub-divider {
            height: 1px;
            border: 0;
            background: linear-gradient(90deg, transparent, var(--border), transparent);
            margin: 1rem 0;
        }
        .status-list {
            margin-top: 0.8rem;
            display: grid;
            gap: 0.6rem;
        }
        .status-item {
            border: 1px solid var(--border);
            background: rgba(0, 0, 0, 0.22);
            border-radius: var(--radius-md);
            padding: 0.7rem 0.8rem;
            display: flex;
            gap: 0.6rem;
            align-items: center;
            flex-wrap: wrap;
            transition: border-color 0.2s ease, transform 0.2s ease;
        }
        .status-item:hover {
            border-color: rgba(0, 255, 102, 0.35);
            transform: translateY(-1px);
        }
        .status-item .meta {
            color: var(--text-muted);
            font-size: 0.88rem;
        }
        .status-item .note {
            color: #dbe8db;
            font-size: 0.9rem;
        }
        .empty-muted {
            color: var(--text-muted);
            font-size: 0.92rem;
            border: 1px dashed var(--border);
            border-radius: var(--radius-md);
            padding: 0.8rem;
        }
        .admin-grid-two {
            display: grid;
            grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
            gap: 0.8rem;
            align-items: end;
        }
        .pill {
            display: inline-block;
            padding: 0.25rem 0.55rem;
            border-radius: var(--radius-pill);
            font-size: 0.72rem;
            text-transform: uppercase;
            letter-spacing: 0.6px;
            font-weight: 700;
            border: 1px solid var(--border);
            color: var(--text-muted);
            background: rgba(255,255,255,0.02);
        }

        /* Ghost Client Inspired Landing Theme */
        .gc-container {
            max-width: 1600px;
            margin: 0 auto;
            width: 100%;
            padding: 0 1.25rem;
        }
        .gc-floating-nav {
            border: 1px solid rgba(255,255,255,0.08);
            border-radius: var(--radius-pill);
            margin: 1rem auto 0 auto;
            max-width: 1180px;
            width: calc(100% - 2rem);
            background: rgba(8, 12, 9, 0.88);
            box-shadow: 0 8px 32px rgba(0, 0, 0, 0.35);
        }
        .gc-nav-links a {
            margin-left: 0.8rem;
            font-size: 0.92rem;
        }
        .gc-hero {
            position: relative;
            overflow: hidden;
            padding: 6rem 0 4rem;
        }
        .gc-hero-grid {
            position: absolute;
            inset: 0;
            background-image:
                linear-gradient(rgba(255,255,255,0.03) 1px, transparent 1px),
                linear-gradient(90deg, rgba(255,255,255,0.03) 1px, transparent 1px);
            background-size: 32px 32px;
            mask-image: radial-gradient(circle at center, black 45%, transparent 95%);
            pointer-events: none;
        }
        .gc-hero-split {
            display: grid;
            grid-template-columns: 1.05fr 0.95fr;
            gap: 2rem;
            align-items: center;
            position: relative;
            z-index: 2;
        }
        .gc-brand-chip {
            display: inline-block;
            border: 1px solid rgba(255,255,255,0.12);
            border-radius: var(--radius-pill);
            padding: 0.3rem 0.75rem;
            color: #edd6df;
            font-size: 0.82rem;
            letter-spacing: 0.5px;
            text-transform: lowercase;
            margin-bottom: 1rem;
            background: rgba(225, 182, 199, 0.10);
        }
        .gc-hero h1 {
            font-size: clamp(2.2rem, 5vw, 4rem);
            line-height: 1.05;
            margin-bottom: 1rem;
            letter-spacing: -1.2px;
        }
        .gc-hero p {
            color: #b8c6b8;
            max-width: 560px;
            margin-bottom: 1.4rem;
            font-size: 1.03rem;
        }
        .gc-btn-primary {
            background: linear-gradient(135deg, #59dc88, #2ea85d);
            color: #111;
            border: none;
            border-radius: var(--radius-md);
            font-weight: 700;
            padding: 0.85rem 1.2rem;
            display: inline-flex;
            align-items: center;
            justify-content: center;
            line-height: 1.1;
        }
        .gc-btn-primary:hover {
            background: linear-gradient(135deg, #69e296, #34b564);
            color: #111;
            border: none;
            transform: translateY(-2px);
            box-shadow: 0 12px 30px rgba(225,182,199,0.35);
        }
        .gc-btn-secondary {
            border: 1px solid rgba(255,255,255,0.18);
            background: rgba(255,255,255,0.04);
            backdrop-filter: blur(8px);
            color: var(--text-main);
            display: inline-flex;
            align-items: center;
            justify-content: center;
            line-height: 1.1;
        }
        .gc-btn-secondary:hover {
            background: rgba(255,255,255,0.08);
            color: #fff;
            border-color: rgba(66,217,122,0.52);
            box-shadow: 0 10px 24px rgba(0,0,0,0.35);
        }
        .gc-hero-actions-slick {
            display: inline-flex;
            flex-wrap: wrap;
            gap: 0.65rem;
            border: 1px solid rgba(255,255,255,0.10);
            background: linear-gradient(180deg, rgba(255,255,255,0.05), rgba(255,255,255,0.01));
            border-radius: var(--radius-lg);
            padding: 0.5rem;
            box-shadow: 0 18px 40px rgba(0,0,0,0.3);
        }
        .gc-hero-actions-slick .btn {
            min-width: 174px;
        }
        .gc-hero-visual {
            border: 1px solid rgba(255,255,255,0.10);
            border-radius: var(--radius-xl);
            overflow: hidden;
            background: rgba(255,255,255,0.03);
            box-shadow: var(--shadow-strong);
            transform-style: preserve-3d;
            transition: transform 0.14s ease;
        }
        .gc-hero-visual img {
            width: 100%;
            display: block;
            object-fit: cover;
            aspect-ratio: 16 / 10;
        }
        .gc-section {
            padding: 4.5rem 0 2rem;
        }
        .gc-section-title {
            text-align: center;
            margin-bottom: 2rem;
        }
        .gc-section-title p {
            color: var(--text-muted);
            margin-top: 0.3rem;
        }
        .gc-grid-3 {
            display: grid;
            grid-template-columns: repeat(3, minmax(0, 1fr));
            gap: 1rem;
        }
        .gc-feature {
            border: 1px solid rgba(255,255,255,0.08);
            border-radius: var(--radius-lg);
            background: rgba(255,255,255,0.02);
            padding: 1.2rem;
            transition: transform 0.14s ease, border-color 0.14s ease;
        }
        .gc-feature:hover {
            transform: translateY(-3px);
            border-color: rgba(66,217,122,0.48);
        }
        .gc-feature h4 {
            margin-bottom: 0.5rem;
        }
        .gc-feature p {
            margin: 0;
            color: var(--text-muted);
            font-size: 0.94rem;
        }
        .gc-pricing {
            display: grid;
            grid-template-columns: repeat(3, minmax(0, 1fr));
            gap: 1rem;
        }
        .gc-price-card {
            border: 1px solid rgba(255,255,255,0.08);
            border-radius: var(--radius-xl);
            background: rgba(255,255,255,0.02);
            padding: 1.35rem;
            position: relative;
        }
        .gc-price-card.highlight {
            border-color: rgba(66,217,122,0.5);
            box-shadow: 0 0 0 1px rgba(66,217,122,0.24), 0 18px 40px rgba(0,0,0,0.35);
        }
        .gc-badge-top {
            position: absolute;
            top: -10px;
            right: 12px;
            padding: 0.25rem 0.6rem;
            font-size: 0.72rem;
            border-radius: var(--radius-pill);
            background: linear-gradient(135deg, #59dc88, #2ea85d);
            color: #111;
            font-weight: 700;
        }
        .gc-price {
            font-family: 'Outfit', sans-serif;
            font-size: 2.2rem;
            font-weight: 800;
            margin: 0.5rem 0 0.9rem;
        }
        .gc-price small {
            color: var(--text-muted);
            font-size: 0.9rem;
            font-weight: 600;
        }
        .gc-price .gc-price-original {
            display: block;
            color: #e53935;
            text-decoration: line-through;
            font-size: 1.05rem;
            font-weight: 600;
            margin-bottom: 0.15rem;
            letter-spacing: 0.01em;
        }
        .gc-list {
            list-style: none;
            padding: 0;
            margin: 0 0 1.1rem;
        }
        .gc-list li {
            color: #d4e4d4;
            font-size: 0.92rem;
            margin-bottom: 0.55rem;
            padding-left: 1.1rem;
            position: relative;
        }
        .gc-list li::before {
            content: "•";
            position: absolute;
            left: 0;
            top: -0.04rem;
            color: #e1b6c7;
        }
        .gc-faq {
            display: grid;
            gap: 0.7rem;
            max-width: 900px;
            margin: 0 auto;
        }
        .gc-faq details {
            border: 1px solid rgba(255,255,255,0.08);
            border-radius: var(--radius-lg);
            background: rgba(255,255,255,0.02);
            overflow: hidden;
        }
        .gc-faq summary {
            cursor: pointer;
            padding: 0.95rem 1rem;
            font-weight: 700;
            list-style: none;
        }
        .gc-faq summary::-webkit-details-marker { display: none; }
        .gc-faq details[open] summary {
            border-bottom: 1px solid rgba(255,255,255,0.08);
            background: rgba(255,255,255,0.03);
        }
        .gc-faq p {
            margin: 0;
            padding: 0.95rem 1rem 1rem;
            color: var(--text-muted);
        }
        .gc-payments {
            display: grid;
            grid-template-columns: repeat(6, minmax(0, 1fr));
            gap: 0.7rem;
        }
        .gc-pay {
            border: 1px solid rgba(255,255,255,0.08);
            border-radius: var(--radius-md);
            background: rgba(255,255,255,0.03);
            min-height: 56px;
            display: flex;
            align-items: center;
            justify-content: center;
            color: #e8f0e8;
            font-weight: 700;
            letter-spacing: 0.5px;
            padding: 0.4rem;
        }
        .gc-pay img {
            display: block;
            width: 100%;
            max-width: 128px;
            height: 44px;
            object-fit: contain;
            border-radius: 8px;
        }
        .gc-footer {
            border-top: 1px solid rgba(255,255,255,0.08);
            margin-top: 4rem;
            padding: 2rem 0;
            color: var(--text-muted);
        }
        .gc-footer-grid {
            display: grid;
            grid-template-columns: 2fr 1fr 1fr 1fr;
            gap: 1.2rem;
        }
        .gc-footer a {
            display: block;
            color: #c5d6c5;
            text-decoration: none;
            margin-bottom: 0.45rem;
        }
        .gc-footer a:hover {
            color: #fff;
        }
        .reveal-ready [data-reveal] {
            opacity: 0;
            transform: translateY(10px) scale(0.997);
            filter: blur(1px);
            transition:
                opacity 110ms ease,
                transform 130ms cubic-bezier(.2,.7,.2,1),
                filter 90ms ease;
            transition-delay: var(--reveal-delay, 0ms);
            will-change: opacity, transform, filter;
        }
        .reveal-ready [data-reveal].is-visible {
            opacity: 1;
            transform: translateY(0) scale(1);
            filter: blur(0);
        }

        ::-webkit-scrollbar {
            width: 11px;
            height: 11px;
        }
        ::-webkit-scrollbar-track {
            background: rgba(255,255,255,0.03);
        }
        ::-webkit-scrollbar-thumb {
            background: linear-gradient(180deg, rgba(0,255,102,0.45), rgba(0,179,71,0.5));
            border-radius: 10px;
            border: 2px solid rgba(0,0,0,0.35);
        }

        @media (prefers-reduced-motion: reduce) {
            *, *::before, *::after {
                animation: none !important;
                transition: none !important;
                scroll-behavior: auto !important;
            }
        }

        @media (max-width: 980px) {
            .gc-hero-split,
            .gc-grid-3,
            .gc-pricing,
            .gc-payments,
            .gc-footer-grid {
                grid-template-columns: 1fr;
            }
            .main-container {
                flex-direction: column;
                margin: 1.25rem;
            }
            .sidebar {
                width: 100%;
                flex-direction: row;
                flex-wrap: wrap;
                justify-content: center;
                border-right: none;
                border-bottom: 1px solid var(--border);
                padding: 1rem;
            }
            .content {
                padding: 1.5rem;
            }
        }
        @media (max-width: 700px) {
            .nav-container {
                flex-direction: column;
                gap: 1rem;
                padding: 0 1rem;
            }
            .nav-links a {
                margin-left: 0.6rem;
            }
            .glass-card {
                padding: 1.5rem;
            }
            .center-wrap {
                padding: 1rem;
            }
        }
    </style>
</head>
<body class="<?= $perfLite ? 'perf-lite' : '' ?>">
<div id="app-loader" class="app-loader" aria-hidden="true">
    <div class="app-loader-card">
        <div class="app-loader-title">Loading Varcity+</div>
        <div class="app-loader-bar"><span></span></div>
        <div class="app-loader-sub">Preparing dashboard components...</div>
    </div>
</div>
<div class="ambient-light orb-1"></div>
<div class="ambient-light orb-2"></div>
<?php
}

function render_nav() {
    if (session_status() === PHP_SESSION_NONE) {
        require_once __DIR__ . '/site_config.php';
        vc_session_bootstrap();
    }
    $logged_in = isset($_SESSION['user_id']) || isset($_SESSION['username']);
    $is_admin = isset($_SESSION['role']) && $_SESSION['role'] === 'admin';
    $is_preview = !empty($_SESSION['preview_mode']) && !empty($_SESSION['preview_admin_id']);
?>
    <?php if ($is_preview): ?>
    <div class="preview-banner">
        <span>You are in preview mode. Click here to exit.</span>
        <a href="/exit-preview.php">Exit Preview</a>
    </div>
    <?php endif; ?>
    <nav class="top-nav gc-floating-nav">
        <div class="nav-container gc-nav-links">
            <a href="/index.php" class="logo">Varcity<span>+</span></a>
            <div class="nav-links">
                <?php if ($logged_in): ?>
                    <?php if ($is_admin): ?>
                        <a href="/admin/index.php">Admin</a>
                    <?php endif; ?>
                    <a href="/dashboard.php">Dashboard</a>
                    <a href="/logout.php" class="btn">Logout</a>
                <?php else: ?>
                    <a href="/login.php">Log In</a>
                    <a href="/register.php" class="btn btn-solid">Sign Up</a>
                <?php endif; ?>
            </div>
        </div>
    </nav>
<?php
}

function render_footer() {
?>
<script>
(() => {
  const loader = document.getElementById('app-loader');
  if (loader) loader.remove();
})();

(() => {
  // Disabled for lower-end devices and large dashboards.
})();

(() => {
  const confirmControls = document.querySelectorAll('.js-inline-confirm[data-confirm-enabled="1"]');
  if (!confirmControls.length) return;

  confirmControls.forEach((el) => {
    el.dataset.armed = '0';
    el.addEventListener('click', (e) => {
      if (el.dataset.armed === '1') return;
      e.preventDefault();
      const original = (el.textContent || '').trim();
      el.dataset.original = original;
      el.textContent = el.dataset.confirmText || 'Click again to confirm';
      el.dataset.armed = '1';
      el.style.filter = 'brightness(1.12)';

      setTimeout(() => {
        if (el.dataset.armed === '1') {
          el.dataset.armed = '0';
          el.textContent = el.dataset.original || original;
          el.style.filter = '';
        }
      }, 2400);
    });
  });
})();
</script>
</body>
</html>
<?php
}
?>
