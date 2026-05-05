<?php
declare(strict_types=1);
?>
<!doctype html>
<html lang="en">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Auth Dashboard</title>
    <style>
        body { font-family: Arial, sans-serif; margin: 24px; background: #111; color: #eee; }
        input, button { padding: 10px; border-radius: 6px; border: 1px solid #333; background: #1b1b1b; color: #eee; }
        button { cursor: pointer; }
        .row { display: flex; gap: 8px; margin-bottom: 16px; }
        .card { background: #181818; border: 1px solid #2a2a2a; border-radius: 8px; padding: 12px; margin-top: 8px; }
        .muted { color: #aaa; }
    </style>
</head>
<body>
    <h2>Auth Dashboard</h2>
    <p class="muted">Lookup user info from auth database.</p>
    <div class="row">
        <input id="username" placeholder="username" />
        <button id="loadBtn">Load</button>
    </div>
    <div id="out" class="card">No data loaded.</div>

    <script>
        const out = document.getElementById('out');
        const username = document.getElementById('username');
        const loadBtn = document.getElementById('loadBtn');

        async function loadUser() {
            const value = username.value.trim();
            if (!value) {
                out.textContent = 'Enter username';
                return;
            }

            out.textContent = 'Loading...';
            try {
                const res = await fetch('dashboard_user.php?username=' + encodeURIComponent(value));
                const json = await res.json();
                if (!json.ok) {
                    out.textContent = json.message || 'Failed';
                    return;
                }

                out.innerHTML = `
                    <div><b>ID:</b> ${json.user.id}</div>
                    <div><b>Username:</b> ${json.user.username}</div>
                    <div><b>Plan:</b> ${json.user.plan}</div>
                    <div><b>Created:</b> ${json.user.createdAt}</div>
                    <hr style="border-color:#2a2a2a;">
                    <div><b>Total Sessions:</b> ${json.stats.totalSessions}</div>
                    <div><b>Active Sessions:</b> ${json.stats.activeSessions}</div>
                    <div><b>Last Login:</b> ${json.stats.lastLogin ?? 'Never'}</div>
                `;
            } catch (e) {
                out.textContent = 'Request failed';
            }
        }

        loadBtn.addEventListener('click', loadUser);
    </script>
</body>
</html>
