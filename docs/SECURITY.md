# Security notes

What is protected and how (details in ADR-0011):

* **Passwords:** salted PBKDF2-HMAC-SHA256 hashes, never stored or logged in clear; at least 8 characters; temporary passwords from the administrator are random.
* **Sign-in:** random bearer tokens that expire after 8 hours; five wrong passwords lock the user for 60 seconds; sign-ups are rate limited; staff and organiser accounts need approval; changing a password signs out other sessions.
* **Roles:** `Secured*Service` (Proxy) checks the role before every call, for the web site and the console. The role comes from the account, never from what the user types.
* **Owner account:** `admin` always comes from `.env` (`TIX_ADMIN_PASSWORD`), which is not committed (`.gitignore`).
* **Browser:** Content-Security-Policy `default-src 'self'` with no inline scripts or styles and no `eval`; `X-Frame-Options: DENY`; `nosniff`; no CORS; no cookies. Every value from the server goes through `esc()`; reports are shown as text. `WebAssetsTest` guards these rules.
* **Input:** JSON bodies are limited to 64 KB; ids and codes are looked up, never used as file paths (the outbox sanitises recipient names); CSV cells that start with `=`, `+`, `-` or `@` are neutralised.
* **Payments:** no real card is ever used. The gateway is a local stand-in with test tokens; nothing is sent to any network.

Not done on purpose (see LIMITATIONS): HTTPS (put a reverse proxy in front), two-factor sign-in, per-IP rate limits, password-breach checks.
