# 🧭 **Technical Guide – Task Management System**

---

# 1. **Tech Stack**

## Frontend

* **React**
* **TypeScript**
* **React Query** (server state management)

---

## Backend

* **NestJS**
* **JWT Authentication**
* **Prisma ORM**

---

## Database

* **PostgreSQL**

---

## Tooling

* Git (feature branch workflow)
* API testing tool (Postman / REST Client)

---

# 2. **Key Technical Decisions**

---

## 2.1 Server State Management

### ✅ Use: React Query

### ❌ Do NOT use: Redux for this project

**Reason:**

* Most data comes from APIs (server state)
* React Query handles:

  * caching
  * loading/error states
  * synchronization after mutations

👉 Developers must understand the difference:

* Server state ≠ Client state

---

## 2.2 ORM Choice

### ✅ Use: Prisma

### ❌ Avoid: TypeORM (for this training)

**Reason:**

* Prisma is explicit and type-safe
* Easier for juniors to understand and debug
* Reduces hidden behavior (“magic”)

---

# 3. **Frontend – Required Techniques**

---

## ⚛️ React Fundamentals

* Functional components only
* Hooks:

  * `useState`
  * `useEffect`
* Component composition

---

## 🔄 Data Fetching

* Use React Query for all API calls
* No direct API calls inside components

---

## 🧠 State Management

* Server state → React Query
* UI state → `useState` (or lightweight alternative if needed)

---

## 🧾 TypeScript (Mandatory)

* Define types for:

  * API responses
  * Component props
* Do not use `any`

---

## 🧩 Code Structure

* Organize by **feature/module** (auth, project, task)
* Separate:

  * UI components
  * logic (custom hooks)

---

## ⚠️ Must Achieve

* Reusable components
* Clean separation of concerns
* Proper handling of loading & error states

---

# 4. **Backend – Required Techniques**

---

## 🧱 NestJS Core Concepts

* Modular architecture
* Controller / Service separation
* Dependency Injection

---

## 🔐 Authentication

* JWT-based authentication
* Protect routes using Guards

---

## 📦 API Design

* Follow RESTful conventions
* Use proper HTTP methods:

  * GET / POST / PATCH / DELETE

---

## 🧾 Validation

* Use DTOs for input validation
* Validate all incoming requests

---

## 🧠 Business Logic

* Must be implemented in **Service layer**
* Controllers should remain thin

---

## ⚠️ Must Achieve

* Clean architecture (clear separation of layers)
* Reusable service logic
* Consistent error handling

---

# 5. **Database – Required Techniques**

---

## 🗄 ORM Usage

* Use Prisma for all database interactions

---

## 🧠 Data Modeling

* Design relationships:

  * User → Project → Task

---

## 🔍 Querying

* Implement:

  * CRUD operations
  * Filtering
  * Basic pagination

---

## ⚠️ Must Achieve

* Understand schema design
* Avoid inefficient or redundant queries

---

# 6. **Fullstack Integration**

---

## 🔄 End-to-End Flow

* Connect frontend with real backend APIs
* Handle authentication token correctly

---

## ⚠️ Must Achieve

* Complete flow:

  * Login → Create Project → Create Task → Update Task

---

# 7. **Code Quality Requirements**

---

## ✅ Required

* Clear and meaningful naming
* Small, focused functions (single responsibility)
* Reusable logic

---

## ❌ Not Allowed

* Hardcoded data
* Duplicate logic
* Ignoring error handling

---

# 8. **Git Workflow**

---

## 🌿 Branch Strategy

* Use `feature/*` branches

---

## 📌 Requirements

* One feature per branch
* Pull Request required for every feature
* Code review is mandatory

---

# 9. **Definition of Done**

A feature is considered complete when:

* ✅ Functionality works correctly
* ✅ No console or runtime errors
* ✅ Proper error handling implemented
* ✅ Code is clean and readable
* ✅ Code has been reviewed

---