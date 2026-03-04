package com.karas.trysome.learning.themes_to_repeat.testing_advanced

/**
 * ============================================================
 *  TESTING STRATEGY — Senior-Level Overview
 * ============================================================
 *
 * Testing Pyramid:
 *        /  E2E Tests  \        ← few, slow, expensive, real device
 *       / Integration   \       ← medium amount
 *      /  Unit Tests     \      ← many, fast, JVM-only
 *
 * Aim for: 70% unit, 20% integration, 10% E2E/UI
 *
 * What to test at each level:
 *   Unit: ViewModels, UseCases, Repositories, Mappers, Validators, Utils
 *   Integration: Repository + DataSource, API + Database, Navigation
 *   E2E: Full user flows (login → main screen → action → result)
 *
 * ========================================
 *  WHAT A SENIOR SHOULD KNOW
 * ========================================
 *
 * 1. Testing philosophy — WHY test, not just HOW
 * 2. Test doubles — Mock vs Stub vs Fake vs Spy
 * 3. Testing coroutines — runTest, TestDispatcher, Turbine
 * 4. Testing Compose — ComposeTestRule, semantics, assertions
 * 5. Testing architecture layers independently
 * 6. TDD basics — Red → Green → Refactor
 * 7. Code coverage — when it matters and when it's misleading
 *
 * Interview one-liner:
 *   "A good testing strategy follows the pyramid: many fast unit tests for business
 *    logic, some integration tests for component interactions, few E2E tests for
 *    critical user flows. Use fakes over mocks when possible for more realistic tests."
 */

// ---- TEST DOUBLES: Mock vs Stub vs Fake vs Spy ----

/*
// STUB — returns hardcoded values, no verification:
class StubUserRepository : UserRepository {
    override suspend fun getUser(id: Int) = User(id, "Stub User")
}

// FAKE — working implementation with shortcuts (in-memory instead of real DB):
class FakeUserRepository : UserRepository {
    private val users = mutableMapOf<Int, User>()

    override suspend fun getUser(id: Int) = users[id] ?: throw NotFoundException()
    override suspend fun saveUser(user: User) { users[user.id] = user }
}

// MOCK — verifies interactions (MockK/Mockito):
val mockRepo: UserRepository = mockk()
coEvery { mockRepo.getUser(1) } returns User(1, "Mock User")
// After test: coVerify { mockRepo.getUser(1) }

// SPY — real implementation + selectively override:
val spyRepo = spyk(RealUserRepository())
coEvery { spyRepo.getUser(999) } returns User(999, "Override")
// getUser(1) calls real implementation, getUser(999) returns override

// WHEN TO USE WHICH:
// Fake > Mock for repositories (more realistic, tests behavior not implementation)
// Mock when you need to verify specific interactions
// Stub for simple dependencies you don't care about
// Spy rarely — usually means your design needs refactoring
*/
