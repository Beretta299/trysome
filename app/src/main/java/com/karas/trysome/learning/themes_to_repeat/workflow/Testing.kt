package com.karas.trysome.learning.themes_to_repeat.workflow

/**
 * ============================================================
 *  TESTING — Native Test Applications & Testing Strategy
 * ============================================================
 *
 * ========================================
 *  TEST TYPES IN ANDROID
 * ========================================
 *
 *   1. Unit Tests (src/test/) — run on JVM, fast
 *      - Test pure logic: ViewModels, UseCases, Repositories, Utils
 *      - No Android framework dependencies (or mocked)
 *      - Frameworks: JUnit, MockK/Mockito, Turbine (for Flow)
 *      - Run: ./gradlew testDebugUnitTest
 *
 *   2. Instrumented Tests (src/androidTest/) — run on device/emulator
 *      - Need Android framework (Context, Activity, etc.)
 *      - Slower — deploy APK to device
 *      - Frameworks: AndroidJUnit4, Espresso, Compose Testing
 *      - Run: ./gradlew connectedDebugAndroidTest
 *
 *   3. UI Tests — test user-visible behavior
 *      - Espresso: traditional View-based UI testing
 *      - Compose Test: for Jetpack Compose UI
 *      - End-to-end: test full user flows
 *
 * ========================================
 *  TESTING PYRAMID
 * ========================================
 *
 *         /  UI Tests  \        ← few, slow, expensive
 *        / Integration  \       ← medium
 *       /   Unit Tests   \      ← many, fast, cheap
 *
 *   Aim for: 70% unit, 20% integration, 10% UI
 *
 * ========================================
 *  CREATING TEST APPS FOR SDK TESTING
 * ========================================
 *
 *   When building an SDK/library, create a separate test app:
 *
 *   project/
 *   ├── mylib/           ← your library
 *   ├── testapp/          ← test application that uses the library
 *   │   ├── build.gradle.kts
 *   │   │   dependencies { implementation(project(":mylib")) }
 *   │   └── src/main/
 *   │       └── TestActivity.kt  ← exercises all library features
 *   └── mylib/src/test/    ← unit tests
 *       └── mylib/src/androidTest/  ← instrumented tests
 *
 *   Benefits:
 *     - Test library integration from consumer's perspective
 *     - Verify initialization, API surface, edge cases
 *     - Demo app for documentation
 *     - Manual QA testing
 *
 * Interview one-liner:
 *   "We use unit tests (JVM, fast) for business logic, instrumented tests for
 *    Android-dependent code, and a separate test app for end-to-end SDK validation.
 *    MockK mocks dependencies, Turbine tests Flows, and Espresso/Compose Test
 *    handle UI testing."
 */

// ---- UNIT TEST EXAMPLE (JUnit + MockK) ----

/*
// src/test/java/.../UserViewModelTest.kt

class UserViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()  // replaces Main dispatcher

    private val getUserUseCase: GetUserUseCase = mockk()
    private lateinit var viewModel: UserViewModel

    @Before
    fun setup() {
        viewModel = UserViewModel(getUserUseCase)
    }

    @Test
    fun `when loadUser succeeds, state contains user`() = runTest {
        // Given
        val expectedUser = User(id = 1, name = "Alice")
        coEvery { getUserUseCase(1) } returns Result.success(expectedUser)

        // When
        viewModel.loadUser(1)

        // Then
        assertEquals(expectedUser, viewModel.state.value.user)
        assertEquals(false, viewModel.state.value.isLoading)
    }

    @Test
    fun `when loadUser fails, state contains error`() = runTest {
        // Given
        coEvery { getUserUseCase(1) } returns Result.failure(Exception("Network error"))

        // When
        viewModel.loadUser(1)

        // Then
        assertNotNull(viewModel.state.value.error)
        assertNull(viewModel.state.value.user)
    }
}
*/


