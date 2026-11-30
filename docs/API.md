# REST API

JSON over HTTP. Everything except login and sign-up needs `Authorization: Bearer <token>`. Errors look like `{"error":"..."}`. Status codes: 400 bad input, 401 not signed in, 403 not allowed, 404 not found, 405 wrong method, 409 conflict with the current state (seat taken, already paid...), 413 body over 64 KB, 429 too many attempts.

| Method and path | Who | What |
|---|---|---|
| `POST /api/signup` `{username, password, role}` | anyone | Customers are active at once; `STAFF` and `ADMIN` wait for approval. |
| `POST /api/login` `{username, password}` | anyone | Returns `{token, username, role, expiresAt}`. Five wrong tries lock the user for 60 s. |
| `POST /api/logout`, `GET /api/me`, `POST /api/me/password` | signed in | |
| `GET /api/accounts`, `POST /api/accounts/{user}/approve\|reject\|reset-password` | admin | |
| `GET /api/summary` | signed in | Numbers for the dashboard, depends on the role. |
| `GET /api/layouts`, `GET /api/promo-kinds` | signed in | Names to fill in forms. |
| `GET /api/events` | signed in | List (no seat map). |
| `POST /api/events` | admin | `{name, venue, description, startsAt, saleClosesAt?, basePriceCents, layout, maxSeatsPerOrder}`; times like `2027-03-01T19:00:00Z`. |
| `GET /api/events/{id}` | signed in | Event with the seat map as a tree (`type: group` with `children`, or `type: seat` with `category`, `status`, `priceCents`). Who holds a seat is never shown. |
| `POST /api/events/{id}/cancel` | admin | Cancels and refunds every booking. |
| `GET /api/events/{id}/report/{csv\|text\|html}` | admin | `{filename, contentType, content}`. |
| `GET /api/events/{id}/bookings`, `GET /api/events/{id}/tickets` | staff, admin | |
| `GET /api/bookings` | customer | My bookings. |
| `POST /api/bookings` `{eventId, seatIds[]}` or `{eventId, count}` | customer | Holds seats (or the best available). |
| `GET /api/bookings/{id}` | owner, staff, admin | |
| `POST /api/bookings/{id}/promo` `{code}` | owner | Empty code removes the promo. |
| `POST /api/bookings/{id}/pay` `{cardToken}` | owner | Test tokens: `tok_visa`, `tok_declined`, `tok_broke`, `tok_error`. |
| `POST /api/bookings/{id}/cancel` | owner, admin | |
| `GET /api/tickets` | customer | My tickets. |
| `GET /api/tickets/{code}`, `POST /api/tickets/{code}/check-in` | staff, admin | |
| `GET /api/promos`, `POST /api/promos` `{code, kind, value, maxUses, eventId?, validFrom?, validUntil?}` | admin | |
| `GET /api/audit` | admin | Latest actions, newest first. |

Every request switches the shared `SessionContext` to the role of the token before calling a service, and expires old holds first.

## Quick test with curl

Start the web server first with `bash scripts/run-web.sh`. The examples below assume it is listening on `http://localhost:8080` and that you have a customer account.

Log in and capture the bearer token (requires `jq`):

```bash
BASE_URL="http://localhost:8080"
read -r -p "Username: " TIX_USERNAME
read -r -s -p "Password: " TIX_PASSWORD
printf '\\n'
LOGIN_RESPONSE=$(curl -fsS -X POST "$BASE_URL/api/login" \
  -H "Content-Type: application/json" \
  -d "$(jq -n --arg username "$TIX_USERNAME" --arg password "$TIX_PASSWORD" \
    '{username: $username, password: $password}')")
TOKEN=$(printf '%s' "$LOGIN_RESPONSE" | jq -r '.token')
unset TIX_PASSWORD
```

List events:

```bash
curl -fsS "$BASE_URL/api/events" \
  -H "Authorization: Bearer $TOKEN" | jq
```

Create a booking by replacing the example event and seat identifiers with values from an event's seat map:

```bash
curl -fsS -X POST "$BASE_URL/api/bookings" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"eventId":"EVENT_ID","seatIds":["SEAT_ID"]}' | jq
```

The booking request places a temporary hold on the selected seat(s). Continue with the booking ID returned by the response to apply a promo code or pay, using the endpoints in the table above. Use only the project's test payment tokens; this is a practice application, not a real payment service.

For a Codespaces environment, use the forwarded port's URL as `BASE_URL` instead of `http://localhost:8080`. Do not paste passwords, bearer tokens, or the contents of `.env` into issues, pull requests, or committed files.
