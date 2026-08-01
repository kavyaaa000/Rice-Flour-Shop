# 🌾 Rice Flour Shop — Full-Stack Ordering Platform

A full-stack e-commerce web application built for a local rice flour shop, letting customers order fresh rice flour packets online, track their orders in real time, and letting the shop owner manage inventory and deliveries from an admin dashboard — no login required for customers (device-based identity), full authentication for admins.

> Built to solve a real problem for a real small business: replacing manual WhatsApp/phone orders with a proper ordering + delivery tracking system, complete with a loyalty discount program to encourage repeat customers.

---



## ✨ Features

### Customer-facing
- 🆔 **No login required** — customers are identified by a persistent device ID, with an optional quick registration (name, village, phone) for a welcome discount.
- 🛒 **Order rice flour packets** with quantity selection, delivery date (today/tomorrow) and time slot (morning/evening), and special instructions.
- 📦 **Live stock visibility** — customers see real-time packet availability before ordering; ordering is automatically disabled when stock runs out.
- 💰 **Loyalty discount system** — ₹10 welcome bonus on registration, plus escalating bonuses for consecutive-day ordering streaks (₹5 at 3 days, ₹10 at 5 days, ₹20 at 10 days, and beyond).
- 💳 **Flexible payments** — Cash on Delivery or online payment via Razorpay, with signature verification on the backend.
- 📋 **My Orders page** — full order history and transaction history: live status (Pending → Processing → Out for Delivery → Delivered), payment status, and the ability to cancel a pending order (which automatically restores stock).
- 🕐 **Smart order-cutoff validation** — morning/evening delivery slots enforce sensible ordering cutoff times.
- 🇮🇳 **Tamil-first UI** for the shop's local customer base.

### Admin-facing
- 🔐 **Secure admin login**, separate from the customer flow.
- 📦 **Stock/inventory management** — admin sets how many packets are available; this is instantly reflected on the customer ordering page.
- 🧾 **Order management dashboard** — view all orders, filter by status, and update delivery status (also auto-restocks cancelled orders).
- 📊 **Analytics** — orders today/this week, top customers, order status breakdown.
- 📩 **Telegram notifications** on every new order (optional).

---

## 🏗️ Tech Stack

**Backend**
- Java 17, Spring Boot 3.3
- Spring Data JPA (Hibernate) + MySQL
- REST API (JSON)
- AES encryption for stored customer phone numbers
- Razorpay REST API integration (via plain `java.net.http.HttpClient`, no external SDK)
- Scheduled jobs (`@Scheduled`) for auto-expiring unpaid orders and cleaning up old cancelled orders

**Frontend**
- React 19 + Vite 7
- React Router 7
- Plain CSS (no framework) — custom-designed mobile-first UI

**Architecture**

```mermaid
graph LR
    A[React SPA<br/>Vite] -->|REST / JSON| B[Spring Boot API]
    B --> C[(MySQL)]
    B -->|HTTPS| D[Razorpay API]
    B -->|HTTPS| E[Telegram Bot API]
```

---

## 📁 Project Structure

```
rice-flour-shop/
├── backend/
│   ├── src/main/java/com/riceflour/shop/backend/
│   │   ├── controller/     # REST controllers (orders, users, admin, stock, payments)
│   │   ├── service/        # Business logic (orders, payments, stock, notifications, cleanup)
│   │   ├── repository/     # Spring Data JPA repositories
│   │   ├── entity/         # JPA entities (User, Order, Stock)
│   │   └── config/         # CORS / web configuration
│   ├── src/main/resources/application.properties
│   └── pom.xml
└── frontend/
    ├── src/
    │   ├── pages/           # Home, Item (order), MyOrders, Admin, Splash, Confirmation
    │   ├── components/      # Navbar
    │   ├── styles/          # Page-level CSS
    │   ├── api.js           # Centralized API client
    │   └── utils.js         # Device ID + registration helpers
    ├── index.html
    └── package.json
```

---

## 🚀 Getting Started

### Prerequisites
- Java 17+
- Maven (or use the included wrapper if present)
- Node.js 20+ and npm
- MySQL 8+ running locally (or a connection string to a hosted instance)

### 1. Backend setup

```bash
cd backend
```

Configure your database (defaults to a local MySQL instance — override via environment variables for other setups):

| Variable | Default | Description |
|---|---|---|
| `SPRING_DATASOURCE_URL` | `jdbc:mysql://localhost:3306/rice_flour_shop?...` | MySQL connection string |
| `SPRING_DATASOURCE_USERNAME` | `root` | DB username |
| `SPRING_DATASOURCE_PASSWORD` | `root` | DB password |
| `RAZORPAY_KEY_ID` / `RAZORPAY_KEY_SECRET` | _(blank)_ | Optional — only needed for online payments |
| `TELEGRAM_BOT_TOKEN` / `TELEGRAM_CHAT_ID` | _(blank)_ | Optional — only needed for order notifications |
| `PORT` | `8080` | Server port |

Run it:

```bash
mvn spring-boot:run
```

The database schema is created/updated automatically on startup (`spring.jpa.hibernate.ddl-auto=update`).

### 2. Frontend setup

```bash
cd frontend
npm install
npm run dev
```

By default the frontend talks to `http://localhost:8080/api` (see `src/api.js`) — update `API_BASE` there when you deploy the backend elsewhere.

### 3. Admin access

Visit `/admin` in the browser. Default credentials are `admin` / `admin123` — **change these** in `AdminAuthController.java` before deploying publicly.

---

## 🔌 Key API Endpoints

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/users/register` | Register/update a customer |
| `GET` | `/api/users/by-device/{deviceId}` | Fetch customer profile + discount balance |
| `POST` | `/api/orders` | Place or merge an order |
| `POST` | `/api/orders/verify-payment` | Verify a Razorpay payment signature |
| `POST` | `/api/orders/cancel/{orderId}` | Cancel an order (customer) |
| `GET` | `/api/orders/user/{deviceId}` | Order history / transaction history for a customer |
| `GET` | `/api/stock/public` | Public, read-only current stock level |
| `POST` | `/api/admin-auth/login` | Admin login |
| `GET` | `/api/admin/orders` | List/filter all orders (admin) |
| `PATCH` | `/api/admin/orders/{id}` | Update order status (admin) |
| `PUT` | `/api/admin/stock` | Update available stock (admin) |
| `GET` | `/api/admin/analytics` | Order/sales analytics (admin) |

---

## 🗺️ Roadmap / Possible Improvements

- [ ] JWT-based admin sessions instead of device-based checks
- [ ] Email/SMS order confirmations
- [ ] Multi-product catalog (currently single-product: rice flour)
- [ ] Automated tests (JUnit for backend, React Testing Library for frontend)
- [ ] CI/CD pipeline (GitHub Actions) and containerization (Docker)

---

## 🧑‍💻 Author

**[KavyaSri T]**
📧 kavayasri.thirupathi@gmail.com.com · 🔗 [LinkedIn](https://linkedin.com/in/kavyasri-thirupathi) 

Built solo, end-to-end: backend API design, database modeling, payment integration, and a mobile-first React UI — from scratch.

---

