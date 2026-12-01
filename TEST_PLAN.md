# Shopwise – Test Plan

## 1. Purpose

This document defines how the Shopwise back-end is tested: what is tested, who is responsible, when the tests run and when they are considered successful.

The goal is to make sure that adding or changing a feature never breaks an existing one (no regression).

## 2. Scope

### In scope

Only **back-end features** are tested:

- the Spring Boot application (app_eval): REST API, services, business rules, security, database access;
- the recommendation service (RecoService): Python REST API and recommendation models.

### Out of scope

- Front-end (web and mobile) interfaces.
- Performance and load testing.
- Manual exploratory testing (the Postman collection in app_eval/postman may still be used by developers, but it is not part of this plan).

## 3. Responsibility

The **development team** is responsible for the tests:

- each developer writes the tests for the feature they add or change, in the same push as the feature;
- each developer runs the full test suite before pushing;
- a failing test is fixed by the developer who introduced the failure before anything else is pushed.

## 4. What is tested

### 4.1 Sales (/api/commands)

- **Record a sale:** a MERCHANT creates a sale with one or more lines; the total is computed from product prices and quantities; the sale and its lines are saved in the database.
- **Sale lines:** each line keeps the product price at the time of the sale, even if the price changes later. Lines are attached to their sale and returned with it (product id, quantity, price).
- **Stock update:** each sold quantity is subtracted from the product's stock. The same product on several lines is counted in total.
- **Insufficient stock:** a sale requesting more than the available quantity, or a product that has no stock, is rejected (409) and no stock is changed.
- **Unavailable product:** a product with status INDISPONIBLE cannot be sold (409).
- **Product ownership:** a merchant can only sell their own products (403).
- **All or nothing:** when one line of a sale is rejected, nothing is saved: no sale, no line, and the stocks of the valid lines are restored.
- **Seller identity:** the seller is always taken from the JWT token, never from the request body. A user without a merchant profile cannot record a sale (403).
- **Unknown references:** an unknown customer or an unknown product in a sale returns 404.
- **Input validation:** a sale without any line, or with a quantity that is not a number, is rejected (400).
- **List of sales:** GET /api/commands requires a logged-in user (401 otherwise) and returns the most recent sales first.
- **Read / update / delete:** GET, PUT, DELETE by id work for existing sales; deleting a sale also deletes its lines; an unknown id returns 404.

### 4.2 Catalog (/api/products, /api/stocks)

- **Browse the catalog:** GET /api/products and GET /api/products/{id} are public and return the products stored in the database, with every field (price, status, stock quantity, merchant).
- **Create a product:** a MERCHANT creates a product: it belongs to the logged-in merchant and is saved together with its stock. Without a status, it is DISPONIBLE.
- **Update / delete a product:** a MERCHANT can update and delete a product; deleting a product also deletes its stock. An unknown id returns 404.
- **Sold product:** a product that already appears in a sale cannot be deleted (409): the product and the sale stay unchanged.
- **Input validation:** invalid requests (missing name, negative price, etc.) are rejected (400) and nothing is saved. An id that is not a UUID returns 400.
- **Read stocks:** GET /api/stocks requires a logged-in user (401 otherwise) and returns each stock with its product, quantity and alert threshold.
- **Create a stock:** a stock can be created for a product that has none; a second stock for the same product is rejected (409); an unknown product returns 404.
- **Update a stock:** the quantity and alert threshold of a stock can be changed; a negative quantity is rejected (400) and the stock is unchanged.
- **Delete a stock:** deleting a stock is refused (409): the quantity must be set to 0 instead.

### 4.3 Recommendation (RecoService)

- **Health and models:** GET /health returns "ok"; GET /models lists bestsellers and itembased.
- **Home page recommendations:** without product_id, a model returns k products (5 by default): the best sellers.
- **Product page recommendations:** with a product_id, a model returns k products, never the viewed product itself, without duplicates.
- **Unavailable products:** an unavailable product is never recommended; its own page still works.
- **Unknown product:** a product that was never sold falls back to the best sellers. When a product has few co-purchased products, the list is completed with best sellers.
- **Parameter checks:** unknown model or unknown product returns 404; k outside [1, 20] or a product_id that is not an integer is rejected (422).
- **Models:** BestSellers ranks the most sold products first (by units or by orders); ItemBased returns products bought together with the viewed one, first the most often co-purchased. The cosine and knn variants give the same answer. An unknown model option is rejected.
- **Relevance on real data:** on data/\*.csv, at least 90 % of ItemBased recommendations belong to the same universe as the viewed product, and ItemBased beats BestSellers on this measure.
- **Data cleaning:** duplicate rows, invalid lines (quantity ≤ 0, unknown product or order) and badly written statuses (" DISPONIBLE ") are cleaned and do not change the recommendations.
- **Exposed data:** only public product fields (id, name, price, status) are returned; the internal "univers" column is never exposed.

