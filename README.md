# Student Management CRUD API

A Spring Boot REST API for managing student records with PostgreSQL, supporting create, read, update, hard delete, soft delete, restore, and global exception handling (GEC).

> **Note:** No seed or test data is included in this project. The database starts empty until you add records via the API.

## Tech Stack

- Java 17
- Spring Boot 4.2.1 (Web MVC, Data JPA)
- PostgreSQL
- Lombok
- Gradle

## Project Structure

```text
src/main/java/com/divyansh/StudentManagement/
├── StudentManagementApplication.java
├── controller/
│   └── StudentController.java          # REST endpoints (/api/students)
├── dto/
│   ├── StudentRequest.java             # API input payload (record)
│   └── StudentResponse.java            # API output payload (record)
├── entity/
│   └── Student.java                    # JPA entity mapped to 'students' table
├── exception/
│   ├── BadRequestException.java        # 400 validation errors
│   ├── DuplicateResourceException.java # 409 duplicate email/rollNo errors
│   ├── ResourceNotFoundException.java  # 404 missing record errors
│   ├── ErrorResponse.java              # Standard JSON error body
│   └── GlobalExceptionHandler.java     # @RestControllerAdvice (GEC)
├── mapper/
│   └── StudentMapper.java              # Converts between DTOs and Student entity
├── Repository/
│   └── StudentRepository.java          # JpaRepository with soft-delete queries
└── service/
    └── StudentService.java             # Business logic, validation & transactions

src/main/resources/
└── application.properties              # Server, PostgreSQL & JPA configuration
```

## Request & Exception Flow

```mermaid
flowchart LR
    Client["Client (Postman / curl)"] -->|"StudentRequest"| Controller["StudentController\n(/api/students)"]
    Controller -->|"StudentRequest"| Service["StudentService\n(Validation & Business Logic)"]
    Service -->|"StudentMapper"| Repo["StudentRepository\n(Spring Data JPA)"]
    Repo -->|"Student Entity"| DB[("PostgreSQL\n(students table)")]
    Service -.->|"StudentResponse"| Controller
    Controller -.->|"StudentResponse"| Client

    Controller -. "throws Exception" .-> GEC["GlobalExceptionHandler\n(@RestControllerAdvice)"]
    Service -. "throws Exception" .-> GEC
    Repo -. "throws Exception" .-> GEC
    GEC --> Client
```

### How Soft Delete vs. Hard Delete Works

- **Soft Delete (`DELETE /api/students/{id}/soft`)**: Sets `deleted = true` and records `deletedAt` timestamp. The row stays in PostgreSQL, is excluded from `GET /api/students`, `GET /api/students/{id}`, and `PUT /api/students/{id}`, and can be viewed via `GET /api/students/deleted` or restored via `PATCH /api/students/{id}/restore`.
- **Hard Delete (`DELETE /api/students/{id}`)**: Permanently removes the row from PostgreSQL (works on both active and soft-deleted records).

## Setup & Running Manual

### 1. Prerequisites

- JDK 17+
- PostgreSQL running locally (default port `5432`)

### 2. Create the Database

In `psql` or pgAdmin:

```sql
CREATE DATABASE student_management;
```

### 3. Configure `application.properties`

Update credentials in `src/main/resources/application.properties` if yours differ from the defaults:

```properties
server.port=8080

spring.datasource.url=jdbc:postgresql://localhost:5432/student_management
spring.datasource.username=postgres
spring.datasource.password=postgres
spring.datasource.driver-class-name=org.postgresql.Driver

spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true
spring.jpa.open-in-view=false
```

Hibernate creates/updates the `students` table automatically on startup (`ddl-auto=update`).

### 4. Run the Application

On Windows:

```powershell
.\gradlew.bat bootRun
```

On macOS / Linux:

```bash
./gradlew bootRun
```

The API will be available at `http://localhost:8080/api/students`.

## API Reference

| Operation | Method | Endpoint | Success Status | Description |
| :--- | :--- | :--- | :--- | :--- |
| Create | `POST` | `/api/students` | `201 Created` | Add a new student |
| Read All | `GET` | `/api/students` | `200 OK` | List all active (non-deleted) students |
| Read Deleted | `GET` | `/api/students/deleted` | `200 OK` | List all soft-deleted students |
| Read One | `GET` | `/api/students/{id}` | `200 OK` | Get one active student by ID |
| Update | `PUT` | `/api/students/{id}` | `200 OK` | Update an active student by ID |
| Soft Delete | `DELETE` | `/api/students/{id}/soft` | `200 OK` | Mark student as deleted (keep row) |
| Restore | `PATCH` | `/api/students/{id}/restore` | `200 OK` | Restore a soft-deleted student |
| Hard Delete | `DELETE` | `/api/students/{id}` | `200 OK` | Permanently delete student row |

