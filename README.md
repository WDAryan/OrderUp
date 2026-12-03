# OrderUp

OrderUp is a campus food pre-ordering and demand-management system built with React, Spring Boot, and PostgreSQL. It supports student/staff ordering, canteen administration, kitchen workflows, and pickup verification.

## What is implemented

- Public project pages: an interactive overview (`/#about`) and a beginner build tutorial (`/#learn`).
- Student/staff registration and sign-in with BCrypt-hashed passwords and bearer JWTs.
- Admin-managed categorized food catalog, daily menus, availability, pricing, and meal-session times.
- Order history, price snapshots, cutoff-aware changes/cancellation, and admin payment recording.
- Kitchen order status tracking and demand totals released after the settlement grace period.
- Secure, one-time QR pickup tokens and manual order-ID verification.
- Responsive role workspaces for menu browsing/cart/checkout, administration, kitchen queue, and pickup verification.
- Admin dashboard with daily orders, confirmed revenue, meals served, collection rate, and meal-session summaries; order, demand, user, menu, and settings views.
- Operational account provisioning for kitchen and pickup staff.

Payment gateway integration is intentionally deferred. Orders start as `PENDING_PAYMENT`; an administrator records an offline payment after receiving it, which confirms the order and allows kitchen processing. Do not mark an order paid before receiving payment.

## Requirements

- Java 21
- Node.js and npm
- PostgreSQL

## Windows setup

1. Install PostgreSQL and make sure its service is running.
2. Open PowerShell in `backend` and create the local database:

   ```powershell
   .\scripts\create-database.ps1
   ```

   The script prompts for the PostgreSQL `postgres` account password without saving it. The migrations create the core schema and breakfast, lunch, and dinner sessions.

3. Provision the first canteen administrator:

   ```powershell
   .\scripts\create-admin.ps1
   ```

   The script securely prompts for the administrator details and PostgreSQL password. It refuses to run if an administrator already exists. Start the regular backend after provisioning.

4. Start the backend from `backend`:

   ```powershell
   .\run-local.ps1
   ```

   Enter the PostgreSQL password at the secure prompt. The script selects the installed JDK 21 and generates a temporary JWT signing key for this local run. Both secrets are removed from the PowerShell environment when the process exits. Tokens issued during a local run become invalid when the application restarts. On startup, Flyway applies any pending migrations.

5. In another PowerShell window, start the React app:

   ```powershell
   cd ..\frontend
   npm install
   npm run dev
   ```

   Open the Vite URL printed in the terminal (normally `http://localhost:5173`). During development, Vite proxies `/api` requests to the backend at `http://localhost:8080` by default, keeping browser requests same-origin. Set `VITE_API_BASE_URL` before starting Vite to use a different or direct backend URL.

The backend uses `jdbc:postgresql://localhost:5432/smartcanteen` and the `postgres` role by default. Override these non-secret values with the `DB_URL` and `DB_USERNAME` environment variables when needed. `DB_PASSWORD` is required; do not commit credentials. Set `FRONTEND_ORIGIN` if the frontend is served from a different origin.

## Roles and workflows

- **Student/staff:** create an account from the sign-in page, search and filter published menus by category, manage a cart, review an itemized bill before confirming an order, edit/cancel before cutoff, view history, and display a pickup QR for eligible orders. No online payment is taken; orders remain pending until an administrator records payment received offline.
- **Canteen admin:** sign in with the provisioned account to manage the catalog and menus, review/filter all orders, view demand reports and registered accounts, set session timings, view dashboard metrics, provision kitchen/pickup accounts, and record received offline payments.
- **Kitchen staff:** use the live queue to move confirmed orders through `PREPARING` and `READY`; view final demand once the cutoff plus five-minute settlement window has passed.
- **Pickup staff:** scan/type the pickup token or enter an order ID. Verification marks a `READY` order as collected. Pickup is blocked until the meal service starts and tokens can only be used once.

Meal service times use the `Asia/Kolkata` business timezone. Ordering closes exactly two hours before service begins. An additional five-minute grace period is used before final demand is exposed.

## API overview

All protected routes require `Authorization: Bearer <access-token>`.

