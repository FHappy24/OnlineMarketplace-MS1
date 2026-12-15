# Online Marketplace Management System

**COMP303 – Enterprise Application Development · Group 3 · Fall 2026**

A microservices-based online marketplace. Admins manage sellers, products, customers and orders; sellers list products; customers place orders that check and reduce stock and move from placed to delivered. Built with **Spring Boot WebFlux**, **Reactive MongoDB**, **Netflix Eureka**, **Spring Security**, **Thymeleaf** and **React**.

> **Due:** Monday, December 14, 2026 at 11:59 pm · **Presentation:** Tuesday, December 15, 2026

---

## Team

| Role | Member | Student # | GitHub |
|---|---|---|---|
| **1 – Seller, Eureka & Security** | Farzana Happy | 301340971 | [@FHappy24](https://github.com/FHappy24) |
| **2 – Product** | Fatima Dabbous | 301368242 | [@fdebugging](https://github.com/fdebugging) |
| **3 – Customer & Project Setup** | Shusant Tamang | 301195706 | [@shusant1](https://github.com/shusant1) |
| **4 – Order & Business Rules** | Ildaphonse Cornolius | 300699371 | [@ilda-cornolius](https://github.com/ilda-cornolius) |

Each member owns one entity across every layer (MS1, MS2 and React) plus one shared responsibility. The task checklist for each role, with who completed each item, is in **[docs/ROLES.md](docs/ROLES.md)**. The full-system Postman collection, group integration testing and this README were done by Fatima Dabbous.

---

## Architecture

```mermaid
flowchart LR
    R[React client<br/>:3000] -->|REST + Axios| M2[MS2 – API Gateway<br/>:8082]
    M2 -->|WebClient, http://ms1 via Eureka| M1[MS1 – Marketplace Service<br/>:8081]
    M1 --> DB[(MongoDB<br/>marketplace)]
    M2 -->|API activity logs| DB
    B[Browser] -->|Thymeleaf pages| M1
    M1 -. registers .-> E[Eureka Server<br/>:8761]
    M2 -. registers .-> E
```

| Project | Folder | Port | Eureka name |
|---|---|---|---|
| Eureka Discovery Server | `OnlineMarketplace-MS1/eureka-server/` | 8761 | – |
| MS1 – Marketplace Service (REST API + Thymeleaf) | `OnlineMarketplace-MS1/MS1/` | 8081 | `ms1` |
| MS2 – API Gateway for React | `OnlineMarketplace-MS1/MS2/` | 8082 | `ms2` |
| React client | `OnlineMarketplace-MS1/react-client/` | 3000 | – |

React only talks to MS2. MS2's `WebClient` is `@LoadBalanced`, and MS1's address is just `http://ms1` (its name in Eureka), so MS2 never needs MS1's real address. MS2 forwards the user's HTTP Basic login and returns MS1's status codes and error messages unchanged.

---

## Tech stack

- **Java 17**, **Spring Boot 4.2**, Spring Cloud 2026.0
- **Spring WebFlux** (reactive REST, `Mono` / `Flux`) and **WebClient**
- **Reactive MongoDB** (`ReactiveMongoRepository`)
- **Spring Security** (form login for pages, HTTP Basic for services and Postman, role-based access)
- **Netflix Eureka** (service discovery and load balancing)
- **Thymeleaf** (server-side pages in MS1)
- **React 19 + Vite + Axios** (client)
- **JUnit 5, Mockito, StepVerifier, WebTestClient** and **Postman** (testing)

---

## Getting started

### Prerequisites

- JDK 17 or newer
- Maven (bundled with Eclipse / Spring Tools)
- MongoDB running on `localhost:27017` (database `marketplace`, created automatically)
- Node.js 20 or newer (for React)

### Run order

Start everything **in this order**:

1. **MongoDB** – make sure it's running.
2. **Eureka** – run `EurekaServerApplication`, then open http://localhost:8761.
3. **MS1** – run `Ms1Application`.
4. **MS2** – run `Ms2Application`. Both MS1 and MS2 should show as UP on the Eureka dashboard within about 30 seconds.
5. **React**:
   ```bash
   cd OnlineMarketplace-MS1/react-client
   npm install      # first time only
   npm run dev
   ```
   Then open http://localhost:3000.

In Eclipse: right-click the application class → **Run As → Spring Boot App**. From a terminal: `mvn spring-boot:run` inside the project folder.

### Log in

The same accounts work on the Thymeleaf pages (http://localhost:8081/login), in React and in Postman.

| Role | Email | Password |
|---|---|---|
| ADMIN | `admin@marketplace.com` | `Admin@123` |
| SELLER | `sarah@gmail.com` / `michael@brown.com` | `Seller@123` |

### Sample data

All sample data is added automatically on startup when the collection is empty:

- **Accounts:** the ADMIN account, plus seller logins for Sarah and Michael once sellers with those emails exist (`DataInitializer`)
- **Products:** 8 sample products, some low on stock (`ProductDataInitializer`)
- **Orders:** one sample order for 1 unit of the first in-stock product, registering a demo customer (Alex Morgan) only if there are no customers yet (`OrderDataInitializer`)

Products need a seller, and orders need products. On a brand-new database, add a seller (as ADMIN), then restart MS1 to get every sample.

---

## REST API – MS1 (`http://localhost:8081`)

Every endpoint below is also available through **MS2** at `http://localhost:8082` with the same path; that's what React uses.

### Sellers (Role 1)

| Method | Endpoint | Description | Access |
|---|---|---|---|
| GET | `/api/sellers` | All sellers | ADMIN |
| GET | `/api/sellers/{id}` | One seller | ADMIN |
| POST | `/api/sellers` | Create a seller | ADMIN |
| PUT | `/api/sellers/{id}` | Update a seller | ADMIN |
| DELETE | `/api/sellers/{id}` | Delete a seller | ADMIN |
| GET | `/api/seller/profile` | The logged-in seller's profile | SELLER |

**Fields:** `id`, `name`, `businessName`, `email`, `phone`, `businessAddress`, `registrationDate`, `status` (`Active` / `Inactive`).

### Products (Role 2)

| Method | Endpoint | Description | Access |
|---|---|---|---|
| GET | `/api/products` | All products | Any logged-in user |
| GET | `/api/products/{id}` | One product | Any logged-in user |
| GET | `/api/products/seller/{sellerId}` | A seller's products | Any logged-in user |
| GET | `/api/products/search?name=&category=` | Search by name and/or category | Any logged-in user |
| GET | `/api/products/low-stock?threshold=5` | Low-stock alert | Any logged-in user |
| POST | `/api/products` | Create a product | ADMIN, SELLER |
| PUT | `/api/products/{id}` | Update a product | ADMIN, SELLER |
| PATCH | `/api/products/{id}/quantity?quantity=` | Update the quantity only | ADMIN, SELLER |
| PATCH | `/api/products/{id}/status?status=` | Update the status only | ADMIN, SELLER |
| DELETE | `/api/products/{id}` | Delete a product | ADMIN, SELLER |

**Fields:** `id`, `name`, `description`, `category`, `price`, `quantity`, `imageUrl` (optional), `sellerId`, `status`. Categories: `ELECTRONICS`, `CLOTHING`, `BOOKS`, `HOME`, `SPORTS`, `TOYS`, `BEAUTY`, `OTHER`. Statuses: `AVAILABLE`, `OUT_OF_STOCK` (both follow the quantity automatically) and `DISCONTINUED`.

### Customers (Role 3)

| Method | Endpoint | Description | Access |
|---|---|---|---|
| GET | `/api/customers` | All customers | ADMIN |
| GET | `/api/customers/{id}` | One customer | ADMIN |
| POST | `/api/customers` | Register a customer (duplicate emails return 409) | ADMIN |
| PUT | `/api/customers/{id}` | Update a customer | ADMIN |
| DELETE | `/api/customers/{id}` | Delete a customer | ADMIN |

**Fields:** `id`, `firstName`, `lastName`, `email`, `phone`, `shippingAddress`, `city`, `country`.

### Orders (Role 4)

| Method | Endpoint | Description | Access |
|---|---|---|---|
| GET | `/api/orders` | All orders, newest first | Any logged-in user |
| GET | `/api/orders/{id}` | One order | Any logged-in user |
| GET | `/api/orders/customer/{customerId}` | A customer's order history | Any logged-in user |
| POST | `/api/orders` | Place an order (201) | ADMIN, CUSTOMER |
| PUT | `/api/orders/{id}` | Update the shipping address; the items can change only while PLACED | ADMIN, CUSTOMER |
| PATCH | `/api/orders/{id}/status?status=` | Move to the next status | ADMIN, CUSTOMER |
| POST | `/api/orders/{id}/cancel` | Cancel and put the stock back | ADMIN, CUSTOMER |

Place an order with:

```json
{ "customerId": "…", "items": [ { "productId": "…", "quantity": 2 } ], "shippingAddress": "optional" }
```

**Business rules:**
- The customer must exist (404), and every product must exist (404) and have enough stock (409). If one item can't be filled, the items already reserved are put back and the order is not saved.
- Stock is reduced with `ProductService.decreaseStock()`, and put back with `increaseStock()` when an order is cancelled.
- The total is worked out from each product's current price; each item keeps its name, unit price and line total.
- Status only moves **PLACED → PROCESSING → SHIPPED → DELIVERED**, and an order can be **CANCELLED** any time before it's delivered. Any other change returns 400.
- If no shipping address is given, the customer's address and city are used.
- Delivered and cancelled orders can't be changed.
- **Innovation feature – status timeline:** every status change is recorded with its time in `timeline` and shown on the order details page in Thymeleaf and React.

**Fields:** `id`, `customerId`, `items` (`productId`, `productName`, `quantity`, `unitPrice`, `lineTotal`), `totalAmount`, `orderDate`, `shippingAddress`, `status`, `timeline`.

### MS2-only endpoints

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/auth/check` | Checks a login (used by the React login page) |
| GET | `/api/test/ms1` | Checks MS2 can reach MS1 through Eureka |
| GET | `/api/activity-logs` | **Innovation feature (Role 3):** every request MS2 handled, with status and response time |

---

## Thymeleaf pages (MS1)

| Page | URL | Access |
|---|---|---|
| Login | `/login` | Public |
| Dashboard | `/dashboard` | Any logged-in user |
| Sellers (list, add, edit, view, delete) | `/sellers` | ADMIN |
| My seller profile | `/seller/profile` | SELLER |
| Products (list, search, by seller, low-stock alert) | `/products` | Any logged-in user to view; ADMIN / SELLER to change |
| Add / edit / view a product | `/products/new`, `/products/edit/{id}`, `/products/{id}` | ADMIN, SELLER |
| Customers (list, register, edit, view) | `/customers` | ADMIN |
| Order history (filter by customer) | `/orders` | Any logged-in user |
| Place an order | `/orders/new` | ADMIN, CUSTOMER |
| Order details, status timeline and actions | `/orders/{id}` | Any logged-in user to view; ADMIN / CUSTOMER to change |

## React pages

Sellers, products (list, search, add/edit, details with stock updates, products by seller), customers (list, register, edit, details), orders (place an order with a running total, order history, order details with the status timeline) and API Activity.

---

## Security

Spring Security with **form login** for the Thymeleaf pages and **HTTP Basic** for MS2, React and Postman.

| Role | Can access |
|---|---|
| ADMIN | Everything |
| SELLER | Own seller profile, product management, dashboard |
| CUSTOMER | Dashboard, viewing products, placing and managing orders |

Requests without a login return 401; a logged-in user without the right role gets 403.

## Error handling

All REST errors share one JSON format, handled by `GlobalExceptionHandler`:

```json
{ "error": "Not enough stock for 'Desk Lamp': requested 5, available 3" }
```

Validation errors return 400 with one message per field, e.g. `{ "customerId": "Customer ID is required" }`. MS2 passes these through to React unchanged.

---

## Testing

### Unit tests

Run `mvn test` inside `MS1` or `MS2`. MS1 runs 92 tests and MS2 runs 21, all passing.

| Project | Test class | Tests | Covers |
|---|---|---|---|
| MS1 | `SellerServiceTest` / `SellerControllerTest` | 9 / 5 | Seller logic and endpoints |
| MS1 | `ProductServiceTest` / `ProductControllerTest` | 19 / 14 | Product logic, stock rules, endpoints and validation |
| MS1 | `CustomerServiceTest` / `CustomerControllerTest` | 11 / 13 | Customer logic, duplicate emails, endpoints |
| MS1 | `OrderServiceTest` / `OrderControllerTest` | 12 / 8 | Totals, stock rollback, invalid status changes, cancel, endpoints |
| MS1 | `Ms1ApplicationTests` | 1 | The whole application starts (integration) |
| MS2 | `ProductGatewayServiceTest` / `OrderGatewayServiceTest` | 12 / 8 | Login forwarding, URLs and MS1 errors passed through |
| MS2 | `Ms2ApplicationTests` | 1 | The gateway starts and registers with Eureka (integration) |

### Postman (`postman/` folder)

**`Group 3 - Online Marketplace (Full System Integration).postman_collection.json`** is the one to run. It tests every entity in MS1 and again through MS2, then runs one end-to-end test through MS2 across every role: seller → product → customer → order → stock drops → delivered → order history. 129 requests and 217 checks, all passing.

1. Start MongoDB, Eureka, MS1 and MS2.
2. Import the collection into Postman.
3. Open it and click **Run**. Keep the folders in order, because later folders use IDs saved by earlier ones.

Each folder creates its own test data and deletes its sellers, products and customers afterwards, so it runs on any database. Orders have no delete endpoint, so test orders stay in the database.

Each member's original collection is kept in `postman/per-role/` as their individual testing evidence.

---

## Team workflow

1. Pull the latest `main`: `git pull`
2. Work on your own branch: `git checkout -b feature/<your-entity>`
3. Commit under your own name, with clear messages
4. Push and open a pull request into `main`

Every code file starts with the author's name, student number and the submission date.
