# Order System – Exercise 6: Spring Boot REST Controller

Clean-architecture order system with a REST interface adapter (Spring Boot 4, Spring Data JPA, H2, springdoc/Swagger UI).
Approach: **code first** (REST controller first, OpenAPI derived from annotations with springdoc).

## Run

```
./mvnw spring-boot:run          (Windows: .\mvnw.cmd spring-boot:run)
./mvnw test
```

| What | URL |
|---|---|
| REST API | http://localhost:8080/orders |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| OpenAPI (JSON / YAML) | http://localhost:8080/v3/api-docs , http://localhost:8080/v3/api-docs.yaml |
| H2 console (user `sa`, empty password; JDBC URL is printed at startup) | http://localhost:8080/h2-console |

Export the OpenAPI specification file (Task 2) while the app is running:
`curl http://localhost:8080/v3/api-docs.yaml -o openapi.yaml` (PowerShell: `curl.exe ...` or `Invoke-WebRequest ... -OutFile openapi.yaml`).

Postman: import `postman/OrderSystem.postman_collection.json` and run the whole collection with the Collection Runner
(folders 1 → 2 → 3 in this order; every request has tests).

The CLI (`com.hsb.mkss1.adapters.console.CLI`, has its own `main`) is not started by the Spring Boot application,
but compiles against the order service and runs with an in-memory repository.

## Task 1 – REST API design

Resource model: `orders` → `orders/{orderId}` → `orders/{orderId}/line-items/{lineItemId}`. Line items only exist inside an
order, so they are a sub-resource. The resource model differs from the domain model: purchasing is not a property that clients
set but an *action* with its own resource.

| Use case | Method + path | Success | Errors |
|---|---|---|---|
| Retrieve all orders (with line items) | `GET /orders` | 200 | |
| Retrieve an order (with line items) | `GET /orders/{orderId}` | 200 | 404 |
| Retrieve all line items of an order | `GET /orders/{orderId}/line-items` | 200 | 404 |
| Retrieve one line item | `GET /orders/{orderId}/line-items/{lineItemId}` | 200 | 404 |
| Create an order (customer name) | `POST /orders` | 201 + `Location` | 400 |
| Add a line item | `POST /orders/{orderId}/line-items` | 201 + `Location` | 400, 404, 409 |
| Remove a line item | `DELETE /orders/{orderId}/line-items/{lineItemId}` | 200 (updated order) | 404, 409 |
| Delete an order | `DELETE /orders/{orderId}` | 204 | 404 |
| **Purchase (finish) an order** | **`POST /orders/{orderId}/purchase`** | 200 (committed order) | 404, 409 |

### Argument: purchase = `POST /orders/{orderId}/purchase`

* **Not `PUT`/`PATCH` on the order (e.g. `{"status":"COMMITTED"}`)**: the status is not data the client may set. It is derived from
  business rules (only IN_PREPARATION can be purchased, status is also changed by adding/removing items and later by the warehouse).
  Exposing it as writable field would let clients try arbitrary transitions and would hide the *intent* of the call.
* **Not `PUT` on `/purchase`**: `PUT` must be idempotent. Purchasing is a state transition with side effects (checkout date, later
  payment, stock reservation); repeating it must *not* silently succeed – it is rejected with 409.
* **`POST` fits because** it is the method for non-idempotent actions/processing that do not map to CRUD, and it **can carry a request
  body**: payment method, delivery service and coupon code can be added later as (optional) body fields without changing path,
  method or existing clients. The body is already defined (`PurchaseRequest`) but optional and currently ignored.
* **Path as a noun-like "action resource" below the order** (`/orders/{id}/purchase`, the "controller resource" pattern): it keeps the
  action next to the order it applies to, the order id is part of the URL, and it needs no verb in the collection path.
  Alternative considered: `POST /orders/{id}/purchases` creating a purchase resource (201). This is the purest REST style, but there
  is no purchase entity to retrieve yet, so a 201 + `Location` to a non-existing resource would be misleading; it can be introduced
  later when payments/deliveries exist.
* Returns **200 with the committed order** (the sheet requires returning it).

## Error handling (Subtask 4)

Errors are RFC 9457 problem details (`application/problem+json`: `type`, `title`, `status`, `detail`, + `timestamp`; validation errors
additionally `errors[] = {field, message}`), produced by `GlobalExceptionHandler`:

| Situation | Status |
|---|---|
| Order / line item id does not exist | **404 Not Found** |
| Purchase of an empty order or an already purchased order; add/remove line item of a committed order | **409 Conflict** (request is valid, but conflicts with the resource's current state) |
| Invalid body (blank customer name, blank name, negative price, quantity < 1, missing fields), malformed JSON, non-numeric id | **400 Bad Request** |

The domain throws exceptions (`OrderNotFoundException`, `LineItemNotFoundException`, `InvalidOrderStateException`,
`IllegalArgumentException`); only the REST adapter knows about HTTP status codes.

## Architecture (changes against Lab 4)

```
com.hsb.mkss1
├── entities            Order (customer, status, line items, business rules), LineItem (now with id), OrderStatus,
│                       OrderRepository (interface), domain exceptions
├── usecases            OrderInteractor ("order service"); input/ OrderInputBoundary + input data; output/ output data
│                       -> the OutputBoundary is gone: service methods return their results directly
├── adapters
│   ├── rest            OrderController, GlobalExceptionHandler, dto/ (OpenAPI-annotated request/response records)
│   ├── persistence     OrderRepositoryAdapter (Spring Data JPA) + OrderJpaEntity/LineItemJpaEntity, InMemoryOrderRepository
│   └── console         CLI (GUI removed)
├── config              OrderSystemConfig (wires interactor + repository), OpenApiConfig (title, version, contact, server)
└── OrderSystemApplication
```

* Dependencies still point inwards: `entities` and `usecases` have no Spring/JPA/HTTP imports. JPA annotations live on separate
  `*JpaEntity` classes in the persistence adapter (mapped to/from the domain objects) instead of on the domain classes.
* Order status (Subtask 3): EMPTY → (add item) IN_PREPARATION → (remove last item) EMPTY; IN_PREPARATION → (purchase) COMMITTED;
  ACCEPTED/REJECTED exist for the future warehouse step. Rules live in `Order`.
* Merging of equal line items (Lab 4) was dropped: every `POST .../line-items` creates its own line item with its own id,
  which is what addressing/removing a single line item via REST requires.
* Database: `schema.sql` + `data.sql` (3 sample orders: IN_PREPARATION, COMMITTED, EMPTY) executed at startup on embedded H2.
