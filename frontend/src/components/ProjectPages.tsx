import { useEffect, useState } from 'react'
import type { AuthResponse } from '../types'
import './ProjectPages.css'

type ProjectPage = 'about' | 'learn'

const orderExample = `await apiRequest('/api/orders', {
  method: 'POST',
  body: jsonBody({
    menuId: 17,
    items: [{ menuItemId: 42, quantity: 2 }],
  }),
})`

const responseExample = `{
  "id": 103,
  "menuDate": "2026-12-03",
  "session": "LUNCH",
  "totalAmount": 170.00,
  "status": "PENDING_PAYMENT",
  "items": [
    { "menuItemId": 42, "name": "Masala dosa",
      "quantity": 2, "unitPrice": 85.00, "lineTotal": 170.00 }
  ]
}`

const beginnerOrderExample = `// The browser sends item IDs and quantities—not prices.
const order = await apiRequest<CustomerOrder>('/api/orders', {
  method: 'POST',
  body: jsonBody({
    menuId: selectedMenu.id,
    items: cartItems.map((item) => ({
      menuItemId: item.id,
      quantity: cart[item.id],
    })),
  }),
})`

const controllerExample = `@PostMapping
@PreAuthorize("hasAnyRole('STUDENT', 'STAFF')")
public ResponseEntity<OrderResponse> create(
    @AuthenticationPrincipal UserDetails user,
    @Valid @RequestBody CreateOrderRequest request) {
  return ResponseEntity.status(HttpStatus.CREATED)
      .body(orderService.create(user.getUsername(), request));
}`

const orderRuleExample = `// Simplified: the server checks the current menu and cutoff.
if (menu.getStatus() != MenuStatus.PUBLISHED) {
  throw new OrderConflictException("Menu is not open.");
}
if (!clock.instant().isBefore(menu.getOrderingCutoffAt())) {
  throw new OrderConflictException("Ordering cutoff has passed.");
}
// Calculate the total from database menu prices and save a price snapshot.`

const powerShellSetup = `# Terminal 1 — backend (from the backend folder)
.\\scripts\\create-database.ps1
.\\scripts\\create-admin.ps1
.\\run-local.ps1

# Terminal 2 — frontend (from the frontend folder)
npm install
npm run dev`

const frontendScaffold = `npm create vite@latest frontend -- --template react-ts
cd frontend
npm install
npm install qrcode.react`

const firstApiExample = `const menu = await apiRequest<DailyMenu>(
  '/api/menus?date=2026-12-03&session=LUNCH',
)

console.log(menu.items.map((item) => ({
  name: item.name,
  price: item.price,
  available: item.available,
})))`

function PageHeader({ user }: { user: AuthResponse | null }) {
  const returnHref = user?.role === 'CANTEEN_ADMIN' ? '#admin/dashboard' : '#'

  return (
    <header className="guide-header">
      <a className="guide-brand" href={returnHref}>
        <span className="brand-mark">OU</span>
        <span>OrderUp</span>
      </a>
      <nav className="guide-nav" aria-label="Project pages">
        <a href="#about">Project details</a>
        <a href="#learn">Build tutorial</a>
      </nav>
      {user ? (
        <a className="button secondary" href={returnHref}>Return to app</a>
      ) : (
        <a className="button primary" href="#">Sign in</a>
      )}
    </header>
  )
}

function PageFooter({ user }: { user: AuthResponse | null }) {
  const returnHref = user?.role === 'CANTEEN_ADMIN' ? '#admin/dashboard' : '#'
  return (
    <footer className="guide-footer">
      <a className="guide-brand" href={returnHref}>
        <span className="brand-mark">OU</span>
        <span>OrderUp</span>
      </a>
      <span>Project guide · Built for curious beginners</span>
      <a href="#about">Back to top ↑</a>
    </footer>
  )
}

