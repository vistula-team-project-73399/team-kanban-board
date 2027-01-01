# Team Kanban Board

A web application where a team keeps its projects and tasks on a Kanban board: create a project, add tasks, assign them, move them from *To do* to *Done* and discuss them in comments.

**Live application:** https://team-kanban-board.onrender.com

**How to test it:** register on the first page (any user name and email), create a board and add tasks.

> The free hosting sleeps when nobody uses it. The first page after a break can take a few minutes to open.

![Board](docs/screenshots/board.png)

## Authors and contributions

| Student ID | GitHub | Contribution |
|---|---|---|
| 73399 | [vistula-team-project-73399](https://github.com/vistula-team-project-73399) | Project setup, database, sign-in, Kanban board pages, first REST API, unit tests and CI ([PR #1](https://github.com/vistula-team-project-73399/team-kanban-board/pull/1)) |
| 73687 | [73687](https://github.com/73687) | Review of PR #1; REST API: safe responses, create and edit, validation, tests; `schema.sql`, Dockerfile, documentation ([PR #2](https://github.com/vistula-team-project-73399/team-kanban-board/pull/2)) |

## Features

- Registration and sign-in, passwords are stored as BCrypt hashes
- Projects (boards) with an owner
- Tasks with priority, due date and assignee; create, move between columns, delete
- Comments on tasks
- Statistics on every board: tasks per status and overdue tasks, calculated with SQL
- REST API for projects, tasks and statistics

| Projects | Task with comments |
|---|---|
| ![Projects](docs/screenshots/projects.png) | ![Task](docs/screenshots/task.png) |

## Architecture

```mermaid
flowchart LR
    B["Browser"] -- "HTML forms" --> S
    C["API client"] -- "JSON, HTTP Basic" --> S
    subgraph app["Spring Boot application (Docker, Render)"]
        S["Spring Security"] --> BC["BoardController, AuthController<br/>Thymeleaf pages"]
        S --> AC["ApiController<br/>REST API, DTOs"]
        BC --> R["Spring Data JPA repositories"]
        AC --> R
    end
    R --> D[("PostgreSQL (Supabase)")]
```

| Package | Responsibility |
|---|---|
| `controller` | pages and the REST API |
| `dto` | what the API accepts and returns |
| `model` | JPA entities |
| `repository` | database access, native SQL for statistics |
| `config` | security |

```mermaid
erDiagram
    users ||--o{ projects : owns
    projects ||--o{ tasks : contains
    users |o--o{ tasks : "is assigned"
    tasks ||--o{ comments : has
    users ||--o{ comments : writes
```

**Technologies:** Java 17, Spring Boot 4, Spring Security, Spring Data JPA, Thymeleaf, PostgreSQL, JUnit, GitHub Actions, Docker.

### Design decisions

- **The API returns DTOs, not entities.** An entity holds its owner together with the password hash, so returning it would show the hash to every user.
- **The database schema is in [db/schema.sql](db/schema.sql).** Hibernate only checks it (`ddl-auto=validate`) and never changes tables.
- **Statistics are calculated by the database** (`COUNT(*) … GROUP BY status`), so the tasks are not loaded into memory just to be counted.
- **The API has no CSRF token, the pages do.** Browsers send the forms of the pages, so these need the token. API clients send JSON with a user name and password.

## Run it locally

You need JDK 17 or newer and PostgreSQL.

1. Create an empty database and run [db/schema.sql](db/schema.sql) in it once.
2. Set the variables:

   | Variable | Example |
   |---|---|
   | `DB_URL` | `jdbc:postgresql://localhost:5432/kanban` |
   | `DB_USERNAME` | `postgres` |
   | `DB_PASSWORD` | your password |
   | `PORT` | `8080` (default) |

3. Start the application: `./mvnw spring-boot:run` (Windows: `mvnw.cmd spring-boot:run`).
4. Open http://localhost:8080.

## Tests

`./mvnw verify` needs no database and no password: the tests create an in-memory database from `db/schema.sql`. They send HTTP requests through security, controllers and the database. GitHub Actions runs them for every Pull Request.

## REST API

Sign in with HTTP Basic, using the account from the registration page.

| Method and path | Action |
|---|---|
| `GET /api/projects` | all projects |
| `GET /api/projects/{id}/tasks` | tasks of a project |
| `POST /api/projects/{id}/tasks` | create a task |
| `PUT /api/tasks/{id}` | edit a task |
| `PATCH /api/tasks/{id}/status?status=DONE` | move a task (`TODO`, `IN_PROGRESS`, `DONE`) |
| `DELETE /api/tasks/{id}` | delete a task with its comments |
| `GET /api/projects/{id}/stats` | tasks per status and overdue tasks |

```bash
curl -u anna:secret123 -X POST http://localhost:8080/api/projects/1/tasks \
     -H "Content-Type: application/json" \
     -d '{"title":"Print posters","priority":"LOW","dueDate":"2027-01-20"}'
```
```json
{"id":6,"projectId":1,"title":"Print posters","description":null,"status":"TODO","priority":"LOW","dueDate":"2027-01-20","assignee":null,"createdAt":"2027-01-01T21:20:06.880987"}
```
```bash
curl -u anna:secret123 http://localhost:8080/api/projects/1/stats
```
```json
{"IN_PROGRESS":1,"TODO":4,"DONE":1,"overdue":1}
```

Errors: `400` wrong data, `401` not signed in, `404` not found.

## Deployment

The application runs on [Render](https://render.com) as a Docker web service (`Dockerfile`), the database is on [Supabase](https://supabase.com). `DB_URL`, `DB_USERNAME` and `DB_PASSWORD` are set as environment variables in Render, so no password is stored in Git.

## Known limits

- Every signed-in user sees and can change all projects.
- The number of sign-in attempts is not limited.
