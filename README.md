# Travel Planner

A full-stack web application for planning multi-day trips, organizing daily itineraries, and keeping travel budgets under control. Users can create trips in a guided wizard, attach transports, activities, and restaurants, track expenses in a single trip currency, and manage their accounts securely with JWT, OAuth 2.0, and email verification.

> **Live Demo:** [https://travel-planner-springboot.onrender.com/]
> **Project Specification:** [projectSpecification.pdf](./projectSpecification.pdf)
> 
> **Note on Free-Tier Hosting & Verification Emails:**
> This application is deployed using free-tier services (**Render**, **Neon PostgreSQL**, and **Brevo**).
> - **Initial load time:** Because Render's free tier spins down the server after a period of inactivity, the **first request may take 30–60 seconds** (cold start) to wake up the application and database. Once loaded, subsequent requests will run normally.
> - **Verification email sender:** Due to using Brevo's free tier without a custom verified domain, confirmation emails are sent from a default shared address (e.g., `*@*.brevosend.com`). This is completely safe and expected—just check your spam/promotions folder if you don't see it right away.
## Screenshots

### Landing Page
![Landing Page](./landingpage.png)

### My Trips Dashboard
![My Trips Dashboard](./mytrips.png)

### User Profile
![User Profile](./profile.png)

---

## Key Features

- **Landing Page & Navigation** (`/`)
  Public entry point that adapts the UI based on login state and guards protected routes (`/mytrips`, `/newtrip`, `/profile`) for unauthenticated visitors.
- **Authentication & Account Verification** (`/login`, `/signup`)
  User registration and login with client- and server-side validation, conflict (`409`) handling, email verification with a resend flow, **OAuth 2.0** login, and **JWT / cookie-based** session handling.
- **Trip Dashboard** (`/mytrips`)
  Overview of all user trips with accent-insensitive search, upcoming/past filtering, quick editing, deletion, and custom cover image uploads.
- **Multi-Step Trip Creation Wizard** (`/newtrip`)
  Guided 2-step flow where users define trip details first, then stage transports, activities, restaurants, and expenses before persisting everything together.
- **Detailed Itinerary & Budget View** (`/trips/{id}/view`)
  Dedicated workspace for each trip with inline edit mode, batch saving of newly added items, linked expense editing, and automatic deduplicated cost calculation in the trip's locked currency.
- **User Profile & Preferences** (`/profile`)
  Account management including username/email/bio editing, avatar upload, password changes, trip statistics, and preferred currency settings.

---

## Technical Highlights

Things I focused on implementing cleanly in this project:

- **Circular-reference-safe API design:** Refactored nested entities to flat DTOs using ID references (`tripId`) and explicit `ModelMapper` rules to eliminate Jackson infinite-recursion issues and keep JSON payloads small.
- **Layered Spring Boot architecture:** Clear separation between controllers, transactional services, JPA repositories, mappers, and domain DTOs/entities.
- **Secure session flow:** Combined Spring Security, **OAuth 2.0**, **JWT Bearer tokens**, and cookies, supported by a centralized `authFetch` wrapper on the frontend that handles `401/403` redirects automatically.
- **Containerized setup:** Packaged with **Docker** and **PostgreSQL** for consistent local development and straightforward cloud deployment.

---

## Tech Stack

| Layer | Technologies |
| :--- | :--- |
| **Backend** | Java, Spring Boot, Spring Security, Spring Data JPA, Hibernate, OAuth 2.0, JWT, ModelMapper, Lombok |
| **Database** | PostgreSQL |
| **Frontend** | Thymeleaf, HTML5, CSS3, Vanilla JavaScript (`fetch` API, `localStorage`, cookies) |
| **DevOps & Tools** | Docker, Docker Compose, Maven, Git |

---

## Main REST API Endpoints

| Area | Method & Path | Description |
| :--- | :--- | :--- |
| **Auth** | `POST /api/v1/auth/register` | Register a new account |
| | `POST /api/v1/auth/login` | Authenticate and return a JWT token |
| | `POST /api/v1/auth/resend-verification` | Resend verification email |
| **Users** | `GET /users/{id}` | Fetch user profile |
| | `PUT /users/{id}` | Update profile, avatar, currency, or password |
| **Trips** | `GET /trips` | List trips (supports `?userId=`) |
| | `GET /trips/{id}` | Get single trip details |
| | `POST /trips` | Create a new trip |
| | `PUT /trips/{id}` | Update trip metadata or cover image |
| | `DELETE /trips/{id}` | Delete a trip |
| **Itinerary** | `GET / POST /trips/{id}/transports` | List or add transport entries |
| | `GET / POST /trips/{id}/activities` | List or add activities |
| | `GET / POST /trips/{id}/restaurants` | List or add restaurants |
| | `GET / POST /trips/{id}/expenses` | List or add standalone expenses |
| | `PUT / DELETE /{resource}/{id}` | Update or delete an individual item |

---

## Project Structure

```text
travelplanner/
├── src/main/java/com/example/travelplanner/
│   ├── controllers/        # REST & Thymeleaf view controllers
│   ├── domain/
│   │   ├── dto/            # Flat API DTOs (tripId references)
│   │   └── entities/       # JPA/Hibernate entities
│   ├── mappers/            # ModelMapper Entity <-> DTO mappers
│   ├── repositories/       # Spring Data JPA repositories
│   └── services/impl/      # Transactional business logic
├── src/main/resources/
│   ├── templates/          # Thymeleaf HTML views
│   └── static/js/          # Page-level Vanilla JS modules
├── docker-compose.yml      # App + PostgreSQL setup
└── pom.xml
