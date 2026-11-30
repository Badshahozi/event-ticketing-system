# ADR-0011: Proxy for roles, and web security rules

Status: accepted · Date: milestone M3

## Context
Three roles use the same services through two front ends. A permission check that lives in the front end can be forgotten; one that lives in the service mixes rules.

## Options
* (A) Role checks in the REST API only.
* (B) Role checks inside each service.
* (C) Protection Proxy: `Secured*Service` implements the same interface as the real service and checks `SessionContext` first.

## Decision
(C). The web API sets the session to the role of the authenticated token on every request; the console sets it when the role is switched. A customer who names themselves "admin" is still a customer, because the role comes from the account, not from the name (`ProxyTest.theSessionRoleDecidesNotTheUsernameChosenByTheCaller`).

Web rules: a bearer token (not a cookie, so no CSRF), PBKDF2 password hashes, a lock after five wrong passwords, a limit on sign-ups, staff and admin accounts need approval, a strict Content-Security-Policy (`script-src 'self'`, no inline code), every server value escaped with `esc()` before it is shown, reports shown as text, CSV cells that start with `=`, `+`, `-`, `@` are prefixed, request bodies over 64 KB are refused, and the server handles one request at a time so the shared `SessionContext` is never mixed between users.

## Consequences
* The same rules apply to the console and the web site, and `ProxyTest` tests them without HTTP.
* The shared mutable session is only safe because the server is single-threaded. This is a known limit (see `LIMITATIONS.md`); a multi-threaded server would need a session per request.

Register row: 4. Tests: `ProxyTest`, `ApiTest`, `WebAssetsTest`, `WebServerTest`.
