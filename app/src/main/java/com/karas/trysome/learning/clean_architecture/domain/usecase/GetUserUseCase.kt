package com.karas.trysome.learning.clean_architecture.domain.usecase

import com.karas.trysome.learning.clean_architecture.analytics.AnalyticsEvents
import com.karas.trysome.learning.clean_architecture.analytics.AnalyticsTracker
import com.karas.trysome.learning.clean_architecture.domain.model.User
import com.karas.trysome.learning.clean_architecture.domain.repository.UserRepository

/**
 * =====================================================
 * USE CASE — GetUserUseCase
 * =====================================================
 *
 * A Use Case (also called Interactor) encapsulates ONE business operation.
 *
 * Naming convention: <Action><Entity>UseCase
 * Examples: GetUserUseCase, LoginUseCase, PlaceOrderUseCase
 *
 * RULES:
 * - One public method (conventionally operator fun invoke or fun execute)
 * - Depends only on domain layer (repository interfaces, domain models)
 * - Contains business logic (validation, transformation, coordination)
 * - No Android dependencies
 *
 * WHY USE CASES?
 * 1. Single Responsibility: each use case = one business operation
 * 2. Reusability: multiple ViewModels can use the same use case
 * 3. Testability: test business logic without UI or framework
 * 4. Prevents ViewModel bloat: business logic lives here, not in VM
 *
 * ANALYTICS IN USE CASES:
 * Use cases track BUSINESS events — things that matter to the product/business:
 * - "user_fetched" — a user profile was successfully loaded
 * - "user_not_found" — someone tried to load a non-existent user
 * - "order_placed" — a purchase was completed
 *
 * These are NOT UI events (those belong in the ViewModel).
 * The AnalyticsTracker interface lives in Domain, so this is legal:
 *   Domain UseCase → Domain AnalyticsTracker interface
 *   (both are domain-layer, no dependency rule violation)
 */
class GetUserUseCase(
    private val userRepository: UserRepository,
    private val analyticsTracker: AnalyticsTracker
) {
    /**
     * operator fun invoke() allows calling the use case like a function:
     *   val user = getUserUseCase("123")
     * instead of:
     *   val user = getUserUseCase.execute("123")
     */
    suspend operator fun invoke(userId: String): Result<User> {
        // Business logic: validate input
        if (userId.isBlank()) {
            analyticsTracker.trackEvent(
                AnalyticsEvents.ERROR_OCCURRED,
                mapOf("error" to "blank_user_id", "source" to "GetUserUseCase")
            )
            return Result.failure(IllegalArgumentException("User ID cannot be blank"))
        }

        return try {
            val user = userRepository.getUser(userId)
            if (user != null) {
                // Track BUSINESS event: user profile was successfully fetched
                // This is domain-level — the business cares about this metric
                analyticsTracker.trackEvent(
                    AnalyticsEvents.ITEM_VIEWED,
                    mapOf("user_id" to user.id, "user_name" to user.name)
                )
                Result.success(user)
            } else {
                analyticsTracker.trackEvent(
                    AnalyticsEvents.ERROR_OCCURRED,
                    mapOf("error" to "user_not_found", "user_id" to userId)
                )
                Result.failure(NoSuchElementException("User not found: $userId"))
            }
        } catch (e: Exception) {
            // Track domain-level errors — the business wants to know about failures
            analyticsTracker.trackEvent(
                AnalyticsEvents.ERROR_OCCURRED,
                mapOf("error" to (e.message ?: "unknown"), "source" to "GetUserUseCase")
            )
            Result.failure(e)
        }
    }
}

/**
 * MORE USE CASE EXAMPLES:
 *
 * // Use case with multiple repository dependencies + analytics
 * class PlaceOrderUseCase(
 *     private val orderRepository: OrderRepository,
 *     private val inventoryRepository: InventoryRepository,
 *     private val paymentRepository: PaymentRepository,
 *     private val analytics: AnalyticsTracker
 * ) {
 *     suspend operator fun invoke(order: Order): Result<OrderConfirmation> {
 *         // 1. Validate inventory
 *         val available = inventoryRepository.checkAvailability(order.items)
 *         if (!available) {
 *             analytics.trackEvent("order_failed", mapOf("reason" to "out_of_stock"))
 *             return Result.failure(OutOfStockException())
 *         }
 *
 *         // 2. Process payment
 *         val payment = paymentRepository.charge(order.total)
 *         if (!payment.success) {
 *             analytics.trackEvent("order_failed", mapOf("reason" to "payment_failed"))
 *             return Result.failure(PaymentFailedException())
 *         }
 *
 *         // 3. Create order
 *         val confirmation = orderRepository.createOrder(order)
 *         analytics.trackEvent("order_placed", mapOf(
 *             "order_id" to confirmation.id,
 *             "total" to order.total.toString(),
 *             "items_count" to order.items.size.toString()
 *         ))
 *         return Result.success(confirmation)
 *     }
 * }
 *
 * // Use case returning Flow (for real-time data)
 * class ObserveUserUseCase(
 *     private val userRepository: UserRepository
 * ) {
 *     operator fun invoke(userId: String): Flow<User> {
 *         return userRepository.observeUser(userId)
 *     }
 * }
 *
 * WHEN IS A USE CASE "ANEMIC" (just delegating)?
 *
 * class GetUsersUseCase(private val repo: UserRepository) {
 *     suspend operator fun invoke() = repo.getUsers()  // Just delegates!
 * }
 *
 * This is debatable. Arguments FOR keeping anemic use cases:
 * - Consistent architecture (all operations go through use cases)
 * - Future-proof (easy to add logic later — like adding analytics!)
 * - ViewModel doesn't know about repositories
 *
 * Arguments AGAINST:
 * - Unnecessary indirection for simple CRUD
 * - More boilerplate code
 *
 * My recommendation: Keep them. The consistency and future-proofing
 * outweigh the small amount of extra code. Analytics integration
 * is a perfect example — you add it to the use case later without
 * touching the ViewModel.
 */
