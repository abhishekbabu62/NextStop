# NextStop Railway Reservation

NextStop is a railway reservation web app built with Java 21, Spring Boot, PostgreSQL, and HTML/CSS/JavaScript. The customer interface is hosted on GitHub Pages; the Java API and database run separately.

## Features in the current web app

### Customer portal
- Create an account and sign in with a username and password.
- Search train schedules by source, destination, journey date, and travel class.
- View train times, status remarks, fare, class availability, and waiting-list availability.
- Review a reservation before confirming it; reservations are recorded without processing payment.
- View booking history, check reservation status by PNR, and cancel eligible bookings.
- Manage profile, password, appearance, support, terms, and account history from customer settings.

### Admin portal
- Sign in with an administrator account and role-based access.
- Create, edit, archive, and delete train schedules; manage dates, routes, times, classes, fares, capacity, and status remarks.
- Import and export train schedules as JSON.
- Search and sort reservations, cancel individual reservations or all reservations for a selected train, and record refund initiation/status.
- Manage administrator accounts, review admin activity, and configure site settings.
- administrative username: nextstop_owner
- administrative password: Admin@2006

### Shared behavior
- Light/dark appearance preference and responsive pages.
- Duplicate-account and duplicate-booking checks, input validation, booking cutoffs, seat allocation, waiting-list promotion, and cancellation refund calculations.
- Password show/hide, session sign-in, CSRF protection, login throttling, and security headers.

## Current service boundaries

NextStop records reservations; it does not issue official railway tickets, collect payments, or transfer refunds. Train schedules and status notices are entered by administrators; no live railway inventory feed is connected. Email and SMS verification, password-reset messages, and booking/cancellation email notifications are not present in this release.

## Deployment

GitHub Pages hosts the static frontend from `docs/`. The Java backend and PostgreSQL database must remain available separately. The frontend API origin is configured in `docs/js/deployment-config.js`. Follow [GITHUB_PAGES_DEPLOY.md](GITHUB_PAGES_DEPLOY.md) for Pages setup.

For local development on Windows, run `start_nextstop.bat` and open `http://127.0.0.1:8080/`. Do not use VS Code Live Server for the full app; it does not run the Java API or database.

## Technology

- Java 21 and Spring Boot
- PostgreSQL with Flyway migrations; H2 for local development
- HTML, CSS, Bootstrap, and browser JavaScript
- Handwritten Java min-heap and FIFO queue implementations for seat allocation and waiting-list promotion