### 4.4 Security (/api/auth and access rules)

- **Register:** POST /api/auth/register always creates a CUSTOMER; an email already used returns 409.
- **Password storage:** passwords are stored hashed with BCrypt, never in plain text.
- **Register validation:** an invalid email, a password shorter than 8 characters or a body that is not valid JSON is rejected (400) and no account is created.
- **Login:** valid credentials return a signed JWT (Bearer, valid 1 h) carrying the user's email and roles; wrong email or password returns 401 and no token.
- **Current user:** GET /api/auth/me returns the logged-in user.
- **Missing / invalid token:** a protected route without token, with a wrong signature or an expired token returns 401 with a "WWW-Authenticate: Bearer" header. A token forged with another key is refused even if it claims the ADMIN role.
- **Roles:** POST, PUT, DELETE on products, stocks and sales are allowed for MERCHANT only; other roles get 403 and nothing is changed.
- **Public routes:** register, login and catalog browsing work without a token.
- **Identifiers:** entity ids are random UUIDs.

### 4.5 Data persistence (database)

- **Queries:** a user is found by email; a merchant profile is found from its user's email (a customer has none); sales can be read sorted by date.
- **Cascades:** a product is saved with its stock, a sale with its lines, a merchant with its user account.
- **Unique constraints:** two users cannot share an email, two merchants cannot share a SIRET number, a product cannot have two stocks. A violated constraint saves nothing.

### 4.6 Error format

Every error returned by the API has the same JSON format: status, error, message, path, and fieldErrors for validation errors (one message per invalid field).

## 5. Test types

Tests must check **features**, not implementation details. Two levels are used:

- **Unit tests:** one class or function in isolation (services, business rules, mappers, recommendation models). Dependencies such as repositories are mocked.
  Tools: JUnit 5, Mockito, AssertJ / pytest.
- **Integration tests:** several layers working together: HTTP request → controller → service → database, including security filters. Java classes are named \*IT.
  Tools: @SpringBootTest + MockMvc, dedicated H2 test database (src/test/resources/application.properties) / FastAPI TestClient.

What the tests look at:

- **API tests** call the REST endpoints and check the HTTP status, the response body and the error messages.
- **Database tests** check what is actually saved (sale lines, stock quantities, hashed passwords) and that a failed operation is rolled back.
- **Behavioural tests of the recommendation models** follow the CheckList method (Ribeiro et al., *Beyond Accuracy: Behavioral Testing of NLP Models with CheckList*, ACL 2020):
  - **MFT** (Minimum Functionality Test): simple cases with a known answer that every model must get right;
  - **INV** (Invariance Test): a change that is not relevant (row order, product name, price, order date…) must not change the recommendations;
  - **DIR** (Directional Expectation Test): a relevant change (more sales, new co-purchases, product made unavailable) must move the recommendations in the expected direction.

Rules shared by all tests:

- Each test is independent: it creates its own data and does not depend on the order in which tests run. Integration tests start from an empty database.
- Test data is **complete**: every object is created with all its mandatory attributes, even when the test only checks one of them.
- Tests do not depend on the network or on a running external service: the recommendation API is started in-process (TestClient) on a controlled data set.

### Test suites

- **Unit – services (users, products, stocks, sales) and sale lines:**
  app_eval/src/test/java/com/shopwise/app/ → folders user, product, stock, command, commandline (files \*Test.java)
- **Integration – REST API per entity and database:**
  app_eval/src/test/java/com/shopwise/app/ → folders user, product, stock, command, persistence (files \*IT.java)
- **Unit (behavioural) – recommendation models:**
  RecoService/tests/ → test_mft.py, test_inv.py, test_dir.py
- **Integration – recommendation API:**
  RecoService/tests/test_api_integration.py

## 6. When tests run

The full test suite is run **before every push**:

```bash
# Spring Boot application: unit tests (*Test, surefire) then integration tests (*IT, failsafe)
cd app_eval && mvn verify

# Recommendation service: behavioural tests (MFT / INV / DIR) and API integration tests
cd RecoService && .venv/bin/python -m pytest tests
```

A push is only allowed when both suites pass. Any new or modified feature must come with its tests in the same push.

## 7. Validation criteria

The test campaign is validated when:

1. **Every test passes** (100 % success). A single failing test blocks the push.
2. Every feature listed in section 4 is covered by at least one test.
3. Each feature is tested on its **normal case and its error cases** (wrong input, missing rights, missing resource, business rule broken).
4. Tests check a functional behaviour, at unit level or at integration level (API, database).
5. No test is disabled or skipped to make the suite pass.