function DemoOrder() {
  const [quantity, setQuantity] = useState(0)
  const [placed, setPlaced] = useState(false)
  const total = quantity * 85

  return (
    <div className="demo-card">
      <div className="demo-topline">
        <span className="live-dot" />
        INTERACTIVE SAMPLE · DEMO DATA
      </div>
      <div className="demo-dish">
        <span className="demo-dish-icon" aria-hidden="true">✦</span>
        <div>
          <strong>Masala dosa</strong>
          <span>Breakfast · ₹85.00</span>
        </div>
        <div className="demo-quantity">
          <button
            aria-label="Remove one sample dosa"
            disabled={quantity === 0}
            onClick={() => {
              setQuantity((count) => Math.max(count - 1, 0))
              setPlaced(false)
            }}
            type="button"
          >
            −
          </button>
          <span>{quantity}</span>
          <button
            aria-label="Add one sample dosa"
            onClick={() => {
              setQuantity((count) => count + 1)
              setPlaced(false)
            }}
            type="button"
          >
            +
          </button>
        </div>
      </div>
      <div className="demo-total">
        <span>Sample total</span>
        <strong>₹{total.toFixed(2)}</strong>
      </div>
      <button
        className="button primary wide"
        disabled={quantity === 0}
        onClick={() => setPlaced(true)}
        type="button"
      >
        Place demo order
      </button>
      {placed && (
        <p className="demo-result" role="status">
          Demo order ready: {quantity} × Masala dosa · ₹{total.toFixed(2)}. This simulation does not create a real order.
        </p>
      )}
      <p className="demo-caption">
        Try the quantity controls. This page uses sample data only; sign in to use the connected application.
      </p>
    </div>
  )
}

