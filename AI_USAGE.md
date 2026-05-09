# AI Usage Documentation

This document outlines how AI tools were used throughout the development of this assignment, the issues encountered, and how they were resolved.

**Tools used:**

| Tool | How accessed | Primary use |
|---|---|---|
| **ChatGPT** | Web (chat.openai.com) | Requirements analysis, boilerplate generation, config formatting |
| **Claude** | Web (claude.ai) | Code review, test generation, commit messages, documentation |
| **GitHub Copilot (Codex)** | IntelliJ IDEA plugin | Inline code completion, import suggestions, method stubs |

---

## 1. Project Bootstrapping

**What I did:** Used [https://start.spring.io/](https://start.spring.io/) to initialize the project rather than asking AI to generate it directly.

**Why:** AI does not always have up-to-date knowledge of the latest stable dependency versions and can scaffold projects with outdated or deprecated configurations. Using Spring Initializr directly guaranteed the latest stable versions.

**Settings chosen:**

| Field | Value |
|---|---|
| Project | Maven |
| Language | Java |
| Spring Boot | 4.0.6 (latest stable) |
| Group | `com.utkarsh` |
| Artifact | `order-processing-system` |
| Packaging | Jar |
| Java | 25 |

**Dependencies selected manually:**

- Spring Web
- Spring Data JPA
- PostgreSQL Driver
- Validation
- Lombok
- SpringDoc OpenAPI (Swagger)

---

## 2. Entities and Boilerplate

**What AI was used for:** Fed the generated `pom.xml` and project requirements to **ChatGPT** and asked it to produce entity classes, DTOs, repository interfaces, service layer, and controller boilerplate. **Codex** (IntelliJ plugin) was used for inline completion while reviewing and adjusting the generated code.

**What I reviewed and kept:** Entity structure (`Order`, `OrderItem`, `OrderStatus`), DTO classes, `ApiResponse` wrapper, `GlobalExceptionHandler`, and the basic controller skeleton.

**Tool used for repository:** Used **JPA Buddy** plugin in IntelliJ to generate the `OrderRepository` interface — more reliable than AI for JPA-specific boilerplate since it reads the actual entity metadata.

---

## 3. Service Logic — Status Transition Validation

**Issue:** **ChatGPT** generated the `updateOrderStatus` method but wrote no validation — it allowed any status to transition to any other status freely, which would allow invalid jumps like `CANCELLED → DELIVERED`.

**Fix:** I designed and implemented the transition validation logic myself:

```java
private static final Map<OrderStatus, Set<OrderStatus>> VALID_TRANSITIONS = Map.of(
        OrderStatus.PENDING,    Set.of(OrderStatus.PROCESSING, OrderStatus.CANCELLED),
        OrderStatus.PROCESSING, Set.of(OrderStatus.SHIPPED),
        OrderStatus.SHIPPED,    Set.of(OrderStatus.DELIVERED),
        OrderStatus.DELIVERED,  Set.of(),
        OrderStatus.CANCELLED,  Set.of()
);

private void validateTransition(OrderStatus from, OrderStatus to) {
    Set<OrderStatus> allowed = VALID_TRANSITIONS.getOrDefault(from, Set.of());
    if (!allowed.contains(to)) {
        log.error("Invalid status transition from={} to={}", from, to);
        throw new InvalidOrderStateException(from, to);
    }
}
```

This enforces forward-only progression and throws a typed exception that the `GlobalExceptionHandler` maps to a `409 Conflict`.

---

## 4. Import and Dependency Confusion

**Issue:** Both **ChatGPT** and **Codex** frequently produced incorrect or outdated imports and dependency versions, particularly around the Spring Boot 4.x / Spring Framework 7.x ecosystem where package names changed significantly.

**Examples fixed:**

| AI-generated (wrong) | Correct |
|---|---|
| `com.fasterxml.jackson.databind.ObjectMapper` | `tools.jackson.databind.ObjectMapper` |
| `spring-boot-starter-data-jpa-test` (non-existent artifact) | `spring-boot-starter-test` |
| `spring-boot-starter-webmvc-test` (non-existent artifact) | `spring-boot-starter-test` |
| `spring-boot-starter-validation-test` (non-existent artifact) | `spring-boot-starter-test` |

**Approach:** After any AI-generated code block (from ChatGPT or Codex), I verified imports against the actual resolved dependencies in IntelliJ before committing.

---

## 5. Scheduler — Incorrect Exception Handling

**Issue:** **ChatGPT** placed the `try-catch` block around only the log statement, leaving the actual service call unprotected. This meant any DB failure during the scheduled job would propagate as an uncaught exception silently.

**AI-generated (wrong):**
```java
public void processPendingOrders() {
    int updatedOrders = orderService.processPendingOrders(); // outside try
    try {
        if (updatedOrders > 0) { log.info(...); }
    } catch (Exception e) {
        log.error("Scheduler failed", e);
    }
}
```

**Fixed:**
```java
public void processPendingOrders() {
    try {
        int updatedOrders = orderService.processPendingOrders();
        if (updatedOrders > 0) {
            log.info("Processed {} pending orders to PROCESSING", updatedOrders);
        }
    } catch (Exception e) {
        log.error("Scheduler failed to process pending orders", e);
    }
}
```

---

## 6. Performance — Bulk Update vs. saveAll Loop

**Issue:** **ChatGPT** generated `processPendingOrders` by loading all PENDING orders into memory and calling `saveAll`, resulting in N individual UPDATE statements.

**Fix:** Replaced with a single bulk JPQL update:

```java
@Modifying
@Query("UPDATE Order o SET o.status = :newStatus WHERE o.status = :currentStatus")
int bulkUpdateStatus(@Param("currentStatus") OrderStatus currentStatus,
                     @Param("newStatus") OrderStatus newStatus);
```

This executes one query regardless of how many orders are pending.

---

## 7. Tests — Wrong Package and Broken Class Loading

**Issue:** **Claude** generated `OrderControllerTest` and placed it in the wrong package (`service/`) instead of `controller/`. This caused a `ClassNotFoundException` at test discovery time — IntelliJ could not load the test class because the compiled `.class` file was not on the expected classpath location.

**Error observed:**
```
Caused by: java.lang.ClassNotFoundException:
    com.utkarsh.order_processing_system.OrderControllerTest
```

**Fix:** Moved the file to the correct location:
```
src/test/java/com/utkarsh/order_processing_system/controller/OrderControllerTest.java
```

---

## 8. Dockerfile and Docker Compose — Codex AI Agent

**What AI was used for:** Used the **Codex plugin AI Agent** inside IntelliJ to generate both the `Dockerfile` and `docker-compose.yml` from scratch. The agent autonomously created both files based on the project structure.

**Issue 1 — Dockerfile: wrong JRE version**

The agent generated the runtime stage using a different Java version than the project:

```dockerfile
# Generated (wrong)
FROM eclipse-temurin:21-jre

# Fixed — matched actual project Java version
FROM eclipse-temurin:25-jre
```

Since the project builds with Java 25, running the jar on a Java 21 JRE would cause startup failures. I caught this by cross-checking against the `pom.xml` `<java.version>` property.

**Issue 2 — docker-compose.yml: missing network configuration**

The agent generated the `postgres` and `app` services but did not define a shared network. On first `docker compose up`, the app container could not reach the database container because they were on separate default bridge networks.

**Generated (wrong):** No `networks` block — services used Docker's default isolated bridge.

**Fixed:** Added an explicit named network and attached both services to it:

```yaml
services:
  postgres:
    ...
    networks:
      - utk-order-service

  app:
    ...
    networks:
      - utk-order-service

networks:
  utk-order-service:
    driver: bridge
```

This ensured both containers could resolve each other by service name (`postgres`) and communicate correctly.

---

## 9. Configuration Files

**What AI was used for:** **ChatGPT** was used to format and structure the `application.yml` files across profiles (`dev`, `local`, `prod`) and add inline section comments for readability.

**What I verified:** That profile-specific settings (datasource URLs, DDL auto, SQL init mode) were correct and consistent with the actual runtime environments.

---

## 10. Commit Messages

**What AI was used for:** **Claude** was used to generate conventional commit messages after each logical change.

**What I verified:** Each message was reviewed against the actual diff before committing to ensure it accurately described the change. No message was used verbatim without review.

---

## Summary

| Area | Tool Used | AI Contribution | Manual Fix Required |
|---|---|---|
| Project setup | ChatGPT | Suggested dependencies | Used Spring Initializr directly |
| Entities & DTOs | ChatGPT + Codex | Full generation | Reviewed and committed |
| Status transition logic | ChatGPT | No validation generated | Designed and implemented manually |
| Imports & dependencies | ChatGPT + Codex | Frequently incorrect | Fixed per area |
| Scheduler try-catch | ChatGPT | Wrong placement | Restructured manually |
| Bulk update query | ChatGPT | Used saveAll loop | Replaced with JPQL `@Modifying` query |
| Test package structure | Claude | Wrong package | Moved to correct location |
| Dockerfile & Docker Compose | Codex AI Agent | Generated both files | Fixed JRE version mismatch and missing network |
| Config files | ChatGPT | Formatting & comments | Verified correctness manually |
| Commit messages | Claude | Generated | Verified against diff before use |
