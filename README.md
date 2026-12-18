# Kilasy

Kilasy is a programming exercise platform. Teachers publish exercises with a deadline, students submit their code or a link to their GitHub repository, and teachers then grade them. Students receive their grade by email.

Production version: 1.3.0.

## Stack

- Java 21, Spring Boot 4 (Web MVC, JDBC, Mail)
- PostgreSQL 17
- Maven

## Getting started

Pre-requisites: JDK 21, Maven and Docker (see the installation guide on hei-lms.app).

```bash
docker compose up -d
mvn spring-boot:run
```

The API responds on http://localhost:8080.

`docker compose` starts two services:

- PostgreSQL on port 5432;
- Mailpit, a fake mail server: emails sent by Kilasy are displayed at http://localhost:8025.

**The SQL scripts are idempotent**: at every startup the schema and the demo data are created only if missing, and existing data is kept. To start from scratch, run `docker compose down` (PostgreSQL has no persistent volume, so removing the container wipes the data). The demo data is: 2 teachers, 6 students, 5 exercises and 12 submissions.

## API

| Method | Path | Purpose |
| --- | --- | --- |
| GET | `/exercises` | List exercises |
| GET | `/exercises/{id}` | Exercise details |
| POST | `/exercises` | Create an exercise (teacher) |
| POST | `/exercises/{id}/start` | Start the countdown of a timed exercise (student) |
| POST | `/exercises/{id}/submissions` | Submit an exercise (student) |
| GET | `/submissions/{id}` | Submission details |
| PUT | `/submissions/{id}/grade` | Grade a submission (teacher) |
| GET | `/students` | List students |
| GET | `/students/{id}/transcript` | A student's grade transcript |
| GET | `/exports/grades.csv` | Grades export for the registrar's office |

There is no authentication yet: the student or teacher identifier is passed in the request body.

## Examples

Create an exercise:

```bash
curl -X POST http://localhost:8080/exercises \
  -H "Content-Type: application/json" \
  -d '{"title": "Recherche dichotomique", "maxPoints": 20, "deadline": "2027-03-01", "teacherId": 1}'
```

Submit an exercise:

```bash
curl -X POST http://localhost:8080/exercises/4/submissions \
  -H "Content-Type: application/json" \
  -d '{"studentId": 2, "repoUrl": "https://github.com/bob/reservation-api"}'
```

Grade a submission, then check the email received at http://localhost:8025:

```bash
curl -X PUT http://localhost:8080/submissions/5/grade \
  -H "Content-Type: application/json" \
  -d '{"points": 15, "feedback": "Bien, mais commente ton code."}'
```

View a grade transcript and the export:

```bash
curl http://localhost:8080/students/1/transcript
curl http://localhost:8080/exports/grades.csv
```

## Business rules

- A submission contains code, a link to a GitHub repository, or both.
- A student can only submit once per exercise.
- A submission sent after the deadline day is marked as late.
- Points are entered on the exercise's scale (10, 20, 40…) and converted to a grade out of 20.

## Design notes

The code is organised in three layers, with dependencies pointing inward:

```
web (root package: controllers, transcript, CSV, ApplicationExceptionHandler)
  -> application (use cases, ports, GradePublished event)
    -> domain (GradeRules, SubmissionWindow, Exercise, Student)
```

`infrastructure` implements the ports declared in `application` (JDBC adapters, email and SMS adapters) and depends on `domain`. `domain` has no Spring or SQL dependency; `application` has no JDBC or adapter dependency and only uses Spring's stereotype annotations to wire the use cases. A controller reads the request, calls one use case, and maps the result; `ApplicationExceptionHandler` is the only place that turns an `ApplicationException` into an HTTP status.

**Adding a notification channel:** implement `GradeNotifier` in `infrastructure` as a `@Component` with an `@Order`, like the existing email and SMS adapters. Spring injects it into `GradeNotifications`; no existing class changes. Wrap it in `TolerantGradeNotifier` (see `NotificationConfiguration`) when its failure must not fail the request. The email stays critical: its failure still propagates.

**Adding a submission-window type:** keep the rule in `domain`. Every consumer asks `Exercise.window()` and uses `SubmissionWindow` (`isLate`, `isTimeOver`, `daysLate`); `GradeRules`, the use cases, the transcript and the CSV never read a deadline or a duration directly. A new rule is added there without touching controllers, SQL adapters, the transcript or the export. The window is derived from the exercise, so there is no second copy of the data to keep in sync.

**Tests:** `mvn test` runs 46 tests. Characterization tests were written before the refactoring: they freeze the HTTP responses, the transcript, the CSV, the email body and the Spring wiring. A repository test also guards the SQL column list against the mappers that read it.

**Known limit (unchanged):** `schema.sql` does not enforce "a deadline or a duration is required" in the database. The rule lives in `SubmissionWindow` and in exercise creation.
