package com.karas.trysome.learning.clean_architecture.data.repository

import com.karas.trysome.learning.clean_architecture.data.datasource.UserLocalDataSource
import com.karas.trysome.learning.clean_architecture.data.datasource.UserRemoteDataSource
import com.karas.trysome.learning.clean_architecture.domain.model.User
import com.karas.trysome.learning.clean_architecture.domain.repository.UserRepository

/**
 * =====================================================
 * REPOSITORY IMPLEMENTATION — Data Layer
 * =====================================================
 *
 * This class IMPLEMENTS the domain layer's UserRepository interface.
 * It's the "bridge" between what the domain needs and where data lives.
 *
 * Responsibilities:
 * - Coordinate between remote and local data sources
 * - Implement caching strategy (cache-first, network-first, etc.)
 * - Map between data models (DTO/Entity) and domain models
 * - Handle offline scenarios
 *
 * This is where the "single source of truth" pattern lives.
 *
 * CACHING STRATEGY used here:
 * 1. Try local (cache) first
 * 2. If cache miss, fetch from remote
 * 3. Save remote data to local cache
 * 4. Return data
 */
class UserRepositoryImpl(
    private val remoteDataSource: UserRemoteDataSource,
    private val localDataSource: UserLocalDataSource
) : UserRepository {

    override suspend fun getUser(id: String): User? {
        println("  [Repository] getUser($id)")

        // Strategy: Local first, then remote
        val localUser = localDataSource.getUser(id)
        if (localUser != null) {
            println("  [Repository] Cache HIT for user $id")
            return localUser
        }

        println("  [Repository] Cache MISS for user $id, fetching from remote...")
        val remoteUser = remoteDataSource.fetchUser(id)
        if (remoteUser != null) {
            // Cache the result
            localDataSource.saveUser(remoteUser)
        }
        return remoteUser
    }

    override suspend fun getUsers(): List<User> {
        println("  [Repository] getUsers()")

        // Strategy: Always fetch fresh, cache results
        return try {
            val remoteUsers = remoteDataSource.fetchUsers()
            localDataSource.clearAll()
            localDataSource.saveUsers(remoteUsers)
            remoteUsers
        } catch (e: Exception) {
            // Offline fallback: return cached data
            println("  [Repository] Remote failed, falling back to cache: ${e.message}")
            localDataSource.getUsers()
        }
    }

    override suspend fun saveUser(user: User) {
        println("  [Repository] saveUser(${user.id})")

        // Save to remote first, then cache locally
        remoteDataSource.createUser(user)
        localDataSource.saveUser(user)
    }

    override suspend fun deleteUser(id: String): Boolean {
        println("  [Repository] deleteUser($id)")

        val remoteSuccess = remoteDataSource.deleteUser(id)
        if (remoteSuccess) {
            localDataSource.deleteUser(id)
        }
        return remoteSuccess
    }
}

/**
 * IN A REAL APP with Retrofit + Room:
 *
 * class UserRepositoryImpl @Inject constructor(
 *     private val api: UserApi,              // Retrofit service
 *     private val dao: UserDao,              // Room DAO
 *     private val dispatcher: CoroutineDispatcher
 * ) : UserRepository {
 *
 *     override suspend fun getUser(id: String): User? = withContext(dispatcher) {
 *         // Try cache first
 *         dao.getUserById(id)?.toDomain()
 *             ?: api.getUser(id).toDomain().also { user ->
 *                 dao.insert(user.toEntity())
 *             }
 *     }
 *
 *     override suspend fun getUsers(): List<User> = withContext(dispatcher) {
 *         try {
 *             val remote = api.getUsers().map { it.toDomain() }
 *             dao.replaceAll(remote.map { it.toEntity() })
 *             remote
 *         } catch (e: IOException) {
 *             dao.getAll().map { it.toDomain() } // Offline fallback
 *         }
 *     }
 * }
 *
 * PROVIDING VIA HILT:
 *
 * @Module
 * @InstallIn(SingletonComponent::class)
 * abstract class RepositoryModule {
 *     @Binds
 *     @Singleton
 *     abstract fun bindUserRepository(impl: UserRepositoryImpl): UserRepository
 * }
 */
