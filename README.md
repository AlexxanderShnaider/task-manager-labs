# Task Manager

A Spring Boot task management application developed as part of a series of laboratory assignments. The project covers CRUD operations, Spring Security, database migrations, and unit testing.

## Laboratory Assignments

| Lab | Topic                                                                      | Version                                                                       |
| --- | -------------------------------------------------------------------------- | ----------------------------------------------------------------------------- |
| 1   | Spring Security, CRUD, OIDC and JWT                                        | [lab-01](https://github.com/AlexxanderShnaider/task-manager-labs/tree/lab-01) |
| 2   | Unit Testing, Mockito and JaCoCo                                           | [lab-02](https://github.com/AlexxanderShnaider/task-manager-labs/tree/lab-02) |
| 3   | Custom Annotations and Spring MVC Extensions                               | [lab-03](https://github.com/AlexxanderShnaider/task-manager-labs/tree/lab-03) |
| 4   | Aspect-Oriented Programming (AOP)                                          | [lab-04](https://github.com/AlexxanderShnaider/task-manager-labs/tree/lab-04) |
| 5   | Asynchronous Processing                                                    | [lab-05](https://github.com/AlexxanderShnaider/task-manager-labs/tree/lab-05) |
| 6   | Quartz Scheduler                                                           | [lab-06](https://github.com/AlexxanderShnaider/task-manager-labs/tree/lab-06) |
| 7   | Multi-module Maven and Microservices                                       | [lab-07](https://github.com/AlexxanderShnaider/task-manager-labs/tree/lab-07) |
| 8   | Message Brokers — RabbitMQ                                                 | [lab-08](https://github.com/AlexxanderShnaider/task-manager-labs/tree/lab-08) |
| 9   | Interservice Communication — HTTP and gRPC                                 | [lab-09](https://github.com/AlexxanderShnaider/task-manager-labs/tree/lab-09) |
| 10  | Resilience — Retry, Circuit Breaker, Idempotency-Key, ShedLock             | [lab-10](https://github.com/AlexxanderShnaider/task-manager-labs/tree/lab-10) |
| 11  | Auditing — Spring Data Auditing, Hibernate Envers, Spring Batch CSV Import | [lab-11](https://github.com/AlexxanderShnaider/task-manager-labs/tree/lab-11) |
| 12  | Reporting — FreeMarker, OpenHTMLtoPDF, CSV Export                          | [lab-12](https://github.com/AlexxanderShnaider/task-manager-labs/tree/lab-12) |

Each Git tag represents the project state after completing the corresponding laboratory assignment.

## Technologies

- Java 17, Spring Boot 3.3
- Spring Web, Spring Data JPA, Hibernate
- Spring Security, OAuth2, OpenID Connect, JWT
- PostgreSQL, Liquibase
- Keycloak
- Lombok
- JUnit 5, Mockito, JaCoCo
- Thymeleaf, HTML, CSS, JavaScript
- Maven, Docker Compose

MapStruct was used for entity-to-DTO mapping in Lab 1. The current version uses a manual `TaskMapper` implementation.

## Features

- Create, retrieve, update, and delete tasks.
- Store tasks in PostgreSQL.
- Manage database schema changes with Liquibase.
- Convert between entities and DTOs.
- Authenticate users through Keycloak using OpenID Connect.
- Support JWT bearer token authentication for REST API requests.
- Restrict operations based on user roles.
- Test application components using JUnit 5 and Mockito.

## Running the Application

### Requirements

- JDK 17
- Maven
- Docker

### 1. Start PostgreSQL and Keycloak

From the project root, run:

```bash
docker compose up -d
```

The provided configuration uses:

| Service     | Address                 |
| ----------- | ----------------------- |
| PostgreSQL  | `localhost:5432`        |
| Database    | `app_db`                |
| Keycloak    | `http://localhost:8081` |
| Spring Boot | `http://localhost:8080` |

### 2. Configure Keycloak

Keycloak requires manual configuration before the first application launch.

Open the [Keycloak Admin Console](http://localhost:8081/admin) and create the following configuration:

| Setting               | Value                                              |
| --------------------- | -------------------------------------------------- |
| Realm                 | `demo-realm`                                       |
| Client ID             | `spring-client`                                    |
| Client type           | OpenID Connect                                     |
| Client authentication | Enabled                                            |
| Standard flow         | Enabled                                            |
| Valid redirect URI    | `http://localhost:8080/login/oauth2/code/keycloak` |
| Realm roles           | `ROLE_ADMIN`, `ROLE_USER`                          |

Create two test users:

- An administrator with the `ROLE_ADMIN` role.
- A regular user with the `ROLE_USER` role.

Configure the client so that the assigned roles are included in the token claims.

The client secret can be found under **Clients → spring-client → Credentials**.

For the prepared HTTP token requests, enable **Direct access grants** in the client settings.

### 3. Start Spring Boot

Set the Keycloak client secret:

```bash
export KEYCLOAK_CLIENT_SECRET="your-client-secret"
```

Make sure that the PostgreSQL credentials in `application.yml` match those configured in `docker-compose.yml`.

Start the application:

```bash
mvn -pl task-service spring-boot:run
```

Open [http://localhost:8080](http://localhost:8080).

---

## Lab 1 — Spring Security

The first laboratory assignment establishes the basic application architecture and implements authentication and authorization.

### Application Structure

The application follows a layered Spring Boot architecture:

- **Entity** — represents tasks stored in PostgreSQL.
- **Repository** — provides database operations through Spring Data JPA.
- **Service** — implements task operations and business logic.
- **DTO** — transfers task data between application layers.
- **Mapper** — converts entities to DTOs and vice versa.
- **REST Controller** — exposes CRUD endpoints.
- **UI Controller** — serves the main application page.
- **SecurityConfig** — configures authentication and access rules.

Liquibase manages the database schema using versioned migrations.

### REST API

| Method | Endpoint          | Access | Success Status |
| ------ | ----------------- | ------ | -------------- |
| GET    | `/api/tasks`      | Public | 200            |
| GET    | `/api/tasks/{id}` | Public | 200            |
| POST   | `/api/tasks`      | ADMIN  | 201            |
| PUT    | `/api/tasks/{id}` | ADMIN  | 200            |
| DELETE | `/api/tasks/{id}` | ADMIN  | 204            |

### Authentication and Authorization

Two authentication mechanisms are supported.

**OIDC authentication**

Users can sign in through the web interface. Spring Security redirects them to Keycloak and establishes an authenticated session after successful login.

**JWT authentication**

REST API clients can authenticate using an access token issued by Keycloak:

```http
Authorization: Bearer <access-token>
```

Access restrictions are implemented at two levels:

- `SecurityFilterChain` restricts POST and DELETE requests to administrators.
- `@PreAuthorize("hasRole('ADMIN')")` protects the update operation in `TaskService`.

The custom OIDC user service and JWT authentication converter extract Keycloak roles and map them to Spring Security authorities.

### API Testing

Prepared HTTP requests are available in [requests/lab-01.http](requests/lab-01.http).

The collection includes:

- Obtaining access tokens for administrator and regular users.
- Retrieving all tasks and individual tasks.
- Creating, updating, and deleting tasks.
- Checking unauthorized access (401).
- Checking insufficient permissions (403).
- Verifying administrator access through JWT.

Access tokens and client credentials must be supplied locally and should not be committed to the repository.

### Screenshots

| Evidence                              | Screenshot                          |
| ------------------------------------- | ----------------------------------- |
| Task Manager interface                | [1.png](screenshots/lab-01/1.png)   |
| Task records in PostgreSQL            | [2.png](screenshots/lab-01/2.png)   |
| Liquibase migration history           | [3.png](screenshots/lab-01/3.png)   |
| Keycloak login page                   | [4.png](screenshots/lab-01/4.png)   |
| Unauthorized request (401)            | [5.png](screenshots/lab-01/5.png)   |
| Forbidden request (403)               | [6.png](screenshots/lab-01/6.png)   |
| Keycloak realm roles                  | [8.png](screenshots/lab-01/8.png)   |
| Authorized JWT request (201 Created)  | [10.png](screenshots/lab-01/10.png) |
| Method-level authorization (PUT, 403) | [12.png](screenshots/lab-01/12.png) |

---

## Lab 2 — Unit Testing

The second laboratory assignment introduces unit testing for the existing Task Manager application.

The tests verify task operations, controller responses, entity-to-DTO mapping, and the conversion of Keycloak roles into Spring Security authorities.

### Testing Tools

- **JUnit 5** — test execution and assertions.
- **Mockito** — mocking dependencies and verifying interactions.
- **JaCoCo** — measuring code coverage.
- **Maven Surefire** — executing tests and collecting results.

### Test Cases

| Test Class               |  Tests | Description                                                                 |
| ------------------------ | -----: | --------------------------------------------------------------------------- |
| `TaskServiceTest`        |      8 | CRUD operations, exceptions, repository interactions and argument capturing |
| `TaskRestControllerTest` |      5 | Controller responses and HTTP status codes                                  |
| `TaskMapperTest`         |      3 | Entity/DTO mapping and null handling                                        |
| `SecurityConfigTest`     |      5 | JWT and OIDC authority mapping                                              |
| `UIControllerTest`       |      1 | Main page view resolution                                                   |
| **Total**                | **22** |                                                                             |

All tests are unit tests and do not require a running PostgreSQL database, Keycloak server, or Spring application context.

Mockito is used to isolate components and control their dependencies.

### Running the Tests

Run all tests and generate the coverage report:

```bash
mvn clean verify
```

The JaCoCo HTML report is generated at:

```text
target/site/jacoco/index.html
```

On macOS, open it using:

```bash
open target/site/jacoco/index.html
```

The generated `target/` directory is excluded from version control.

### Test Results

All 22 tests passed after restoring the correct application logic.

| Metric                           | Result |
| -------------------------------- | ------ |
| Total tests                      | 22     |
| Passed                           | 22     |
| Failures                         | 0      |
| Errors                           | 0      |
| Skipped                          | 0      |
| Instruction coverage             | 69%    |
| Branch coverage                  | 75%    |
| TaskService instruction coverage | 100%   |

The overall instruction coverage exceeds the required minimum of 60%.

### Defect Detection

To demonstrate the effectiveness of unit testing, a temporary defect was introduced into `TaskService.updateTask()`.

The original implementation:

```java
existingTask.setCompleted(taskDto.isCompleted());
```

was temporarily replaced with:

```java
existingTask.setCompleted(false);
```

The test `updateTask_existingTask_updatesFieldsAndSaves` failed because the expected completion state was `true`, while the actual value was `false`.

The original implementation was restored, and the complete test suite passed successfully.

The final source code does not contain the introduced defect.

### Screenshots

| Evidence                               | Screenshot                        |
| -------------------------------------- | --------------------------------- |
| Failed test after introducing a defect | [1.png](screenshots/lab-02/1.png) |
| All 22 tests passed                    | [2.png](screenshots/lab-02/2.png) |
| TaskService coverage (100%)            | [3.png](screenshots/lab-02/3.png) |
| Overall JaCoCo coverage (69%)          | [4.png](screenshots/lab-02/4.png) |

---

---

## Lab 3 — Custom Annotations

The third laboratory assignment demonstrates three different mechanisms for creating and processing custom annotations in a Spring Boot application.

### Implemented Annotations

| Annotation            | Mechanism                  | Purpose                                                                             |
| --------------------- | -------------------------- | ----------------------------------------------------------------------------------- |
| `@ValidTaskDetails`   | Bean Validation Constraint | Validates the relationship between task title and description                       |
| `@CreateTaskEndpoint` | Composed Annotation        | Combines POST request mapping and HTTP 201 Created status                           |
| `@CurrentUsername`    | MVC Argument Resolver      | Automatically injects the current user's principal name into a controller parameter |

### 1. Bean Validation — `@ValidTaskDetails`

A class-level constraint was added to `TaskDto`.

The corresponding `TaskDetailsValidator` checks that a task description does not simply repeat its title, ignoring leading/trailing whitespace and letter case.

The validation mechanism is integrated into POST and PUT requests using `@Valid`.

**Expected behavior:**

- Valid task details are accepted.
- An empty description is allowed.
- Matching title and description produce a validation error.
- Invalid requests return HTTP 400 Bad Request.

### 2. Composed Annotation — `@CreateTaskEndpoint`

The custom annotation combines two Spring MVC annotations:

- `@RequestMapping(method = RequestMethod.POST)`
- `@ResponseStatus(HttpStatus.CREATED)`

It is applied to `TaskRestController.createTask()`.

This demonstrates how a single custom annotation can provide the same routing and response status behavior as the original annotations.

A MockMvc test verifies that POST `/api/tasks` is correctly mapped and returns HTTP 201 Created.

### 3. MVC Argument Resolver — `@CurrentUsername`

A custom argument resolution mechanism was implemented using `HandlerMethodArgumentResolver`.

The implementation consists of:

- `@CurrentUsername` — identifies controller parameters requiring automatic resolution.
- `CurrentUsernameResolver` — checks supported parameters and extracts the current principal name.
- `WebConfig` — registers the resolver with Spring MVC.

The following endpoint demonstrates the mechanism:

```http
GET /api/tasks/whoami
```

Example response:

```json
{
  "username": "9be3e6f7-b87c-4f9c-9036-9d6289dad4e1"
}
```

For JWT authentication, the principal name may be the Keycloak user ID (the `sub` claim), rather than the human-readable username.

If no principal is available, the resolver returns `"anonymous"`.

### Testing

JUnit 5, Mockito, Jakarta Validation, and Spring MockMvc are used to verify the three annotation mechanisms.

| Test Class                    |  Tests | Description                                                       |
| ----------------------------- | -----: | ----------------------------------------------------------------- |
| `TaskDetailsValidatorTest`    |      2 | Valid and invalid DTO validation                                  |
| `CurrentUsernameResolverTest` |      3 | Parameter recognition and principal resolution                    |
| `TaskAnnotationsMvcTest`      |      3 | HTTP routing, response status, validation, and argument injection |
| **New tests**                 |  **8** |                                                                   |
| **Total tests (Labs 1–3)**    | **30** |                                                                   |

The tests cover all eight acceptance criteria:

- AC1–AC3: Bean Validation constraint behavior.
- AC4–AC5: Composed annotation routing and response status.
- AC6–AC7: Argument resolver parameter support and value extraction.
- AC8: Resolved argument usage in a controller response.

Run the complete test suite:

```bash
mvn clean verify
```

The tests do not require a running PostgreSQL database or Keycloak server.

### Screenshots

| Evidence                               | Screenshot                        |
| -------------------------------------- | --------------------------------- |
| Successful Maven test execution        | [1.png](screenshots/lab-03/1.png) |
| Invalid task details (400 Bad Request) | [2.png](screenshots/lab-03/2.png) |
| Task creation (201 Created)            | [3.png](screenshots/lab-03/3.png) |
| Current user resolution (200 OK)       | [4.png](screenshots/lab-03/4.png) |

---

## Lab 4 — Aspect-Oriented Programming (AOP)

The fourth laboratory assignment introduces Spring AOP and demonstrates how custom annotations and aspects can implement cross-cutting functionality without modifying the main business logic.

### Implemented Aspects

Three custom annotations and their corresponding aspects were implemented.

| Annotation               | Aspect             | Functionality                                         | Advice    |
| ------------------------ | ------------------ | ----------------------------------------------------- | --------- |
| `@TaskAudit`             | `TaskAuditAspect`  | Records successful task operations                    | `@Around` |
| `@MeasureTaskDuration`   | `TaskTimingAspect` | Measures execution time and counts method invocations | `@Around` |
| `@RequirePositiveTaskId` | `TaskIdAspect`     | Rejects invalid task IDs before method execution      | `@Before` |

All three aspects use annotation-based pointcuts and are applied to existing Task Manager service methods.

### 1. Task Auditing

The `@TaskAudit` annotation identifies operations that should be recorded in the audit history.

It is applied to task creation, updating, and deletion.

`TaskAuditAspect` intercepts the method call, executes the original operation, obtains the task ID, and records the operation through `TaskAuditTrail`.

The annotation value determines the action type: `CREATED`, `UPDATED`, or `DELETED`.

Audit records contain the action, task ID, and timestamp. They are stored in memory and written to the application log.

Audit history can be retrieved by an administrator:

```http
GET /api/tasks/aop/audit
```

### 2. Execution Time Measurement

The `@MeasureTaskDuration` annotation enables execution time measurement for selected service methods.

`TaskTimingAspect` uses `@Around` advice to:

- Record the start time using `System.nanoTime()`.
- Execute the intercepted method through `ProceedingJoinPoint.proceed()`.
- Calculate the execution duration.
- Save the duration and invocation count in `TaskTimingMetrics`.

The `finally` block ensures that execution time is recorded even if the intercepted method throws an exception.

### 3. Task ID Validation

The `@RequirePositiveTaskId` annotation is applied to service methods that receive a task ID.

`TaskIdAspect` uses `@Before` advice to validate the first method argument.

If the ID is zero, negative, missing, or not a `Long`, an `IllegalArgumentException` is thrown before the original method executes.

`TaskInputExceptionHandler` converts this exception into HTTP 400 Bad Request.

Example:

```http
GET /api/tasks/0
```

### 4. Self-Invocation Demonstration

A separate `TaskAopDemoService` demonstrates the self-invocation limitation of Spring AOP.

The same annotated method, `measuredStep()`, is called in two ways:

**External invocation:**

```http
GET /api/tasks/aop/external
```

The call passes through the Spring AOP proxy, so the timing aspect executes.

Expected result:

```json
{
  "call": "external",
  "result": "Task operation executed",
  "aspectTriggered": true,
  "countBefore": 0,
  "countAfter": 1
}
```

**Internal invocation:**

```http
GET /api/tasks/aop/internal
```

The service calls `this.measuredStep()` from another method of the same class.

This invocation bypasses the AOP proxy, so the timing aspect does not execute.

Example result after the external request:

```json
{
  "call": "internal",
  "result": "Task operation executed",
  "aspectTriggered": false,
  "countBefore": 1,
  "countAfter": 1
}
```

The counter values depend on previous requests. The important distinction is whether the aspect was triggered.

This behavior is intentional and demonstrates the proxy-based nature of Spring AOP.

### Testing

JUnit 5, Mockito, and Spring Test are used to verify aspect behavior.

| Test Class                 |  Tests | Description                                        |
| -------------------------- | -----: | -------------------------------------------------- |
| `TaskAuditAspectTest`      |      2 | Successful auditing and handling failed operations |
| `TaskTimingAspectTest`     |      2 | Execution measurement and exception handling       |
| `TaskIdAspectTest`         |      2 | Acceptance and rejection of task IDs               |
| `AopSelfInvocationTest`    |      2 | External invocation and self-invocation behavior   |
| **New tests**              |  **8** |                                                    |
| **Total tests (Labs 1–4)** | **38** |                                                    |

The advice logic is tested directly using mocked `ProceedingJoinPoint` or `JoinPoint` objects without starting the full Spring application.

A separate test uses a minimal Spring AOP context to demonstrate the difference between external method calls and self-invocation.

Run all tests:

```bash
mvn clean verify
```

### Screenshots

| Evidence                                  | Screenshot                        |
| ----------------------------------------- | --------------------------------- |
| Successful Maven test execution           | [1.png](screenshots/lab-04/1.png) |
| External invocation triggers the aspect   | [2.png](screenshots/lab-04/2.png) |
| Self-invocation bypasses the aspect       | [3.png](screenshots/lab-04/3.png) |
| Invalid task ID returns HTTP 400          | [4.png](screenshots/lab-04/4.png) |
| Successful task creation                  | [5.png](screenshots/lab-04/5.png) |
| Audit history containing the created task | [6.png](screenshots/lab-04/6.png) |

---

## Lab 5 — Asynchronous Processing

The fifth laboratory assignment introduces asynchronous task execution in Spring Boot using `@Async`, `CompletableFuture`, and explicitly configured thread pools.

### Implemented Functionality

Three simulated slow operations were implemented in `TaskAsyncWorker`:

| Operation         | Method                  | Description                    |
| ----------------- | ----------------------- | ------------------------------ |
| Notification      | `sendNotification()`    | Fire-and-forget notification   |
| Report generation | `generateReport()`      | Asynchronous report generation |
| External status   | `checkExternalStatus()` | Simulated external API request |

Each operation simulates a delay to demonstrate asynchronous execution.

### 1. Custom Thread Pool

`AsyncConfig` enables asynchronous execution using `@EnableAsync`.

A custom `ThreadPoolTaskExecutor` is configured with:

- Core pool size: 2
- Maximum pool size: 4
- Queue capacity: 2
- Thread name prefix: `task-async-`

All `@Async` worker methods explicitly use this executor.

### 2. Fire-and-Forget

Notifications are executed asynchronously without waiting for completion.

Endpoint:

`POST /api/tasks/async/notify/{id}`

The request returns HTTP 202 Accepted while notification processing continues in a separate thread.

### 3. Parallel Execution

Two independent asynchronous operations are started:

- Report generation
- External status checking

Both return `CompletableFuture<String>`.

Their results are combined using `thenCombine()`.

Endpoint:

`GET /api/tasks/async/summary/{id}`

The operations can execute concurrently, reducing total processing time compared to sequential execution.

### 4. Error Handling

Asynchronous failures are handled using `exceptionally()`.

If an external operation fails, the application logs the error and returns a fallback result instead of failing the entire request.

Example:

`GET /api/tasks/async/summary/15?fail=true`

For fire-and-forget methods returning `void`, errors are logged using `AsyncUncaughtExceptionHandler`.

Example:

`POST /api/tasks/async/notify/15?fail=true`

### 5. Timeout Handling

`CompletableFuture.orTimeout()` limits waiting time to 2 seconds.

A simulated slow external operation takes 4 seconds.

Endpoint:

`GET /api/tasks/async/summary/15?slow=true`

After the timeout, the application returns a fallback value.

The timeout limits waiting for the result but does not necessarily cancel the underlying running task.

### 6. Executor Overload

A separate executor demonstrates controlled resource exhaustion.

Configuration:

- Core pool size: 1
- Maximum pool size: 1
- Queue capacity: 1

Submitting three slow tasks causes the third task to be rejected.

Endpoint:

`POST /api/tasks/async/overload`

`TaskRejectedException` is handled by `AsyncTaskExceptionHandler`, returning HTTP 503 Service Unavailable with a clear error message.

### Testing

JUnit 5, Mockito, and Spring Test are used to verify asynchronous behavior.

| Test Class              | Tests | Description                                                  |
| ----------------------- | ----: | ------------------------------------------------------------ |
| `TaskAsyncServiceTest`  |     4 | Dispatch, result combination, error fallback, timeout        |
| `AsyncExecutionTest`    |     2 | Concurrent execution, thread prefix, non-blocking invocation |
| `TaskAsyncOverloadTest` |     2 | Pool saturation and HTTP 503 handling                        |
| **New tests**           | **8** |                                                              |

The tests verify actual concurrent execution using `CountDownLatch`, without relying only on execution time measurements.

Run all tests:

`mvn clean verify`

### Screenshots

| Evidence                          | Screenshot                        |
| --------------------------------- | --------------------------------- |
| Successful Maven test execution   | [1.png](screenshots/lab-05/1.png) |
| Fire-and-forget notification      | [2.png](screenshots/lab-05/2.png) |
| Combined asynchronous results     | [3.png](screenshots/lab-05/3.png) |
| External service failure fallback | [4.png](screenshots/lab-05/4.png) |
| Timeout handling                  | [5.png](screenshots/lab-05/5.png) |
| Async void exception handling     | [6.png](screenshots/lab-05/6.png) |
| Executor overload and HTTP 503    | [7.png](screenshots/lab-05/7.png) |

---

## Lab 6 — Quartz Scheduler

The sixth laboratory assignment introduces persistent job scheduling using Quartz Scheduler, Spring Boot, PostgreSQL, and Liquibase.

The application automatically executes two maintenance operations: recording reminders for incomplete tasks and generating daily task statistics.

### Implemented Functionality

Two Quartz jobs and three Cron triggers were implemented.

| Job               | Trigger             | Schedule    | Description                                     |
| ----------------- | ------------------- | ----------- | ----------------------------------------------- |
| `TaskReminderJob` | `morning-reminders` | 09:00 daily | Records reminders for up to 10 incomplete tasks |
| `TaskReminderJob` | `evening-reminders` | 18:00 daily | Records reminders for up to 30 incomplete tasks |
| `TaskSummaryJob`  | `nightly-summary`   | 23:00 daily | Generates daily task statistics                 |

All schedules use the `Europe/Kyiv` time zone.

### 1. Quartz Configuration

`QuartzConfig` defines two `JobDetail` beans and three `Trigger` beans.

Each job has a unique name and group. Both reminder triggers reference the same `JobDetail`, demonstrating multiple schedules for a single job.

The jobs are connected to their triggers through `JobKey`.

Cron expressions define the execution schedule, and each trigger explicitly configures its time zone and misfire policy.

Missed Cron executions are skipped using `withMisfireHandlingInstructionDoNothing()`.

### 2. Job Parameters

`JobDataMap` is used to pass parameters to jobs.

`TaskReminderJob` defines default parameters:

- `limit = 20`
- `source = scheduled`

Individual triggers override these values:

- Morning: `limit = 10`, `source = morning`
- Evening: `limit = 30`, `source = evening`

The jobs read the merged parameters using `JobExecutionContext.getMergedJobDataMap()`.

Missing or invalid parameters cause an explicit exception.

### 3. Business Logic

Both Quartz jobs delegate business logic to `TaskScheduleService`.

**Task reminders**

The service queries incomplete tasks and records reminders in the `task_reminder_events` table.

Each task can have only one reminder record per day.

**Daily summary**

The service calculates the total and completed task counts and stores the result in `task_daily_summaries`.

Only one summary can be created per day.

The operations use `JdbcTemplate` and Spring transactions.

### 4. Idempotency and Error Handling

Database primary keys and PostgreSQL `ON CONFLICT DO NOTHING` prevent duplicate records.

Running the same operation multiple times for the same date does not create additional records.

Both jobs use `@DisallowConcurrentExecution` to prevent overlapping executions of the same `JobDetail`.

Execution errors are logged and wrapped in `JobExecutionException`.

The configured failure strategy does not request immediate retries. The next execution follows the existing schedule.

### 5. Persistent Scheduling

Quartz uses a JDBC JobStore backed by PostgreSQL.

Liquibase manages the creation of the Quartz `QRTZ_*` tables and the application-specific tables:

- `task_reminder_events`
- `task_daily_summaries`

Spring Boot is configured with:

- `spring.quartz.job-store-type: jdbc`
- `spring.quartz.jdbc.initialize-schema: never`
- `spring.quartz.overwrite-existing-jobs: false`

Scheduled jobs and triggers remain stored in PostgreSQL after the application restarts.

### 6. REST API for Manual Execution

Additional endpoints allow Quartz jobs to be triggered and inspected without waiting for their scheduled execution time.

| Method | Endpoint                                   | Description                             |
| ------ | ------------------------------------------ | --------------------------------------- |
| GET    | `/api/tasks/quartz/status`                 | Lists jobs, triggers, and record counts |
| POST   | `/api/tasks/quartz/run/reminders?limit=10` | Manually triggers the reminder job      |
| POST   | `/api/tasks/quartz/run/summary`            | Manually triggers the daily summary job |

POST requests require administrator authorization.

Manual execution is performed through `Scheduler.triggerJob()`.

HTTP 202 Accepted confirms that the execution request was submitted to Quartz. Actual execution results can be inspected through application logs and PostgreSQL.

### 7. Testing

JUnit 5, Mockito, Quartz, and Testcontainers are used to test the scheduling functionality.

| Test Class                    |  Tests | Purpose                                                                |
| ----------------------------- | -----: | ---------------------------------------------------------------------- |
| `QuartzConfigTest`            |      5 | Job identities, triggers, parameters, time zones, and misfire policies |
| `QuartzJobTest`               |      4 | Parameter validation, service delegation, and failure handling         |
| `QuartzNonConcurrentTest`     |      1 | Prevention of overlapping job executions                               |
| `TaskScheduleIntegrationTest` |      3 | PostgreSQL schema and idempotency                                      |
| **New tests**                 | **13** |                                                                        |

The integration tests use PostgreSQL in Testcontainers and require a working Docker environment.

Run the complete test suite:

```bash
mvn clean verify
```

The complete project contains 59 tests, including the 13 tests introduced in Lab 6.

### 8. Verification

The implementation was manually verified using Postman, DBeaver, and application logs.

The verification demonstrates:

- Registration of two jobs and three Cron triggers.
- Manual execution of both jobs.
- Reminder records stored in PostgreSQL.
- Prevention of duplicate reminder records.
- Daily summary creation and idempotency.
- Persistent Cron expressions and time zones in Quartz tables.
- Recovery of scheduled jobs after restarting Spring Boot.

### Screenshots

| Evidence                                      | Screenshot                        |
| --------------------------------------------- | --------------------------------- |
| Maven build and test results                  | [1.png](screenshots/lab-06/1.png) |
| Registered Quartz jobs and triggers           | [2.png](screenshots/lab-06/2.png) |
| Manual reminder job execution                 | [3.png](screenshots/lab-06/3.png) |
| Reminder records in PostgreSQL                | [4.png](screenshots/lab-06/4.png) |
| Reminder idempotency verification             | [5.png](screenshots/lab-06/5.png) |
| Manual summary job execution                  | [6.png](screenshots/lab-06/6.png) |
| Summary execution and duplicate prevention    | [7.png](screenshots/lab-06/7.png) |
| Persistent Quartz Cron triggers in PostgreSQL | [8.png](screenshots/lab-06/8.png) |
| Scheduler recovery after application restart  | [9.png](screenshots/lab-06/9.png) |

## Lab 7 — Multi-module Maven and Microservices

### Overview

The seventh laboratory assignment focuses on refactoring a monolithic Spring Boot application into two independently executable services within a single multi-module Maven project.

The main objective is to provide independent builds, configurations, tests, and deployment capabilities while preserving the existing business functionality.

### 1. Project Structure

The application is organized into two Maven modules:

| Module              | Responsibility                                                                 | Port |
| ------------------- | ------------------------------------------------------------------------------ | ---- |
| `task-service`      | Task CRUD, REST API, Spring Security, AOP, asynchronous operations, and web UI | 8080 |
| `scheduler-service` | Quartz scheduling, task reminders, daily summaries, and manual job execution   | 8082 |

Each module contains its own Spring Boot main class, `application.yml`, tests, `pom.xml`, and Dockerfile.

### 2. Parent and Child POM Files

The root `pom.xml` uses `packaging=pom` and declares both modules through the `<modules>` section.

It serves as the parent POM and manages dependencies shared by both services.

Each child POM:

- References the parent POM through `<parent>`.
- Declares module-specific dependencies.
- Configures the Spring Boot Maven Plugin.
- Produces its own executable JAR.

Both modules can be built independently or together using Maven Reactor.

### 3. Independent Spring Boot Applications

Each module has a separate `@SpringBootApplication` entry point and its own Spring Application Context.

The Task Service runs on port 8080, while the Scheduler Service runs on port 8082.

The services have independent lifecycles and can be started, stopped, and restarted separately.

Neither Maven module declares a dependency on the other.

### 4. Database and Liquibase

Both services connect independently to the existing PostgreSQL database.

Task Service manages the main `tasks` table.

Scheduler Service uses the task data and maintains its own scheduling tables, including `task_reminder_events`, `task_daily_summaries`, and Quartz `QRTZ_*` tables.

Liquibase migrations are separated between the modules.

For this laboratory, both services share the same PostgreSQL database. Database-level isolation and inter-service HTTP communication are outside the scope of this assignment.

### 5. Build and Testing

Build and verify all modules from the project root:

`mvn clean verify`

Verify each module independently:

- `mvn -pl task-service verify`
- `mvn -pl scheduler-service verify`

Check that neither module depends on the other:

- `mvn -pl task-service dependency:tree -Dincludes=com.example:scheduler-service`
- `mvn -pl scheduler-service dependency:tree -Dincludes=com.example:task-service`

The Maven Reactor build completes successfully for the parent project and both services.

### 6. Running the Services

Start PostgreSQL and Keycloak before running the applications.

**Task Service:**

`mvn -pl task-service spring-boot:run`

**Scheduler Service:**

`mvn -pl scheduler-service spring-boot:run`

Configure the required database and Keycloak environment variables before startup.

Available endpoints:

| Service           | Endpoint                                        | Description                    |
| ----------------- | ----------------------------------------------- | ------------------------------ |
| Task Service      | `http://localhost:8080/`                        | Task Manager web interface     |
| Scheduler Service | `http://localhost:8082/api/tasks/quartz/status` | Quartz jobs and trigger status |
| Scheduler Service | `POST /api/tasks/quartz/run/reminders?limit=10` | Manually trigger reminders     |
| Scheduler Service | `POST /api/tasks/quartz/run/summary`            | Manually trigger daily summary |

Manual Quartz execution requires an administrator Bearer token.

### 7. Docker Support

Each service has a separate Dockerfile based on Java 17.

After packaging the modules, build their Docker images using:

- `docker build -t task-service:lab07 ./task-service`
- `docker build -t scheduler-service:lab07 ./scheduler-service`

Both Docker images were successfully built.

The applications were tested running directly on macOS, while PostgreSQL and Keycloak were provided through Docker. Running the application services inside Docker containers remains optional for this assignment.

### 8. Verification Screenshots

| #   | Evidence                                             | Screenshot                        |
| --- | ---------------------------------------------------- | --------------------------------- |
| 1   | Multi-module project structure                       | [1.png](screenshots/lab-07/1.png) |
| 2   | Root POM configuration and modules                   | [2.png](screenshots/lab-07/2.png) |
| 3   | Child POM inheritance and dependencies               | [3.png](screenshots/lab-07/3.png) |
| 4   | Successful Maven Reactor build                       | [4.png](screenshots/lab-07/4.png) |
| 5   | Dependency independence verification                 | [5.png](screenshots/lab-07/5.png) |
| 6   | Separate main classes and application configurations | [6.png](screenshots/lab-07/6.png) |
| 7   | Both Spring Boot services running independently      | [7.png](screenshots/lab-07/7.png) |
| 8   | Successfully built Docker images                     | [8.png](screenshots/lab-07/8.png) |

### Result

The original Task Manager was successfully divided into two independently executable Spring Boot services.

The project supports a unified Maven build, independent service execution, separate configurations, persistent Quartz scheduling, and individual Docker image creation.

---

## Lab 8 — Message Brokers (RabbitMQ)

### Overview

The eighth laboratory assignment introduces asynchronous communication between two independent Spring Boot services using RabbitMQ and Spring AMQP.

The Task Service publishes business events, while the Scheduler Service receives and processes them without direct HTTP communication.

The implementation includes transactional event storage, reliable message delivery, duplicate prevention, and error handling.

### 1. Architecture and Business Events

The system supports three business events:

| Event          | Trigger           | Consumer Action          |
| -------------- | ----------------- | ------------------------ |
| `TASK_CREATED` | A task is created | Save the processed event |
| `TASK_UPDATED` | A task is updated | Save the processed event |
| `TASK_DELETED` | A task is deleted | Save the processed event |

**Task Service (Producer)** records events in PostgreSQL and publishes them to RabbitMQ.

**Scheduler Service (Consumer)** receives events and stores processing results in the `task_event_receipts` table.

Both services remain independent Maven modules.

### 2. RabbitMQ Configuration

RabbitMQ is configured in `docker-compose.yml` using the `rabbitmq:4-management` image.

- AMQP port: `5672`
- Management UI: `http://localhost:15672`
- Development username: `taskapp`
- Development password: `taskapp`

The messaging topology includes:

| Component            | Name                     |
| -------------------- | ------------------------ |
| Topic Exchange       | `task.events.exchange`   |
| Main Queue           | `task.events.queue`      |
| Routing Pattern      | `tasks.#`                |
| Dead Letter Exchange | `task.events.dlx`        |
| Dead Letter Queue    | `task.events.dead.queue` |

Spring AMQP automatically declares the exchanges, queues, and bindings through `TaskMessagingConfig`.

RabbitMQ connection settings are configurable using environment variables, including `RABBITMQ_HOST`.

For local execution, the default hostname is `localhost`. Application containers connected to the Docker Compose network use `rabbitmq`.

### 3. Transactional Outbox

Task Service implements the Transactional Outbox pattern.

When a task is created, updated, or deleted, the corresponding event is stored in the `task_event_outbox` table within the same PostgreSQL transaction as the business operation.

If the transaction rolls back, the event record is also rolled back.

`TaskOutboxPublisher` periodically retrieves unpublished events and sends them to RabbitMQ using `RabbitTemplate`.

Publisher confirmations are checked before marking events as published.

This mechanism allows Task Service to continue processing business operations even when RabbitMQ is temporarily unavailable.

### 4. Event Consumption and Idempotency

Scheduler Service uses `TaskEventConsumer` with `@RabbitListener` to receive messages from `task.events.queue`.

Received messages are passed to `TaskEventProcessor`, which validates the event and records its result in PostgreSQL.

Each event has a unique UUID.

The `task_event_receipts` table uses `event_id` as its primary key, and `ON CONFLICT DO NOTHING` prevents duplicate records when the same event is delivered multiple times.

Successfully processed messages are acknowledged to RabbitMQ.

Messages rejected because of processing errors can be redirected to the configured Dead Letter Queue.

### 5. REST API

Processed events can be inspected through Scheduler Service:

`GET http://localhost:8082/api/tasks/events`

The endpoint returns recent processed events, including:

- Event ID
- Event type
- Task ID
- Task title
- Processing timestamp

Task creation, updating, and deletion are performed through the existing Task Service REST API on port `8080`.

### 6. Running the Application

Start RabbitMQ:

`docker compose up -d rabbitmq`

Start Task Service:

`mvn -pl task-service spring-boot:run`

Start Scheduler Service:

`mvn -pl scheduler-service spring-boot:run`

PostgreSQL and Keycloak must also be available, with the required environment variables configured.

Build and test the complete project:

`mvn clean verify`

### 7. Testing and Verification

Four additional tests were implemented:

| Test Class               | Tests | Purpose                                         |
| ------------------------ | ----: | ----------------------------------------------- |
| `TaskOutboxRollbackTest` |     2 | PostgreSQL commit and rollback behavior         |
| `TaskEventProcessorTest` |     2 | Duplicate processing and invalid event handling |
| **Total**                | **4** |                                                 |

Both test classes completed successfully without failures or skipped tests.

Manual verification demonstrated:

1. Successful publication and processing of `TASK_CREATED`, `TASK_UPDATED`, and `TASK_DELETED`.
2. Prevention of event publication after transaction rollback.
3. Communication through RabbitMQ without direct HTTP calls between services.
4. Successful business operations while Scheduler Service was stopped.
5. Storage of two pending messages in RabbitMQ and their processing after Scheduler Service restarted.
6. Duplicate prevention and configuration through environment variables.

### 8. Verification Screenshots

| #   | Evidence                                           | Screenshot                          |
| --- | -------------------------------------------------- | ----------------------------------- |
| 1   | Successful Maven Reactor build                     | [1.png](screenshots/lab-08/1.png)   |
| 2   | RabbitMQ queues and broker status                  | [2.png](screenshots/lab-08/2.png)   |
| 3   | Task creation through Task Service                 | [3.png](screenshots/lab-08/3.png)   |
| 4   | Three event types received by Scheduler Service    | [4.png](screenshots/lab-08/4.png)   |
| 5   | Published events in PostgreSQL Outbox              | [5.png](screenshots/lab-08/5.png)   |
| 6   | Processed events in PostgreSQL Receipts            | [6.png](screenshots/lab-08/6.png)   |
| 7   | Successful commit and rollback tests               | [7.png](screenshots/lab-08/7.png)   |
| 8   | Task creation while Consumer is stopped            | [8.png](screenshots/lab-08/8.png)   |
| 9   | Two pending messages in RabbitMQ                   | [9.png](screenshots/lab-08/9.png)   |
| 10  | Both events processed after Consumer restart       | [10.png](screenshots/lab-08/10.png) |
| 11  | Successful idempotency unit tests                  | [11.png](screenshots/lab-08/11.png) |
| 12  | Broker configuration and Maven module independence | [12.png](screenshots/lab-08/12.png) |

### Result

Reliable asynchronous communication between Task Service and Scheduler Service was implemented using RabbitMQ.

The system supports transactional event recording, persistent message queues, publisher confirmations, consumer acknowledgements, duplicate prevention, and delayed processing when the Consumer is temporarily unavailable.

All six laboratory acceptance scenarios were verified through automated tests and manual demonstrations.

---

## Lab 9 — Interservice Communication (HTTP and gRPC)

### Overview

Laboratory 9 implements synchronous communication between two independent Spring Boot services using REST/HTTP and gRPC.

**Task Service** acts as the data provider, exposing task information through REST endpoints and a gRPC server.

**Scheduler Service** acts as the client, accessing Task Service through interchangeable HTTP and gRPC adapters.

The implementation follows the **Ports and Adapters** architectural approach. Business logic depends on Java interfaces rather than specific network protocols.

The existing Quartz scheduling and RabbitMQ messaging functionality is preserved.

### 1. Business Operations

Three business operations are available through both HTTP and gRPC:

| Operation      | Description                                                      |
| -------------- | ---------------------------------------------------------------- |
| Get Task       | Retrieve a task by ID, including its title and completion status |
| Get Completion | Check whether a specific task is completed                       |
| Get Statistics | Retrieve total, completed, and pending task counts               |

Both protocols use the same business logic implemented in `TaskLookupService`.

### 2. Shared Contracts Module

A new Maven module named `contracts` was added to the project.

The file `contracts/src/main/proto/task_lookup.proto` defines the gRPC contract:

```protobuf
service TaskLookup {
  rpc GetTask (TaskIdRequest) returns (TaskReply);
  rpc GetCompletion (TaskIdRequest) returns (CompletionReply);
  rpc GetStatistics (StatisticsRequest) returns (StatisticsReply);
}
```

The contract describes available RPC operations and their request/response messages.

The `protobuf-maven-plugin` automatically generates Java classes and gRPC stubs during the Maven build.

Examples of generated classes:

- `TaskLookupGrpc.java`
- `TaskIdRequest.java`
- `TaskReply.java`
- `CompletionReply.java`
- `StatisticsRequest.java`
- `StatisticsReply.java`

Generated files are located in `contracts/target/generated-sources/protobuf` and are not committed to Git.

Both Spring Boot services depend on the shared `contracts` module without depending on each other's implementation modules.

### 3. Task Service — REST and gRPC Server

Task Service exposes three REST endpoints:

```http
GET /api/interservice/tasks/{taskId}
GET /api/interservice/tasks/{taskId}/completion
GET /api/interservice/tasks/statistics
```

The REST API runs on port `8080`.

The gRPC server implements the corresponding methods from the shared Protobuf contract and runs on port `9090`.

The `GrpcServerLifecycle` class manages the gRPC server lifecycle together with the Spring Boot application.

The gRPC server is disabled by default and can be enabled using:

```bash
GRPC_SERVER_ENABLED=true
```

Both REST and gRPC implementations delegate business operations to `TaskLookupService`, which retrieves task information from PostgreSQL through Spring Data JPA.

For missing tasks, REST returns HTTP `404`, while gRPC returns the `NOT_FOUND` status.

### 4. Scheduler Service — Ports and Adapters

Scheduler Service defines three business interfaces:

- `TaskPorts.Details`
- `TaskPorts.Completion`
- `TaskPorts.Statistics`

These interfaces describe the required operations independently of the communication protocol.

Two adapters implement these contracts:

**HttpTaskAdapter**

Uses Spring's declarative HTTP client based on `@HttpExchange`, `@GetExchange`, `RestClient`, and `HttpServiceProxyFactory`.

**GrpcTaskAdapter**

Uses generated gRPC stubs, `ManagedChannel`, and Protocol Buffers messages to communicate with Task Service.

Both implementations return the same domain objects: `TaskInfo` and `TaskStatistics`.

`TaskLookupFacade` accesses the selected adapter through the business interfaces.

The active adapter is selected during application startup through the `TASK_CLIENT_TRANSPORT` property:

```bash
TASK_CLIENT_TRANSPORT=http
```

or:

```bash
TASK_CLIENT_TRANSPORT=grpc
```

The `TaskClientConfiguration` class creates the corresponding Spring Bean.

An unsupported transport value causes application startup to fail immediately.

### 5. Timeouts and Error Handling

Explicit timeout settings were configured for both communication protocols.

HTTP uses:

- Connection timeout
- Read timeout

gRPC uses:

- Deadline for each remote procedure call

Both adapters translate protocol-specific failures into application-level exceptions.

| Application Exception              | Meaning                                            | HTTP Response             |
| ---------------------------------- | -------------------------------------------------- | ------------------------- |
| `TaskLookupExceptions.NotFound`    | Requested task does not exist                      | `404 Not Found`           |
| `TaskLookupExceptions.Unavailable` | Remote service is unavailable or the request fails | `503 Service Unavailable` |

The `TaskLookupExceptionHandler` provides consistent HTTP error responses.

This prevents controllers and business logic from depending on HTTP-specific or gRPC-specific exception types.

### 6. Configuration

The implementation supports local development defaults and environment-variable overrides.

| Environment Variable           | Description                          | Default                 |
| ------------------------------ | ------------------------------------ | ----------------------- |
| `GRPC_SERVER_ENABLED`          | Enables the Task Service gRPC server | `false`                 |
| `GRPC_SERVER_PORT`             | gRPC server port                     | `9090`                  |
| `TASK_CLIENT_TRANSPORT`        | Communication protocol               | `http`                  |
| `TASK_SERVICE_HTTP_URL`        | Task Service REST address            | `http://localhost:8080` |
| `TASK_SERVICE_GRPC_TARGET`     | Task Service gRPC address            | `localhost:9090`        |
| `TASK_HTTP_CONNECT_TIMEOUT_MS` | HTTP connection timeout              | `1000`                  |
| `TASK_HTTP_READ_TIMEOUT_MS`    | HTTP read timeout                    | `1500`                  |
| `TASK_GRPC_DEADLINE_MS`        | gRPC deadline                        | `1500`                  |

In Docker environments, the service addresses can be overridden using container hostnames.

### 7. Running the Application

Start PostgreSQL, Keycloak, and RabbitMQ:

```bash
docker compose up -d
```

Build the complete Maven project:

```bash
mvn clean verify
```

Configure the Keycloak client secret for Task Service.

Start Task Service with gRPC enabled:

```bash
GRPC_SERVER_ENABLED=true \
mvn -pl task-service spring-boot:run
```

Start Scheduler Service using HTTP:

```bash
TASK_CLIENT_TRANSPORT=http \
mvn -pl scheduler-service spring-boot:run
```

Alternatively, start Scheduler Service using gRPC:

```bash
TASK_CLIENT_TRANSPORT=grpc \
mvn -pl scheduler-service spring-boot:run
```

The Scheduler Service REST API remains available on port `8082` in both modes.

Example requests:

```bash
curl -i http://localhost:8082/api/interservice/tasks/statistics

curl -i http://localhost:8082/api/interservice/tasks/14

curl -i http://localhost:8082/api/interservice/tasks/14/completion
```

The task ID must correspond to an existing task in the database.

### 8. Automated Testing

Four additional test classes were implemented:

| Test Class                       |  Tests | Verification                                                                  |
| -------------------------------- | -----: | ----------------------------------------------------------------------------- |
| `HttpTaskAdapterTest`            |      7 | Successful HTTP requests, 404/500 errors, read timeout, server unavailability |
| `GrpcTaskAdapterTest`            |      7 | Successful RPC calls, NOT_FOUND, INTERNAL, deadline, server unavailability    |
| `TaskClientConfigurationTest`    |      4 | HTTP/gRPC selection, invalid transport, invalid timeout                       |
| `TaskLookupExceptionHandlerTest` |      2 | Correct HTTP 404 and 503 mappings                                             |
| **Total**                        | **20** |                                                                               |

HTTP and gRPC tests use local test servers.

Run the Lab 9 tests:

```bash
mvn -pl scheduler-service -am \
  -Dtest=HttpTaskAdapterTest,GrpcTaskAdapterTest,TaskClientConfigurationTest,TaskLookupExceptionHandlerTest \
  -Dsurefire.failIfNoSpecifiedTests=false \
  test
```

Verified result:

```text
Tests run: 20, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

The complete Maven reactor build also completed successfully.

### 9. Manual Verification

The following scenarios were demonstrated:

1. Successful execution of three business operations using the HTTP adapter.
2. Successful execution of the same operations using the gRPC adapter.
3. HTTP `404` response when a requested task does not exist.
4. gRPC `NOT_FOUND` translated into HTTP `404`.
5. HTTP connection failure translated into `503 Service Unavailable`.
6. gRPC connection failure translated into `503 Service Unavailable`.
7. Application startup failure when `TASK_CLIENT_TRANSPORT=invalid`.
8. Successful execution of all 20 automated tests.
9. Automatic Java code generation from the `.proto` contract.
10. Configurable ports, connection timeouts, read timeouts, and gRPC deadlines.

### 10. Verification Screenshots

| #   | Description                                            | Screenshot                          |
| --- | ------------------------------------------------------ | ----------------------------------- |
| 1   | Successful Maven reactor build                         | [1.png](screenshots/lab-09/1.png)   |
| 2   | Protobuf contract and generated Java classes           | [2.png](screenshots/lab-09/2.png)   |
| 3   | Task Service REST and gRPC servers started             | [3.png](screenshots/lab-09/3.png)   |
| 4   | Three successful business operations via HTTP          | [4.png](screenshots/lab-09/4.png)   |
| 5   | Three successful business operations via gRPC          | [5.png](screenshots/lab-09/5.png)   |
| 6   | HTTP adapter: task not found (404)                     | [6.png](screenshots/lab-09/6.png)   |
| 7   | gRPC adapter: task not found (404)                     | [7.png](screenshots/lab-09/7.png)   |
| 8   | HTTP adapter: Task Service unavailable (503)           | [8.png](screenshots/lab-09/8.png)   |
| 9   | gRPC adapter: Task Service unavailable (503)           | [9.png](screenshots/lab-09/9.png)   |
| 10  | Invalid transport configuration causes startup failure | [10.png](screenshots/lab-09/10.png) |
| 11  | All 20 automated tests passed                          | [11.png](screenshots/lab-09/11.png) |
| 12  | Ports, adapter selection, and timeout configuration    | [12.png](screenshots/lab-09/12.png) |

### Result

Laboratory 9 successfully implements synchronous interservice communication using REST/HTTP and gRPC.

The system provides three business operations through interchangeable adapters, with automatic client selection based on configuration.

The implementation includes a shared Protocol Buffers contract, generated Java classes, explicit network timeouts, gRPC deadlines, unified error handling, and automated testing.

All three main Maven modules and the shared contracts module compile successfully, and all 20 new automated tests pass.

---

## Lab 10 — Resilience

### Overview

Laboratory 10 improves the reliability and fault tolerance of the Task Manager microservice architecture.

Building on the HTTP and gRPC communication implemented in Lab 9, this laboratory introduces three mechanisms:

- **Resilience4j** — Retry, Circuit Breaker, and Fallback for synchronous interservice communication.
- **Idempotency-Key** — protection against duplicate object creation when clients repeat POST requests.
- **ShedLock** — distributed locking for scheduled tasks running across multiple service instances.

The implementation preserves the existing Task Service, Scheduler Service, RabbitMQ messaging, and PostgreSQL infrastructure.

### 1. Resilience4j — Fault-Tolerant Communication

The Scheduler Service uses Resilience4j to protect the three business operations implemented in Lab 9:

- Retrieve task details by ID.
- Check task completion status.
- Retrieve task statistics.

A new `ResilientTaskAdapter` decorates the existing `TaskPorts.Adapter` interface without changing the business controllers or the underlying HTTP and gRPC adapters.

**Retry**

Temporary communication failures trigger automatic retries. The mechanism is configured to perform up to three attempts with a 500 ms waiting period between attempts.

Only `TaskLookupExceptions.Unavailable` is retried. A missing task (`NotFound`) is treated as a valid business outcome and does not trigger retries.

**Circuit Breaker**

The Circuit Breaker monitors the results of remote operations and temporarily blocks further calls when the failure threshold is exceeded.

Configuration:

| Parameter                 | Value       |
| ------------------------- | ----------- |
| Sliding window type       | COUNT_BASED |
| Sliding window size       | 4           |
| Minimum number of calls   | 4           |
| Failure rate threshold    | 50%         |
| Open-state waiting period | 15 seconds  |
| Permitted half-open calls | 2           |

The Circuit Breaker transitions between `CLOSED`, `OPEN`, and `HALF_OPEN` states.

**Fallback**

When the Circuit Breaker is open, the application throws a dedicated `CircuitOpen` exception, mapped to HTTP `503 Service Unavailable`.

The response contains the error identifier `TASK_CIRCUIT_OPEN`, distinguishing a blocked request from an ordinary remote-service failure.

**Event Logging**

`ResilienceEventLogger` records every retry and Circuit Breaker state transition, allowing the fault-tolerance mechanism to be observed through application logs.

All configuration parameters are stored in `scheduler-service/src/main/resources/application.yml`.

### 2. Idempotency-Key — Duplicate Request Protection

Task Service implements idempotent task creation through the REST endpoint:

`POST /api/tasks/idempotent`

Clients can supply an optional `Idempotency-Key` HTTP header.

The implementation uses `IdempotentTaskController` and `IdempotentTaskCreationService`.

The first request with a new key creates a task and stores the successful response in PostgreSQL.

When the same authenticated user repeats an identical request with the same key, the previously stored response is returned without creating another task.

**Idempotency behavior:**

| Scenario                                       | Result                              |
| ---------------------------------------------- | ----------------------------------- |
| First request with a new key                   | Creates a task; HTTP 201            |
| Repeated identical request with the same key   | Returns the original task; HTTP 201 |
| Same key with different request data           | HTTP 409 Conflict                   |
| Same key used by a different user              | Independent request                 |
| Request without Idempotency-Key                | Normal task creation                |
| Failed creation with a rolled-back transaction | Key can be reused                   |

The database table `task_idempotency_records` stores:

- User identifier and idempotency key.
- SHA-256 hash of the request.
- Serialized JSON response.
- Creation timestamp.

A unique database constraint on `(user_id, idem_key)` prevents different requests from claiming the same key for the same user.

The service uses `@Transactional` to keep task creation and the stored response in the same database transaction. If creation fails, the transaction rolls back without preserving the idempotency record.

The table is created through a Liquibase migration.

### 3. ShedLock — Distributed Scheduled Task Execution

Scheduler Service uses ShedLock to prevent duplicate execution of a scheduled task when multiple application instances share the same PostgreSQL database.

The implementation consists of:

- `ShedLockConfiguration` — enables scheduled tasks and configures the JDBC-based `LockProvider`.
- `ShedLockDemoJob` — demonstrates execution protected by `@SchedulerLock`.
- A Liquibase migration creating the `shedlock` table.

The demonstration method runs every 15 seconds when enabled.

Its locking configuration uses:

| Parameter             | Value                |
| --------------------- | -------------------- |
| Scheduled interval    | 15 seconds           |
| Lock name             | `lab10ScheduledDemo` |
| Maximum lock duration | 30 seconds           |
| Minimum lock duration | 12 seconds           |
| Lock storage          | PostgreSQL           |

The lock provider uses database time to coordinate locking between instances.

ShedLock does not assign a permanent leader. Instead, it ensures that only one instance executes the protected scheduled method at a time.

### 4. Configuration and Running

**Start the infrastructure:**

`docker compose up -d`

**Start Task Service:**

`mvn -pl task-service spring-boot:run`

Task Service requires the existing Keycloak client-secret configuration.

**Start Scheduler Service with the HTTP adapter:**

`TASK_CLIENT_TRANSPORT=http mvn -pl scheduler-service spring-boot:run`

**Enable the ShedLock demonstration with two instances:**

Instance 1:

`APP_INSTANCE_ID=instance-1 SERVER_PORT=8082 SHEDLOCK_DEMO_ENABLED=true QUARTZ_CLUSTERED=true mvn -pl scheduler-service spring-boot:run`

Instance 2:

`APP_INSTANCE_ID=instance-2 SERVER_PORT=8083 SHEDLOCK_DEMO_ENABLED=true QUARTZ_CLUSTERED=true mvn -pl scheduler-service spring-boot:run`

Both instances use the same PostgreSQL database but expose different HTTP ports.

Quartz clustering is enabled for the two-instance demonstration.

The scheduled demonstration is disabled by default and controlled through the `SHEDLOCK_DEMO_ENABLED` environment variable.

### 5. Automated Testing

Three new automated test classes verify the implemented resilience mechanisms.

| Test Class                          |  Tests | Verification                                                                                            |
| ----------------------------------- | -----: | ------------------------------------------------------------------------------------------------------- |
| `IdempotentTaskCreationServiceTest` |      6 | Repeated requests, conflicting bodies, user isolation, missing keys, transaction rollback, invalid keys |
| `ResilientTaskAdapterTest`          |      5 | Retry behavior, recovery, ignored business errors, Circuit Breaker opening, decorated operations        |
| `ShedLockIntegrationTest`           |      1 | Exclusive database locking between two independent lock providers                                       |
| **Total**                           | **12** |                                                                                                         |

The idempotency and ShedLock tests use PostgreSQL through Testcontainers.

Resilience4j tests verify the actual Spring AOP behavior of Retry and Circuit Breaker.

All 12 new tests passed with zero failures and errors.

The complete multi-module project was also verified using:

`mvn clean verify`

**Result: BUILD SUCCESS**

### 6. Manual Verification

The following scenarios were successfully demonstrated:

1. Retry attempts are recorded when Task Service is unavailable.
2. Circuit Breaker transitions from `CLOSED` to `OPEN` and subsequently to `HALF_OPEN`.
3. Open Circuit Breaker requests return HTTP 503 with `TASK_CIRCUIT_OPEN`.
4. Two identical POST requests with the same Idempotency-Key return the same task ID.
5. Reusing an Idempotency-Key with different request data produces HTTP 409.
6. Two Scheduler Service instances execute the ShedLock-protected scheduled task without simultaneous duplicate execution.
7. The shared PostgreSQL `shedlock` table contains the recorded lock information.
8. All automated tests and the complete Maven build pass successfully.

### 7. Verification Screenshots

| #   | Description                                                          | Screenshot                          |
| --- | -------------------------------------------------------------------- | ----------------------------------- |
| 1   | Successful multi-module Maven build                                  | [1.png](screenshots/lab-10/1.png)   |
| 2   | Resilience4j decorator with Retry, Circuit Breaker, and Fallback     | [2.png](screenshots/lab-10/2.png)   |
| 3   | Retry and Circuit Breaker YAML configuration                         | [3.png](screenshots/lab-10/3.png)   |
| 4   | Retry events and Circuit Breaker state transitions                   | [4.png](screenshots/lab-10/4.png)   |
| 5   | HTTP 503 response with `TASK_CIRCUIT_OPEN`                           | [5.png](screenshots/lab-10/5.png)   |
| 6   | Repeated POST requests return the same task ID                       | [6.png](screenshots/lab-10/6.png)   |
| 7   | HTTP 409 for an Idempotency-Key conflict                             | [7.png](screenshots/lab-10/7.png)   |
| 8   | Transactional idempotency implementation                             | [8.png](screenshots/lab-10/8.png)   |
| 9   | ShedLock scheduled job and JDBC configuration                        | [9.png](screenshots/lab-10/9.png)   |
| 10  | Two Scheduler Service instances demonstrating distributed locking    | [10.png](screenshots/lab-10/10.png) |
| 11  | PostgreSQL ShedLock database record                                  | [11.png](screenshots/lab-10/11.png) |
| 12  | Six successful Idempotency-Key tests                                 | [12.png](screenshots/lab-10/12.png) |
| 13  | Five successful Resilience4j tests and one ShedLock integration test | [13.png](screenshots/lab-10/13.png) |

### Result

Laboratory 10 successfully improves the fault tolerance and reliability of the Task Manager system.

**Resilience4j** protects interservice communication against temporary failures and prolonged service outages.

**Idempotency-Key** prevents duplicate task creation when requests are repeated, including cases where the original response was lost.

**ShedLock** coordinates scheduled task execution across multiple application instances using PostgreSQL.

All three mechanisms were implemented, manually verified, and covered by automated tests. The complete Maven build finished successfully.

---

## Lab 11 — Auditing

### Overview

Laboratory 11 introduces entity auditing, revision history, and fault-tolerant CSV imports into the Task Manager application.

The implementation uses three main technologies:

- **Spring Data JPA Auditing** — automatically records who created or modified an entity and when.
- **Hibernate Envers** — maintains a revision history of entity changes.
- **Spring Batch** — processes CSV files in configurable chunks, validates records, handles errors, and prevents duplicate imports.

The new functionality is implemented in Task Service and integrates with the existing PostgreSQL, Liquibase, Spring Security, and JPA infrastructure.

### 1. Spring Data Auditing

Auditing is enabled for three JPA entities:

- `Task`
- `TaskCsvImportRun`
- `TaskCsvImportSkip`

The shared `AuditedFields` superclass provides four fields:

| Field       | Description                   |
| ----------- | ----------------------------- |
| `createdAt` | Entity creation timestamp     |
| `createdBy` | Identity of the creator       |
| `updatedAt` | Last modification timestamp   |
| `updatedBy` | Identity of the last modifier |

The fields are managed automatically using `@CreatedDate`, `@CreatedBy`, `@LastModifiedDate`, and `@LastModifiedBy`.

`Lab11AuditConfiguration` enables auditing through `@EnableJpaAuditing`.

`Lab11AuditIdentity` retrieves the current user from Spring Security's `SecurityContextHolder`. If no authenticated user is available, the identity defaults to `system`.

For CSV imports, an explicit import identity overrides the security context, making it possible to distinguish automated changes from user actions.

### 2. Hibernate Envers — Revision History

Hibernate Envers is used to record historical versions of the three audited entities.

Each revision includes:

- Revision number.
- Revision timestamp.
- Identity responsible for the change.
- Revision type (`ADD`, `MOD`, or `DEL`).
- Snapshot of the entity at that revision.

Revision metadata is stored in `lab11_revisions`, while entity versions are stored in corresponding audit tables, including `tasks_aud`.

The technical field `lastDiagnostic` is excluded from revision history using `@NotAudited`, because diagnostic information is not essential to the business history of an import.

An ADMIN-protected REST endpoint provides access to task history:

`GET /api/admin/audit/tasks/{id}`

The endpoint returns the revision history, including timestamps, actors, revision types, and entity snapshots.

### 3. Spring Batch — Chunk-Oriented CSV Import

CSV import is implemented as a Spring Batch Job consisting of a reader, processor, and writer.

**Reader**

`FlatFileItemReader` reads CSV records and maps them into `CsvTaskRow` objects. The CSV format contains:

`externalKey,title,description,completed`

**Processor**

`CsvTaskProcessor` validates each record and determines whether it should be created, updated, or filtered.

- New records are prepared for insertion.
- Existing records with changed values are prepared for updating.
- Unchanged records are filtered by returning `null`.
- Invalid records produce exceptions that can be skipped by the Batch Step.

**Writer**

The writer persists the processed entities through the existing `TaskRepository`.

The Step uses configurable chunk sizes and skip limits, allowing valid records to be processed even when individual CSV rows contain errors.

### 4. Error Handling and Skip Logging

Spring Batch is configured with fault-tolerant processing.

Invalid rows are skipped up to the configured limit, while valid records continue to be processed.

Each skipped row is recorded with its CSV line number and the reason for rejection.

Skipped records are also stored in PostgreSQL and exposed through:

`GET /api/admin/imports/runs/{importRunId}/skips`

The demonstration CSV contains five records. The first successful import produced:

| Metric       |     Value |
| ------------ | --------: |
| Read         |         5 |
| Written      |         3 |
| Filtered     |         0 |
| Skipped      |         2 |
| Final status | COMPLETED |

The skipped records demonstrated validation of an invalid task title and an invalid boolean value.

### 5. Import Identity and Auditing

CSV imports use a dedicated identity in the following format:

`batch-import:<filename>`

For example:

`batch-import:tasks-demo.csv`

This identity is recorded in the entity audit fields instead of attributing imported changes to the administrator who started the job.

When a record is modified by a subsequent import, the `updatedBy` field identifies the corresponding import file.

Manual verification confirmed that a task created by `tasks-demo.csv` and later modified by `tasks-update.csv` preserves both identities correctly.

### 6. REST API and Execution Monitoring

The import process is started through an ADMIN-protected REST endpoint:

`POST /api/admin/imports?file=tasks-demo.csv`

A successful launch returns HTTP `202 Accepted` with:

- `executionId` — Spring Batch execution identifier.
- `importRunId` — application import record identifier.
- `statusUrl` — endpoint for monitoring execution.

Execution status is available through:

`GET /api/admin/imports/{executionId}`

The response contains the execution status and counters:

- `read`
- `write`
- `filter`
- `skip`

These counters allow administrators to monitor processing results without examining application logs.

### 7. Duplicate Import Protection

Repeated imports of an already registered CSV file are rejected with HTTP `409 Conflict`.

Intentional reprocessing is supported using:

`POST /api/admin/imports?file=tasks-demo.csv&force=true`

The forced import creates a new execution while preserving the existing task records.

For an unchanged CSV file, the repeated import produced:

| Metric       |     Value |
| ------------ | --------: |
| Read         |         5 |
| Written      |         0 |
| Filtered     |         3 |
| Skipped      |         2 |
| Final status | COMPLETED |

This demonstrates that unchanged records are filtered rather than duplicated.

A second demonstration file, `tasks-update.csv`, was used to verify updating existing tasks, creating new tasks, and filtering unchanged records.

### 8. File Security

Import filenames are validated to prevent directory traversal.

Only files within the configured import directory may be selected.

Attempts to use unsafe filenames, such as `../secret.csv`, are rejected with HTTP `400 Bad Request`.

All import endpoints are restricted to users with administrative privileges.

### 9. Database Migrations

The database structure is managed through Liquibase.

The Lab 11 migrations introduce:

- Audit fields for the existing Task entity.
- Import execution and skipped-row tables.
- Hibernate Envers revision and audit tables.
- Spring Batch job metadata tables.
- Required Spring Batch PostgreSQL sequences.

The migrations are registered in the main Liquibase changelog.

The database schema is created and updated through migrations rather than automatic Hibernate or Spring Batch schema initialization.

### 10. Running and Testing

Start the existing infrastructure:

`docker compose up -d`

Configure the existing Keycloak client secret and CSV import directory:

`export KEYCLOAK_CLIENT_SECRET=<your-secret>`

`export LAB11_IMPORT_DIR="$PWD/imports/lab11"`

Start Task Service:

`mvn -pl task-service spring-boot:run`

Use an administrator Bearer Token to access the auditing and import endpoints.

**Automated Testing**

Two new test classes were added:

| Test class               | Tests | Coverage                                                 |
| ------------------------ | ----: | -------------------------------------------------------- |
| `Lab11AuditIdentityTest` |     3 | Security context, missing user identity, import identity |
| `CsvTaskProcessorTest`   |     5 | CSV validation, creation, updating, and filtering        |
| **Total**                | **8** |                                                          |

All eight new tests passed:

**Tests run: 8, Failures: 0, Errors: 0, Skipped: 0**

The complete multi-module project was also verified with:

`mvn clean verify`

**Result: BUILD SUCCESS**

### 11. Verification Screenshots

| #   | Description                                                         | Screenshot                          |
| --- | ------------------------------------------------------------------- | ----------------------------------- |
| 1   | Successful multi-module Maven build                                 | [1.png](screenshots/lab-11/1.png)   |
| 2   | Spring Data auditing fields, configuration, and identity resolution | [2.png](screenshots/lab-11/2.png)   |
| 3   | Audit timestamps and creator identity in PostgreSQL                 | [3.png](screenshots/lab-11/3.png)   |
| 4   | Hibernate Envers revision history through ADMIN API                 | [4.png](screenshots/lab-11/4.png)   |
| 5   | Spring Batch reader, processor, writer, and chunk configuration     | [5.png](screenshots/lab-11/5.png)   |
| 6   | CSV import accepted with HTTP 202 and execution identifiers         | [6.png](screenshots/lab-11/6.png)   |
| 7   | Completed import with read, write, filter, and skip counters        | [7.png](screenshots/lab-11/7.png)   |
| 8   | Skipped CSV rows with line numbers and validation reasons           | [8.png](screenshots/lab-11/8.png)   |
| 9   | Duplicate import rejected with HTTP 409                             | [9.png](screenshots/lab-11/9.png)   |
| 10  | Forced reimport filtering unchanged records                         | [10.png](screenshots/lab-11/10.png) |
| 11  | Updated and newly imported tasks in PostgreSQL                      | [11.png](screenshots/lab-11/11.png) |
| 12  | Audit identities of CSV imports                                     | [12.png](screenshots/lab-11/12.png) |
| 13  | Path traversal attempt rejected with HTTP 400                       | [13.png](screenshots/lab-11/13.png) |
| 14  | Spring Batch metadata and Envers audit tables in PostgreSQL         | [14.png](screenshots/lab-11/14.png) |
| 15  | Eight successful automated tests                                    | [15.png](screenshots/lab-11/15.png) |

### Result

Laboratory 11 successfully introduces automatic entity auditing, revision history, and fault-tolerant CSV processing.

Spring Data Auditing records the identity and timestamp of entity changes. Hibernate Envers maintains historical versions that administrators can inspect through REST endpoints.

Spring Batch supports chunk-oriented CSV imports with validation, skipping invalid rows, filtering unchanged records, and tracking execution statistics.

Duplicate import prevention, dedicated import identities, filename validation, and Liquibase migrations provide additional consistency, security, and traceability.

**All implemented mandatory features were verified through manual scenarios and automated tests.**

---

## Lab 12 — Reporting

### Overview

Laboratory 12 introduces PDF document generation, administrative reporting, streaming CSV export, and persistent document storage.

The implementation uses:

- **FreeMarker** — HTML document generation using templates and print DTOs.
- **OpenHTMLtoPDF** — rendering HTML and CSS into PDF documents.
- **DejaVu Sans** — embedded font with Cyrillic support.
- **Spring JDBC** — database queries and persistent PDF storage.
- **StreamingResponseBody** — streaming CSV responses.

All reporting functionality is implemented in Task Service.

### 1. PDF Document Generation

The following PDF documents are supported:

| Document                       | Template           | Description                                     |
| ------------------------------ | ------------------ | ----------------------------------------------- |
| Task Details                   | `task.ftl`         | Detailed information about an individual task   |
| Task Report                    | `admin.ftl`        | Administrative report containing multiple tasks |
| Task Registration Confirmation | `confirmation.ftl` | Persistent confirmation of task registration    |

Document generation consists of the following stages:

1. Retrieve task data from PostgreSQL.
2. Convert the data into dedicated print DTOs.
3. Calculate dates, statuses, and totals in Java.
4. Process the FreeMarker template.
5. Render the resulting HTML into PDF.
6. Return the generated document to the client.

The templates receive `ReportDocument` and `TaskPrintRow` objects instead of JPA entities.

Shared CSS styles are stored in `styles.ftl` and included in document templates using the FreeMarker `#include` directive.

Dates are formatted in Java using the configured time zone. Since tasks do not contain monetary values, report summaries contain the total number of tasks and the numbers of completed and pending tasks.

### 2. Reporting Components

| Component               | Responsibility                                            |
| ----------------------- | --------------------------------------------------------- |
| `TaskPrintRow`          | Print DTO containing task information                     |
| `ReportDocument`        | Document metadata, rows, and calculated totals            |
| `Lab12ReportRepository` | Database queries and persistent PDF storage               |
| `Lab12PdfRenderer`      | FreeMarker processing, font validation, and PDF rendering |
| `Lab12ReportService`    | Report generation, CSV export, and document reuse         |
| `Lab12ReportController` | REST endpoints and HTTP responses                         |
| `Lab12ReportException`  | Reporting error representation                            |

### 3. Font Support and Validation

DejaVu Sans is embedded into generated PDF documents to support both Latin and Cyrillic characters.

The font is stored at:

`task-service/src/main/resources/reports/fonts/DejaVuSans.ttf`

During application startup, the renderer verifies that the font exists, can be loaded, and supports Ukrainian characters.

If the font is missing, invalid, or does not support the required characters, application startup fails with a descriptive error.

Cyrillic support was verified through PDF generation using task descriptions containing Ukrainian characters.

### 4. Administrative PDF Report

The administrative report displays task records in a paginated table.

The document supports:

- Repeated table headers on subsequent pages.
- Page numbers and total page count.
- Task statuses and creation timestamps.
- Calculated summary values.
- A configurable maximum number of records.

The default PDF limit is 200 tasks.

The repository retrieves at most the configured limit plus one record to determine whether the report exceeds the allowed size.

If the limit is exceeded, document generation is rejected with HTTP `422 Unprocessable Entity`.

Example response:

```json
{
  "type": "about:blank",
  "title": "Unprocessable Entity",
  "status": 422,
  "detail": "PDF report exceeds the configured limit of 2 tasks; use CSV export",
  "instance": "/api/admin/reports/tasks/pdf"
}
```

Concurrent PDF generation is limited using a semaphore. If all rendering slots are occupied, the application returns HTTP `503 Service Unavailable`.

### 5. Streaming CSV Export

The administrative CSV endpoint supports exporting task records without loading the entire dataset into application memory.

The implementation uses `StreamingResponseBody` and retrieves records from PostgreSQL in configurable pages ordered by task ID.

The exported columns are:

```text
id,title,description,status,created_at,updated_at
```

The CSV implementation supports:

- UTF-8 encoding with a byte order mark.
- Incremental database queries.
- Incremental response writing.
- Escaping quotes and special characters.
- Protection against spreadsheet formula injection.

CSV export remains available when the administrative PDF record limit is exceeded.

### 6. Persistent PDF Documents and Idempotency

Task Registration Confirmation is generated once per task and stored in PostgreSQL.

The implementation uses the `lab12_saved_reports` table, created through a Liquibase migration.

The table stores:

- Task identifier.
- Generated PDF binary content.
- Document creation timestamp.

The confirmation operation is transactional.

A database row lock prevents concurrent requests for the same task from generating duplicate documents.

The first successful request generates and stores the PDF. Subsequent requests return the previously stored binary content without invoking the PDF renderer again.

The response header identifies the operation result:

| Header            | Value       | Description                             |
| ----------------- | ----------- | --------------------------------------- |
| `X-Report-Status` | `GENERATED` | A new document was generated and stored |
| `X-Report-Status` | `REUSED`    | An existing document was returned       |

Because the document is stored in PostgreSQL rather than application memory, it remains available after an application restart.

During manual verification, task `111` was used to demonstrate document generation and subsequent reuse after restarting Task Service.

Both responses returned the same filename and content length of 12822 bytes.

### 7. Error Handling

PDF generation is completed before the document is returned to the client.

If template processing or PDF rendering fails, the application returns an HTTP error response instead of an incomplete PDF document.

| Scenario                          | HTTP Status               |
| --------------------------------- | ------------------------- |
| Task does not exist               | 404 Not Found             |
| Administrative PDF limit exceeded | 422 Unprocessable Entity  |
| Template processing failed        | 500 Internal Server Error |
| PDF rendering failed              | 500 Internal Server Error |
| PDF generator is busy             | 503 Service Unavailable   |

Template and rendering errors are returned using the `application/problem+json` content type.

Failed confirmation generation does not create a persistent PDF record.

### 8. REST API

| Method | Endpoint                               | Response                    |
| ------ | -------------------------------------- | --------------------------- |
| GET    | `/api/reports/tasks/{id}/pdf`          | Task Details PDF            |
| GET    | `/api/admin/reports/tasks/pdf`         | Administrative PDF          |
| GET    | `/api/admin/reports/tasks/csv`         | Streaming CSV               |
| POST   | `/api/reports/tasks/{id}/confirmation` | Persistent confirmation PDF |

Administrative reporting endpoints use the existing administrator access restrictions.

Prepared HTTP requests are available in [requests/lab12.http](requests/lab12.http).

### 9. Configuration and Running

Reporting configuration is stored in:

`task-service/src/main/resources/application.yml`

| Environment Variable    | Default Value                            | Description                                 |
| ----------------------- | ---------------------------------------- | ------------------------------------------- |
| `LAB12_ZONE`            | `Europe/Kyiv`                            | Report time zone                            |
| `LAB12_PDF_LIMIT`       | `200`                                    | Maximum administrative PDF record count     |
| `LAB12_CSV_PAGE_SIZE`   | `250`                                    | CSV database page size                      |
| `LAB12_PDF_CONCURRENCY` | `2`                                      | Maximum concurrent PDF rendering operations |
| `LAB12_FONT`            | `classpath:reports/fonts/DejaVuSans.ttf` | Embedded PDF font                           |

Start the infrastructure:

```bash
docker compose up -d
```

Build the Maven modules:

```bash
mvn clean install -DskipTests
```

Start Task Service using the existing Keycloak configuration:

```bash
mvn -pl task-service spring-boot:run
```

To demonstrate the administrative PDF limit:

```bash
LAB12_PDF_LIMIT=2 mvn -pl task-service spring-boot:run
```

To demonstrate startup validation with a missing font:

```bash
LAB12_FONT=classpath:reports/fonts/missing.ttf \
mvn -pl task-service spring-boot:run
```

Scheduler Service is not required for the reporting demonstration.

### 10. Automated Testing

Four new test classes verify the reporting functionality.

| Test Class                  |  Tests | Verification                                                                                                   |
| --------------------------- | -----: | -------------------------------------------------------------------------------------------------------------- |
| `Lab12PdfRendererTest`      |      4 | PDF generation, Cyrillic support, pagination, template errors, rendering errors, and font validation           |
| `Lab12ReportServiceTest`    |      6 | Print DTOs, calculated totals, PDF limits, missing tasks, document reuse, failed generation, and CSV streaming |
| `Lab12ReportControllerTest` |      3 | PDF attachments, HTTP error responses, and document reuse headers                                              |
| `Lab12SavedReportTest`      |      1 | Persistent document storage and reuse across service instances                                                 |
| **Total**                   | **14** |                                                                                                                |

The tests use JUnit 5, Mockito, MockMvc, PDFBox, and PostgreSQL Testcontainers.

Run the Lab 12 tests:

```bash
mvn -pl task-service -am \
  -Dtest='Lab12*Test' \
  -Dsurefire.failIfNoSpecifiedTests=false \
  clean test
```

Test results:

| Metric   | Result |
| -------- | -----: |
| Tests    |     14 |
| Passed   |     14 |
| Failures |      0 |
| Errors   |      0 |
| Skipped  |      0 |

**Result: BUILD SUCCESS**

### 11. Verification Screenshots

| #   | Description                                                                           | Screenshot                          |
| --- | ------------------------------------------------------------------------------------- | ----------------------------------- |
| 1   | All 14 reporting tests passed successfully                                            | [1.png](screenshots/lab-12/1.png)   |
| 2   | Task Details PDF with Cyrillic characters and calculated summary                      | [2.png](screenshots/lab-12/2.png)   |
| 3   | Six-page administrative PDF with page numbering and repeated table headers            | [3.png](screenshots/lab-12/3.png)   |
| 4   | Successful administrative CSV export                                                  | [4.png](screenshots/lab-12/4.png)   |
| 5   | First confirmation request with `X-Report-Status: GENERATED`                          | [5.png](screenshots/lab-12/5.png)   |
| 6   | Task Registration Confirmation PDF                                                    | [6.png](screenshots/lab-12/6.png)   |
| 7   | Stored confirmation returned after application restart with `X-Report-Status: REUSED` | [7.png](screenshots/lab-12/7.png)   |
| 8   | Administrative PDF limit exceeded — HTTP 422                                          | [8.png](screenshots/lab-12/8.png)   |
| 9   | Successful CSV export despite the administrative PDF limit                            | [9.png](screenshots/lab-12/9.png)   |
| 10  | FreeMarker template generation failure — HTTP 500                                     | [10.png](screenshots/lab-12/10.png) |
| 11  | Application startup failure caused by a missing PDF font                              | [11.png](screenshots/lab-12/11.png) |

The template used for the error demonstration was restored after verification.

### Result

Laboratory 12 introduces PDF reporting, streaming CSV export, and persistent document generation into the Task Manager application.

FreeMarker separates document presentation from business logic, while OpenHTMLtoPDF renders the prepared HTML into PDF documents.

Dedicated print DTOs, embedded fonts, pagination, configurable limits, and controlled concurrent rendering provide consistent document generation.

Persistent PDF storage ensures that repeated confirmation requests return the original document without generating a new one, including after application restarts.

All 14 new automated tests passed successfully.

---

## Notes

This application is intended for educational use and local development.

- Keycloak configuration must be completed manually.
- CSRF protection is disabled for the simplified laboratory setup.
- Browser-based sessions require appropriate CSRF protection in production.
- Development credentials should not be used in a production environment.
- Maven build outputs and generated reports are excluded from Git and can be regenerated locally.
