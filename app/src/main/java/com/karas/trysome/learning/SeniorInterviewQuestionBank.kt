package com.karas.trysome.learning

/**
 * ============================================================
 *  SENIOR ANDROID DEVELOPER — FULL INTERVIEW QUESTION BANK
 * ============================================================
 *
 * 75 questions across all topics. Covers:
 *   - Your learning files (coroutines, architecture, patterns, etc.)
 *   - themes_to_repeat (Kotlin, Android API, SDKs, CI/CD, etc.)
 *   - Compose (recomposition, side effects, navigation, performance)
 *   - Testing (unit, integration, UI, strategy)
 *   - Senior-level extras (architecture decisions, memory, performance)
 *
 * Use for self-assessment: if you can answer 80%+ confidently,
 * you're ready for a senior annual review.
 *
 * ========================================
 *  KOTLIN FUNDAMENTALS (10 questions)
 * ========================================
 *
 * K1.  What is a companion object? How does it differ from Java static?
 *      → CompanionObject.kt, StaticInJavaAndKotlin.kt
 *
 * K2.  Will this compile? fun greet(name: String = "User"); val n: String? = null; greet(n)
 *      → NullableVsNonNull.kt
 *
 * K3.  When is the !! operator acceptable? What are the safer alternatives?
 *      → NonNullAssertionOperator.kt
 *
 * K4.  Kotlin function params are val. Can you mutate an array passed as parameter?
 *      → ArrayMutationInParams.kt
 *
 * K5.  Explain in/out variance. Give an Android example of each.
 *      → GenericsVariance.kt
 *
 * K6.  What are scope functions (let, run, apply, also, with)? What returns what?
 *      → learning/kotlin_concepts/ScopeFunctions.kt
 *
 * K7.  What are inline functions? Why do they exist? What is reified?
 *      → learning/kotlin_concepts/InlineFunctions.kt
 *
 * K8.  What are non-local returns? Why only possible with inline?
 *      → learning/kotlin_concepts/NonLocalReturns.kt
 *
 * K9.  How does Kotlin handle static? Explain @JvmStatic and nested vs inner class.
 *      → StaticInJavaAndKotlin.kt
 *
 * K10. What is the difference between const val, val, and @JvmField?
 *      → StaticInJavaAndKotlin.kt
 *
 * ========================================
 *  COROUTINES & FLOW (10 questions)
 * ========================================
 *
 * C1.  What is the difference between launch and async?
 *      → learning/coroutines/CoroutinesBasics.kt
 *
 * C2.  Explain structured concurrency. What happens when a child coroutine fails?
 *      → learning/coroutines/CoroutinesBasics.kt
 *
 * C3.  What is supervisorScope? When would you use it over coroutineScope?
 *      → learning/coroutines/CoroutineExceptionHandling.kt
 *
 * C4.  What is the difference between cold and hot Flow?
 *      → learning/coroutines/FlowGuide.kt
 *
 * C5.  StateFlow vs SharedFlow — when do you use each?
 *      → learning/coroutines/FlowGuide.kt
 *
 * C6.  How do you test coroutines? runTest vs runBlocking?
 *      → learning/coroutines/CoroutinesTesting.kt
 *
 * C7.  What is a CoroutineExceptionHandler? Does it work with async?
 *      → learning/coroutines/CoroutineExceptionHandling.kt
 *
 * C8.  Explain Dispatchers: Main, IO, Default, Unconfined. When use each?
 *      → learning/coroutines/CoroutinesBasics.kt
 *
 * C9.  What is Flow backpressure? How do buffer/conflate/collectLatest differ?
 *      → learning/coroutines/FlowGuide.kt
 *
 * C10. How do you cancel a coroutine? What makes cancellation cooperative?
 *      → learning/coroutines/CoroutinesAdvanced.kt
 *
 * ========================================
 *  ANDROID CORE (10 questions)
 * ========================================
 *
 * A1.  Describe the Activity lifecycle. What happens on rotation?
 *      → themes_to_repeat/android_core/ + architecture/ViewModelInternals.kt
 *
 * A2.  What is Context? Application vs Activity context — when use which?
 *      → themes_to_repeat/android_core/AndroidContext.kt
 *
 * A3.  Foreground service vs background service. What replaced background services?
 *      → themes_to_repeat/android_core/ForegroundVsBackgroundService.kt
 *
 * A4.  Implicit vs explicit intents. What are package visibility restrictions (API 30)?
 *      → themes_to_repeat/android_core/ImplicitVsExplicitIntents.kt
 *
 * A5.  What is Parcelable? What does @Parcelize generate? Parcelable vs Serializable?
 *      → themes_to_repeat/android_core/ParcelizeParcelable.kt
 *
 * A6.  What is ProGuard/R8? What are keep rules? What breaks most often?
 *      → themes_to_repeat/android_core/ProGuardR8.kt
 *
 * A7.  How does ViewModel survive configuration changes? Where is it stored?
 *      → themes_to_repeat/architecture/ViewModelInternals.kt
 *
 * A8.  What is SavedStateHandle? How is it different from regular ViewModel state?
 *      → learning/android/SavedStateHandleExample.kt
 *
 * A9.  What are the most common memory leaks in Android? How to detect?
 *      → themes_to_repeat/architecture/MemoryLeaks.kt
 *
 * A10. How do Android notifications work? What changed since Android 8? Android 13?
 *      → themes_to_repeat/android_api/Notifications.kt
 *
 * ========================================
 *  ANDROID API (5 questions)
 * ========================================
 *
 * API1. How do you check network connectivity? What is NetworkCallback?
 *       → themes_to_repeat/android_api/ConnectionStatus.kt
 *
 * API2. How do you get device information? What are privacy restrictions?
 *       → themes_to_repeat/android_api/DeviceInfo.kt
 *
 * API3. Explain runtime permissions. What is the Activity Result API?
 *       → themes_to_repeat/android_api/NativeFeatures.kt
 *
 * API4. What is BroadcastReceiver? What changed since Android 8?
 *       → themes_to_repeat/android_api/NativeFeatures.kt
 *
 * API5. SharedPreferences vs DataStore — why migrate?
 *       → themes_to_repeat/android_api/NativeFeatures.kt
 *
 * ========================================
 *  ARCHITECTURE & PATTERNS (10 questions)
 * ========================================
 *
 * AR1. Explain Clean Architecture layers. What is the dependency rule?
 *      → learning/clean_architecture/CleanArchOverview.kt
 *
 * AR2. What are SOLID principles? Give an Android example for each.
 *      → themes_to_repeat/architecture/SolidPrinciples.kt
 *
 * AR3. How does Dagger/Hilt work? @Inject vs @Provides vs @Binds?
 *      → learning/di/Dagger2Guide.kt
 *
 * AR4. Singleton pattern in Kotlin — what is the gotcha with object?
 *      → learning/design_patterns/creational/SingletonPattern.kt
 *
 * AR5. Factory pattern — when use it instead of constructor? Android examples?
 *      → learning/design_patterns/creational/FactoryPattern.kt
 *
 * AR6. Observer pattern — where do you see it in Android every day?
 *      → learning/design_patterns/behavioral/ObserverPattern.kt
 *
 * AR7. Builder pattern — why use it? Kotlin alternatives (apply, named params)?
 *      → learning/design_patterns/creational/BuilderPattern.kt
 *
 * AR8. Adapter pattern — give a real Android example.
 *      → learning/design_patterns/structural/AdapterPattern.kt
 *
 * AR9. Strategy pattern — how does it compare to using lambdas in Kotlin?
 *      → learning/design_patterns/behavioral/StrategyPattern.kt
 *
 * AR10. Decorator vs Facade — when use which?
 *       → learning/design_patterns/structural/DecoratorPattern.kt, FacadePattern.kt
 *
 * ========================================
 *  JETPACK COMPOSE (10 questions)
 * ========================================
 *
 * CO1. What is recomposition? Does it redraw the entire screen?
 *      → themes_to_repeat/compose/RecompositionAndState.kt
 *
 * CO2. remember vs rememberSaveable — when use which?
 *      → themes_to_repeat/compose/RecompositionAndState.kt
 *
 * CO3. What is state hoisting? Why is it important?
 *      → themes_to_repeat/compose/RecompositionAndState.kt
 *
 * CO4. Name 3 side effect APIs and when to use each.
 *      → themes_to_repeat/compose/SideEffects.kt
 *
 * CO5. LaunchedEffect vs rememberCoroutineScope — what's the difference?
 *      → themes_to_repeat/compose/SideEffects.kt
 *
 * CO6. What is stability in Compose? Why does it matter for performance?
 *      → themes_to_repeat/compose/ComposePerformance.kt
 *
 * CO7. How do you optimize LazyColumn performance?
 *      → themes_to_repeat/compose/ComposePerformance.kt
 *
 * CO8. How does Compose Navigation work? What are type-safe routes?
 *      → themes_to_repeat/compose/ComposeNavigation.kt
 *
 * CO9. Compose vs XML — when would you still choose XML?
 *      → themes_to_repeat/compose/ComposeVsXml.kt
 *
 * CO10. What are the 3 phases of Compose rendering? How to defer state reads?
 *       → themes_to_repeat/compose/ComposePerformance.kt
 *
 * ========================================
 *  TESTING (8 questions)
 * ========================================
 *
 * T1.  What is the testing pyramid? What do you test at each level?
 *      → themes_to_repeat/testing_advanced/TestingStrategy.kt
 *
 * T2.  Mock vs Stub vs Fake vs Spy — when use which?
 *      → themes_to_repeat/testing_advanced/TestingStrategy.kt
 *
 * T3.  How do you test coroutines? What is runTest, Turbine, MainDispatcherRule?
 *      → themes_to_repeat/testing_advanced/TestingCoroutinesAdvanced.kt
 *
 * T4.  How do you test a ViewModel that uses StateFlow?
 *      → themes_to_repeat/testing_advanced/TestingCoroutinesAdvanced.kt
 *
 * T5.  How do you test Compose UI? What is semantics tree?
 *      → themes_to_repeat/testing_advanced/TestingCompose.kt
 *
 * T6.  How do you test navigation in Compose?
 *      → themes_to_repeat/testing_advanced/TestingCompose.kt
 *
 * T7.  Why inject dispatchers? How do you test withContext(Dispatchers.IO)?
 *      → themes_to_repeat/testing_advanced/TestingCoroutinesAdvanced.kt
 *
 * T8.  What is screenshot testing? Why is it useful?
 *      → themes_to_repeat/testing_advanced/TestingCompose.kt
 *
 * ========================================
 *  SECURITY (4 questions)
 * ========================================
 *
 * S1.  How does certificate pinning work? What are the operational risks?
 *      → learning/security/CertificatePinning.kt
 *
 * S2.  How do JWT tokens work? Access vs refresh token flow?
 *      → learning/security/JwtTokens.kt
 *
 * S3.  How do you securely store tokens on Android?
 *      → learning/security/SecurityOverview.kt
 *
 * S4.  What are common Android security vulnerabilities (OWASP Mobile Top 10)?
 *      → learning/security/SecurityOverview.kt
 *
 * ========================================
 *  COLLECTIONS & JAVA CONCEPTS (4 questions)
 * ========================================
 *
 * J1.  HashMap — time complexity, collision handling, load factor?
 *      → learning/collections/AlgorithmComplexity.kt
 *
 * J2.  Mutable vs immutable collections — is Kotlin listOf() truly immutable?
 *      → learning/java_concepts/MutableConcepts.kt
 *
 * J3.  What are atomic operations? AtomicInteger vs volatile vs synchronized?
 *      → learning/java_concepts/AtomicFunctions.kt
 *
 * J4.  Collection hierarchy — List vs Set vs Map. When use which?
 *      → learning/collections/CollectionHierarchy.kt
 *
 * ========================================
 *  BUILD, CI/CD & WORKFLOW (6 questions)
 * ========================================
 *
 * B1.  Gradle: implementation vs api — when use which?
 *      → themes_to_repeat/build_tools/GradleBasics.kt
 *
 * B2.  How do you write a custom Gradle plugin?
 *      → themes_to_repeat/build_tools/GradlePlugins.kt
 *
 * B3.  AAR vs JAR — what's the difference? How do you publish a library?
 *      → themes_to_repeat/workflow/NativeLibraries.kt, ArtifactPackaging.kt
 *
 * B4.  Explain your CI/CD pipeline. GitHub Actions vs Jenkins?
 *      → themes_to_repeat/ci_cd/GitHubActions.kt, Jenkins.kt
 *
 * B5.  What is semantic versioning? When do you bump major/minor/patch?
 *      → themes_to_repeat/workflow/ArtifactPackaging.kt
 *
 * B6.  How do you distribute an Android SDK to Unity developers?
 *      → themes_to_repeat/build_tools/UnityPackageManager.kt
 *
 * ========================================
 *  FRAMEWORKS & SDKs (8 questions)
 * ========================================
 *
 * F1.  How does Adyen payment integration work? Drop-in vs Components?
 *      → themes_to_repeat/frameworks_sdks/Adyen.kt
 *
 * F2.  What is ad mediation? How does IronSource/LevelPlay work?
 *      → themes_to_repeat/frameworks_sdks/IronSource.kt
 *
 * F3.  What is mobile attribution? How does AppsFlyer track installs?
 *      → themes_to_repeat/frameworks_sdks/AppsFlyer.kt
 *
 * F4.  How do you integrate in-app customer support (Intercom/Zendesk)?
 *      → themes_to_repeat/frameworks_sdks/Intercom.kt, Zendesk.kt
 *
 * F5.  What is APM? How does New Relic monitor app performance?
 *      → themes_to_repeat/frameworks_sdks/NewRelic.kt
 *
 * F6.  How does Facebook Login work (OAuth flow)?
 *      → themes_to_repeat/frameworks_sdks/FacebookSdk.kt
 *
 * F7.  What is an offerwall? How does Tapjoy's S2S callback work?
 *      → themes_to_repeat/frameworks_sdks/Tapjoy.kt
 *
 * F8.  How does Amazon Pay checkout flow work on Android?
 *      → themes_to_repeat/frameworks_sdks/AmazonPay.kt
 *
 * ========================================
 *  SELF-ASSESSMENT SCORING
 * ========================================
 *
 *  For each question, rate yourself:
 *    3 = Can explain confidently with examples
 *    2 = Know the concept, weak on details
 *    1 = Heard of it, can't explain well
 *    0 = Don't know
 *
 *  Scoring:
 *    225/225 (100%) = You're overqualified
 *    180/225 (80%)  = Solid senior level
 *    150/225 (67%)  = Mid-to-senior, some gaps
 *    Below 150      = Focus on weak areas before review
 *
 *  Priority areas for annual review:
 *    1. Architecture (Clean Arch, SOLID, DI) — shows system thinking
 *    2. Testing strategy — shows quality mindset
 *    3. Compose — shows you're current
 *    4. Coroutines deep knowledge — daily tool, must be expert
 *    5. Performance & memory — shows production experience
 */
