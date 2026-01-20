# Real-Time Disaster Response, Reporting, and Control System

Real-Time Disaster Response, Reporting, and Control System for the Rwanda Red Cross

## Project Overview
A web-based, mobile-responsive platform to enable citizens to report disasters in real time and allow Rwanda Red Cross officers to verify, monitor, and respond to incidents via an interactive dashboard with geolocation mapping and real-time analytics.

This repository contains a Spring Boot application (Java) with Thymeleaf front-end templates, integrated mapping, WebSocket-based real-time updates, and support for reporting/export via JasperReports.

## Key Objectives
- Provide a real-time, mobile-responsive platform for reporting and managing disaster incidents.
- Allow citizens to submit detailed reports (text, photo, GPS).
- Enable disaster officers to validate and assign incidents to field responders.
- Support responders in updating status and uploading on-site data.
- Present administrators with live dashboards, charts, and GIS maps.
- Maintain role-based access control and secure authentication.
- Generate automated reports (PDF/Excel) for review and evaluation.

## User Roles
- Administrator: top-level manager; manages users/roles, oversees analytics and reports.
- Disaster Officer: validates incoming reports, assigns responders, tracks operations.
- Field Responder: receives assignments, updates incident status, uploads on-site media.
- Citizen Reporter: public users who submit incident reports.

## Functional Highlights
- Secure login and role-based access (Spring Security).
- Citizens submit reports with type, description, GPS coords and photos.
- Duplicate detection for nearby/time-proximate reports.
- Lifecycle for reports: Received → Verified → Responding → Resolved → Closed.
- Interactive Google Maps showing live markers with color-coded statuses.
- Real-time updates via WebSocket (or AJAX fallback).
- Notifications (WebSocket push or email) to responders/admins.
- Analytics dashboards and exportable reports (JasperReports / Chart.js).
- Fully responsive UI (Bootstrap 5 / Tailwind CSS compatible).

## Project Structure (high level)
- `src/main/java/org/rrc/disaster_response_system/` - Java source code (controllers, services, entities, repos, websocket config)
- `src/main/resources/templates/` - Thymeleaf templates (HTML pages)
- `src/main/resources/static/` - static assets: `main.js`, `map.js`, `style.css`
- `pom.xml` - Maven build file

## Prerequisites
- Java 17+ (match project's configured JDK in `pom.xml`)
- Maven (or use bundled `mvnw.cmd` on Windows)
- MySQL 8 (or compatible RDBMS)
- Google Maps API key (for Maps and geo-tagging)
- (Optional) JasperReports runtime if using external report servers; otherwise dependencies will be managed by Maven

## Configuration
Edit `src/main/resources/application.properties` (or provide external configuration) with database and API keys. Example values (do not commit secrets):

spring.datasource.url=jdbc:mysql://localhost:3306/disaster_db?useSSL=false&serverTimezone=UTC
spring.datasource.username=your_db_user
spring.datasource.password=your_db_password
spring.jpa.hibernate.ddl-auto=update

# Google Maps
app.maps.apiKey=YOUR_GOOGLE_MAPS_API_KEY

# Mail (if enabling email notifications)
spring.mail.host=smtp.example.com
spring.mail.port=587
spring.mail.username=...
spring.mail.password=...

Notes:
- For production, prefer environment variables or an externalized secrets manager. The app can read properties from OS env or system properties.

## Build and Run (Windows PowerShell)
Use the bundled Maven wrapper to build and run locally.

```powershell
# Build
.\mvnw.cmd -DskipTests package

# Run (using Spring Boot plugin)
.\mvnw.cmd spring-boot:run

# Or run the packaged jar after building
java -jar target\*.jar
```

## Database Setup
- Create a MySQL database (e.g., `disaster_db`) and ensure the user has the correct privileges.
- The app is configured to auto-update schema with `spring.jpa.hibernate.ddl-auto=update` for development; for production use migrations (Flyway or Liquibase).

## Google Maps Integration
- Obtain an API key from Google Cloud Console and enable Maps JavaScript API and Geocoding API.
- Set the key in `application.properties` or inject it into templates via Thymeleaf (do not expose secret on public repos).
- `src/main/resources/static/map.js` contains map initialization logic—ensure it reads the API key or the key is embedded in the page template following secure practices.

## Real-time Updates and Notifications
- WebSocket support is present in `WebSocketConfig.java` and `NotificationSocketController.java`.
- Ensure the front-end subscribes to the notification endpoint (see `main.js` / `map.js`) to receive live updates.

## Reporting and Exports
- JasperReports can be used to generate PDF/Excel exports. Add Jasper templates (`.jrxml`) under resources and use a reporting service to compile/fill/export.
- Check/extend `NotificationService` or create a `ReportService` to assemble data for Jasper.

## Testing
- Add unit tests for services and controllers under `src/test/java`.
- Run tests with:

```powershell
.\mvnw.cmd test
```

## Next Recommended Steps (prioritized)
1. Harden authentication and role-based access (`SecurityConfig.java`) and add password encoding + session/JWT handling.
2. Add/verify Maven dependencies: JasperReports, Spring WebSocket, Chart.js integration libraries.
3. Implement duplicate-report detection logic in `DisasterReportService`.
4. Improve the responsive UI for `incident-map.html` and mobile controls.
5. Add report export endpoints and sample Jasper template(s).
6. Add Dockerfile and `docker-compose.yml` with MySQL for local development.

## Useful Commands (Windows PowerShell)
```powershell
# Run the app locally
.\mvnw.cmd spring-boot:run

# Package
.\mvnw.cmd -DskipTests package

# Run tests
.\mvnw.cmd test
```

## Where to get help
- Code is under `src/main/java/org/rrc/disaster_response_system/`
- Templates in `src/main/resources/templates/`
- Static JS/CSS in `src/main/resources/static/`

## Completion & Verification
- README created to capture the system specification and actionable next steps.

---

If you'd like, I can now:
- Update `pom.xml` to include JasperReports and Spring WebSocket dependencies, and open a PR-style edit.
- Implement authentication improvements in `SecurityConfig.java` and add password encoding.
- Wire Google Maps API key into the templates and update `map.js` for responsive behavior.

Tell me which of the next steps you'd like me to start, or I can start automatically with updating Maven dependencies and security.
