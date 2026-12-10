# Online Marketplace Management System

**COMP303 – Enterprise Application Development · Group 3 · Fall 2026**

A microservices-based online marketplace where sellers manage products and customers browse products and place orders. Built with **Spring Boot WebFlux**, **Reactive MongoDB**, **Netflix Eureka**, **Spring Security**, **Thymeleaf** and **React**. Order functionality and the remaining module integrations are in development.

> **Due:** Monday, December 14, 2026 at 11:59 pm · **Presentation:** December 15, 2026

---

## Team

| Role | Member | Student # | GitHub | Status |
|---|---|---|---|---|
| **1 – Seller, Eureka & Security** | Farzana Happy | 301340971 | [@FHappy24](https://github.com/FHappy24) | MS1 complete |
| **2 – Product** | Fatima Dabbous | 301368242 | [@fdebugging](https://github.com/fdebugging) | MS1 complete |
| **3 – Customer & Project Setup** | Shusant Tamang | 301195706 | [@shusant1](https://github.com/shusant1) | Development and individual tests complete; team integration pending |
| **4 – Order & Business Rules** | Ildaphonse Cornolius | 300699371 | Ildaphonse.cornolius | Pending integration into main |

Each member owns one entity across every layer (MS1, MS2 and React) plus one shared responsibility. See **[docs/ROLES.md](docs/ROLES.md)** for the task checklist. Status reflects the merged implementation, not unmerged work on individual branches.

---

## Architecture

```mermaid
flowchart LR
    R[React client<br/>:3000] -->|REST via Axios| M2[MS2 – API Gateway<br/>:8082]
    M2 -->|WebClient via Eureka| M1[MS1 – Marketplace Service<br/>:8081]
    M1 --> DB[(MongoDB<br/>marketplace)]
    M2 -->|API activity logs| DB
    B[Browser] -->|Thymeleaf pages| M1
    M1 -. registers .-> E[Eureka Server<br/>:8761]
    M2 -. registers .-> E
```

All project folders are inside `OnlineMarketplace-MS1/` in the repository.

| Project | Folder | Port | Eureka name | Status |
|---|---|---|---|---|
| Eureka Discovery Server | `eureka-server/` | 8761 | `eureka-server` | Done |
| MS1 – Marketplace Service (REST + Thymeleaf) | `MS1/` | 8081 | `ms1` | Seller, Product and Customer implemented; Order pending |
| MS2 – API Gateway for React | `MS2/` | 8082 | `ms2` | Shared foundation, Customer gateway and activity logs complete |
| React client | `react-client/` | 3000 | — | Shared foundation, Customer pages and activity dashboard complete |

React only talks to MS2, and MS2 forwards marketplace requests to MS1 using WebClient. MS1 handles marketplace data; MS2 separately stores API activity metadata. React never calls MS1 directly.

---

## Tech stack

- **Java 17**, **Spring Boot 4.2**, Spring Cloud 2026.0
- **Spring WebFlux** (reactive REST, `Mono` / `Flux`)
- **Reactive MongoDB** (`ReactiveMongoRepository`)
- **Spring Security** (form login, HTTP Basic and role-based access)
- **Netflix Eureka** and Spring Cloud LoadBalancer (service discovery)
- **Thymeleaf** (server-side pages in MS1)
- **React, Vite, React Router and Axios** (client application)
- **JUnit, Mockito, StepVerifier, WebTestClient and Postman** (testing)

---

## Getting started

### Prerequisites

- JDK 17 or newer
- Maven (bundled with Eclipse / Spring Tools)
- MongoDB running on `localhost:27017`
- Node.js 24 (tested with Node 24.22.3) and npm

### Run order

1. **MongoDB** – make sure it is running; database: `marketplace`.
2. **Eureka** – run `EurekaServerApplication`, then check http://localhost:8761.
3. **MS1** – run `Ms1Application` and check that `MS1` appears in Eureka.
4. **MS2** – run `Ms2Application` and check that `MS2` appears in Eureka.
5. **React** – from the repository root, open a terminal and run:

```bash
cd OnlineMarketplace-MS1/react-client
npm ci
npm run dev
```

Open http://localhost:3000. To create a production build, run `npm run build` from the same React folder.

In Eclipse: right-click each Java application class → **Run As → Spring Boot App**. If using an installed Maven CLI, run `mvn spring-boot:run` inside the respective Java project folder, in separate terminals.

### Log in

- Thymeleaf: http://localhost:8081/login
- React: http://localhost:3000

Use the existing local demo accounts defined by MS1's `DataInitializer`. The administrator email is `admin@marketplace.com`. Use the configured demo password locally; do not add personal credentials to source code or shared Postman exports.

Seller logins for `sarah@gmail.com` and `michael@brown.com` are only created if a seller with that email already exists. Add the seller first (as ADMIN), then restart MS1.

### Sample data

- **Accounts:** the ADMIN account is created on startup (`DataInitializer`).
- **Products:** 8 sample products are added on startup if the products collection is empty **and** at least one seller exists (`ProductDataInitializer`). Add a seller, then restart MS1.
- **Customers:** register fictional customers using `/customers/new` in Thymeleaf or React. Example JSON for `POST /api/customers` (ADMIN Basic Auth):

```json
{
  "firstName": "Alex",
  "lastName": "Morgan",
  "email": "alex@example.com",
  "phone": "416-555-0101",
  "shippingAddress": "123 Sample Street",
  "city": "Toronto",
  "country": "Canada"
}
```

MongoDB generates the customer ID. Use the returned ID when creating or testing orders. Customer records are local to each developer's MongoDB database and are not shared automatically through GitHub.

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

**Product fields:** `id`, `name`, `description`, `category`, `price`, `quantity`, `imageUrl` (optional), `sellerId`, `status`. Collection: `products`.

- **Categories:** `ELECTRONICS`, `CLOTHING`, `BOOKS`, `HOME`, `SPORTS`, `TOYS`, `BEAUTY`, `OTHER`
- **Statuses:** `AVAILABLE`, `OUT_OF_STOCK`, `DISCONTINUED`. Available / Out of Stock follow the quantity automatically.
- A product must belong to an existing seller (checked with `SellerService`).

**Stock methods for Orders (Role 4):** inject `ProductService` and use `checkStock(id, qty)`, `decreaseStock(id, qty)` (returns 409 if there isn't enough stock) and `increaseStock(id, qty)` (for cancelled orders).

### Customer API (Role 3)

All Customer endpoints require ADMIN access. IDs are strings generated by MongoDB.

| Method | Endpoint | Description | Success status |
|---|---|---|---|
| GET | `/api/customers` | Get all customers | 200 |
| GET | `/api/customers/{id}` | Get a customer by ID | 200 |
| POST | `/api/customers` | Register a customer | 201 |
| PUT | `/api/customers/{id}` | Update a customer | 200 |
| DELETE | `/api/customers/{id}` | Delete a customer | 204 |

**Customer fields:** `id`, `firstName`, `lastName`, `email`, `phone`, `shippingAddress`, `city`, `country` (optional). Collection: `customers`.

Required fields, email and phone formats are validated. Duplicate emails return 409; missing customers return 404. For order integration, inject `CustomerService` and call `getCustomerById(customerId)`, which returns `Mono<Customer>` or a 404 error. Customer deletion protection for existing orders should be coordinated during integration.

### Order API (Role 4)

To be documented once the Order implementation is merged.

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
| Customer list | `/customers` | ADMIN |
| Register customer | `/customers/new` | ADMIN |
| Customer details | `/customers/{id}` | ADMIN |
| Edit customer | `/customers/edit/{id}` | ADMIN |

The shared Thymeleaf layout, CSS and navigation were implemented by Fatima. Customer pages reuse these shared resources.

---

## MS2 – API Gateway

**Base URL:** `http://localhost:8082` · Eureka service name: `ms2`

MS2 uses the shared `WebClient` bean from `com.marketplace.ms2.config.WebClientConfig`. The `@LoadBalanced` builder resolves `http://ms1` through Eureka. Reuse this bean in new gateway controllers and services rather than creating separate clients with hardcoded MS1 ports.

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/auth/check` | Verify login credentials through MS1 |
| GET | `/api/test/ms1` | Development integration check (ADMIN) |
| GET | `/api/customers` | Get all customers |
| GET | `/api/customers/{id}` | Get a customer |
| POST | `/api/customers` | Register a customer |
| PUT | `/api/customers/{id}` | Update a customer |
| DELETE | `/api/customers/{id}` | Delete a customer |
| GET | `/api/activity-logs` | Latest 100 API activity entries (ADMIN) |

Customer gateway endpoints forward credentials and preserve MS1 response statuses and content types. Use `CustomerGatewayController` and `CustomerGatewayService` as references for Seller, Product and Order gateways. Forward the incoming `Authorization` header; do not hardcode a service-account password. CORS allows the React development origin `http://localhost:3000`.

Seller, Product and Order gateways will be documented after integration.

---

## React client

**Base URL:** `http://localhost:3000`

The shared React foundation includes login/logout, dashboard, sidebar navigation, React Router, Axios, common styling adapted from Fatima's Thymeleaf design, and API error handling.

| Page | Route |
|---|---|
| Dashboard | `/` |
| Customer list | `/customers` |
| Customer registration | `/customers/new` |
| Customer details | `/customers/:id` |
| Edit customer | `/customers/edit/:id` |
| API Activity Dashboard | `/activity` |

Routes for Seller, Product, Products by Seller, Place Order and Order History are available as integration points. Replace the appropriate placeholder when adding the respective module; preserve other routes.

For React pages inside `src/pages/`, reuse the shared Axios client:

```jsx
import axiosClient, { getApiError } from "../api/axiosClient";

const response = await axiosClient.get("/customers");
```

The base URL (`http://localhost:8082/api`) and credentials are already handled by `axiosClient.js`. Use relative endpoint paths without another `/api` prefix. Use `getApiError(error)` for consistent error messages. Credentials remain in memory and are cleared on logout; a page reload requires logging in again.

---

## Security

MS1 uses Spring Security with **form login** for Thymeleaf and **HTTP Basic** for REST requests. MS2 forwards incoming authentication credentials to MS1; React uses the shared Axios client. These settings are intended for local classroom development, not production deployment.

| Role | Can access |
|---|---|
| ADMIN | Seller management, product management, customer management, activity logs, dashboard |
| SELLER | Own seller profile, product management, dashboard |
| CUSTOMER | Dashboard, viewing products |

Backend authorization is enforced by MS1 and the activity log endpoint. React navigation is not yet role-specific. Order permissions will be coordinated during integration.

## Error handling

MS1 REST errors use the common JSON format handled by `GlobalExceptionHandler`:

```json
{ "error": "Customer not found with id: 123" }
```

Validation errors return `400` with one message per field, e.g. `{ "email": "Enter a valid email address" }`.

MS2 forwards upstream HTTP errors and returns `503 Service Unavailable` on WebClient connection failures. React displays readable error messages through the shared Axios helper.

---

## Innovation features

- **Product low-stock alert (Fatima):** highlights products running low on stock.
- **API Activity Dashboard (Shusant):** MS2's reactive `ApiLoggingFilter` records HTTP method, matched endpoint pattern, response status, processing time and timestamp in MongoDB's `api_request_logs` collection. Authentication requests, CORS preflight and activity-log reads are excluded. Credentials, request bodies, query parameters and actual customer IDs are not intentionally recorded. Logging failures are handled without failing the marketplace request; logging is bounded by a 750 ms timeout.

Open `/activity` in React as ADMIN to view the latest 100 requests, success rate, failed requests, average processing time and method/status filters. Statistics reflect the retrieved records, not the entire history. The dashboard uses manual refresh; automatic log retention is not implemented.

---

## Testing

Run all MS1 tests from the `MS1` folder with an installed Maven CLI:

```bash
mvn test
```

Alternatively, right-click MS1 in Eclipse → **Run As → Maven build...** and enter `test` in Goals. If the Maven wrapper configuration is missing, use Eclipse's bundled Maven rather than `mvnw.cmd`.

| Test class | Tests | Covers |
|---|---|---|
| `ProductServiceTest` | 19 | Product business logic, stock rules, seller check (Mockito + StepVerifier) |
| `ProductControllerTest` | 14 | Product REST endpoints, status codes, validation (WebTestClient) |
| `CustomerServiceTest` | 11 | Customer CRUD, duplicates, missing records, empty results |
| `CustomerControllerTest` | 13 | HTTP status codes, validation and Customer CRUD |

Customer-specific tests: 24 passed locally in Eclipse and Maven. These use mocked dependencies; real database and authentication behavior are tested separately.

### Postman

Import the collections in [postman/](postman/):

- [Product API collection](postman/Group3_Product_API.postman_collection.json) — 17 requests.
- [Customer API collection](postman/Group3_Customer_API.postman_collection.json) — 29 requests covering MS1, MS2, authentication and activity logging.

Run MongoDB, Eureka, MS1 and MS2 first. Set local Basic Auth credentials and the required collection variables. The Customer collection generates temporary customer records and captures their IDs for subsequent requests. Run its requests in order. Configure product/seller IDs for the Product collection using your own database. Do not export populated private credentials.

The combined team collection and full group integration test are pending the remaining modules.

---

## Team workflow

1. Pull or fetch/merge the latest `main` before starting work on your own branch.
2. Work on your own `feature/<your-entity>` branch.
3. Commit under your own name, with clear messages; stage only intended source files.
4. Push and open a pull request into `main`.
5. Let the team know before changing someone else's files, especially `App.jsx`, `SecurityConfig.java` and shared templates.

Every code file must start with the authors' names, student numbers and submission date. Reuse existing entities and services (for example `SellerService`, `ProductService` and `CustomerService`) instead of creating duplicates. Reuse the shared WebClient and Axios client. Do not commit generated build folders, `node_modules`, or personal data.

---

## Open items

- [x] MS2 → MS1 authentication via HTTP Basic and forwarded credentials.
- [x] Create MS2 and React projects.
- [x] Customer implementation across MS1, Thymeleaf, MS2 and React; individual testing and innovation.
- [ ] Merge the remaining Seller, Product and Order implementations and review role-specific access and order/customer deletion rules.
- [ ] Combine all Postman collections and run full integration tests.
- [ ] Coordinate removal of previously tracked `target/` build folders with the team.
- [ ] Final documentation review, individual reflection reports, presentation and ZIP submission.
