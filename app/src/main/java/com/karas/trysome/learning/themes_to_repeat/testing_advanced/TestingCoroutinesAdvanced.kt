package com.karas.trysome.learning.themes_to_repeat.testing_advanced

/**
 * ============================================================
 *  TESTING COROUTINES — Advanced Patterns
 * ============================================================
 *
 * Key tools:
 *   runTest — test scope with virtual time
 *   StandardTestDispatcher — manual time advancement
 *   UnconfinedTestDispatcher — eager execution (no dispatch)
 *   Turbine — testing Flows
 *   MainDispatcherRule — replace Dispatchers.Main in tests
 *
 * Interview one-liner:
 *   "Test coroutines with runTest for virtual time, Turbine for Flow assertions,
 *    and MainDispatcherRule to replace Dispatchers.Main. Use UnconfinedTestDispatcher
 *    for eager execution, StandardTestDispatcher when you need time control."
 */

// ---- MainDispatcherRule (required for any ViewModel test) ----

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

// Usage:
class MyViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    // Now Dispatchers.Main works in unit tests
}
*/

// ---- StandardTestDispatcher vs UnconfinedTestDispatcher ----

/*
// UnconfinedTestDispatcher — runs coroutines IMMEDIATELY (no queuing):
@Test
fun eagerExecution() = runTest(UnconfinedTestDispatcher()) {
    val flow = MutableStateFlow(0)
    val values = mutableListOf<Int>()

    val job = launch { flow.collect { values.add(it) } }

    flow.value = 1
    assertEquals(listOf(0, 1), values)  // already collected!

    job.cancel()
}

// StandardTestDispatcher — requires manual advancing:
@Test
fun manualAdvancement() = runTest(StandardTestDispatcher()) {
    val flow = MutableStateFlow(0)
    val values = mutableListOf<Int>()

    val job = launch { flow.collect { values.add(it) } }

    advanceUntilIdle()  // must advance for collection to happen
    flow.value = 1
    advanceUntilIdle()
    assertEquals(listOf(0, 1), values)

    job.cancel()
}
*/

// ---- TESTING FLOWS WITH TURBINE ----

/*
// Turbine provides .test {} extension for easy Flow testing:

@Test
fun `stateFlow emits loading then data`() = runTest {
    val viewModel = UserViewModel(FakeUserRepository())

    viewModel.uiState.test {
        // Assert each emission in order:
        assertEquals(UiState.Loading, awaitItem())
        assertEquals(UiState.Success(user), awaitItem())

        // Ensure no more emissions:
        cancelAndIgnoreRemainingEvents()
    }
}

@Test
fun `sharedFlow emits navigation event`() = runTest {
    val viewModel = LoginViewModel(FakeAuthRepository())

    viewModel.events.test {
        viewModel.onLoginClicked()

        assertEquals(NavigateToHome, awaitItem())
        cancelAndIgnoreRemainingEvents()
    }
}

// Turbine with timeout:
@Test
fun `slow emission`() = runTest {
    flowOf(1).onEach { delay(5000) }.test {
        assertEquals(1, awaitItem())  // runTest skips delay
        awaitComplete()
    }
}

// Assert no emissions:
@Test
fun `no events on idle`() = runTest {
    viewModel.events.test {
        expectNoEvents()  // nothing emitted
    }
}
*/

// ---- TESTING ViewModel with REPOSITORY ----

/*
class UserViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var fakeRepository: FakeUserRepository
    private lateinit var viewModel: UserViewModel

    @Before
    fun setup() {
        fakeRepository = FakeUserRepository()
        viewModel = UserViewModel(GetUserUseCase(fakeRepository))
    }

    @Test
    fun `loadUser success updates state`() = runTest {
        // Given
        fakeRepository.addUser(User(1, "Alice"))

        // When
        viewModel.loadUser(1)

        // Then
        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals("Alice", state.user?.name)
            assertFalse(state.isLoading)
            assertNull(state.error)
        }
    }

    @Test
    fun `loadUser failure shows error`() = runTest {
        // Given — no user in repository

        // When
        viewModel.loadUser(999)

        // Then
        viewModel.uiState.test {
            val state = awaitItem()
            assertNull(state.user)
            assertNotNull(state.error)
        }
    }
}
*/

// ---- TESTING withContext DISPATCHER SWITCHING ----

/*
// If your code uses withContext(Dispatchers.IO):
class UserRepository(private val dispatcher: CoroutineDispatcher = Dispatchers.IO) {
    suspend fun getUser(id: Int) = withContext(dispatcher) {
        // database/network call
    }
}

// In test — inject test dispatcher:
val testDispatcher = StandardTestDispatcher()
val repository = UserRepository(dispatcher = testDispatcher)

// This is why you should INJECT dispatchers, never hardcode them
*/
