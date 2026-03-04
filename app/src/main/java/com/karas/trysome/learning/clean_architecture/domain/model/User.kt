package com.karas.trysome.learning.clean_architecture.domain.model

/**
 * =====================================================
 * DOMAIN MODEL — User
 * =====================================================
 *
 * Domain models are the core business entities.
 * They are PURE KOTLIN — no Android dependencies, no framework annotations.
 *
 * Rules for domain models:
 * - No @Entity (Room), @SerializedName (Gson), @Json (Moshi) annotations
 * - No Android imports
 * - Represent business concepts, not DB tables or API responses
 * - Use val properties (immutable)
 * - Can contain business logic methods
 */

data class User(
    val id: String,
    val name: String,
    val email: String,
    val isActive: Boolean = true
) {
    /**
     * Business logic can live in the domain model.
     * Example: validation, computed properties.
     */
    val displayName: String
        get() = if (name.isNotBlank()) name else email.substringBefore("@")

    fun isValidEmail(): Boolean = email.contains("@") && email.contains(".")
}

/**
 * Separate models for API and DB:
 *
 * API model (in data layer):
 *   data class UserDto(
 *       @SerializedName("user_id") val id: String,
 *       @SerializedName("full_name") val name: String,
 *       @SerializedName("email_address") val email: String
 *   )
 *
 * DB model (in data layer):
 *   @Entity(tableName = "users")
 *   data class UserEntity(
 *       @PrimaryKey val id: String,
 *       val name: String,
 *       val email: String,
 *       val isActive: Boolean
 *   )
 *
 * Mappers (in data layer):
 *   fun UserDto.toDomain() = User(id, name, email)
 *   fun UserEntity.toDomain() = User(id, name, email, isActive)
 *   fun User.toEntity() = UserEntity(id, name, email, isActive)
 */
