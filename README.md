# Shopwise – Spring Boot application

## Business needs analysis

Shopwise is a web and mobile application that brings together stock management, sales, appointments and customer loyalty, while staying simple and affordable. The platform must provide the following services:

- Appointment management (calendar, notifications)
- Loyalty module (points, promotions)
- Analytics dashboard (sales, store traffic)
- Stock management (adding, tracking, alerts)
- Sales recording
- Sales recommendations

On the back-end side, these features can be split into modules:

- Sales
- Stock management
- Appointment management
- Customer loyalty
- Analytics dashboard
- Recommendation service

## Architecture: component diagram

At this stage of the design, the implementation details are not yet known, so the components are shown with the dependency links between them.

The component diagram included in the project (`ComponentsDiagram.png`) shows the components needed to implement the back-end and data features:

- **Database block**, with a *Database* component: the database.
- **Python API block**, part of the back-end: the API that provides sales recommendations.
- **Spring App block**: the core of the back-end application. It contains the following components:
  - **Catalog**: a virtual component representing the catalog. It is actually derived from the *Product* and *Stock* components.
  - **Product**: the products sold by the merchants.
  - **Stock**: the product stocks.
  - **Command**: the sales made by the merchants on their products.
  - **Appointment**: the appointments.
  - **Loyalty**: customer loyalty (points, promotions).
  - **Access for user**: a virtual component for user authentication (login) and registration.
  - **Data Analysis**: sales and store traffic analysis.
  - **Transaction**: order payment.
  - **User**: user management.

## Security choices

- **UUID identifiers**: every entity has a random UUID id instead of an auto-incremented integer. Neighbouring resources cannot be guessed (`/commands/4` → `/commands/3`), and the number of sales, products or users cannot be inferred.
- **Complete objects from creation**: the entity constructors (`User`, `Merchant`, `Product`, `Stock`, `Command`, `CommandLine`) reject any missing mandatory attribute (`NOT NULL` column) and throw an explicit error (e.g. `Product price is required`). It is therefore impossible to create an incomplete object from the constructor: invalid data is blocked in the code, before it even reaches the database.
- **JWT authentication (OAuth2 Resource Server)**: `POST /api/auth/login` checks the email and password, then returns a signed JWT (HS256, valid for 1 hour) that contains the user's role. This token must be sent in the `Authorization: Bearer <token>` header. Spring Security (OAuth2 Resource Server module) checks its signature and expiry on every request. The API is stateless (no session).
- **Passwords**: stored hashed with BCrypt, never in plain text.
- **Roles**: `CUSTOMER`, `MERCHANT`, `ADMIN`. Public registration always creates a `CUSTOMER`.
- **Protected routes**:

  | Route | Access |
  |---|---|
  | `POST /api/auth/register`, `POST /api/auth/login` | public |
  | `GET /api/products/**` (browse the catalog) | public |
  | `POST`, `PUT`, `DELETE /api/products` (add, update, delete a product) | `MERCHANT` |
  | `POST`, `PUT`, `DELETE /api/commands` (record, update, delete a sale) | `MERCHANT` |
  | `POST`, `PUT`, `DELETE /api/stocks` | `MERCHANT` |
  | all other routes | logged-in user |

- **Business rules**: a merchant can only sell their own products. The seller is always taken from the token, never read from the request.
- **Explicit errors**: 401 if the token is missing, invalid or expired; 403 if the role does not allow the action.

## Running the projects

### app_eval – Spring Boot application (Java 21, Maven)

```bash
cd app_eval
mvn spring-boot:run          # starts the API on http://localhost:8080
mvn test                     # runs the tests
```

The H2 database is in memory and filled at startup (`data.sql`). H2 console: http://localhost:8080/h2-console (JDBC URL `jdbc:h2:mem:shopwise`, user `sa`, no password).

### RecoService – recommendation service (Python)

```bash
cd RecoService
python -m venv .venv
source .venv/bin/activate        # Windows: .venv\Scripts\activate
pip install pandas numpy scipy scikit-learn fastapi uvicorn faker
python scripts/generate_data.py  # generates the data in data/
uvicorn api:app --reload         # starts the API on http://127.0.0.1:8000 (docs: /docs)
```

More details in [RecoService/README.md](RecoService/README.md).
