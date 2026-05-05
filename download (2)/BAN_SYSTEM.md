# Ban and Enforcement System

This project now includes a server-authoritative enforcement pipeline:

- Deny session issuance at login for restricted accounts.
- Re-check restrictions for authenticated sessions on protected pages.
- Record all enforcement and appeals in dedicated audit tables.
- Ingest anti-fraud signals and keep per-user risk scores.

## Data Model

Tables are auto-created by `ensure_enforcement_tables()` in `includes/ban_system.php`:

- `enforcement_actions`
- `ban_appeals`
- `enforcement_audit`
- `fraud_signals`
- `fraud_scores`

## Core Files

- `includes/ban_system.php` - shared enforcement/fraud functions.
- `includes/auth.php` - middleware-like enforcement checks in `check_auth()`.
- `login.php` - blocks session/token issuance when restriction is active.
- `access-restricted.php` - user-facing restricted page with appeal submission.
- `admin/enforcement.php` - admin console for create/lift/appeal review.
- `api/enforcement.php` - admin API for create/lift/list.
- `api/appeals.php` - user/admin appeal API.
- `api/signals.php` - anti-fraud signal ingestion.

## API Endpoints

### `POST /api/enforcement.php`

Create action (`action=create`) or lift (`action=lift`), admin session required.

Create payload fields:

- `action_type`: `warning`, `temp_suspension`, `permanent_ban`
- `reason`: string
- Optional targets: `user_id`, `account_identifier`, `device_fingerprint`
- Optional `expires_at` (temp suspension)

Lift payload fields:

- `enforcement_id`
- Optional `lift_reason`

### `GET /api/enforcement.php`

List latest enforcement entries (admin session required).

### `POST /api/appeals.php`

Submit user appeal:

- `enforcement_id`
- `message`

### `PATCH /api/appeals.php`

Resolve appeal (admin session):

- `appeal_id`
- `status`: `under_review`, `accepted`, `rejected`
- Optional `response`

### `GET /api/appeals.php`

- Admin: list all recent appeals
- User: list own appeals

### `POST /api/signals.php`

Signal ingestion (API key):

- `api_key`
- `user_id`
- `signal_type`
- `signal_value`
- Optional `metadata` (JSON object)

## Progressive Enforcement

Recommended flow:

1. `warning`
2. `temp_suspension` with `expires_at`
3. `permanent_ban` when abuse continues

Each step is auditable in `enforcement_audit`.

## Device Fingerprinting and Legal Basis

`get_request_device_fingerprint()` is disabled by default.  
Enable only if you have explicit consent and a valid legal basis in your jurisdiction.

## Operational Notes

- Replace default API key placeholder in `api/signals.php`.
- Restriction message shown to users: `Access restricted. Contact support.`
- Consider adding CSRF protection for all admin forms in a follow-up hardening pass.