function AboutPage() {
  return (
    <>
      <section className="guide-hero about-hero">
        <div className="guide-hero-copy">
          <p className="guide-kicker">THE PROJECT, EXPLAINED</p>
          <h1>A canteen system that connects the whole meal journey.</h1>
          <p className="guide-lede">
            OrderUp brings menu planning, pre-orders, kitchen preparation, and pickup into one
            practical campus workflow. Explore the sample order, then inspect the real request and response.
          </p>
          <div className="hero-actions">
            <a className="button primary" href="#about-demo">Try the sample order</a>
            <a className="button secondary" href="#learn">Learn how to build it</a>
          </div>
          <div className="stack-chips" aria-label="Technology stack">
            <span>React + TypeScript</span>
            <span>Spring Boot + Java 21</span>
            <span>PostgreSQL + Flyway</span>
          </div>
        </div>
        <div className="hero-illustration" aria-hidden="true">
          <div className="hero-plate"><span>OU</span></div>
          <span className="float-card float-card-top">Menu published <b>✓</b></span>
          <span className="float-card float-card-bottom">Order ready <b>12:30</b></span>
        </div>
      </section>

      <section className="guide-section" id="about-purpose">
        <div className="section-intro">
          <p className="guide-kicker">WHY IT EXISTS</p>
          <h2>Make busy meal times easier to manage.</h2>
          <p>
            Canteens need a dependable count before preparing food. Customers need a clear menu,
            a simple way to order ahead, and confidence that the right meal is ready at pickup.
            OrderUp gives each role a focused view of the same order lifecycle.
          </p>
        </div>
        <div className="value-grid">
          <article className="value-card"><span>01</span><h3>Order ahead</h3><p>Students and staff browse published menus and submit item quantities before the ordering cutoff.</p></article>
          <article className="value-card"><span>02</span><h3>Prepare with a count</h3><p>The kitchen sees confirmed orders, moves them through preparation, and gets final demand totals after the grace period.</p></article>
          <article className="value-card"><span>03</span><h3>Verify pickup</h3><p>Pickup staff verify a one-time QR token or order ID and record the collection time.</p></article>
        </div>
      </section>

      <section className="guide-section guide-section-tint">
        <div className="section-heading">
          <div><p className="guide-kicker">HOW THE PARTS CONNECT</p><h2>Three layers, one source of truth.</h2></div>
          <p>The React app calls a role-protected API. Spring Boot enforces the rules; PostgreSQL keeps the records.</p>
        </div>
        <div className="architecture-flow">
          <article className="architecture-card">
            <span className="architecture-icon">UI</span><p className="guide-kicker">FRONTEND</p>
            <h3>React + TypeScript</h3><p>Forms, role-based workspaces, accessible status views, and pickup QR display.</p>
            <code>frontend/src/</code>
          </article>
          <span className="flow-arrow" aria-hidden="true">→</span>
          <article className="architecture-card architecture-highlight">
            <span className="architecture-icon">API</span><p className="guide-kicker">BACKEND</p>
            <h3>Spring Boot</h3><p>Authentication, authorization, order rules, reports, and validated REST endpoints.</p>
            <code>backend/src/main/java/</code>
          </article>
          <span className="flow-arrow" aria-hidden="true">→</span>
          <article className="architecture-card">
            <span className="architecture-icon">DB</span><p className="guide-kicker">DATABASE</p>
            <h3>PostgreSQL</h3><p>Accounts, menus, price snapshots, orders, successful payments, and pickup records.</p>
            <code>backend/src/main/resources/db/</code>
          </article>
        </div>
        <div className="architecture-note">
          <strong>Schema changes are versioned.</strong>
          <span>Flyway applies ordered SQL migrations when the backend starts, so every developer can build the same database structure.</span>
        </div>
      </section>

      <section className="guide-section">
        <div className="section-heading">
          <div><p className="guide-kicker">THE DATABASE, IN PLAIN LANGUAGE</p><h2>What information is stored?</h2></div>
          <p>These are the main records and how they relate. A single order belongs to one customer and one published menu.</p>
        </div>
        <div className="entity-grid">
          <article><b>users</b><span>Login identity, BCrypt password hash, and role.</span></article>
          <article><b>meal_sessions</b><span>Breakfast, lunch, and dinner defaults and active state.</span></article>
          <article><b>food_items</b><span>Reusable food names, descriptions, and active state.</span></article>
          <article><b>daily_menus</b><span>One date/session, service time, derived cutoff, and publish status.</span></article>
          <article><b>menu_items</b><span>Menu-to-food link, menu price, and availability.</span></article>
          <article><b>orders</b><span>Customer, menu, total, status, and timestamps.</span></article>
          <article><b>order_items</b><span>Quantity and unit-price snapshot for each ordered menu item.</span></article>
          <article><b>payments</b><span>Payment amount and status. Offline confirmations are stored as settled success records.</span></article>
          <article><b>pickup_records</b><span>Token hash and collection details; raw QR token is not stored.</span></article>
        </div>
        <div className="relationship-line">
          <strong>Relationship sketch</strong>
          <span>User 1 → many Orders · DailyMenu 1 → many MenuItems · Order 1 → many OrderItems · Order → Payment / PickupRecord</span>
        </div>
      </section>

      <section className="guide-section guide-section-tint">
        <div className="section-heading">
          <div><p className="guide-kicker">TRUST AND BUSINESS RULES</p><h2>What the server protects.</h2></div>
          <p>Important rules live in the backend, not just in buttons or browser code.</p>
        </div>
        <div className="security-grid">
          <article><span>01</span><h3>Sign-in</h3><p>Passwords are hashed with BCrypt. The API returns a signed bearer token that expires after one hour by default.</p></article>
          <article><span>02</span><h3>Role checks</h3><p>Registration can create customer accounts only. Admin, kitchen, and pickup operations require their assigned roles.</p></article>
          <article><span>03</span><h3>Ownership</h3><p>Customer order reads, edits, cancellations, and pickup-token requests are restricted to that customer's own orders.</p></article>
          <article><span>04</span><h3>Trusted prices</h3><p>Order totals come from saved menu prices. Each order item keeps the price used at purchase time.</p></article>
          <article><span>05</span><h3>Pickup tokens</h3><p>Tokens use secure random bytes; only a SHA-256 hash is saved. A token can be replaced and collection is one-time.</p></article>
          <article><span>06</span><h3>Database safety</h3><p>Foreign keys, uniqueness rules, checks, transactions, and row locks help protect concurrent operations.</p></article>
        </div>
      </section>

      <section className="guide-section">
        <div className="section-heading">
          <div><p className="guide-kicker">API MAP</p><h2>What talks to what?</h2></div>
          <p>The React app sends HTTP requests; Spring Security checks the bearer token and the route checks the user's role.</p>
        </div>
        <div className="api-map">
          <article><b>Authentication</b><code>POST /api/auth/register</code><code>POST /api/auth/login</code></article>
          <article><b>Menus</b><code>GET /api/menus?date=…&amp;session=…</code><code>POST /api/admin/menus</code></article>
          <article><b>Customer orders</b><code>POST /api/orders</code><code>GET /api/orders/my</code><code>PUT /api/orders/{'{orderId}'}</code></article>
          <article><b>Admin</b><code>GET /api/admin/dashboard?date=…</code><code>POST /api/admin/orders/{'{orderId}'}/confirm-offline-payment</code></article>
          <article><b>Kitchen</b><code>GET /api/kitchen/orders?date=…&amp;session=…</code><code>GET /api/kitchen/demand?date=…&amp;session=…</code></article>
          <article><b>Pickup</b><code>POST /api/orders/{'{orderId}'}/pickup-token</code><code>POST /api/pickup/verify</code></article>
        </div>
        <p className="api-map-note">Protected requests include <code>Authorization: Bearer &lt;token&gt;</code>. The shared frontend helper in <code>frontend/src/api.ts</code> adds it automatically after sign-in.</p>
      </section>

      <section className="guide-section">
        <div className="section-heading">
          <div><p className="guide-kicker">WHO USES IT</p><h2>Each role gets only the tools it needs.</h2></div>
          <p>Privileged accounts are provisioned by the canteen; public sign-up is limited to customers.</p>
        </div>
        <div className="role-grid">
          <article className="role-card"><span className="role-emoji">🍽</span><h3>Student / staff</h3><p>Register, browse a menu, place and manage orders, track status, and show a pickup QR.</p><code>STUDENT · STAFF</code></article>
          <article className="role-card"><span className="role-emoji">⚙</span><h3>Canteen admin</h3><p>Manage the food catalog, menus, pricing, service times, staff accounts, and offline payment records.</p><code>CANTEEN_ADMIN</code></article>
          <article className="role-card"><span className="role-emoji">♨</span><h3>Kitchen staff</h3><p>See confirmed orders, mark them preparing or ready, and check final item demand.</p><code>KITCHEN_STAFF</code></article>
          <article className="role-card"><span className="role-emoji">✓</span><h3>Pickup staff</h3><p>Verify the token or order ID, then record a ready order as collected.</p><code>PICKUP_STAFF</code></article>
        </div>
      </section>

      <section className="guide-section guide-section-tint">
        <div className="section-heading">
          <div><p className="guide-kicker">THE ORDER JOURNEY</p><h2>From draft menu to collected meal.</h2></div>
          <p>The backend uses explicit states so that a payment or pickup cannot silently skip a step.</p>
        </div>
        <div className="journey">
          {[
            ['01', 'Plan', 'An admin creates a dated draft menu and adds active catalog items with prices.'],
            ['02', 'Publish', 'The published menu becomes visible to customers for its date and meal session.'],
            ['03', 'Order', 'The server validates item availability and calculates the total from database prices.'],
            ['04', 'Confirm', 'An admin records an offline payment after receiving it; the order becomes confirmed.'],
            ['05', 'Prepare', 'Kitchen staff advance the order: CONFIRMED → PREPARING → READY.'],
            ['06', 'Collect', 'Pickup staff verify a one-time token or ID; READY → COLLECTED.'],
          ].map(([number, title, detail]) => (
            <article className="journey-step" key={number}>
              <span>{number}</span><div><h3>{title}</h3><p>{detail}</p></div>
            </article>
          ))}
        </div>
        <div className="rule-callout">
          <strong>Two important timers</strong>
          <span>Orders close exactly 2 hours before service begins. Final demand is hidden until 5 minutes after that cutoff so late payment confirmations can settle.</span>
        </div>
      </section>

      <section className="guide-section">
        <div className="section-heading">
          <div><p className="guide-kicker">TRY IT YOURSELF</p><h2>A small example of the customer experience.</h2></div>
          <p>Below is an interactive demonstration, followed by the request the real app sends to the API.</p>
        </div>
        <div className="example-grid" id="about-demo">
          <DemoOrder />
          <div className="example-code">
            <div className="code-heading"><span>REAL FRONTEND REQUEST</span><span>TypeScript</span></div>
            <pre><code>{orderExample}</code></pre>
            <div className="code-heading"><span>EXAMPLE SERVER RESPONSE</span><span>JSON</span></div>
            <pre><code>{responseExample}</code></pre>
            <p className="code-explainer">Notice the browser sends quantities, while the server returns the saved total and status. Prices are calculated and snapshotted on the server.</p>
          </div>
        </div>
      </section>

      <section className="guide-section guide-cta">
        <div><p className="guide-kicker">READY TO EXPLORE THE CODE?</p><h2>Start with the beginner build guide.</h2><p>It explains the setup, architecture, first API call, and how each feature is added.</p></div>
        <a className="button primary" href="#learn">Open the build tutorial <span aria-hidden="true">→</span></a>
      </section>
    </>
  )
}

