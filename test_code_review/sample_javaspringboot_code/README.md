# sample-user-api — Code Review Test Fixture

A small **Spring Boot 3 / Java 17** REST API for user accounts and login,
built as a deliberate test fixture for the **MultiAgent Code Review System**.

It looks like a plausible junior-developer service, but it contains a spread of
**intentionally planted issues** across security, correctness, and code quality
so the review agents (accuser, security, tests, defender, compiler) have real,
gradable findings to surface.

> ⚠️ **Do not deploy this.** It is insecure on purpose.

## Run it (optional)

```bash
mvn spring-boot:run
# POST /api/users/login        {"username": "...", "password": "..."}
# POST /api/users/register     User JSON
# GET  /api/users/search?q=... 
# GET  /api/users/{username}
```

## Project layout

```
src/main/java/com/example/userapi/
├── UserApiApplication.java       app entry point
├── controller/UserController.java REST endpoints
├── service/UserService.java       login / register / search logic
├── repository/UserRepository.java raw-JDBC data access
├── model/User.java                user record (incl. password field)
└── config/DatabaseConfig.java     DataSource bean
src/main/resources/
├── application.properties
└── schema.sql
src/test/java/com/example/userapi/UserServiceTest.java
```

## Planted issues (expected findings)

These are the issues the review system *should* catch. Kept here so a run can be
scored against a known answer key.

### Security
1. **SQL injection** — `UserRepository` builds every query by string
   concatenation (`findByUsername`, `search`, `save`); user input flows straight
   into a `Statement`.
2. **Hardcoded credentials** — `UserService.ADMIN_USER` / `ADMIN_PASSWORD`
   (`admin` / `admin123`) provide a backdoor login.
3. **Plaintext passwords** — passwords are stored and compared without hashing
   (`register`, `login`).
4. **Sensitive data in logs** — `UserService.login` logs the raw password.
5. **Sensitive data exposure** — endpoints return the full `User` object,
   including the password, to clients.
6. **Hardcoded DB secret** — `DatabaseConfig` and `application.properties` both
   embed the datasource password (`S3cr3tDbP@ss`).
7. **Unsafe config** — H2 console enabled with `web-allow-others=true`, and
   `server.error.include-stacktrace=always` leaks internals to clients.

### Correctness / reliability
8. **Resource leaks** — JDBC `Connection`/`Statement`/`ResultSet` are never
   closed (no try-with-resources).
9. **Swallowed exceptions** — `catch (Exception e) { e.printStackTrace(); }`
   hides failures and returns `null`/empty results.
10. **Missing null/empty validation** — `UserController.login` and
    `UserService.login` dereference request fields with no checks (NPE risk).

### Code quality / testing
11. **No input validation** on `register` (no `@Valid`, no constraints).
12. **Weak test coverage** — `UserServiceTest` only covers the hardcoded-admin
    happy path; repository-backed and failure branches are untested.
