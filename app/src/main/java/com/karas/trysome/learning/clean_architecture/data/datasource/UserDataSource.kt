package com.karas.trysome.learning.clean_architecture.data.datasource

import com.karas.trysome.learning.clean_architecture.domain.model.User

/**
 * =====================================================
 * DATA SOURCE — Where data actually comes from
 * =====================================================
 *
 * Data Sources are the lowest level of the data layer.
 * They interact directly with APIs, databases, shared preferences, etc.
 *
 * Common data source types:
 * - RemoteDataSource — Retrofit API calls
 * - LocalDataSource — Room database operations
 * - CacheDataSource — In-memory cache
 *
 * The Repository coordinates between data sources
 * (e.g., cache-first strategy, offline support).
 */

// Remote data source — talks to API
interface UserRemoteDataSource {
    suspend fun fetchUser(id: String): User?
    suspend fun fetchUsers(): List<User>
    suspend fun createUser(user: User): User
    suspend fun deleteUser(id: String): Boolean
}

// Local data source — talks to database
interface UserLocalDataSource {
    suspend fun getUser(id: String): User?
    suspend fun getUsers(): List<User>
    suspend fun saveUser(user: User)
    suspend fun saveUsers(users: List<User>)
    suspend fun deleteUser(id: String): Boolean
    suspend fun clearAll()
}

/**
 * Fake implementations for demonstration.
 * In a real app, these would use Retrofit and Room respectively.
 */
class FakeUserRemoteDataSource : UserRemoteDataSource {
    // Simulates network data
    private val remoteUsers = mutableMapOf(
        "1" to User("1", "Alice", "alice@example.com"),
        "2" to User("2", "Bob", "bob@example.com"),
        "3" to User("3", "Charlie", "charlie@example.com")
    )

    override suspend fun fetchUser(id: String): User? {
        println("    [Remote] Fetching user $id from API...")
        // Simulate network delay
        kotlinx.coroutines.delay(100)
        return remoteUsers[id]
    }

    override suspend fun fetchUsers(): List<User> {
        println("    [Remote] Fetching all users from API...")
        kotlinx.coroutines.delay(100)
        return remoteUsers.values.toList()
    }

    override suspend fun createUser(user: User): User {
        println("    [Remote] Creating user ${user.id} via API...")
        remoteUsers[user.id] = user
        return user
    }

    override suspend fun deleteUser(id: String): Boolean {
        println("    [Remote] Deleting user $id via API...")
        return remoteUsers.remove(id) != null
    }
}

class FakeUserLocalDataSource : UserLocalDataSource {
    // Simulates local database
    private val localUsers = mutableMapOf<String, User>()

    override suspend fun getUser(id: String): User? {
        println("    [Local] Reading user $id from DB...")
        return localUsers[id]
    }

    override suspend fun getUsers(): List<User> {
        println("    [Local] Reading all users from DB...")
        return localUsers.values.toList()
    }

    override suspend fun saveUser(user: User) {
        println("    [Local] Saving user ${user.id} to DB...")
        localUsers[user.id] = user
    }

    override suspend fun saveUsers(users: List<User>) {
        println("    [Local] Saving ${users.size} users to DB...")
        users.forEach { localUsers[it.id] = it }
    }

    override suspend fun deleteUser(id: String): Boolean {
        println("    [Local] Deleting user $id from DB...")
        return localUsers.remove(id) != null
    }

    override suspend fun clearAll() {
        println("    [Local] Clearing all users from DB...")
        localUsers.clear()
    }
}
