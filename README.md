# Fleet Desk

Rental management for a fictional vehicle rental company: reservations, pickups, returns and
invoices in one place. Release 1.0 serves one branch and is used by employees only.

Java 21, Spring Boot 4.2, Thymeleaf, PostgreSQL.

**Requirements and design:** [Fleet Desk: Start here](https://moundou.atlassian.net/wiki/spaces/FD/pages/43581465) on Confluence.
Every rule has an ID, such as `Auth.Login-3`. Search the code for it to find where the rule is
enforced and tested.

## What works today

The foundation only. An employee can sign in with Google and sees a home page with their roles.
The database already refuses to promise one vehicle twice for the same moment, but no screen
uses that yet.

## Run it

You need Java 21, Maven and Docker, plus a Google OAuth client whose redirect address is
`http://localhost:8080/login/oauth2/code/google`.

    docker compose up -d
    export GOOGLE_CLIENT_ID=...  GOOGLE_CLIENT_SECRET=...
    export FIRST_ADMIN_EMAIL=you@gmail.com
    mvn spring-boot:run -Dspring-boot.run.profiles=local

Without Docker, on a Mac with Homebrew's PostgreSQL 16 and Java 21, replace the first line with:

    export JAVA_HOME="$(brew --prefix openjdk@21)/libexec/openjdk.jdk/Contents/Home"
    brew services start postgresql@16
    createuser fleetdesk && createdb -O fleetdesk fleetdesk      # once

Then open http://localhost:8080. `FIRST_ADMIN_EMAIL` registers the first system administrator
when the database has no employees, and does nothing afterwards.

| Variable | Needed | Meaning |
|---|---|---|
| `DATABASE_URL` | Outside the `local` profile | JDBC address, such as `jdbc:postgresql://host/fleetdesk` |
| `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` | Outside the `local` profile | Database credentials |
| `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET` | To sign in | The OAuth client |
| `FIRST_ADMIN_EMAIL` | On an empty database | The first system administrator |
| `PORT` | No | Defaults to 8080 |

## Test it

    mvn test                           # fast suite: no database
    mvn verify -DskipUnitTests=true    # slow suite: real PostgreSQL, needs Docker

Without Docker, point the slow suite at a PostgreSQL 16 database. **Its contents are erased.**
bank-app reads the same variable, so set it per terminal window rather than in `~/.zshrc`.

    createdb -O fleetdesk fleetdesk_it                           # once
    export IT_DATABASE_URL='jdbc:postgresql://localhost:5432/fleetdesk_it?user=fleetdesk'
    mvn verify -DskipUnitTests=true

## Rules of the code

- One package per module, as in the [Architecture overview](https://moundou.atlassian.net/wiki/spaces/FD/pages/43778100). `web` calls services; services call repositories. No module reads another's tables.
- Services decide who may do what, and read the employee's roles from the database each time. `SecurityConfig` is only the outer wall.
- Money is whole cents. Periods include their start and exclude their end. Times are stored in UTC.
- What can be derived is not stored: there is no "available" or "on rent" column.
- A merged migration is never edited. A change is a new file in `src/main/resources/db/migration`.