### Authentication and accounts

- `POST /api/auth/register` creates a student or staff account and returns a bearer token. Registration cannot assign privileged roles.
- `POST /api/auth/login` verifies credentials and returns a bearer token.
- `POST /api/admin/accounts` creates a kitchen or pickup account; requires `CANTEEN_ADMIN`.
- `GET /api/admin/accounts` lists registered accounts without returning password hashes; requires `CANTEEN_ADMIN`.
- Access tokens last one hour by default. Set `JWT_ACCESS_TOKEN_TTL` to an ISO-8601 duration to override it.

### Meal sessions, catalog, and menus

- `GET /api/meal-sessions` returns the configured breakfast, lunch, and dinner sessions.
- `PUT /api/admin/meal-sessions/{sessionId}/timing` updates default service hours; requires `CANTEEN_ADMIN`. Times use `HH:mm:ss`.
- `GET /api/admin/food-items` lists catalog entries and their categories; `POST /api/admin/food-items` creates one with an optional category (defaults to `Uncategorized`).
- `PUT /api/admin/food-items/{foodItemId}` edits the entry, category, or active status; `DELETE /api/admin/food-items/{foodItemId}` deactivates it.
- `POST /api/admin/menus` creates a draft for a date and meal session. `serviceStartTime` can override the configured default.
- `GET /api/admin/menus?date=YYYY-MM-DD` lists that day's menus. Add items with `POST /api/admin/menus/{menuId}/items`; publish with `POST /api/admin/menus/{menuId}/publish`.
- `PATCH /api/admin/menu-items/{menuItemId}` changes availability; `PATCH /api/admin/menu-items/{menuItemId}/price` updates the price while changes are allowed.
- `DELETE /api/admin/menus/{menuId}/items/{menuItemId}` removes an item from a draft.
- `GET /api/menus?date=YYYY-MM-DD&session=BREAKFAST` returns a published customer-facing menu.

### Orders and offline payment recording

- `POST /api/orders` places an order for a published menu. Orders begin as `PENDING_PAYMENT`.
- `GET /api/orders/my` lists the authenticated customer's orders; `GET /api/orders/{orderId}` returns one owned order.
- `PUT /api/orders/{orderId}` edits an unpaid order; `POST /api/orders/{orderId}/cancel` cancels it. Both are cutoff-limited.
- `GET /api/admin/orders/pending-payment` lists orders awaiting payment for the administrator.
- `GET /api/admin/orders?date=YYYY-MM-DD&session=BREAKFAST&status=READY` lists admin orders with optional date, meal-session, and status filters.
- `POST /api/admin/orders/{orderId}/confirm-offline-payment` records a successful offline payment and confirms the order. Call this only after payment has been received.

### Kitchen, reporting, and pickup

- `GET /api/kitchen/orders?date=YYYY-MM-DD&session=BREAKFAST` lists confirmed/preparing/ready orders.
- `PATCH /api/kitchen/orders/{orderId}/status` advances an order to `PREPARING` or `READY`.
- `GET /api/kitchen/demand?date=YYYY-MM-DD&session=BREAKFAST` returns the final item totals after the settlement deadline.
- `GET /api/admin/dashboard?date=YYYY-MM-DD` returns daily counts, confirmed revenue, collected meal quantity, and session summaries.
- `POST /api/orders/{orderId}/pickup-token` issues or rotates the owner's pickup token once their order is confirmed.
- `POST /api/pickup/verify` accepts exactly one of `{"token":"..."}` or `{"orderId":123}` and marks a ready order collected. Requires `PICKUP_STAFF` or `CANTEEN_ADMIN`.

## Security and deployment notes

- Passwords are stored as BCrypt hashes; JWT signing keys and database passwords are not stored in source.
- For deployments, provide a persistent, randomly generated Base64 JWT key of at least 256 bits using `JWT_SECRET`. Do not reuse the development key or commit it to source control.
- Configure `FRONTEND_ORIGIN` and `VITE_API_BASE_URL` for the deployed origins, and use HTTPS in production.
- The initial migration creates users, meal sessions, food items, menus, orders, order items, payments, and pickup records with relational and lifecycle constraints.