// ---- TESTING FLOWS WITH TURBINE ----

/*
@Test
fun `user flow emits loading then success`() = runTest {
    val user = User(id = 1, name = "Alice")
    coEvery { getUserUseCase(1) } returns Result.success(user)

    viewModel.loadUser(1)

    viewModel.state.test {
        val loading = awaitItem()
        assertTrue(loading.isLoading)

        val success = awaitItem()
        assertEquals(user, success.user)
        assertFalse(success.isLoading)

        cancelAndIgnoreRemainingEvents()
    }
}
*/


// ---- MOCKK BASICS ----

/*
// Create mock
val repository: UserRepository = mockk()

// Stub a function
every { repository.getUser(1) } returns User(1, "Alice")

// Stub a suspend function
coEvery { repository.fetchUser(1) } returns User(1, "Alice")

// Verify a call was made
verify { repository.getUser(1) }
coVerify { repository.fetchUser(1) }

// Relaxed mock (returns default values for unstubbed calls)
val relaxedMock: UserRepository = mockk(relaxed = true)

// Capture arguments
val slot = slot<Int>()
every { repository.getUser(capture(slot)) } returns mockk()
repository.getUser(42)
assertEquals(42, slot.captured)

// Spy (partial mock — real implementation + stub specific methods)
val spy = spyk(UserRepositoryImpl())
every { spy.getUser(any()) } returns User(1, "Override")
*/


// ---- INSTRUMENTED TEST (Espresso) ----

/*
// src/androidTest/java/.../LoginActivityTest.kt

@RunWith(AndroidJUnit4::class)
class LoginActivityTest {

    @get:Rule
    val activityRule = ActivityScenarioRule(LoginActivity::class.java)

    @Test
    fun loginButton_displaysErrorOnEmptyEmail() {
        // Type empty email
        onView(withId(R.id.emailInput)).perform(clearText())

        // Click login
        onView(withId(R.id.loginButton)).perform(click())

        // Verify error is shown
        onView(withId(R.id.errorText))
            .check(matches(isDisplayed()))
            .check(matches(withText("Email is required")))
    }

    @Test
    fun loginButton_navigatesToHome_onSuccess() {
        onView(withId(R.id.emailInput)).perform(typeText("user@test.com"))
        onView(withId(R.id.passwordInput)).perform(typeText("password123"))
        onView(withId(R.id.loginButton)).perform(click())

        // Verify navigation to HomeActivity
        intended(hasComponent(HomeActivity::class.java.name))
    }
}
*/


// ---- COMPOSE UI TEST ----

/*
@RunWith(AndroidJUnit4::class)
class GreetingScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun greeting_displaysUserName() {
        composeTestRule.setContent {
            GreetingScreen(userName = "Alice")
        }

        composeTestRule
            .onNodeWithText("Hello, Alice!")
            .assertIsDisplayed()
    }

    @Test
    fun button_click_updatesText() {
        composeTestRule.setContent {
            CounterScreen()
        }

        composeTestRule.onNodeWithText("Count: 0").assertIsDisplayed()
        composeTestRule.onNodeWithText("Increment").performClick()
        composeTestRule.onNodeWithText("Count: 1").assertIsDisplayed()
    }
}
*/


// ---- MAIN DISPATCHER RULE (for unit testing coroutines) ----

/*
class MainDispatcherRule(
    private val testDispatcher: TestDispatcher = UnconfinedTestDispatcher()
) : TestWatcher() {
    override fun starting(description: Description) {
        Dispatchers.setMain(testDispatcher)
    }
    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}
*/


// ---- TEST COVERAGE (Jacoco) ----

/*
// In build.gradle.kts:
android {
    buildTypes {
        debug {
            enableUnitTestCoverage = true
            enableAndroidTestCoverage = true
        }
    }
}

// Run: ./gradlew createDebugCoverageReport
// Report: app/build/reports/coverage/debug/index.html
*/
