package com.karas.trysome.learning.clean_architecture

/**
 * =====================================================
 * CLEAN ARCHITECTURE — Overview
 * =====================================================
 *
 * WHY THIS MATTERS:
 * Clean Architecture organizes code into layers with clear responsibilities
 * and dependency rules. It makes code testable, maintainable, and independent
 * of frameworks. This is a top Android interview topic.
 *
 * WHAT YOU'LL LEARN:
 * - The three layers: Domain, Data, Presentation
 * - The Dependency Rule (inward only)
 * - How layers communicate
 * - Degrees of Clean Architecture adoption
 *
 * Reference: https://habr.com/ru/companies/mobileup/articles/335382/
 *
 * =====================================================
 * THE THREE LAYERS
 * =====================================================
 *
 *   ┌─────────────────────────────────────────────┐
 *   │           PRESENTATION LAYER                 │
 *   │  (ViewModel, UI State, Compose/XML)          │
 *   │  Depends on: Domain                          │
 *   │                                               │
 *   │  Responsibilities:                            │
 *   │  - Display data to the user                   │
 *   │  - Handle user interactions                   │
 *   │  - Map domain models to UI models             │
 *   │  - Manage UI state (loading, error, success)  │
 *   └──────────────────┬──────────────────────────┘
 *                      │ uses
 *   ┌──────────────────▼──────────────────────────┐
 *   │              DOMAIN LAYER                    │
 *   │  (Use Cases, Models, Repository interfaces)  │
 *   │  Depends on: NOTHING (pure Kotlin)           │
 *   │                                               │
 *   │  Responsibilities:                            │
 *   │  - Define business logic (Use Cases)          │
 *   │  - Define domain models                       │
 *   │  - Define repository interfaces (contracts)   │
 *   │  - NO Android dependencies!                   │
 *   └──────────────────┬──────────────────────────┘
 *                      │ implements
 *   ┌──────────────────▼──────────────────────────┐
 *   │               DATA LAYER                     │
 *   │  (Repository impl, API, Database, DataSource) │
 *   │  Depends on: Domain                          │
 *   │                                               │
 *   │  Responsibilities:                            │
 *   │  - Implement repository interfaces            │
 *   │  - Manage data sources (API, DB, cache)       │
 *   │  - Map API/DB models to domain models         │
 *   │  - Handle caching strategy                    │
 *   └─────────────────────────────────────────────┘
 *
 * =====================================================
 * THE DEPENDENCY RULE
 * =====================================================
 *
 * Dependencies point INWARD only:
 *
 *   Presentation → Domain ← Data
 *
 * - Domain knows NOTHING about Presentation or Data
 * - Presentation depends on Domain (uses Use Cases, observes models)
 * - Data depends on Domain (implements repository interfaces)
 * - Data and Presentation NEVER depend on each other
 *
 * This is achieved through DEPENDENCY INVERSION:
 * Domain defines interfaces (e.g., UserRepository)
 * Data provides implementations (e.g., UserRepositoryImpl)
 * Presentation receives implementations via DI (Hilt/Koin)
 *
 * =====================================================
 * DEGREES OF ADOPTION
 * =====================================================
 *
 * You don't have to go "full clean" — here are levels of adoption:
 *
 * Level 1 — BASIC SEPARATION:
 *   ViewModel + Repository. No use cases.
 *   Good for: small apps, MVPs, prototypes.
 *
 * Level 2 — USE CASES:
 *   ViewModel → UseCase → Repository.
 *   Use cases encapsulate business logic.
 *   Good for: medium apps with some business rules.
 *
 * Level 3 — FULL CLEAN:
 *   Separate modules (domain, data, presentation).
 *   Domain is a pure Kotlin module (no Android deps).
 *   Repository interfaces in domain, implementations in data.
 *   Good for: large apps, teams, long-lived projects.
 *
 * Level 4 — MULTI-MODULE:
 *   Each feature has its own module with all 3 layers.
 *   Shared domain module for common models.
 *   Good for: very large apps with multiple teams.
 *
 * =====================================================
 * COMMON MISTAKES
 * =====================================================
 *
 * 1. Anemic Use Cases:
 *    class GetUserUseCase(private val repo: UserRepository) {
 *        suspend operator fun invoke(id: String) = repo.getUser(id) // Just delegates!
 *    }
 *    This is OK for simple cases — the use case still provides a stable API
 *    and a place to add business logic later.
 *
 * 2. Leaking Framework Types:
 *    Domain layer using LiveData, Context, or Android classes.
 *    Domain should be pure Kotlin — use Flow instead of LiveData.
 *
 * 3. Skipping the Repository Pattern:
 *    ViewModel directly calling Retrofit/Room.
 *    This couples presentation to data implementation.
 *
 * 4. Over-engineering:
 *    Full Clean Architecture for a todo app.
 *    Match complexity to project size.
 *
 * =====================================================
 * INTERVIEW TIPS
 * =====================================================
 *
 * Q: "Explain Clean Architecture layers."
 * A: Three layers: Domain (business logic, pure Kotlin), Data (repositories,
 *    APIs, DB), Presentation (ViewModels, UI). Dependencies point inward —
 *    Domain knows nothing about the other layers.
 *
 * Q: "Why use Use Cases?"
 * A: They encapsulate business logic in reusable, testable units.
 *    Multiple ViewModels can share the same use case.
 *    They prevent ViewModels from becoming bloated "God objects".
 *
 * Q: "How do you handle the dependency rule?"
 * A: Dependency Inversion — domain defines interfaces (ports),
 *    data provides implementations (adapters). DI framework (Hilt)
 *    wires them together at runtime.
 *
 * See the sub-packages (domain/, data/, presentation/, analytics/)
 * for working code examples.
 */

fun main() {
    println("Clean Architecture Overview")
    println("===========================")
    println()
    println("Layers: Presentation → Domain ← Data")
    println("Dependency Rule: Dependencies point INWARD only")
    println()
    println("See sub-packages for implementation examples:")
    println("  domain/      — Models, Repository interfaces, Use Cases")
    println("  data/        — Repository implementations, Data Sources")
    println("  presentation/ — ViewModel consuming Use Cases")
    println("  analytics/   — Clean analytics integration example")
}
