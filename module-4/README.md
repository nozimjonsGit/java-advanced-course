# Module 4 - Spring Security

Two separate Spring MVC applications, secured with Spring Security. The full task description is
in [Homework.md](Homework.md).

- `security-app` serves `/info`, `/about` and `/admin` to users who log in with their email and
  password, according to their permissions, and blocks an email after three failed logins.
- `secret-provider` shares a secret through a link that opens it once, then deletes it.

Both run in Docker with `docker compose`, next to the PostgreSQL database that stores their users.

## Stack

- Java 25, Spring Boot 4.2.0, Maven (wrapper included)
- Spring MVC with Thymeleaf pages, Spring Security
- Spring Data JPA with PostgreSQL 18, Flyway for the schema
- JUnit 5, Spring Security Test, Testcontainers
- Docker and Docker Compose

## Tasks

| Task | Title | Status | Where to look |
| ---- | ----- | ------ | ------------- |
| 1 | Spring Boot MVC project | Done | `security-app` |
| 2 | `GET /info` with statistics, and its tests | Done | `InfoController`, `InfoService`, `EndpointAccessTests` |
| 3 | Authenticated access to everything, with email and password | Done | `config/SecurityConfig`, `AppUserDetailsService` |
| 4 | Users in a database that is not embedded | Done | PostgreSQL in `compose.yaml`, `entity/AppUser`, `db/migration` |
| 5 | Salted and hashed passwords | Done | `SecurityConfig.passwordEncoder`, [Passwords](#passwords) |
| 6 | `GET /about` without authentication | Done | `AboutController`, `SecurityConfig` |
| 7 | `GET /admin` | Done | `AdminController` |
| 8 | `VIEW_INFO` and `VIEW_ADMIN` permissions, 3 users with different ones | Done | `entity/Permission`, `application-demo.yml` |
| 9 | Own login and logout pages | Done | `LoginController`, `templates/login.html`, `templates/logout.html` |
| 10 | Block an email for 5 minutes after 3 failed logins | Done | `LoginAttemptService`, `security/`, [Brute force protection](#brute-force-protection) |
| 11 | Endpoint that shows blocked users | Done | `GET /admin/blocked-users` in `AdminController` |
| 12 | Secret provider: one-time links to secrets | Done | `secret-provider` |
| 13 | Sender and recipient need the `STANDARD` permission | Done | `secret-provider`: `SecurityConfig` |
| 14 | Docker containers | Done | `Dockerfile`, `compose.yaml` |

## Project structure

```text
module-4/
├── pom.xml                        # Parent: Java and Spring Boot versions, list of applications
├── Dockerfile                     # Builds the image of either application
├── compose.yaml                   # PostgreSQL and both applications
├── docker/postgres/               # Creates the secret_provider database
├── security-app/                  # Tasks 1 to 11, com.epam.module4.securityapp
│   └── src/main/java/.../
│       ├── config/                # Security, properties, demo users
│       ├── controller/            # /info, /about, /admin, login, logout and home pages
│       ├── dto/                   # Response bodies
│       ├── entity/                # AppUser, Permission
│       ├── repository/            # AppUserRepository
│       ├── security/              # Guard against password guessing
│       └── service/               # Users, statistics, failed logins
└── secret-provider/               # Tasks 12 to 14, com.epam.module4.secretprovider
    └── src/main/java/.../
        ├── config/                # Security, properties, demo users
        ├── controller/            # Secret pages, login and logout pages
        ├── dto/                   # SecretForm
        ├── entity/                # AppUser, Permission, Secret
        ├── exception/             # Secret not found, and its page
        ├── repository/            # AppUserRepository, SecretRepository
        └── service/               # Users, secrets, tokens, encryption
```

## Building

Requires Java 25 (`JAVA_HOME` must point to it) and Docker. Run the commands in this README from
this folder.

```bash
./mvnw verify    # build both applications and run their tests
```

The tests run against PostgreSQL in Docker, through Testcontainers.

## Running

### With Docker

```bash
docker compose up -d --build --wait
```

This builds an image for each application and starts them with PostgreSQL:

| Service | URL |
| ------- | --- |
| `security-app` | http://localhost:8080 |
| `secret-provider` | http://localhost:8081 |
| `postgres` | `localhost:55434`, user and password `module4` |

`--wait` returns when every container is healthy:

- PostgreSQL, once it accepts connections over TCP to the `secret_provider` database. Its init
  script creates that database while the server listens on its Unix socket only.
- Each application, once `/actuator/health/readiness` answers `UP`, after Flyway has run and the
  demo users exist. This is the only actuator endpoint, and needs no login.

The `Dockerfile` builds either application, as `APP` names it, with the Maven wrapper, and runs its
jar on a JRE as a user without root rights. The image build skips the tests, which need Docker
themselves. In `compose.yaml`, the secret provider builds its links from
`APP_SECRETS_BASE_URL`, `http://localhost:8081`.

To use other ports, set `SECURITY_APP_PORT`, `SECRET_PROVIDER_PORT` or `DB_PORT`. To stop:

```bash
docker compose down       # keeps the users and secrets
docker compose down -v    # also deletes them
```

### With Maven

Start only the database, then the application you want:

```bash
docker compose up -d --wait postgres
./mvnw -pl security-app spring-boot:run       # http://localhost:8080
./mvnw -pl secret-provider spring-boot:run    # http://localhost:8081
```

Both run with the `demo` profile, which creates the demo users below. The packaged jars create no
users unless a profile asks for them. If `DB_PORT` is set for `docker compose`, set it for the
application as well.

## Security app

### Users

The `demo` profile creates one user for each combination of permissions:

| Email | Password | Permissions |
| ----- | -------- | ----------- |
| `reader@example.com` | `reader-password` | `VIEW_INFO` |
| `admin@example.com` | `admin-password` | `VIEW_ADMIN` |
| `manager@example.com` | `manager-password` | `VIEW_INFO`, `VIEW_ADMIN` |

Emails ignore case and surrounding whitespace.

### Endpoints

| Method | Path | Access | Response |
| ------ | ---- | ------ | -------- |
| `GET` | `/about` | Public | What the application is |
| `GET` | `/info` | `VIEW_INFO` | Statistics: application name, Java version, processors, memory, uptime |
| `GET` | `/admin` | `VIEW_ADMIN` | Greeting with the user's email |
| `GET` | `/admin/blocked-users` | `VIEW_ADMIN` | Blocked emails, and when each block ends |
| `GET` | `/` | Logged in | Home page with the user's permissions and links |
| `GET` | `/login` | Public | Login page |
| `GET` | `/logout` | Logged in | Logout page that asks to confirm |

A browser that is not logged in is sent to the login page. Other clients get `401`, and may log
in with HTTP Basic instead. A user without the permission gets `403`.

```bash
curl -u reader@example.com:reader-password localhost:8080/info
# {"application":"MVC application","javaVersion":"25.0.5.1+2-LTS","availableProcessors":12,"usedMemoryMegabytes":50,"uptimeSeconds":12}

curl -i -u admin@example.com:admin-password localhost:8080/info
# HTTP/1.1 403

curl -u manager@example.com:manager-password localhost:8080/admin/blocked-users
# [{"email":"admin@example.com","blockedUntil":"2026-12-02T18:47:44.925169837Z"}]
```

### Passwords

Passwords are hashed with bcrypt, through Spring Security's `DelegatingPasswordEncoder`. Bcrypt
makes a random 16-byte salt for each password and keeps it in the hash, so the same password gets
a different hash for each user, and the salt needs no column of its own. A stored hash looks like
`{bcrypt}$2a$10$<22 characters of salt><31 characters of hash>`. The `{bcrypt}` prefix lets a
stronger algorithm replace bcrypt later without making the existing hashes unreadable.

### Brute force protection

Three failed logins in a row block the email for 5 minutes:

- The block applies to the login page and to HTTP Basic alike. While it lasts, even the right
  password is rejected, and the login page says that the email is blocked.
- A failed login is remembered for 5 minutes, and a successful login forgets the failures.
- The third failed login already answers that the email is blocked.
- Emails that belong to no user are blocked the same way, so the block does not reveal which
  accounts exist.
- Logins that are rejected because the email is blocked do not extend the block.
- Logins sent at the same time cannot get past the limit: of many parallel guesses, three are
  checked and the rest are rejected as blocked.

How it works:

1. `BlockedEmailAuthenticationProvider` wraps the provider that checks the password. Before the
   check, it counts the login in `LoginAttemptService`, which rejects it if the email is blocked.
   Each login counts as failed from that moment until it succeeds, so parallel logins cannot all
   pass while the slow bcrypt hash is computed.
2. A successful login forgets the failures. A failed login that reaches the limit is reported as
   a block, with `LockedException`, and the login page shows the block message.
3. `LoginAttemptService` keeps the counts in memory, in a Caffeine cache that drops each entry
   when its block ends or its failures are forgotten. The blocks are lost when the application
   restarts.

Memory stays bounded however many emails an attacker makes up: the cache keeps at most 10,000
emails, forgetting the least used first, and does not count emails longer than 254 characters,
which no user can have. Made-up emails that are blocked do appear in `/admin/blocked-users`, until
their block ends.

| Property | Default | Purpose |
| -------- | ------- | ------- |
| `app.login-attempts.max-failures` | `3` | Failed logins in a row that block an email |
| `app.login-attempts.block-duration` | `5m` | How long the block lasts, and how long a failed login is remembered |
| `app.login-attempts.max-tracked-emails` | `10000` | How many emails to count failed logins for |

## Secret provider

### Users

The `demo` profile creates these users:

| Email | Password | Permissions |
| ----- | -------- | ----------- |
| `alice@example.com` | `alice-password` | `STANDARD` |
| `bob@example.com` | `bob-password` | `STANDARD` |
| `carol@example.com` | `carol-password` | None: can log in, but gets `403` everywhere else |

### Sharing a secret

1. Alice logs in at http://localhost:8081, writes the secret, and gets a link such as
   `http://localhost:8081/secrets/1A2PK2S87ixKx_h5CGUPtRkcZGSUdZLRXEXZN1wORZ8`.
2. Bob opens the link and logs in. The page asks him to confirm, so that a link preview cannot
   open the secret by fetching the link.
3. Bob confirms and sees the secret. It is deleted at the same moment, and the link now shows
   "Secret not found".

Senders and recipients both need the `STANDARD` permission. A secret can have up to 10,000
characters. A secret that nobody opens within 7 days is deleted.

### How secrets are stored

- The token in the link has 256 random bits from `SecureRandom`, so links cannot be guessed.
- The token is never stored. The database keeps its SHA-256 hash, to find the secret.
- The secret is encrypted with AES-GCM, under a key that HKDF-SHA256 derives from the token. So
  the database and its backups reveal no secret without its link, and the application has no key
  of its own to manage or lose.
- Opening a secret reads its row with `SELECT ... FOR UPDATE` and deletes it in the same
  transaction. If two requests open the same link at once, the second waits for the first, then
  finds no secret.
- Pages send `Referrer-Policy: no-referrer`, so a link on a secret's page does not pass its token
  on to another site.
- Links start with `app.secrets.base-url` when it is set. Otherwise they use the address of the
  request, which a client can change with its `Host` header, so set it in any real deployment.

| Property | Default | Purpose |
| -------- | ------- | ------- |
| `app.secrets.ttl` | `7d` | How long a secret waits to be opened |
| `app.secrets.cleanup-interval` | `1h` | How often to delete the secrets that expired |
| `app.secrets.base-url` | Not set | Address that links start with, such as `https://secrets.example.com` |

## Tests

`./mvnw verify` runs the tests of both applications, against PostgreSQL in Docker.

| Application | Level | Tests |
| ----------- | ----- | ----- |
| `security-app` | Unit | `LoginAttemptServiceTests`: blocks, expiry, the size limit and parallel logins, `BlockedEmailAuthenticationProviderTests`, `InfoServiceTests`, `DurationTextTests`, `LoginAttemptPropertiesTests` |
| `security-app` | Integration | `EndpointAccessTests`: who may call each endpoint, `LoginPageTests`: login, logout and home pages, `BruteForceProtectionTests`: blocking through both login methods, `PasswordStorageTests`: salted hashes in the database, `ErrorPageTests`: the access denied page, from a running server |
| `secret-provider` | Unit | `SecretTokensTests`, `SecretCipherTests`, `SecretLinksTests`, `SecretPropertiesTests` |
| `secret-provider` | Integration | `SecretServiceTests`: secrets are encrypted and open once, even when two requests race, `SecretExpiryTests`, `SecretPagesTests`: the whole flow and who may use it, with users from the database, `ErrorPageTests`: the access denied page, from a running server |