### Example Request Payloads

**Create (`POST /api/students`) / Update (`PUT /api/students/{id}`)**

```json
{
  "name": "<student-name>",
  "age": 20,
  "email": "<student-email@example.com>",
  "rollNo": 101,
  "subject": "<subject>"
}
```

Required rules:
- `name`: non-blank string
- `age`: greater than `0`
- `email`: non-blank string containing `@`, unique among active students (normalized to lowercase)
- `rollNo`: greater than `0`, unique among active students
- `subject`: non-blank string

### Quick `curl` Examples

```bash
# Add a student
curl -X POST http://localhost:8080/api/students \
  -H "Content-Type: application/json" \
  -d '{"name":"<name>","age":20,"email":"<email@example.com>","rollNo":101,"subject":"<subject>"}'

# Read all active students
curl http://localhost:8080/api/students

# Read student by ID
curl http://localhost:8080/api/students/1

# Update student by ID
curl -X PUT http://localhost:8080/api/students/1 \
  -H "Content-Type: application/json" \
  -d '{"name":"<updated-name>","age":21,"email":"<email@example.com>","rollNo":101,"subject":"<updated-subject>"}'

# Soft delete student by ID
curl -X DELETE http://localhost:8080/api/students/1/soft

# List soft-deleted students
curl http://localhost:8080/api/students/deleted

# Restore soft-deleted student by ID
curl -X PATCH http://localhost:8080/api/students/1/restore

# Permanently delete student by ID
curl -X DELETE http://localhost:8080/api/students/1
```

## Global Exception Handling (GEC)

All errors are caught by `GlobalExceptionHandler` and returned in a consistent JSON structure:

```json
{
  "timestamp": "2026-12-27T00:00:00",
  "status": 404,
  "error": "Not Found",
  "message": "Student not found with id: 1",
  "path": "/api/students/1"
}
```

| Exception | HTTP Status | When It Happens |
| :--- | :--- | :--- |
| `BadRequestException` | `400 Bad Request` | Missing/invalid fields |
| `MethodArgumentTypeMismatchException` | `400 Bad Request` | Non-numeric `{id}` in path |
| `HttpMessageNotReadableException` | `400 Bad Request` | Missing or malformed JSON body |
| `ResourceNotFoundException` | `404 Not Found` | Student ID not found (or soft-deleted on active endpoints) |
| `DuplicateResourceException` | `409 Conflict` | Duplicate active `email` or `rollNo` on create/update/restore |
| `DataIntegrityViolationException` | `409 Conflict` | Database constraint violation |
| `Exception` | `500 Internal Server Error` | Any unexpected server error |

---

## Learning Guide & Core Concepts

Everything discussed while building this project is summarized below so the repo doubles as a self-contained Spring Boot & JPA study reference.

### 1. DTO vs. Entity

| Concept | Entity (`Student`) | DTO (`StudentRequest` / `StudentResponse`) |
| :--- | :--- | :--- |
| Role | Maps directly to the `students` DB table | Defines the API input/output contract |
| Internal fields | Includes `id`, `deleted`, `deletedAt` | Exposes only what the client needs to send/see |
| Coupling | Tightly coupled to DB schema & JPA | Decoupled from DB schema |

In this project:
- `StudentRequest` prevents clients from sending internal fields like `id`, `deleted`, or `deletedAt`.
- `StudentResponse` hides soft-delete metadata from API responses.
- `StudentMapper` keeps conversion logic in one place (`toEntity`, `updateEntity`, `toResponse`).

### 2. Spring Boot 4 + Jackson 3 Gotcha

In **Spring Boot 4**, Jackson 3 changed two defaults that commonly trip people up:
1. `DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES` is **`true` by default**.
2. Parameter-name constructor discovery is built in, so combining `@AllArgsConstructor` with a primitive field (like `boolean deleted`) makes Jackson try to pass `null` when that field is omitted from JSON → `400 HttpMessageNotReadableException`.

**Fix used here:**
- Removed `@AllArgsConstructor` from `Student` (JPA only needs `@NoArgsConstructor`).
- Used wrapper types (`Integer age`, `Integer rollNo`) in `StudentRequest` so missing/null values reach service validation cleanly.

### 3. How JPA, Hibernate & `StudentRepository` Work Without an Implementation

