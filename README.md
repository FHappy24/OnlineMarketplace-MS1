# Online Marketplace Management System

**COMP303 – Enterprise Application Development · Group 3 · Fall 2026**

A microservices-based online marketplace where sellers manage their products and customers browse products and place orders. Built with **Spring Boot WebFlux**, **Reactive MongoDB**, **Netflix Eureka**, **Spring Security**, **Thymeleaf** and **React**.

> **Due:** Monday, December 14, 2026 at 11:59 pm · **Presentation:** December 15, 2026

---

## Team

| Role | Member | Student # | GitHub | Status |
|---|---|---|---|---|
| **1 – Seller, Eureka & Security** | Farzana Happy | 301340971 | [@FHappy24](https://github.com/FHappy24) | MS1 complete |
| **2 – Product** | Fatima Dabbous | 301368242 | [@fdebugging](https://github.com/fdebugging) | Complete (MS1, MS2, React) |
| **3 – Customer & Project Setup** | Shusant | 301195706 | [@shusant1](https://github.com/shusant1) | Not started |
| **4 – Order & Business Rules** | Ildaphonse Cornolius | 300699371 | [@ilda-cornolius](https://github.com/ilda-cornolius) | Complete (MS1, MS2, React) |

Each member owns one entity across every layer (MS1, MS2 and React) plus one shared responsibility. The full task checklist for each role is in **[docs/ROLES.md](docs/ROLES.md)**.

---

## Architecture

```mermaid
flowchart LR
    R[React client<br/>:3000] -->|REST| M2[MS2 – API Gateway<br/>:8082]
    M2 -->|WebClient via Eureka| M1[MS1 – Marketplace Service<br/>:8081]
    M1 --> DB[(MongoDB<br/>marketplace)]
    B[Browser] -->|Thymeleaf pages| M1
    M1 -. registers .-> E[Eureka Server<br/>:8761]
    M2 -. registers .-> E
```

| Project | Folder | Port | Eureka name | Status |
|---|---|---|---|---|
| Eureka Discovery Server | `eureka-server/` | 8761 | `eureka-server` | Done |
| MS1 – Marketplace Service (REST + Thymeleaf) | `MS1/` | 8081 | `ms1` | In progress |
| MS2 – API Gateway for React | *not created yet* | 8082 | — | Not started |
| React client | *not created yet* | 3000 | — | Not started |

React only talks to MS2, and MS2 forwards requests to MS1 using WebClient. React never calls MS1 directly.

---

## Tech stack

- **Java 17**, **Spring Boot 4.2**, Spring Cloud 2026.0
- **Spring WebFlux** (reactive REST, `Mono` / `Flux`)
- **Reactive MongoDB** (`ReactiveMongoRepository`)
- **Spring Security** (form login, role-based access)
- **Netflix Eureka** (service discovery)
- **Thymeleaf** (server-side pages in MS1)
- **JUnit 5, Mockito, StepVerifier, WebTestClient** (testing)

---

## Getting started

### Prerequisites

- JDK 17 or newer
- Maven (bundled with Eclipse / Spring Tools)
- MongoDB running on `localhost:27017`

### Run order

Start the services **in this order**, because MS1 registers with Eureka when it starts:

1. **MongoDB** – make sure it is running
2. **Eureka** – run `EurekaServerApplication`, then check http://localhost:8761
3. **MS1** – run `Ms1Application`; it should appear on the Eureka dashboard within ~30 seconds

In Eclipse: right-click the application class → **Run As → Spring Boot App**.
From a terminal: `mvn spring-boot:run` inside the project folder.

### Log in

Open http://localhost:8081/login.

| Role | Email | Password |
|---|---|---|
| ADMIN | `admin@marketplace.com` | `Admin@123` |
| SELLER | `sarah@gmail.com` / `michael@brown.com` | `Seller@123` |

Seller logins are only created if a seller with that email already exists. Add the seller first (as ADMIN), then restart MS1.

### Sample data

- **Accounts:** the ADMIN account is created on startup (`DataInitializer`).
- **Products:** 8 sample products are added on startup if the products collection is empty **and** at least one seller exists (`ProductDataInitializer`). Add a seller, then restart MS1.

---

## MS1 – Marketplace Service

**Base URL:** `http://localhost:8081` · **Database:** `marketplace`

### Seller API (Role 1)

| Method | Endpoint | Description | Access |
|---|---|---|---|
| GET | `/api/sellers` | Get all sellers | ADMIN |
| GET | `/api/sellers/{id}` | Get a seller by ID | ADMIN |
| POST | `/api/sellers` | Create a seller | ADMIN |
| PUT | `/api/sellers/{id}` | Update a seller | ADMIN |
| DELETE | `/api/sellers/{id}` | Delete a seller | ADMIN |
| GET | `/api/seller/profile` | Get the logged-in seller's profile | SELLER |

**Seller fields:** `id`, `name`, `businessName`, `email`, `phone`, `businessAddress`, `registrationDate`, `status` (`Active` / `Inactive`). Collection: `sellers`.

### Product API (Role 2)

| Method | Endpoint | Description | Access |
|---|---|---|---|
| GET | `/api/products` | Get all products | Any logged-in user |
| GET | `/api/products/{id}` | Get a product by ID | Any logged-in user |
| GET | `/api/products/seller/{sellerId}` | Get products by seller | Any logged-in user |
| GET | `/api/products/search?name=&category=` | Search by name and/or category | Any logged-in user |
| GET | `/api/products/low-stock?threshold=5` | Low-stock alert | Any logged-in user |
| POST | `/api/products` | Create a product | ADMIN, SELLER |
| PUT | `/api/products/{id}` | Update a product | ADMIN, SELLER |
| PATCH | `/api/products/{id}/quantity?quantity=` | Update quantity only | ADMIN, SELLER |
| PATCH | `/api/products/{id}/status?status=` | Update status only | ADMIN, SELLER |
| DELETE | `/api/products/{id}` | Delete a product | ADMIN, SELLER |

The same product endpoints are available through **MS2** at `http://localhost:8082/api/products/...` (this is what React uses). MS2 forwards the login and returns MS1's status codes and error messages unchanged.

**Product fields:** `id`, `name`, `description`, `category`, `price`, `quantity`, `imageUrl` (optional), `sellerId`, `status`. Collection: `products`.

- **Categories:** `ELECTRONICS`, `CLOTHING`, `BOOKS`, `HOME`, `SPORTS`, `TOYS`, `BEAUTY`, `OTHER`
- **Statuses:** `AVAILABLE`, `OUT_OF_STOCK`, `DISCONTINUED`. Available / Out of Stock follow the quantity automatically.
- A product must belong to an existing seller (checked with `SellerService`).

**Stock methods for Orders (Role 4):** inject `ProductService` and use `checkStock(id, qty)`, `decreaseStock(id, qty)` (returns 409 if there isn't enough stock) and `increaseStock(id, qty)` (for cancelled orders).

### Customer API (Role 3)

Customer endpoints are `/api/customers` on MS1 and the same paths on MS2.

### Order API (Role 4)

| Method | Endpoint | Description | Access |
|---|---|---|---|
| GET | `/api/orders` | Get all orders, newest first | Any logged-in user |
| GET | `/api/orders/{id}` | Get an order by ID | Any logged-in user |
| GET | `/api/orders/customer/{customerId}` | That customer's order history | Any logged-in user |
| POST | `/api/orders` | Place an order (201). Total is calculated. 409 if stock is short | ADMIN, CUSTOMER |
| PUT | `/api/orders/{id}` | Update the shipping address. Lines can change only while Placed | ADMIN, CUSTOMER |
| PATCH | `/api/orders/{id}/status?status=` | Placed → Processing → Shipped → Delivered. Other jumps return 400 | ADMIN, CUSTOMER |
| POST | `/api/orders/{id}/cancel` | Cancel and put the stock back | ADMIN, CUSTOMER |

The same order endpoints are available through **MS2** at `http://localhost:8082/api/orders/...`. React uses MS2, not MS1.

**Order fields:** `id`, `customerId`, `items` (`productId`, `productName`, `quantity`, `unitPrice`, `lineTotal`), `totalAmount`, `orderDate`, `shippingAddress`, `status`, `timeline`. Collection: `orders`.

- **Statuses:** `PLACED`, `PROCESSING`, `SHIPPED`, `DELIVERED`, `CANCELLED`.
- A blank shipping address is filled from the customer.
- If one line in the order cannot be filled, earlier lines are put back and the order is not saved.
- **Innovation:** `timeline` keeps each status and the time it changed. The order page shows it in Thymeleaf and React.
- **Sample data:** if there are no orders yet, startup places one order for 1 unit of the first in-stock product (and registers Alex Morgan only when there is no customer).

### Thymeleaf pages

| Page | URL | Access |
|---|---|---|
| Login | `/login` | Public |
| Dashboard | `/dashboard` | Any logged-in user |
| Seller management | `/sellers` | ADMIN |
| My seller profile | `/seller/profile` | SELLER |
| Product management (list, search, filter by seller, low-stock alert) | `/products` | Any logged-in user to view; ADMIN / SELLER to change |
| Add / edit product | `/products/new`, `/products/edit/{id}` | ADMIN, SELLER |
| Product details (update quantity and status) | `/products/{id}` | Any logged-in user to view; ADMIN / SELLER to change |
| Order history (optional `?customerId=`) | `/orders` | Any logged-in user to view |
| Place an order | `/orders/new` | ADMIN, CUSTOMER |
| Order details (status, cancel, timeline) | `/orders/{id}` | Any logged-in user to view; ADMIN / CUSTOMER to change |

---

## Security

MS1 uses Spring Security with **form login** and **session-based authentication**.

| Role | Can access |
|---|---|
| ADMIN | Seller management, product management, dashboard |
| SELLER | Own seller profile, product management, dashboard |
| CUSTOMER | Dashboard, viewing products |

## Error handling

All REST errors use the same JSON format, handled by `GlobalExceptionHandler`:

```json
{ "error": "Product not found with id: 123" }
```

Validation errors return `400` with one message per field, e.g. `{ "price": "Price must be greater than 0" }`.

---

## Testing

Run the tests from the `MS1` or `MS2` folder:

```bash
mvn test
```

| Test class | Tests | Covers |
|---|---|---|
| `ProductServiceTest` | 19 | Product business logic, stock rules, seller check (Mockito + StepVerifier) |
| `ProductControllerTest` | 14 | Product REST endpoints, status codes, validation (WebTestClient) |
| `ProductGatewayServiceTest` (MS2) | 12 | Product gateway: login forwarding, query params, MS1 status codes and errors passed through to React |
| `OrderServiceTest` | 12 | Order total, stock rollback, invalid status, cancel puts stock back |
| `OrderControllerTest` | 8 | Order REST endpoints, 201, 400 validation, 404 |
| `OrderGatewayServiceTest` (MS2) | 8 | Order gateway: login forwarding, customer path, 409 stock error passed through |
| `Ms1ApplicationTests` | 1 | Application context loads |

---

## Team workflow

1. Pull the latest `main` before you start: `git pull`
2. Work on your own branch: `git checkout -b feature/<your-entity>`
3. Commit under your own name, with clear messages
4. Push and open a pull request into `main`
5. Let the team know before you change someone else's files

Every code file must start with the authors' names, student numbers and submission date. Reuse existing entities and services (for example `SellerService`) instead of creating duplicates.

---

## Open items

- [ ] **MS2 → MS1 authentication.** MS1 currently only accepts browser form login, so MS2's WebClient calls will be redirected to the login page. Proposed fix: enable HTTP Basic in MS1's `SecurityConfig` and have MS2 send a service account's credentials with each request.
- [ ] **Create the MS2 and React projects** (Role 3).
- [ ] **Remove the `target/` build folders from Git** – they were committed earlier and keep showing up as changes. Fix: `git rm -r --cached OnlineMarketplace-MS1/*/target`, then commit.
- [ ] **Postman collection** with every endpoint.
