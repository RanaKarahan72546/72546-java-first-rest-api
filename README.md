# FirstRestAPI - Product CRUD API

**Rana Betül Karahan · Student ID: 72546 · Vistula University**  
Java Programming · Dominik Bielecki · Exercise 16, Tasks 2.A-2.H

## Project functionality

This backend application manages products through a JSON REST API. A product has
a generated `Long id` and a `String name`. Clients can create a product, read it,
update its name, list all products and delete a product. The final application
stores products in an H2 database through Spring Data JPA and Hibernate.

Swagger UI documents the API and allows requests to be sent from a browser.
The H2 web console shows the database table. The application returns clear JSON
errors for missing products and invalid input.

## Technologies and requirements

- JDK 21 or a newer JDK that supports Java 21 compilation.
- Spring Boot 4.2.0, Spring Web MVC and Bean Validation.
- Spring Data JPA, Hibernate and H2.
- Spring Boot DevTools.
- Springdoc OpenAPI 3.2.1 / Swagger UI.
- Maven Wrapper 3.10.2 is included. No separate Maven installation is needed.

Internet is needed for the first source build to download Maven/dependencies.
The stable framework versions and Boot 4 starter names are updated from the
2023 screenshots while preserving the exercise's functionality.

## Build, test and run

Clone this repository and open a terminal in its root folder, next to `pom.xml`.

Windows PowerShell:

```powershell
.\mvnw.cmd clean verify
.\mvnw.cmd spring-boot:run
```

Linux/macOS:

```sh
sh mvnw clean verify
sh mvnw spring-boot:run
```

Alternatively, after building:

```sh
java -jar target/first-rest-api-1.0.0.jar
```

Stop the application using Ctrl+C. It uses port 8080 by default. To choose another:

```sh
java -jar target/first-rest-api-1.0.0.jar --server.port=8081
```

If the port changes, change the browser URLs and Postman's `baseUrl` accordingly.
In IntelliJ IDEA, open `pom.xml` as a Maven project, use JDK 21, reload Maven and
run `FirstRestApiApplication`.

## API endpoints

Base URL: `http://localhost:8080`.

| Method | Path | Successful response |
| --- | --- | --- |
| POST | `/api/v1/products` | 201 Created, product JSON with generated id. |
| GET | `/api/v1/products/{id}` | 200 OK, matching product JSON. |
| PUT | `/api/v1/products/{id}` | 200 OK, updated product JSON with the same id. |
| GET | `/api/v1/products` | 200 OK, JSON array; `[]` if no products exist. |
| DELETE | `/api/v1/products/{id}` | 204 No Content with an empty body. |

Create request:

```json
{"name":"Keyboard"}
```

Example response:

```json
{"id":1,"name":"Keyboard"}
```

Use the id returned by the POST request; do not assume every new record has id 1.
Update request sent to `/api/v1/products/1`:

```json
{"name":"Gaming keyboard"}
```

The update request extends `ProductRequest` and also accepts an optional body `id`,
as shown in the exercise. The URL id determines which product is updated; the body
cannot change its identity. PUT returns the updated state, following the mapper
and service code in slides 44-45.

## Errors and validation

| Situation | Status | Response |
| --- | --- | --- |
| Unknown product id for GET, PUT or DELETE | 404 | `{"message":"Product with 999999 not found"}` using the requested id. |
| Missing, null, empty or whitespace-only name | 400 | A readable validation message. |
| Name longer than 255 characters | 400 | A readable validation message. |
| Malformed JSON or missing request body | 400 | A readable JSON/request-body error. |
| Nonnumeric id in the URL | 400 | `{"message":"Product id must be a whole number"}`. |

`ProductNotFoundException` and `ProductExceptionSupplier` represent a missing
product. `ProductExceptionAdvisor`, marked `@ControllerAdvice`, converts that
exception into status 404 and `ErrorMessageResponse`. Missing products therefore
do not produce an unhandled 500 error.

## Swagger UI and OpenAPI

- Interactive UI: http://localhost:8080/swagger-ui/index.html
- OpenAPI JSON: http://localhost:8080/v3/api-docs

In Swagger expand an operation, select **Try it out**, enter the JSON or id and
select **Execute**. A regular browser can display the GET endpoints. Use Swagger,
Postman or another HTTP client for POST, PUT and DELETE.

## Postman collection

Import both files from `postman/` and select the `Exercise16 localhost` environment.
Restart the API so the in-memory database is empty, then run the collection in
order. The POST request stores `productId` automatically for the following requests.

The collection checks creation, reads, updating, listing, deletion, missing records,
invalid input and OpenAPI JSON. It contains 13 requests and 23 assertions. It was
executed successfully with Newman during validation.

