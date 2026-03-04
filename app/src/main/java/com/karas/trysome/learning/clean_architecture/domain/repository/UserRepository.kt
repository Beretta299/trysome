package com.karas.trysome.learning.clean_architecture.domain.repository

import com.karas.trysome.learning.clean_architecture.domain.model.User

/**
 * =====================================================
 * REPOSITORY INTERFACE — Defined in Domain Layer
 * =====================================================
 *
 * This is the KEY to dependency inversion:
 * - Domain defines WHAT data operations are available (this interface)
 * - Data layer defines HOW they're implemented (UserRepositoryImpl)
 *
 * The domain layer doesn't know (or care) whether data comes from:
 * - REST API (Retrofit)
 * - Local database (Room)
 * - In-memory cache
 * - File system
 *
 * This makes the domain layer independent and testable.
 * In tests, you can provide a fake implementation.
 */
interface UserRepository {

    /**
     * Get a user by ID.
     * Returns null if user not found.
     */
    suspend fun getUser(id: String): User?

    /**
     * Get all users.
     * May return cached data or fresh data depending on implementation.
     */
    suspend fun getUsers(): List<User>

    /**
     * Save or update a user.
     */
    suspend fun saveUser(user: User)

    /**
     * Delete a user by ID.
     * Returns true if user was deleted, false if not found.
     */
    suspend fun deleteUser(id: String): Boolean
}

/**
 * BENEFITS OF REPOSITORY INTERFACE IN DOMAIN:
 *
 * 1. Testability:
 *    class FakeUserRepository : UserRepository {
 *        private val users = mutableMapOf<String, User>()
 *        override suspend fun getUser(id: String) = users[id]
 *        // ... easy to test without real DB/API
 *    }
 *
 * 2. Flexibility:
 *    You can swap implementations without changing domain/presentation:
 *    - Dev: FakeUserRepository (in-memory)
 *    - Prod: UserRepositoryImpl (API + Room cache)
 *    - Test: MockUserRepository (Mockito/MockK)
 *
 * 3. Dependency Inversion:
 *    Presentation → Domain (interface) ← Data (implementation)
 *    High-level modules don't depend on low-level modules.
 *    Both depend on abstractions (this interface).
 */
