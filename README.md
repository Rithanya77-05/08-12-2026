# BookShelf — Library Management System

A full-stack library app. Members browse and search books, borrow them and return them. Admins manage the catalogue and see every loan.

## Stack

- **Frontend:** React 18 + Vite + Axios
- **Backend:** Java 21, Spring Boot 3.5, Spring Web, Spring Data JPA, Spring Security
- **Security:** BCrypt password hashing, JWT bearer authentication, role-based access (`ADMIN`, `MEMBER`)
- **Database:** MySQL 8
- **DevOps:** Dockerfiles, Docker Compose, GitHub Actions CI, Spring Boot Actuator

## Features

- Register and log in (JWT)
- Browse the catalogue, search by title or author, filter by genre
- Borrow a book (14-day loan, max 5 books at a time, one copy per book per member)
- Return a book; available copies update automatically
- "My loans" with Active / Overdue / Returned status
- Admin: add, edit and delete books, see **all** loans, return on behalf of members
- Dashboard counters: titles, copies available, books on loan, overdue

## Demo accounts

On first start (empty database) the app creates sample books and one admin:

| Role  | Email                 | Password      |
|-------|-----------------------|---------------|
| Admin | `admin@bookshelf.com` | `Admin@12345` |

New sign-ups are always `MEMBER`. Demo data is for development only: set `SEED_DEMO_DATA=false` and change the admin password before any real use.

## Run with Docker

Docker Desktop must be running.

```bash
docker compose up --build
```

- App: http://localhost:3000
- Backend API: http://localhost:8080
- MySQL: localhost:3307

Stop: `docker compose down` (add `-v` to also delete the database volume).

## Run locally without Docker

Requirements: Java 21+, Maven 3.9+, Node.js 20+, MySQL 8+.

**Backend** (works great in IntelliJ IDEA: open the `backend` folder and run `BookShelfApplication`)

```bash
cd backend
mvn spring-boot:run
```

The default database settings are in `backend/src/main/resources/application.properties` (user `root`, password `1234`, database `bookshelf` is created automatically). Override with `DB_USERNAME`, `DB_PASSWORD`, `DB_URL`.

**Frontend**

```bash
cd frontend
npm install
npm run dev
```

Open http://localhost:5173 (API calls are proxied to port 8080).

## Tests

```bash
cd backend && mvn test          # service + JWT unit tests
cd frontend && npm run test:run # UI tests
```

## API overview

| Method | Endpoint                    | Access        | Purpose                                   |
|--------|-----------------------------|---------------|-------------------------------------------|
| POST   | `/api/auth/register`        | Public        | Create a member account                   |
| POST   | `/api/auth/login`           | Public        | Get a JWT                                 |
| GET    | `/api/auth/me`              | Authenticated | Current user                              |
| GET    | `/api/books?q=`             | Authenticated | List / search books                       |
| GET    | `/api/books/{id}`           | Authenticated | Book details                              |
| POST   | `/api/books`                | Admin         | Add a book                                |
| PUT    | `/api/books/{id}`           | Admin         | Update a book                             |
| DELETE | `/api/books/{id}`           | Admin         | Delete a book (only if it has no history) |
| GET    | `/api/loans`                | Authenticated | Own loans (admin: all loans)              |
| POST   | `/api/loans/borrow/{bookId}`| Authenticated | Borrow a book                             |
| PUT    | `/api/loans/{id}/return`    | Owner / Admin | Return a book                             |

Protected endpoints need the header `Authorization: Bearer <JWT>`. A Postman collection is in `docs/`.

## Project structure

```text
BookShelf/
├── backend/
│   └── src/main/java/com/bookshelf/
│       ├── controller/   REST endpoints
│       ├── service/      business rules (borrow, return, search)
│       ├── model/        User, Book, Loan entities
│       ├── repository/   Spring Data JPA
│       ├── dto/          request / response records
│       ├── security/     JWT util and filter
│       ├── config/       security config, demo data seeder
│       ├── enums/        Role
│       └── exception/    global error handling
├── frontend/
│   └── src/              React app (App.jsx, api.js, styles.css, tests)
├── docs/                 Postman collection
├── .github/workflows/    CI
└── docker-compose.yml
```

## Security notes

- Passwords are stored as BCrypt hashes.
- The JWT secret comes from `JWT_SECRET`. Replace the development default before deploying.
- CORS is limited to `FRONTEND_ORIGIN`.
- Educational project: before production add refresh tokens, rate limiting, HTTPS, database migrations and more tests.
