# Library Management

A Spring Boot REST API for managing books, authors, readers, book loans and returns. The project demonstrates layered
application design, relational persistence, transaction management and concurrent data access.

## Technology stack

- Java 21, Spring Boot 3.5.16, Maven
- Spring MVC, Spring Data JPA, Hibernate, Jakarta Bean Validation
- PostgreSQL, H2, Liquibase, HikariCP, JdbcTemplate
- Lombok, MapStruct
- Spring AOP, SLF4J, Logback
- Spring Boot Actuator, Micrometer (Prometheus metrics export)
- OpenAPI, Swagger UI
- JUnit 5, MockMvc, Testcontainers
- Docker, Docker Compose, Make

## Features

- CRUD operations for books, authors and readers.
- Book and reader search with dynamic filters, pagination and validated sorting.
- Book borrowing and returns, inventory tracking, loan history and overdue loans.
- Paginated report of readers with overdue loans and library statistics.
- Request validation, global exception handling and HTTP Problem Details responses.
- Environment-specific configuration, database migrations, development seed data, logging and audit events.

## Getting started

### Docker Compose

Requires Docker with Compose v2 and Make (optional). No local Java or Maven installation is needed to start the
containers.

```bash
make up
```

Without Make: `docker compose up -d --build`.

Compose starts PostgreSQL 16 and the application with the `int` profile. Liquibase initializes the database schema. The
database starts without sample data.

| Command     | Description                                                 |
|-------------|-------------------------------------------------------------|
| `make up`   | Build and start the application and database                |
| `make logs` | Follow application logs                                     |
| `make down` | Stop containers while retaining database data               |
| `make test` | Run Maven verification (requires Java 21, Maven and Docker) |

The API is bound to localhost, PostgreSQL is not exposed to the host, and a named volume preserves database data.
Default database credentials are for local use only. The setup is intended for local evaluation, not public deployment.

### Local development (H2)

Requires JDK 21 and Maven 3.9+.

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

Alternatively, build and run the executable JAR:

```bash
mvn clean package
java -jar target/library-management.jar --spring.profiles.active=dev
```

Liquibase populates the in-memory database with sample data. Data is lost when the application stops.

### Application endpoints

- Swagger UI: <http://localhost:8080/swagger-ui.html>
- OpenAPI: <http://localhost:8080/v3/api-docs>
- Health: <http://localhost:8080/actuator/health>

## Configuration profiles

| Profile | Database   | Seed data | Logging                | Actuator endpoints                         |
|---------|------------|-----------|------------------------|--------------------------------------------|
| `dev`   | H2         | Yes       | Text, console          | health, info, metrics, prometheus, loggers |
| `int`   | PostgreSQL | No        | Text, console and file | health, info, metrics, prometheus          |
| `prod`  | PostgreSQL | No        | JSON, console and file | health, info                               |

To run `int` or `prod` without Compose, provision a PostgreSQL database and set `DB_URL`, `DB_USERNAME` and
`DB_PASSWORD`. For example:

```bash
export DB_URL='jdbc:postgresql://localhost:5432/library_management'
export DB_USERNAME='<database-user>'
export DB_PASSWORD='<database-password>'
mvn spring-boot:run -Dspring-boot.run.profiles=int
```

`DB_POOL_SIZE` configures the maximum HikariCP pool size (default 10; `dev` uses 5). `LOG_DIR` configures the log
directory (default `logs`). Do not commit real credentials.

## Architecture and persistence

The application is organized by feature, with shared infrastructure in `common` and exception handling in `exception`.

```text
REST controller -> Application service -> Persistence service / repository -> Database
```

- Constructor injection, reusable CRUD components, record DTOs and MapStruct separate HTTP contracts from JPA entities.
- JPA Specifications support dynamic search; JdbcTemplate handles the aggregated overdue reader report with
  database-side pagination.
- Liquibase manages the schema, Hibernate validates it, and Open Session in View is disabled.
- Transactions keep loan records and book inventory changes atomic. Optimistic locking (`@Version`) detects concurrent
  updates, and dirty checking persists managed entity changes.
- Database constraints enforce unique ISBNs, referential integrity and inventory invariants. Deletion of referenced
  records is rejected to preserve loan history.

## REST API

### Catalogue and readers

The following operations apply to `/api/books`, `/api/authors` and `/api/readers`.

| Method | Path                   | Operation            |
|--------|------------------------|----------------------|
| GET    | `/api/{resource}`      | List resources       |
| GET    | `/api/{resource}/{id}` | Get a resource by ID |
| POST   | `/api/{resource}`      | Create a resource    |
| PUT    | `/api/{resource}/{id}` | Update a resource    |
| DELETE | `/api/{resource}/{id}` | Delete a resource    |

Here `{resource}` is `books`, `authors` or `readers`.

### Search, loans and reporting

| Method | Path                           | Operation                 |
|--------|--------------------------------|---------------------------|
| GET    | `/api/books/search`            | Search and filter books   |
| GET    | `/api/readers/search`          | Search and filter readers |
| POST   | `/api/loans`                   | Borrow a book             |
| PUT    | `/api/loans/{id}/return`       | Return a book             |
| GET    | `/api/loans/reader/{readerId}` | Reader loan history       |
| GET    | `/api/loans/overdue`           | Overdue loans             |
| GET    | `/api/reports/overdue-readers` | Overdue reader report     |
| GET    | `/api/library/statistics`      | Library statistics        |

Example:

```bash
curl 'http://localhost:8080/api/books/search?title=Clean&page=0&size=20&sort=publicationYear,desc'
```

Pagination is zero-based, with a maximum page size of 100. Sorting is validated where supported; the overdue reader
report uses a fixed order. Swagger UI documents request and response schemas.

Invalid input returns HTTP 400, missing resources return 404, and business or database conflicts (including concurrent
updates) return 409. Application errors use Spring `ProblemDetail`.

## Logging and monitoring

- Profile-specific SLF4J and Logback configuration, JSON logs in `prod` and rolling file history configured for 30 days.
- AOP-based service execution timing and outcome logging.
- Audit events for create, update, delete, borrow and return after successful transaction commit.
- HTTP request logging with method, route, supported parameter names, status and duration, without request bodies or raw
  parameter values.
- Standard Actuator metrics and Prometheus-format export in `dev` and `int`.

## Testing

With Docker running, execute `make test` or:

```bash
mvn clean verify
```

The suite uses H2 and PostgreSQL Testcontainers and covers search, validation, HTTP contracts, database constraints,
loan workflows, concurrent borrowing and ISBN creation, and report pagination. Tests run separately from Docker image
packaging.

## Scope and limitations

Authentication and authorization, Spring Retry, Spring Batch, external API integrations, dedicated business metrics,
custom health indicators and Grafana are not included in this submission. The `prod` profile demonstrates
environment-specific settings, not production readiness. Use the application in a local or isolated environment.
