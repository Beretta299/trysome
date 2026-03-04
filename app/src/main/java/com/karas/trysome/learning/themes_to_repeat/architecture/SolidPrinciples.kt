package com.karas.trysome.learning.themes_to_repeat.architecture

/**
 * ============================================================
 *  SOLID PRINCIPLES — With Android Examples
 * ============================================================
 *
 * S — Single Responsibility
 *   One class = one reason to change
 *   ViewModel doesn't do networking, UseCase doesn't format dates
 *
 * O — Open/Closed
 *   Open for extension, closed for modification
 *   Add new AnalyticsProvider class, don't add new `when` branch
 *
 * L — Liskov Substitution
 *   Any implementation of interface works without breaking callers
 *   RemoteUserRepo / CachedUserRepo / FakeUserRepo all work in UseCase
 *
 * I — Interface Segregation
 *   Small focused interfaces, not one god interface
 *   Authenticator, ProfileManager, AccountManager — not UserActions with 10 methods
 *
 * D — Dependency Inversion
 *   Depend on abstractions, not implementations
 *   ViewModel depends on UserRepository (interface), not RetrofitUserRepository
 *
 * Interview one-liner:
 *   "SOLID: Single responsibility per class, extend via new classes not modifying old,
 *    implementations are interchangeable, interfaces are small and focused, depend on
 *    abstractions not concrete classes. This is the foundation of Clean Architecture and DI."
 */