## H2 database and console

Open http://localhost:8080/console while the API is running.

| Setting | Value |
| --- | --- |
| Driver | `org.h2.Driver` |
| JDBC URL | `jdbc:h2:mem:testdb` |
| User | `sa` |
| Password | Leave blank. |

Select **Connect** and run:

```sql
SELECT * FROM PRODUCTS ORDER BY ID;
```

The application datasource also uses `DB_CLOSE_ON_EXIT=FALSE`; the shorter console
URL above connects to the same in-process database. Connecting from a separate
Java process would create a different in-memory database.

The `PRODUCTS` table contains a generated BIGINT primary key `ID` and a
VARCHAR(255) `NAME`. Create, update or delete in Swagger and rerun SELECT to see
the change. SQL statements produced by Hibernate are logged at DEBUG.

H2 is intentionally in memory for this exercise. Stopping/restarting the JVM
discards the data and recreates an empty table. The local console and blank demo
password are development settings, not a production deployment configuration.

## Architecture and request flow

| Package | Responsibility |
| --- | --- |
| `product.api` | HTTP controller and request/response DTOs in subpackages. |
| `product.domain` | The `Product` JPA entity. |
| `product.service` | Business operations and transaction boundaries. |
| `product.repository` | Database access through `JpaRepository<Product, Long>`. |
| `product.support` | DTO/entity mapping, exception supplier and exception advice. |
| `product.support.exception` | `ProductNotFoundException`. |
| `shared.api.response` | The common `ErrorMessageResponse` DTO. |

For POST, Spring converts JSON to `ProductRequest` through `@RequestBody` and
validates it. The controller calls the service. The mapper creates a Product;
the repository saves it using JPA/Hibernate/H2 and obtains the generated id.
The mapper creates `ProductResponse`, and the controller returns it with 201.

For GET by id, `@PathVariable` supplies the id. `findById` returns Optional<Product>.
If present, it is mapped and returned with 200. If empty, `orElseThrow` obtains the
custom exception from the Supplier, and the advice produces a 404 response.

PUT loads an existing product, changes its name through the mapper overload and
saves it without changing the id. GET all uses a stream to map entities to response
DTOs. DELETE checks the product exists, deletes it and returns an empty 204.
Dependencies are supplied through constructors, and write operations are transactional.

### Earlier HashMap implementation

`OldProductRepository` retains the completed HashMap repository from Tasks 2.A-2.F,
including generated ids, lookups, updates, listing and deletion. It is not a Spring
bean and is not used by the final application. The active `ProductRepository`
is the JPA interface required by Task 2.G. The map version has a separate test.

### Answer to slide 62: why does an empty interface work?

`ProductRepository` inherits the methods declared in `JpaRepository` and its parent
interfaces, which is why the Java compiler can resolve `save`, `findById`, `findAll`
and `deleteById` without new declarations. At runtime, Spring Data creates a
repository proxy backed by `SimpleJpaRepository` and `EntityManager`. Hibernate
translates persistence operations into SQL. `Product` is the entity type and `Long`
is the identifier type. Handwritten CRUD method bodies are unnecessary.

## Verification and exercise coverage

Eighteen Java tests passed: 17 API/database tests and one HashMap repository test.
They cover the complete CRUD lifecycle, changes to the actual H2 table, distinct
ids, empty lists, 404 handling, invalid input, unchanged records after invalid
updates, Swagger UI and OpenAPI operations. The recorded result is in
[docs/java-test-results.xml](docs/java-test-results.xml).

The packaged API was also started and checked using the Postman collection,
interactive Swagger POST/GET, a browser GET, and H2 console SELECT queries after
insertion, updating and deletion. The API-specific runtime check results are in
[docs/runtime-results.json](docs/runtime-results.json).

| Exercise section | Implementation |
| --- | --- |
| 2.A | REST project, layers, DTOs, mapper, service, controller, POST and the earlier map repository. |
| 2.B | Swagger UI, OpenAPI JSON and API metadata. |
| 2.C | GET by id using Optional and a path variable. |
| 2.D | Exception Supplier, custom exception, advice and JSON 404 responses. |
| 2.E | PUT, update request type, mapper overload and preserved ids. |
| 2.F | GET all, empty list, DELETE and 204 response. |
| 2.G | H2 console, JPA entity, generated id, Hibernate SQL and JpaRepository. |
| 2.H | Full CRUD and database verification. |

Task 1 is in the separate
[FirstSpringApp repository](https://github.com/RanaKarahan72546/72546-java-first-spring-app).
The two applications default to port 8080; run them one at a time or change a port.
