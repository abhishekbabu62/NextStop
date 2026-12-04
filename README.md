# NextStop Railway Reservation

NextStop is a Java 21 full-stack railway reservation management app. Spring Boot serves the branded HTML/CSS interface and Java API; PostgreSQL is intended for production, H2 is used for local development, and Flyway manages schema changes. The reservation workflow uses the project's handwritten min-heap for seat assignment and FIFO queue for wait-list promotion.

## Features

- Search by route and journey date, with travel classes, availability, booking review, and account booking history.
- Customer registration with unique username, email, and phone number; accounts can sign in immediately without email or SMS verification.
- Password show/hide and signed-in password changes; booking and cancellation results appear in the app without email/SMS messages.
- Admin sign-in and settings, train schedule and class management, status notices, booking search/sort, selective cancellation, and cancel all bookings for a selected train.
- Refund percentages step down each hour before departure: 90% at 6+ hours; then 80%, 70%, 60%, 50%, 40%, and 30% under one hour; 0% after departure; 100% if the train is cancelled.
- Refund records can be marked initiated/completed by an administrator. No payment or refund transfer occurs because no payment provider is connected.
- JSON import/export for train schedules only; no example schedules are shown after a clean startup. Existing reservations are retained, and any old example schedule with booking history is archived.
- Crimson Depth, Warm Sand, Soft Pearl, and Obsidian Black theme with a saved light/dark preference. The landing page has only the theme switch; customer and admin settings are shown in their respective portals.
- BCrypt password storage, session authentication, CSRF protection, login throttling, role checks, security headers, input validation, database constraints, and transactional seat allocation.

## Local start on Windows

Use the Java application instead of VS Code Live Server; Live Server cannot start the backend or database. Double-click `start_nextstop.bat`, keep its console open, then open [http://127.0.0.1:8080/](http://127.0.0.1:8080/). Press Ctrl+C in the console to stop it. Local records are stored in `data/nextstop`.

Before starting a version that has a new Flyway migration, back up `data/nextstop.mv.db`. The migrations preserve existing booking history and account records. V5 specifically removes obsolete verification flags and one-time tokens.

The first local administrator can be created interactively by the launcher. Alternatively set `INITIAL_ADMIN_USERNAME`, `INITIAL_ADMIN_EMAIL`, and `INITIAL_ADMIN_PASSWORD` before starting. Use a private password of at least 16 characters and no more than 72 UTF-8 bytes. No default admin password is embedded in the application.

## GitHub Pages

To publish the browser interface from this repository, follow [GITHUB_PAGES_DEPLOY.md](GITHUB_PAGES_DEPLOY.md). GitHub Pages serves the frontend from `docs/`; the Java API and PostgreSQL database still need a separate HTTPS host.

Email/SMS verification, password-reset links, and email notifications are not part of this release. Email and phone values are retained as account profile fields and uniqueness checks; the application does not contact those addresses or numbers.

## Build

Requirements: JDK 21 or newer and Maven 3.9 or newer.

```powershell
mvn -DskipTests package
java -jar target/nextstop-1.0.0.jar
```

The build command above compiles and packages the app without running tests. The repository's CI workflow runs the test/build checks separately.

## Public deployment setup

This release is prepared to run as a full-stack web app, but it is not a live railway ticket issuer or payment service. Before starting with the `prod` profile, configure all required deployment values in a private `.env` file or hosting secrets:

- `DATABASE_URL`, `DATABASE_DRIVER=org.postgresql.Driver`, `DATABASE_USERNAME`, `DATABASE_PASSWORD` for PostgreSQL.
- `COOKIE_SECURE=true` behind HTTPS.
- `INITIAL_ADMIN_USERNAME`, `INITIAL_ADMIN_EMAIL`, and a private `INITIAL_ADMIN_PASSWORD` for the first launch. The password can be removed after the first admin is created.

The production startup guard checks for PostgreSQL and secure HTTPS cookies. SMTP, Twilio, verification URLs, and token-pepper settings are not needed. The initial administrator username defaults to `admin` unless `INITIAL_ADMIN_USERNAME` is set. `.env.example` lists the expected variables; never commit `.env`, credentials, database files, or backups.

For Docker Compose:

1. Copy `.env.example` to `.env` and replace every placeholder with real private values.
2. Run `docker compose up --build`.
3. Open the configured HTTPS site through your hosting proxy. Keep the PostgreSQL volume backed up and restricted.

Email and SMS are not used by the application. Refund amounts and status are recorded internally; real money movement requires a payment provider and a reviewed reconciliation workflow. Train schedules and statuses are entered by the administrator; there is no authorized live rail inventory feed in this project.

Migration `V5__remove_account_verification.sql` removes only the obsolete one-time token table and verification flags. It preserves user accounts, profile fields, trains, reservations, and refund records.

## Backups

The admin JSON export contains train schedules only. It does not contain bookings, customer accounts, or passwords. Use PostgreSQL backups for production data. For the included local Compose database:

```powershell
docker compose exec -T db pg_dump -U nextstop nextstop > nextstop-backup.sql
```

Restore only into a stopped and separately backed-up database. Enable automated backups and point-in-time recovery with the production database provider, and perform a restore drill before public launch. Keep database backups outside the repository.

## Architecture

- `src/main/java/com/nextstop/auth`: customer registration, login, sessions, profile, and signed-in password changes.
- `src/main/java/com/nextstop/booking`: reservations, duplicate checks, booking cutoff, cancellations, refund calculations and records.
- `src/main/java/com/nextstop/rail`: train schedules, classes, search, and availability.
- `src/main/java/com/nextstop/admin`: admin accounts, roles, audit history, train management, settings.
- `src/main/java/com/nextstop/dsa`: handwritten `MinHeap` and `TicketQueue` implementations.
- `src/main/resources/static`: existing NextStop pages, images, CSS, and browser scripts.
- `src/main/resources/db/migration`: Flyway database schema and upgrade migrations.
- `Dockerfile`, `compose.yaml`, `.github/workflows`: build and deployment files.

## Refund rules

| Time before departure | Calculated refund |
| --- | ---: |
| 6 hours or more | 90% |
| 5 to under 6 hours | 80% |
| 4 to under 5 hours | 70% |
| 3 to under 4 hours | 60% |
| 2 to under 3 hours | 50% |
| 1 to under 2 hours | 40% |
| Under 1 hour before departure | 30% |
| At or after departure | 0% |
| Train cancelled by admin | 100% |

Bookings close exactly one hour before departure and no longer appear in customer search after the cutoff. The server repeats the cutoff and duplicate checks when a reservation is submitted.

## Release limits

NextStop is a reservation management project, not an official railway ticketing service. It does not issue rail tickets, process payments, or transfer refunds. The operator must connect a licensed railway inventory source, a payment/refund provider if needed, and publish jurisdiction-appropriate privacy/terms information before accepting real-world transactions. Independent security review, monitoring, support, and a tested restore plan are also needed before a public launch.