Three layers cooperate:
1. **JPA (`jakarta.persistence.*`)**: Specification (annotations like `@Entity`, `@Table`, `@Id`, `@GeneratedValue`, `@Column`).
2. **Hibernate**: Implementation of JPA — generates/runs SQL, manages table updates (`ddl-auto=update`), and tracks entity state.
3. **Spring Data JPA**: Generates a **JDK Dynamic Proxy** class implementing `StudentRepository` at startup:
   - Built-in methods (`save`, `findById`, `delete`) delegate to `SimpleJpaRepository` (backed by `EntityManager`).
   - **Derived query methods** are parsed from method names and validated against `Student`'s fields at startup:
     - `findAllByDeletedFalse()` → `SELECT * FROM students WHERE deleted = false`
     - `findByIdAndDeletedFalse(id)` → `SELECT * FROM students WHERE id = ? AND deleted = false`
     - `existsByEmailAndDeletedFalseAndIdNot(email, id)` → `SELECT count(*) > 0 FROM students WHERE email = ? AND deleted = false AND id <> ?`

### 4. Validation (`@Valid` & Custom Validators)

This project currently validates manually in `StudentService.validateRequest(...)` (zero extra dependencies). In larger projects, you add **`spring-boot-starter-validation`** and use Bean Validation:

```java
// Add @Valid in Controller:
@PostMapping
public ResponseEntity<StudentResponse> createStudent(@Valid @RequestBody StudentRequest request) { ... }

// Annotate DTO fields:
public record StudentRequest(
    @NotBlank(message = "Name is required") String name,
    @NotNull @Min(1) @Max(120) Integer age,
    @NotBlank @Email String email,
    @NotNull @Positive Integer rollNo,
    @NotBlank @ValidSubject String subject   // custom validator
) {}
```

**Custom validator** = annotation + `ConstraintValidator`:

```java
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = ValidSubjectValidator.class)
public @interface ValidSubject {
    String message() default "Subject is not allowed";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}

public class ValidSubjectValidator implements ConstraintValidator<ValidSubject, String> {
    private static final Set<String> ALLOWED = Set.of("SpringBoot", "Java", "SQL");

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        return value != null && ALLOWED.contains(value.trim());
    }
}
```

When `@Valid` fails, Spring throws `MethodArgumentNotValidException` — catch it in `@RestControllerAdvice` to return field-level errors cleanly (note: DTO validation runs **before** the controller method body executes).

### 5. `@ControllerAdvice` & Global Exception Handling (GEC)

- `@ControllerAdvice` intercepts exceptions across **all** controllers (works for views or APIs).
- `@RestControllerAdvice` = `@ControllerAdvice` + `@ResponseBody` (automatically serializes the return object to JSON — used in `GlobalExceptionHandler.java`).
- Keeps `try/catch` out of every controller/service method and guarantees one consistent `ErrorResponse` format.
- Tip: Most-specific `@ExceptionHandler` wins; `@ExceptionHandler(Exception.class)` acts as the safety-net fallback.

### 6. Profiles & YAML Configuration

Profiles let you run the **same JAR** with different settings per environment (`dev`, `test`, `prod`). YAML (`application.yml`) expresses nested properties cleanly without repeating prefixes:

```yaml
# application.yml (shared defaults)
spring:
  application:
    name: StudentManagement
  profiles:
    active: dev
  jpa:
    open-in-view: false

---
# application-dev.yml (or separate file)
spring:
  config:
    activate:
      on-profile: dev
  datasource:
    url: jdbc:postgresql://localhost:5432/student_management
    username: postgres
    password: ${DB_PASSWORD:postgres}
  jpa:
    hibernate:
      ddl-auto: update
    show-sql: true

---
# application-prod.yml
spring:
  config:
    activate:
      on-profile: prod
  datasource:
    url: ${DB_URL}
    username: ${DB_USERNAME}
    password: ${DB_PASSWORD}
  jpa:
    hibernate:
      ddl-auto: validate   # never let Hibernate auto-alter prod tables!
    show-sql: false
```

Activate a profile via:
- Env var: `SPRING_PROFILES_ACTIVE=prod`
- JVM arg: `-Dspring.profiles.active=dev`
- Gradle: `./gradlew bootRun --args='--spring.profiles.active=dev'`

