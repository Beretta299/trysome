package com.karas.trysome.learning.themes_to_repeat.compose

/**
 * ============================================================
 *  JETPACK COMPOSE — NAVIGATION
 * ============================================================
 *
 * Navigation in Compose uses the Navigation Component with a Compose-specific
 * artifact. Routes are strings (like URLs) instead of Fragment classes.
 *
 * Key components:
 *   NavHost — container that displays destinations
 *   NavController — manages navigation state and back stack
 *   composable("route") — defines a destination
 *
 * Type-safe navigation (Compose Navigation 2.8+):
 *   Uses @Serializable data classes/objects for routes instead of strings.
 *
 * Interview one-liner:
 *   "Compose Navigation uses NavHost + NavController with string routes or
 *    type-safe serializable routes (2.8+). NavController manages back stack,
 *    arguments are passed via route parameters or SavedStateHandle."
 */

// ---- BASIC NAVIGATION ----

/*
@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = "home") {

        composable("home") {
            HomeScreen(
                onUserClick = { userId ->
                    navController.navigate("user/$userId")
                }
            )
        }

        composable(
            route = "user/{userId}",
            arguments = listOf(navArgument("userId") { type = NavType.IntType })
        ) { backStackEntry ->
            val userId = backStackEntry.arguments?.getInt("userId") ?: return@composable
            UserScreen(userId = userId)
        }

        composable("settings") {
            SettingsScreen()
        }
    }
}
*/

// ---- TYPE-SAFE NAVIGATION (2.8+) ----

/*
// Define routes as serializable classes:
@Serializable object Home
@Serializable data class UserDetail(val userId: Int)
@Serializable object Settings

@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Home) {
        composable<Home> {
            HomeScreen(onUserClick = { userId ->
                navController.navigate(UserDetail(userId))
            })
        }

        composable<UserDetail> { backStackEntry ->
            val route = backStackEntry.toRoute<UserDetail>()
            UserScreen(userId = route.userId)
        }

        composable<Settings> {
            SettingsScreen()
        }
    }
}
*/

// ---- NAVIGATION PATTERNS ----

/*
// Navigate and pop back stack (avoid stacking same destination):
navController.navigate("settings") {
    popUpTo("home") { inclusive = false }
    launchSingleTop = true  // avoid duplicate on top
}

// Navigate and clear entire back stack (e.g., after login):
navController.navigate("home") {
    popUpTo(navController.graph.startDestinationId) { inclusive = true }
}

// Navigate back:
navController.popBackStack()

// Navigate back with result:
navController.previousBackStackEntry?.savedStateHandle?.set("result", "selected_item")
// In receiving screen:
val result = navController.currentBackStackEntry
    ?.savedStateHandle
    ?.getStateFlow("result", "")
    ?.collectAsStateWithLifecycle()
*/

// ---- NESTED NAVIGATION GRAPHS ----

/*
NavHost(navController, startDestination = "auth") {
    navigation(startDestination = "login", route = "auth") {
        composable("login") { LoginScreen() }
        composable("register") { RegisterScreen() }
    }

    navigation(startDestination = "feed", route = "main") {
        composable("feed") { FeedScreen() }
        composable("profile") { ProfileScreen() }
    }
}
*/

// ---- BOTTOM NAVIGATION ----

/*
@Composable
fun MainScreen() {
    val navController = rememberNavController()

    Scaffold(
        bottomBar = {
            NavigationBar {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route

                bottomNavItems.forEach { item ->
                    NavigationBarItem(
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Text(item.label) },
                        selected = currentRoute == item.route,
                        onClick = {
                            navController.navigate(item.route) {
                                popUpTo(navController.graph.startDestinationId) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        }
    ) { paddingValues ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.padding(paddingValues)
        ) {
            composable("home") { HomeScreen() }
            composable("search") { SearchScreen() }
            composable("profile") { ProfileScreen() }
        }
    }
}
*/