function TutorialPage({ user }: { user: AuthResponse | null }) {
  return (
    <>
      <section className="guide-hero tutorial-hero">
        <div className="guide-hero-copy">
          <p className="guide-kicker">A FRIENDLY, STEP-BY-STEP GUIDE</p>
          <h1>Build OrderUp from scratch—even if this is your first project.</h1>
          <p className="guide-lede">
            We will start with the big picture, install the tools, run the app, and then follow one order
            through the frontend, backend, and database. You do not need to understand everything at once.
          </p>
          <div className="hero-actions">
            <a className="button primary" href="#lesson-1">Start lesson 1</a>
            <a className="button secondary" href="#about">See the project overview</a>
          </div>
        </div>
        <aside className="learning-card">
          <p className="guide-kicker">LEARNING PATH</p>
          <div><b>01</b><span>Understand the app</span></div>
          <div><b>02</b><span>Run the database + API</span></div>
          <div><b>03</b><span>Connect the frontend</span></div>
          <div><b>04</b><span>Follow a complete order</span></div>
          <div><b>05</b><span>Test and improve</span></div>
          <span className="learning-estimate">Go at your own pace · No payment gateway needed</span>
        </aside>
      </section>

      <section className="guide-section" id="lesson-1">
        <div className="lesson-heading">
          <span className="lesson-number">01</span>
          <div><p className="guide-kicker">START WITH THE IDEA</p><h2>What are we building?</h2></div>
        </div>
        <p className="lesson-copy">
          Imagine a college canteen with a web app. An admin publishes a lunch menu. A student orders two items.
          The server checks that the menu is still open, calculates the price, and saves the order. Staff then
          prepare and hand it over. This is a <strong>full-stack application</strong>: a website, a server, and a database working together.
        </p>
        <div className="beginner-glossary">
          <article><strong>Frontend</strong><span>The screens and buttons the person uses. Here: React and TypeScript.</span></article>
          <article><strong>Backend</strong><span>The trusted server that applies rules and answers API requests. Here: Java and Spring Boot.</span></article>
          <article><strong>Database</strong><span>Persistent, organized storage. Here: PostgreSQL, changed using Flyway migrations.</span></article>
          <article><strong>API</strong><span>The agreed request/response format that lets the frontend and backend communicate.</span></article>
        </div>
      </section>

      <section className="guide-section guide-section-tint">
        <div className="lesson-heading">
          <span className="lesson-number">02</span>
          <div><p className="guide-kicker">GET YOUR TOOLS READY</p><h2>Install the prerequisites.</h2></div>
        </div>
        <p className="lesson-copy">Use the versions already selected for this project. On Windows, run the commands below in PowerShell.</p>
        <div className="prerequisite-grid">
          <article><span>☕</span><h3>Java 21</h3><p>Runs the Spring Boot backend. Check it with <code>java -version</code>.</p></article>
          <article><span>📦</span><h3>Node.js + npm</h3><p>Runs the React development tools. Check with <code>node -v</code> and <code>npm -v</code>.</p></article>
          <article><span>🐘</span><h3>PostgreSQL</h3><p>Stores users, menus, orders, payments, and pickup records.</p></article>
          <article><span>🧰</span><h3>VS Code</h3><p>Open the project folder and use two integrated terminals—one per server.</p></article>
        </div>
        <div className="scaffold-guide">
          <div>
            <p className="guide-kicker">STARTING FROM AN EMPTY FOLDER?</p>
            <h3>Create the two application skeletons first.</h3>
            <p>
              Vite creates the React + TypeScript frontend. For the backend, open Spring Initializr
              and choose Maven, Java 21, and these dependencies: Spring Web, Spring Security,
              Spring Data JPA, Validation, PostgreSQL Driver, and Flyway Migration. Generate and
              unzip it into <code>backend</code>.
            </p>
          </div>
          <div className="code-panel">
            <div className="code-heading"><span>FRONTEND SCAFFOLD</span><span>PowerShell</span></div>
            <pre><code>{frontendScaffold}</code></pre>
          </div>
          <p className="scaffold-followup">
            Then add the database migrations, backend packages, role-aware API client, and screens
            in lessons 4–8. The commands in the next lesson are for running this already-prepared
            repository; they do not overwrite or regenerate it.
          </p>
        </div>
        <div className="safety-note"><strong>Keep passwords private.</strong><span>Enter database and admin passwords only in the local prompts. Never put secrets in source code, examples, screenshots, or chat messages.</span></div>
      </section>

      <section className="guide-section">
        <div className="lesson-heading">
          <span className="lesson-number">03</span>
          <div><p className="guide-kicker">RUN THE PROJECT</p><h2>Start PostgreSQL, then the backend and frontend.</h2></div>
        </div>
        <p className="lesson-copy">
          The repository already contains Windows scripts for the database and backend. Open a terminal in the
          project folder, then follow the README setup instructions. Use separate terminals so both servers keep running.
        </p>
        <div className="code-panel">
          <div className="code-heading"><span>POWERSHELL · TWO TERMINALS</span><span>Windows</span></div>
          <pre><code>{powerShellSetup}</code></pre>
          <p className="code-explainer">The admin setup script is only for the first canteen administrator. The backend prints its address after Spring Boot starts; Vite prints the website address after its dev server starts.</p>
        </div>
        <div className="lesson-callout"><strong>How do I know it worked?</strong><span>The backend log says Tomcat started on port 8080. The frontend normally opens at <code>http://localhost:5173</code>. Keep both terminals running while you use the app.</span></div>
      </section>

      <section className="guide-section guide-section-tint">
        <div className="lesson-heading">
          <span className="lesson-number">04</span>
          <div><p className="guide-kicker">FOLLOW ONE API REQUEST</p><h2>The frontend asks for a menu.</h2></div>
        </div>
        <p className="lesson-copy">
          An API request has a method (what to do), a path (which resource), and sometimes a body (the data).
          Here the browser asks for the published lunch menu for one date.
        </p>
        <div className="example-grid tutorial-example">
          <div className="code-panel">
            <div className="code-heading"><span>FRONTEND · TYPESCRIPT</span><span>GET</span></div>
            <pre><code>{firstApiExample}</code></pre>
          </div>
          <div className="concept-panel">
            <p className="guide-kicker">READ THIS REQUEST</p>
            <dl>
              <div><dt><code>GET</code></dt><dd>Read data; this request does not change the menu.</dd></div>
              <div><dt><code>/api/menus</code></dt><dd>The backend route for customer-visible menus.</dd></div>
              <div><dt><code>date</code> + <code>session</code></dt><dd>URL parameters identify the requested meal.</dd></div>
              <div><dt><code>DailyMenu</code></dt><dd>A TypeScript type documents the JSON shape for the frontend.</dd></div>
            </dl>
          </div>
        </div>
      </section>

      <section className="guide-section">
        <div className="lesson-heading">
          <span className="lesson-number">05</span>
          <div><p className="guide-kicker">BUILD THE ORDER PATH</p><h2>Send a small order to the backend.</h2></div>
        </div>
        <p className="lesson-copy">
          The browser sends a menu ID and item quantities. It does <strong>not</strong> decide the final price.
          Spring Boot checks the signed-in user, published menu, cutoff, item availability, and database price.
        </p>
        <div className="code-panel">
          <div className="code-heading"><span>FRONTEND · ORDER REQUEST</span><span>POST /api/orders</span></div>
          <pre><code>{beginnerOrderExample}</code></pre>
        </div>
        <div className="example-grid controller-example">
          <div className="code-panel">
            <div className="code-heading"><span>BACKEND · CONTROLLER</span><span>Java</span></div>
            <pre><code>{controllerExample}</code></pre>
          </div>
          <div className="code-panel">
            <div className="code-heading"><span>BACKEND · IMPORTANT RULE</span><span>simplified</span></div>
            <pre><code>{orderRuleExample}</code></pre>
          </div>
        </div>
        <div className="lesson-callout"><strong>Why calculate prices on the server?</strong><span>A browser can be modified. The backend must read trusted prices from the database, calculate totals, and save a snapshot so later menu-price changes do not rewrite old orders.</span></div>
      </section>

      <section className="guide-section guide-section-tint">
        <div className="lesson-heading">
          <span className="lesson-number">06</span>
          <div><p className="guide-kicker">UNDERSTAND THE RULES</p><h2>Learn the order and payment lifecycle.</h2></div>
        </div>
        <div className="lifecycle-row">
          {['PENDING_PAYMENT', 'CONFIRMED', 'PREPARING', 'READY', 'COLLECTED'].map((status, index) => (
            <div className="lifecycle-status" key={status}>
              <span>{String(index + 1).padStart(2, '0')}</span><strong>{status.replaceAll('_', ' ')}</strong>
              {index < 4 && <i aria-hidden="true">→</i>}
            </div>
          ))}
        </div>
        <div className="beginner-glossary lifecycle-notes">
          <article><strong>Cutoff</strong><span>Order/edit/cancel operations are rejected at or after 2 hours before the service starts.</span></article>
          <article><strong>No payment gateway</strong><span>This project intentionally has no online payment provider. Admins can record a payment received offline.</span></article>
          <article><strong>Final demand</strong><span>The kitchen report waits until 5 minutes after cutoff so payment confirmations can settle.</span></article>
          <article><strong>Pickup security</strong><span>The customer gets a random QR token; only its hash is stored and it can be collected once.</span></article>
        </div>
      </section>

      <section className="guide-section">
        <div className="lesson-heading">
          <span className="lesson-number">07</span>
          <div><p className="guide-kicker">EXPLORE THE SOURCE</p><h2>Where should a beginner look first?</h2></div>
        </div>
        <div className="source-map">
          <article><code>frontend/src/App.tsx</code><span>Chooses the screen based on the signed-in role.</span></article>
          <article><code>frontend/src/api.ts</code><span>One shared helper sends JSON and the session's bearer token.</span></article>
          <article><code>frontend/src/components/StudentWorkspace.tsx</code><span>Menu, cart, order history, order edits, and pickup QR.</span></article>
          <article><code>backend/src/main/java/.../order/</code><span>Order endpoint, service rules, entities, and repositories.</span></article>
          <article><code>backend/src/main/java/.../pickup/</code><span>Token creation, hashing, verification, and collection.</span></article>
          <article><code>backend/src/main/resources/db/migration/</code><span>Versioned SQL that creates and updates the database schema.</span></article>
        </div>
      </section>

      <section className="guide-section guide-section-tint">
        <div className="lesson-heading">
          <span className="lesson-number">08</span>
          <div><p className="guide-kicker">PRACTICE THE WORKFLOW</p><h2>Try this checklist in the running app.</h2></div>
        </div>
        <ol className="practice-list">
          <li><span>01</span><div><strong>Sign in as the canteen admin.</strong><p>Create a food item, create a dated menu, add the food, and publish.</p></div></li>
          <li><span>02</span><div><strong>Create a kitchen and pickup account.</strong><p>Use the admin's Team & timings screen; then sign in separately as each role.</p></div></li>
          <li><span>03</span><div><strong>Register a student and place an order.</strong><p>Choose an upcoming published menu and try editing or cancelling before its cutoff.</p></div></li>
          <li><span>04</span><div><strong>Record offline payment as the admin.</strong><p>Only do this after receiving payment. The order then appears in the kitchen queue.</p></div></li>
          <li><span>05</span><div><strong>Prepare and collect.</strong><p>Mark the order PREPARING, then READY. Use the student's QR at the pickup desk.</p></div></li>
        </ol>
      </section>

      <section className="guide-section">
        <div className="section-heading">
          <div><p className="guide-kicker">WHEN SOMETHING GOES WRONG</p><h2>Beginner troubleshooting.</h2></div>
          <p>Read the first useful error in the terminal or browser before changing code.</p>
        </div>
        <div className="code-panel verification-commands">
          <div className="code-heading"><span>RUN THE PROJECT CHECKS</span><span>PowerShell</span></div>
          <pre><code>{`# Backend tests
cd backend
.\\mvnw.cmd test

# Frontend checks
cd ..\\frontend
npm run lint
npm run build`}</code></pre>
          <p className="code-explainer">A build checks that the code compiles. Tests check important backend behavior. Lint catches common frontend mistakes.</p>
        </div>
        <div className="faq-grid">
          <details><summary>Backend says password authentication failed.</summary><p>Check that PostgreSQL is running and enter the correct database password at the local script prompt. Do not put it into Java source or send it in chat.</p></details>
          <details><summary>Frontend says Failed to fetch.</summary><p>Make sure the backend is running at port 8080 and the allowed frontend origin matches Vite (normally port 5173). Check the browser console and backend terminal.</p></details>
          <details><summary>The menu is not available.</summary><p>Confirm the date and session, that the admin published a menu, and that its ordering cutoff has not passed.</p></details>
          <details><summary>An order never reaches the kitchen.</summary><p>Orders begin as PENDING_PAYMENT. An admin must record an offline payment after receiving it; online gateway integration is deliberately not included.</p></details>
        </div>
      </section>

      <section className="guide-section guide-cta">
        <div><p className="guide-kicker">KEEP LEARNING</p><h2>You can now trace one complete order.</h2><p>Next, read the project README, inspect one controller and one service, then change a small UI detail and run the checks.</p></div>
        <div className="hero-actions">
          <a className="button secondary" href="#about">Project overview</a>
          {user ? (
            <a className="button primary" href={user.role === 'CANTEEN_ADMIN' ? '#admin/dashboard' : '#'}>Return to app</a>
          ) : (
            <a className="button primary" href="#">Open OrderUp</a>
          )}
        </div>
      </section>
    </>
  )
}

export function ProjectPages({
  page,
  user,
}: {
  page: ProjectPage
  user: AuthResponse | null
}) {
  useEffect(() => {
    document.title = page === 'about'
      ? 'About OrderUp'
      : 'Build OrderUp · Beginner guide'
    return () => {
      document.title = 'OrderUp · Campus Canteen'
    }
  }, [page])

  return (
    <div className="guide-site">
      <PageHeader user={user} />
      <main className="guide-main">
        <div className="guide-breadcrumb">
          <a href="#about">OrderUp</a><span>/</span>
          <span>{page === 'about' ? 'Project details' : 'Build tutorial'}</span>
        </div>
        {page === 'about' ? <AboutPage /> : <TutorialPage user={user} />}
      </main>
      <PageFooter user={user} />
    </div>
  )
}