*(Note: This project uses `application.properties`, which works identically — don't keep duplicate `application.properties` and `application.yml` defining the same keys.)*

### 7. JPA Entity Lifecycle

Every entity instance moves through 4 states inside Hibernate's **Persistence Context** (first-level cache):

```mermaid
stateDiagram-v2
    [*] --> Transient: new Student()
    Transient --> Managed: save() / persist()
    Managed --> Detached: Transaction ends / detach() / clear()
    Detached --> Managed: merge() / save()
    Managed --> Removed: delete() / remove()
    Removed --> [*]: DB DELETE on commit
```

- **Transient**: Plain Java object (`StudentMapper.toEntity(request)`), no DB row, Hibernate doesn't track it.
- **Managed (Persistent)**: Loaded by `findById...()` or returned by `save()` inside a transaction. **Dirty checking** means any setter change (e.g., `existing.setDeleted(true)`) is auto-flushed as an `UPDATE` on commit.
- **Detached**: Transaction closed — object still exists in Java, but setter changes are **not** saved to DB unless merged/saved again.
- **Removed**: Marked for `DELETE` (executed on flush/commit).

### 8. N+1 Query Problem

Occurs when loading **1** parent list triggers **N** extra queries for each parent's related collection/entity (e.g., if `Student` later gets a `@OneToMany List<Course> courses`):

```java
// Triggers 1 query for N students + N queries for each student's courses = N + 1 SQL queries!
List<Student> students = studentRepository.findAll();
for (Student s : students) {
    s.getCourses().size();
}
```

**Fixes:**
- **`JOIN FETCH`** in JPQL:
  ```java
  @Query("SELECT DISTINCT s FROM Student s LEFT JOIN FETCH s.courses WHERE s.deleted = false")
  List<Student> findAllActiveWithCourses();
  ```
- **`@EntityGraph(attributePaths = "courses")`** on repository methods.
- **DTO projection** (select only the columns you need in one query).
- **`@BatchSize(size = 50)`** / `hibernate.default_batch_fetch_size` to fetch in chunks instead of one-by-one.

*(Tip: `spring.jpa.show-sql=true` makes N+1 bugs immediately visible in logs.)*

### 9. Lazy vs. Eager Loading

Controls **when** Hibernate fetches related entities/collections:

| Annotation | Default Fetch | Recommendation |
| :--- | :--- | :--- |
| `@OneToMany`, `@ManyToMany` | `LAZY` | Keep `LAZY` |
| `@ManyToOne`, `@OneToOne` | `EAGER` | Prefer changing to `FetchType.LAZY` |

- **`LAZY`**: Returns a proxy and queries the DB only when accessed inside an open transaction. Accessing it **after** the transaction closes throws **`LazyInitializationException`**.
- **`EAGER`**: Always joins/queries the related data immediately — often wastes memory and can silently trigger extra queries.
- **Best practice** (already set in `application.properties`): `spring.jpa.open-in-view=false` so DB connections aren't held open during JSON serialization; fetch everything needed explicitly inside `@Transactional` service methods.

### 10. `@Transactional` Propagation & Isolation

#### Propagation (what happens when method A calls method B)

| Mode | Behavior | Typical Use |
| :--- | :--- | :--- |
| `REQUIRED` *(default)* | Joins existing transaction, or creates a new one if none exists | Standard CRUD service methods |
| `REQUIRES_NEW` | Suspends outer tx, always starts a brand-new independent tx | Audit logs that must persist even if outer tx rolls back |
| `SUPPORTS` | Uses existing tx if present, otherwise runs without one | Flexible read helpers |
| `MANDATORY` | Must run inside an existing tx (throws exception if none) | Internal helpers never meant to run standalone |
| `NOT_SUPPORTED` | Suspends any existing tx and runs non-transactionally | Long non-DB operations |
| `NEVER` | Throws exception if a transaction exists | Guarding non-tx code |
| `NESTED` | Creates a DB savepoint inside the outer tx | Partial rollback within one outer tx |

#### Isolation (controlling what concurrent transactions see)

Prevents concurrency anomalies: **Dirty Read** (uncommitted data), **Non-Repeatable Read** (same row changes mid-tx), **Phantom Read** (new matching rows appear mid-tx).

| Level | Dirty Read | Non-Repeatable Read | Phantom Read | Notes |
| :--- | :--- | :--- | :--- | :--- |
| `READ_UNCOMMITTED` | Possible | Possible | Possible | Treated as `READ_COMMITTED` in PostgreSQL |
| `READ_COMMITTED` *(PostgreSQL default)* | Prevented | Possible | Possible | Good default balance |
| `REPEATABLE_READ` | Prevented | Prevented | Prevented in PG | Snapshot of rows for whole tx |
| `SERIALIZABLE` | Prevented | Prevented | Prevented | Strictest, slowest; may throw retryable serialization errors |

#### Key `@Transactional` Gotchas
- **Rollback rule**: By default, Spring rolls back only on unchecked exceptions (`RuntimeException` / `Error`). Use `rollbackFor = Exception.class` if you need rollback on checked exceptions.
- **Self-invocation**: Calling `this.otherTransactionalMethod()` inside the same class **bypasses the Spring proxy**, so `@Transactional` on the inner method is ignored! Move it to another Spring bean if separate propagation (like `REQUIRES_NEW`) is required.
- **Read-only reads**: `@Transactional(readOnly = true)` (used in `getAllStudents()`, `getStudentById()`, `getDeletedStudents()`) skips dirty-checking overhead.
