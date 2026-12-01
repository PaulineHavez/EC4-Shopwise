# Shopwise – Test Plan

## 1. Purpose

This document defines how the Shopwise back-end is tested: what is tested, who is responsible, when the tests run and when they are considered successful.

The goal is to make sure that adding or changing a feature never breaks an existing one (no regression).

## 2. Scope

### In scope

Only **back-end features** are tested:

- the Spring Boot application (`app_eval`): REST API, services, business rules, security, database access;
- the recommendation service (`RecoService`): Python REST API and recommendation models.

### Out of scope

- Front-end (web and mobile) interfaces.
- Performance and load testing.
- Manual exploratory testing (the Postman collection in `app_eval/postman` may still be used by developers, but it is not part of this plan).

## 3. Responsibility

The **development team** is responsible for the tests:

- each developer writes the tests for the feature they add or change, in the same push as the feature;
- each developer runs the full test suite before pushing;
- a failing test is fixed by the developer who introduced the failure before anything else is pushed.

## 4. What is tested

### 4.1 Sales (`/api/commands`)

| Feature | Expected behaviour |
|---|---|
| Record a sale | A `MERCHANT` creates a sale with one or more lines; the total is computed from product prices and quantities; the sale is saved in the database. |
| Stock update | Each sold quantity is subtracted from the product's stock. The same product on several lines is counted in total. |
| Insufficient stock | A sale requesting more than the available quantity is rejected (409) and no stock is changed. |
| Unavailable product | A product with status `INDISPONIBLE` cannot be sold (409). |
| Product ownership | A merchant can only sell their own products (403). The whole sale is rolled back. |
| Seller identity | The seller is always taken from the JWT token, never from the request body. |
| Read / update / delete | `GET`, `PUT`, `DELETE` by id work for existing sales; an unknown id returns 404. |

### 4.2 Catalog (`/api/products`, `/api/stocks`)

| Feature | Expected behaviour |
|---|---|
| Browse the catalog | `GET /api/products` and `GET /api/products/{id}` are public and return the products. |
| Manage products | A `MERCHANT` can create, update and delete a product. An unknown id returns 404. |
| Input validation | Invalid requests (missing name, negative price, etc.) are rejected (400). |
| Create a stock | A stock can be created for a product; a second stock for the same product is rejected (409). |
| Update a stock | The quantity of a stock can be changed. |
| Delete a stock | Deleting a stock is refused (409): the quantity must be set to 0 instead. |

### 4.3 Recommendation (`RecoService`)

| Feature | Expected behaviour |
|---|---|
| Health and models | `GET /health` returns `ok`; `GET /models` lists `bestsellers` and `itembased`. |
| Home page recommendations | Without `product_id`, a model returns `k` products. |
| Product page recommendations | With a `product_id`, a model returns `k` products, never the viewed product itself. |
| Parameter checks | Unknown model or unknown product returns 404; `k` outside `[1, 20]` is rejected (422). |
| Models | `BestSellers` ranks the most sold products first; `ItemBased` returns products bought together with the viewed one. |
| Exposed data | Only public product fields (`id`, `name`, `price`, `status`) are returned. |

### 4.4 Security (`/api/auth` and access rules)

| Feature | Expected behaviour |
|---|---|
| Register | `POST /api/auth/register` always creates a `CUSTOMER`; an email already used returns 409. |
| Password storage | Passwords are stored hashed with BCrypt, never in plain text. |
| Login | Valid credentials return a signed JWT; wrong email or password returns 401. |
| Current user | `GET /api/auth/me` returns the logged-in user. |
| Missing / invalid token | A protected route without token, with a wrong signature or an expired token returns 401. |
| Roles | `POST`, `PUT`, `DELETE` on products, stocks and sales are allowed for `MERCHANT` only; other roles get 403. |
| Public routes | Register, login and catalog browsing work without a token. |
| Identifiers | Entity ids are random UUIDs. |

## 5. Test types

Tests must check **features**, not implementation details. Two levels are used:

| Level | What it checks | Tools |
|---|---|---|
| **Unit tests** | One class or function in isolation (services, business rules, mappers, recommendation models). Dependencies such as repositories are mocked. | JUnit 5, Mockito, AssertJ / pytest |
| **Integration tests** | Several layers working together: HTTP request → controller → service → database, including security filters. | `@SpringBootTest` + MockMvc, `@DataJpaTest`, H2 in-memory database / FastAPI `TestClient` |

- **API tests** call the REST endpoints and check the HTTP status, the response body and the error messages.
- **Database tests** check what is actually saved (sale lines, stock quantities, hashed passwords) and that a failed operation is rolled back.

Each test is independent: it creates its own data and does not depend on the order in which tests run.

## 6. When tests run

The full test suite is run **before every push**:

```bash
# Spring Boot application
cd app_eval && mvn test

# Recommendation service
cd RecoService && pytest
```

A push is only allowed when both suites pass. Any new or modified feature must come with its tests in the same push.

## 7. Validation criteria

The test campaign is validated when:

1. **Every test passes** (100 % success). A single failing test blocks the push.
2. Every feature listed in section 4 is covered by at least one test.
3. Each feature is tested on its **normal case and its error cases** (wrong input, missing rights, missing resource, business rule broken).
4. Tests check a functional behaviour, at unit level or at integration level (API, database).
5. No test is disabled or skipped to make the suite pass.
