package com.karas.trysome.learning.di

import javax.inject.Inject
import javax.inject.Singleton
import javax.inject.Scope
import dagger.Component
import dagger.Module
import dagger.Provides
import dagger.Binds
import dagger.Subcomponent

/**
 * =====================================================
 * DAGGER 2 — DEPENDENCY INJECTION FRAMEWORK
 * =====================================================
 *
 * WHY THIS MATTERS:
 * Dagger 2 is the most widely used DI framework in Android. It generates
 * all wiring code at compile time (no reflection), giving you the safety
 * of manual DI with the convenience of a framework. Understanding Dagger
 * is essential for working on any large-scale Android project and is a
 * very common interview topic.
 *
 * WHAT YOU'LL LEARN:
 * - What Dependency Injection is and why it matters
 * - @Inject, @Module, @Provides, @Component — the core Dagger annotations
 * - Scoping with @Singleton and custom scopes
 * - Subcomponents for hierarchical DI graphs
 * - @Binds vs @Provides and when to use each
 * - Dagger 2 vs Hilt — the modern Android DI landscape
 * - What Dagger generates under the hood
 * - Interview tips and cheat sheets
 *
 * NOTE ON COMPILATION:
 * We import Dagger annotations so annotated classes compile, but we do
 * NOT run annotation processing (no kapt/ksp in this module). This means
 * Dagger will NOT generate DaggerXxxComponent or Factory classes. All
 * generated-code behavior is explained in comments, and the main()
 * function uses manual DI to demonstrate the same patterns.
 *
 * HIGH-LEVEL DAGGER FLOW:
 *
 *   You write:                    Dagger generates:
 *   +-----------+                 +---------------------+
 *   | @Inject   |  --- kapt ---> | XxxClass_Factory    |
 *   | @Module   |  --- kapt ---> | Module_ProvideXxxFactory |
 *   | @Component|  --- kapt ---> | DaggerXxxComponent  |
 *   +-----------+                 +---------------------+
 *                                         |
 *                        At runtime, you call:
 *                  DaggerXxxComponent.create().getXxx()
 */

// =====================================================
// 1. WHAT IS DEPENDENCY INJECTION & WHY
// =====================================================

/**
 * PROBLEM — Tight Coupling (the "new" problem):
 *
 * When a class creates its own dependencies with "new" (or constructor calls),
 * it is tightly coupled to those concrete implementations. You cannot swap
 * them out for testing, configuration changes, or different environments.
 *
 * WITHOUT DI (bad):
 *
 *   class UserRepository {
 *       private val api = RetrofitClient()       // <-- creates its own dep
 *       private val db  = RoomDatabase.build()   // <-- creates its own dep
 *   }
 *
 *   - Cannot replace RetrofitClient with a FakeApi in tests
 *   - Cannot swap RoomDatabase for InMemoryDb
 *   - UserRepository "knows" how to build its entire dependency tree
 *
 * WITH DI (good):
 *
 *   class UserRepository(
 *       private val api: ApiService,             // <-- receives dep
 *       private val db: UserDao                  // <-- receives dep
 *   )
 *
 *   - In production: pass real Retrofit + Room
 *   - In tests: pass FakeApi + InMemoryDao
 *   - UserRepository only knows its INTERFACES, not how they are built
 *
 * BENEFITS OF DI:
 * +---------------------+-------------------------------------------+
 * | Benefit             | Explanation                               |
 * +---------------------+-------------------------------------------+
 * | Testability         | Swap real deps for fakes/mocks in tests   |
 * | Flexibility         | Change implementations without modifying  |
 * |                     | the consuming class                       |
 * | Separation of       | Classes focus on their logic, not on      |
 * | Concerns            | constructing dependencies                 |
 * | Single Source of    | One place defines how objects are created  |
 * | Truth               | (the Module / Component)                  |
 * +---------------------+-------------------------------------------+
 *
 * THREE TYPES OF DI:
 *
 * 1. Constructor Injection — deps passed via constructor (PREFERRED)
 *    class Foo @Inject constructor(private val bar: Bar)
 *
 * 2. Field Injection — deps assigned to lateinit var fields
 *    class MyActivity : Activity() {
 *        @Inject lateinit var viewModel: MyViewModel
 *    }
 *    (Used when you don't control the constructor, e.g., Activities)
 *
 * 3. Method Injection — deps passed via a setter method
 *    @Inject fun setDependency(dep: SomeDep) { this.dep = dep }
 *    (Rarely used; mainly for optional or late-arriving deps)
 */

// --- Before DI: tightly coupled ---
class CoupledUserRepository {
    // Bad: this class creates its own dependencies
    private val apiService = RealApiService()
    private val cache = InMemoryCache()

    fun getUser(id: String): String {
        val cached = cache.get(id)
        if (cached != null) return cached
        val user = apiService.fetchUser(id)
        cache.put(id, user)
        return user
    }
}

// --- After DI: loosely coupled ---
class DecoupledUserRepository(
    private val apiService: ApiService,  // Interface — injected
    private val cache: Cache             // Interface — injected
) {
    fun getUser(id: String): String {
        val cached = cache.get(id)
        if (cached != null) return cached
        val user = apiService.fetchUser(id)
        cache.put(id, user)
        return user
    }
}

// Supporting interfaces and implementations for the examples above
interface ApiService {
    fun fetchUser(id: String): String
}

interface Cache {
    fun get(key: String): String?
    fun put(key: String, value: String)
}

class RealApiService : ApiService {
    override fun fetchUser(id: String) = "User(id=$id, name=John)"
}

class FakeApiService : ApiService {
    override fun fetchUser(id: String) = "FakeUser(id=$id)"
}

class InMemoryCache : Cache {
    private val store = mutableMapOf<String, String>()
    override fun get(key: String) = store[key]
    override fun put(key: String, value: String) { store[key] = value }
}

// =====================================================
// 2. @Inject — CONSTRUCTOR INJECTION
// =====================================================

/**
 * @Inject on a constructor tells Dagger:
 * "I know how to create this class — just call this constructor."
 *
 * Dagger reads the constructor parameters, resolves each one from the
 * DI graph, and calls the constructor with the resolved instances.
 *
 * Dagger can CHAIN dependencies automatically:
 *   - ViewModel needs Repository
 *   - Repository needs ApiService + Dao
 *   - ApiService needs OkHttpClient
 *   All resolved automatically if each has @Inject constructor.
 *
 * RULE: @Inject constructor works ONLY for classes you own.
 *       For third-party classes (Retrofit, OkHttp, Room), use @Module + @Provides.
 */

// Dagger can create Engine automatically — it has @Inject constructor
class Engine @Inject constructor() {
    val horsepower = 200
    override fun toString() = "Engine(${horsepower}hp)"
}

// Dagger can create Transmission — it also has @Inject constructor
class Transmission @Inject constructor() {
    val type = "Automatic"
    override fun toString() = "Transmission($type)"
}

// Dagger can create Car — its deps (Engine, Transmission) also have @Inject
// So the entire chain is resolved automatically.
class Car @Inject constructor(
    val engine: Engine,
    val transmission: Transmission
) {
    override fun toString() = "Car(engine=$engine, transmission=$transmission)"
}

/**
 * WHAT DAGGER GENERATES for @Inject constructor:
 *
 * For each class with @Inject constructor, Dagger generates a Factory:
 *
 *   public final class Car_Factory implements Factory<Car> {
 *       private final Provider<Engine> engineProvider;
 *       private final Provider<Transmission> transmissionProvider;
 *
 *       public Car_Factory(Provider<Engine> engine, Provider<Transmission> trans) {
 *           this.engineProvider = engine;
 *           this.transmissionProvider = trans;
 *       }
 *
 *       @Override public Car get() {
 *           return new Car(engineProvider.get(), transmissionProvider.get());
 *       }
 *   }
 *
 * The Factory calls .get() on each Provider to obtain instances, then
 * passes them to the constructor.
 */

// =====================================================
// 3. @Module + @Provides
// =====================================================

/**
 * When you CANNOT use @Inject:
 * - The class is from a third-party library (Retrofit, OkHttp, Room)
 * - You want to provide an interface binding (provide ApiService impl)
 * - You need custom construction logic (builder patterns, configuration)
 *
 * @Module: A class that contains factory methods for dependencies.
 * @Provides: Annotates a method in a Module that tells Dagger
 *            "here is how to create this type."
 *
 * Each @Provides method:
 * - Return type = the type being provided to the graph
 * - Parameters = other dependencies Dagger should resolve
 * - Body = the factory logic
 */

// Simulated third-party classes (we pretend these come from libraries)
class OkHttpClient(val interceptors: List<String> = emptyList()) {
    override fun toString() = "OkHttpClient(interceptors=$interceptors)"
}

class Retrofit(val baseUrl: String, val client: OkHttpClient) {
    fun <T> create(service: Class<T>): T {
        @Suppress("UNCHECKED_CAST")
        return java.lang.reflect.Proxy.newProxyInstance(
            service.classLoader, arrayOf(service)
        ) { _, method, _ -> "Retrofit:${method.name}" } as T
    }
    override fun toString() = "Retrofit(baseUrl=$baseUrl)"
}

// The Module provides instances that Dagger can't @Inject-construct
@Module
class NetworkModule {

    /**
     * Provides OkHttpClient — a third-party class we can't annotate.
     * Dagger calls this method when anyone requests an OkHttpClient.
     */
    @Provides
    fun provideOkHttpClient(): OkHttpClient {
        return OkHttpClient(interceptors = listOf("AuthInterceptor", "LoggingInterceptor"))
    }

    /**
     * Provides Retrofit — depends on OkHttpClient.
     * Dagger sees the parameter, resolves it from the graph (via provideOkHttpClient),
     * then calls this method with the resolved instance.
     */
    @Provides
    fun provideRetrofit(client: OkHttpClient): Retrofit {
        return Retrofit(baseUrl = "https://api.example.com/", client = client)
    }

    /**
     * Provides the ApiService interface implementation via Retrofit.
     * This is how you bridge third-party builders with your interfaces.
     */
    @Provides
    fun provideApiService(retrofit: Retrofit): ApiService {
        return retrofit.create(ApiService::class.java)
    }
}

/**
 * WHAT DAGGER GENERATES for @Provides:
 *
 * For each @Provides method, Dagger generates a Factory class:
 *
 *   public final class NetworkModule_ProvideRetrofitFactory implements Factory<Retrofit> {
 *       private final NetworkModule module;
 *       private final Provider<OkHttpClient> clientProvider;
 *
 *       public NetworkModule_ProvideRetrofitFactory(
 *           NetworkModule module, Provider<OkHttpClient> clientProvider) {
 *           this.module = module;
 *           this.clientProvider = clientProvider;
 *       }
 *
 *       @Override public Retrofit get() {
 *           return module.provideRetrofit(clientProvider.get());
 *       }
 *   }
 */

// =====================================================
// 4. @Component — THE BRIDGE
// =====================================================

/**
 * @Component is the glue that connects everything:
 * - It knows which @Modules provide dependencies
 * - It knows which classes have @Inject constructors
 * - It wires them all together into a complete dependency graph
 *
 * You define @Component as an interface; Dagger generates the implementation
 * (prefixed with "Dagger", e.g., DaggerAppComponent).
 *
 * Two kinds of methods in a @Component interface:
 *
 * 1. PROVISION METHODS — return a dependency from the graph:
 *    fun getRetrofit(): Retrofit
 *    (Dagger resolves it and returns it)
 *
 * 2. INJECT METHODS — inject dependencies into an existing object:
 *    fun inject(activity: MainActivity)
 *    (Dagger finds all @Inject fields in the activity and fills them)
 *
 * USAGE (what you'd write with kapt running):
 *
 *   val component = DaggerAppComponent.builder()
 *       .networkModule(NetworkModule())
 *       .build()
 *
 *   val retrofit = component.getRetrofit()   // provision method
 *   component.inject(mainActivity)           // inject method
 */

// This interface compiles fine — Dagger annotations are just annotations.
// Without kapt, DaggerAppComponent won't be generated.
@Component(modules = [NetworkModule::class])
interface AppComponent {

    // Provision method: Dagger generates code to build and return a Car
    fun getCar(): Car

    // Provision method: returns the Retrofit from NetworkModule
    fun getRetrofit(): Retrofit

    // Inject method: fills @Inject-annotated fields in the target
    // fun inject(activity: MainActivity)

    /**
     * WHAT DAGGER GENERATES for @Component:
     *
     * public final class DaggerAppComponent implements AppComponent {
     *     private final NetworkModule networkModule;
     *
     *     // Providers for every type in the graph
     *     private Provider<OkHttpClient> okHttpClientProvider;
     *     private Provider<Retrofit> retrofitProvider;
     *     private Provider<Engine> engineProvider;
     *     private Provider<Transmission> transmissionProvider;
     *     private Provider<Car> carProvider;
     *
     *     private DaggerAppComponent(NetworkModule module) {
     *         this.networkModule = module;
     *         initialize();
     *     }
     *
     *     private void initialize() {
     *         okHttpClientProvider = NetworkModule_ProvideOkHttpClientFactory.create(networkModule);
     *         retrofitProvider = NetworkModule_ProvideRetrofitFactory.create(networkModule, okHttpClientProvider);
     *         engineProvider = Engine_Factory.create();
     *         transmissionProvider = Transmission_Factory.create();
     *         carProvider = Car_Factory.create(engineProvider, transmissionProvider);
     *     }
     *
     *     @Override public Car getCar() {
     *         return carProvider.get();  // Creates new Car each time (unscoped)
     *     }
     *
     *     @Override public Retrofit getRetrofit() {
     *         return retrofitProvider.get();
     *     }
     * }
     */
}

// =====================================================
// 5. SCOPING — @Singleton AND CUSTOM SCOPES
// =====================================================

/**
 * By default, Dagger creates a NEW instance every time a dependency
 * is requested. This is called "unscoped."
 *
 * SCOPING means: "Reuse the same instance within a given component's lifetime."
 *
 * @Singleton — one instance per component (NOT per app, technically).
 * It means the component holds a cached reference and returns it every time.
 *
 * UNSCOPED vs SCOPED:
 *
 *   // Unscoped — new instance every time
 *   class Logger @Inject constructor()
 *   component.getLogger() !== component.getLogger()  // different objects!
 *
 *   // Scoped — same instance from same component
 *   @Singleton
 *   class Logger @Inject constructor()
 *   component.getLogger() === component.getLogger()  // same object!
 *
 * HOW SCOPING WORKS INTERNALLY:
 * Dagger wraps the Provider with DoubleCheck (double-checked locking):
 *
 *   // Generated code for @Singleton:
 *   this.loggerProvider = DoubleCheck.provider(Logger_Factory.create());
 *
 *   // DoubleCheck.get():
 *   if (instance == UNINITIALIZED) {
 *       synchronized (this) {
 *           if (instance == UNINITIALIZED) {
 *               instance = delegate.get();
 *           }
 *       }
 *   }
 *   return instance;
 */

// Singleton-scoped: only one instance per component
@Singleton
class UserManager @Inject constructor() {
    private val users = mutableListOf<String>()

    fun addUser(name: String) { users.add(name) }
    fun getUsers(): List<String> = users.toList()
    override fun toString() = "UserManager(users=$users)"
}

/**
 * CUSTOM SCOPES — You create your own scope annotations for shorter lifetimes:
 *
 * - @ActivityScope: one instance per Activity
 * - @FragmentScope: one instance per Fragment
 * - @ViewModelScope: one instance per ViewModel
 *
 * A scope annotation is just a regular annotation annotated with @Scope.
 * The name is for YOUR understanding — Dagger treats all scopes the same way
 * (it caches the instance in the component that bears that scope).
 */

@Scope
@Retention(AnnotationRetention.RUNTIME)
annotation class ActivityScope

@Scope
@Retention(AnnotationRetention.RUNTIME)
annotation class FragmentScope

// An activity-scoped class: one instance per ActivitySubcomponent
@ActivityScope
class Navigator @Inject constructor() {
    fun navigateTo(screen: String) = "Navigating to $screen"
    override fun toString() = "Navigator"
}

/**
 * SCOPE RULES:
 * +-----------------------------------------------+
 * | Rule                                          |
 * +-----------------------------------------------+
 * | 1. A scoped class can only be provided by a   |
 * |    component with the SAME scope annotation.   |
 * | 2. A component can have only ONE scope.        |
 * | 3. Subcomponents must have a DIFFERENT scope   |
 * |    than their parent.                          |
 * | 4. Unscoped deps can be provided by any        |
 * |    component.                                  |
 * +-----------------------------------------------+
 */

// =====================================================
// 6. SUBCOMPONENTS
// =====================================================

/**
 * A Subcomponent is a child component that:
 * - Inherits ALL bindings from its parent component
 * - Can add its own modules and bindings
 * - Has its own scope (different from parent)
 * - Lives for a shorter lifetime than the parent
 *
 * USE CASE — The classic Android pattern:
 *
 *   AppComponent (@Singleton)
 *       |
 *       +-- ActivitySubcomponent (@ActivityScope)
 *               |
 *               +-- FragmentSubcomponent (@FragmentScope)
 *
 * The Activity subcomponent can access everything from AppComponent
 * (Retrofit, UserManager, etc.) plus its own Activity-specific deps
 * (Navigator, PresenterFactory, etc.).
 *
 * HOW TO DEFINE A SUBCOMPONENT:
 *
 * 1. Create the subcomponent interface with @Subcomponent
 * 2. Define a @Subcomponent.Factory or @Subcomponent.Builder inside it
 * 3. In the PARENT component, add a method that returns the Factory/Builder
 */

// Module specific to the Activity subcomponent
@Module
class ActivityModule {
    @Provides
    @ActivityScope
    fun provideActivityName(): String = "MainActivity"
}

// Subcomponent: inherits from parent, adds its own scope and modules
@ActivityScope
@Subcomponent(modules = [ActivityModule::class])
interface ActivitySubcomponent {

    // Provision methods — can access parent's @Singleton deps too
    fun getNavigator(): Navigator

    // Factory to create this subcomponent from the parent
    @Subcomponent.Factory
    interface Factory {
        fun create(): ActivitySubcomponent
    }
}

/**
 * In the parent AppComponent, you'd expose the subcomponent factory:
 *
 *   @Singleton
 *   @Component(modules = [NetworkModule::class])
 *   interface AppComponent {
 *       fun activitySubcomponentFactory(): ActivitySubcomponent.Factory
 *   }
 *
 * Then in your Activity:
 *
 *   val activityComponent = appComponent
 *       .activitySubcomponentFactory()
 *       .create()
 *
 *   val navigator = activityComponent.getNavigator()  // ActivityScope
 *   val retrofit = activityComponent.getRetrofit()     // from parent
 *
 * SUBCOMPONENT LIFECYCLE:
 *
 *   App starts  ──> AppComponent created (lives forever)
 *                        |
 *   Activity opens ──> ActivitySubcomponent created
 *                        |  (has access to AppComponent deps + own deps)
 *                        |
 *   Activity closes ──> ActivitySubcomponent garbage collected
 *                        (all @ActivityScope instances gone)
 */

// =====================================================
// 7. @Binds vs @Provides
// =====================================================

/**
 * Both @Binds and @Provides tell Dagger how to provide a dependency,
 * but they serve different purposes:
 *
 * @Provides — Used for FACTORY methods:
 *   - Concrete method body that creates and returns the instance
 *   - Use when construction requires logic (builders, config)
 *   - Use for third-party classes
 *
 * @Binds — Used for INTERFACE-TO-IMPLEMENTATION mapping:
 *   - Abstract method (no body)
 *   - Parameter type = implementation, Return type = interface
 *   - Dagger doesn't generate a factory method — it just records the mapping
 *   - MORE EFFICIENT than @Provides for simple bindings
 *
 * COMPARISON TABLE:
 * +------------------+------------------------------+------------------------------+
 * |                  | @Provides                    | @Binds                       |
 * +------------------+------------------------------+------------------------------+
 * | Method type      | Concrete (has body)          | Abstract (no body)           |
 * | Module type      | Class or object              | Abstract class or interface  |
 * | Use case         | Factory logic, third-party   | Interface-to-impl mapping    |
 * | Generated code   | Full factory class           | No extra factory (more       |
 * |                  |                              | efficient)                   |
 * | Parameters       | Any dependencies             | Exactly one (the impl)       |
 * | Return type      | The type to provide          | The interface/abstract type   |
 * +------------------+------------------------------+------------------------------+
 */

// Interface and implementation for @Binds example
interface AnalyticsService {
    fun trackEvent(name: String)
}

class FirebaseAnalytics @Inject constructor() : AnalyticsService {
    override fun trackEvent(name: String) {
        println("  [Firebase] Tracking: $name")
    }
}

// @Binds module — abstract class with abstract method
@Module
abstract class AnalyticsModule {

    /**
     * @Binds tells Dagger: "When someone asks for AnalyticsService,
     * give them a FirebaseAnalytics."
     *
     * The parameter type (FirebaseAnalytics) must have an @Inject constructor
     * or be provided elsewhere in the graph.
     */
    @Binds
    abstract fun bindAnalyticsService(impl: FirebaseAnalytics): AnalyticsService
}

// Equivalent @Provides approach (works, but less efficient):
//
//   @Module
//   class AnalyticsModule {
//       @Provides
//       fun provideAnalyticsService(impl: FirebaseAnalytics): AnalyticsService = impl
//   }
//
// This generates an extra factory class that just delegates — @Binds avoids that.

/**
 * WHEN TO USE EACH:
 *
 * Use @Binds when:
 * - Mapping an interface to a single implementation
 * - The implementation has an @Inject constructor
 *
 * Use @Provides when:
 * - Building third-party objects (Retrofit, OkHttp, Room)
 * - Construction needs logic (builders, conditionals)
 * - Providing primitives or configured instances
 */

// =====================================================
// 8. DAGGER 2 vs HILT
// =====================================================

/**
 * HILT is built ON TOP of Dagger 2. It simplifies Dagger for Android by:
 * - Providing predefined components tied to Android lifecycle
 * - Reducing boilerplate (no manual Component interfaces)
 * - Standardizing DI setup across the Android community
 *
 * HILT KEY ANNOTATIONS:
 *
 * @HiltAndroidApp   — on Application class, triggers Hilt code generation
 * @AndroidEntryPoint — on Activity/Fragment/Service, enables field injection
 * @HiltViewModel     — on ViewModel, enables constructor injection via Hilt
 * @InstallIn(XxxComponent::class) — tells Hilt which component a module belongs to
 *
 * HILT PREDEFINED COMPONENT HIERARCHY:
 *
 *   SingletonComponent        (@Singleton)        — Application lifetime
 *       |
 *       +-- ActivityRetainedComponent (@ActivityRetainedScoped) — survives config changes
 *       |       |
 *       |       +-- ActivityComponent (@ActivityScoped) — Activity lifetime
 *       |       |       |
 *       |       |       +-- FragmentComponent (@FragmentScoped)
 *       |       |       |
 *       |       |       +-- ViewComponent (@ViewScoped)
 *       |       |               |
 *       |       |               +-- ViewWithFragmentComponent
 *       |       |
 *       |       +-- ViewModelComponent (@ViewModelScoped) — ViewModel lifetime
 *       |
 *       +-- ServiceComponent (@ServiceScoped) — Service lifetime
 *
 * @InstallIn EXAMPLES:
 *
 *   // Module lives in SingletonComponent — available app-wide
 *   @Module
 *   @InstallIn(SingletonComponent::class)
 *   object NetworkModule {
 *       @Provides @Singleton
 *       fun provideRetrofit(): Retrofit = Retrofit.Builder()...build()
 *   }
 *
 *   // Module lives in ViewModelComponent — available in ViewModels
 *   @Module
 *   @InstallIn(ViewModelComponent::class)
 *   abstract class RepositoryModule {
 *       @Binds
 *       abstract fun bindUserRepo(impl: UserRepoImpl): UserRepo
 *   }
 *
 * HILT VIEWMODEL PATTERN:
 *
 *   @HiltViewModel
 *   class UserViewModel @Inject constructor(
 *       private val getUserUseCase: GetUserUseCase,
 *       private val savedStateHandle: SavedStateHandle
 *   ) : ViewModel() { ... }
 *
 *   // In Fragment:
 *   @AndroidEntryPoint
 *   class UserFragment : Fragment() {
 *       private val viewModel: UserViewModel by viewModels()  // Hilt provides it!
 *   }
 *
 * COMPARISON TABLE — DAGGER 2 vs HILT:
 * +-------------------------+-------------------------------+-------------------------------+
 * |                         | Dagger 2                      | Hilt                          |
 * +-------------------------+-------------------------------+-------------------------------+
 * | Components              | You define manually           | Predefined (Singleton,        |
 * |                         | (@Component interface)        | Activity, ViewModel, etc.)    |
 * +-------------------------+-------------------------------+-------------------------------+
 * | Modules                 | Listed in @Component          | @InstallIn(XxxComponent)      |
 * +-------------------------+-------------------------------+-------------------------------+
 * | ViewModel injection     | Manual: ViewModelFactory +    | @HiltViewModel +              |
 * |                         | AssistedInject or custom      | by viewModels()               |
 * +-------------------------+-------------------------------+-------------------------------+
 * | Activity/Fragment       | component.inject(this)        | @AndroidEntryPoint            |
 * | injection               | (manual call)                 | (automatic)                   |
 * +-------------------------+-------------------------------+-------------------------------+
 * | Setup boilerplate       | High (Components,             | Low (annotations only)        |
 * |                         | Subcomponents, Builders)      |                               |
 * +-------------------------+-------------------------------+-------------------------------+
 * | Flexibility             | Full control                  | Less flexible, more opinionated|
 * +-------------------------+-------------------------------+-------------------------------+
 * | Testing                 | Build test components         | @HiltAndroidTest,             |
 * |                         | manually                      | @UninstallModules             |
 * +-------------------------+-------------------------------+-------------------------------+
 * | Learning curve          | Steep                         | Moderate                      |
 * +-------------------------+-------------------------------+-------------------------------+
 * | Recommendation          | Legacy projects,              | All new Android projects      |
 * |                         | non-Android projects          | (Google recommendation)       |
 * +-------------------------+-------------------------------+-------------------------------+
 */

// =====================================================
// 9. GENERATED CODE EXPLANATION
// =====================================================

/**
 * Understanding what Dagger generates helps you debug DI issues and
 * answer deep interview questions. Here is the full generation flow:
 *
 * SOURCE CODE                ANNOTATION PROCESSOR (kapt/ksp)              GENERATED CODE
 * =========================  =========================================    ==========================
 *
 * @Inject constructor        -->  Generates Factory class               Engine_Factory
 *   class Engine                  that calls the constructor            Transmission_Factory
 *   class Transmission                                                  Car_Factory
 *   class Car(Engine, Trans)
 *
 * @Module                    -->  Generates Factory per @Provides       NetworkModule_ProvideOkHttpClientFactory
 *   provideOkHttpClient()         method                               NetworkModule_ProvideRetrofitFactory
 *   provideRetrofit(client)                                            NetworkModule_ProvideApiServiceFactory
 *   provideApiService(retro)
 *
 * @Component                 -->  Generates the Component impl          DaggerAppComponent
 *   interface AppComponent        that wires all Factories together
 *
 *
 * DETAILED LOOK AT GENERATED DaggerAppComponent:
 *
 *   public final class DaggerAppComponent implements AppComponent {
 *       // --- Module instance ---
 *       private final NetworkModule networkModule;
 *
 *       // --- Providers (lazy factory references) ---
 *       private Provider<OkHttpClient> okHttpClientProvider;
 *       private Provider<Retrofit> retrofitProvider;
 *       private Provider<Engine> engineProvider;
 *       private Provider<Transmission> transmissionProvider;
 *       private Provider<Car> carProvider;
 *       private Provider<UserManager> userManagerProvider;  // @Singleton!
 *
 *       // --- Constructor ---
 *       private DaggerAppComponent(NetworkModule networkModule) {
 *           this.networkModule = networkModule;
 *           initialize();
 *       }
 *
 *       // --- Wire everything ---
 *       private void initialize() {
 *           // Simple factories for @Inject constructors
 *           engineProvider = Engine_Factory.create();
 *           transmissionProvider = Transmission_Factory.create();
 *           carProvider = Car_Factory.create(engineProvider, transmissionProvider);
 *
 *           // Module-based factories for @Provides
 *           okHttpClientProvider = NetworkModule_ProvideOkHttpClientFactory.create(networkModule);
 *           retrofitProvider = NetworkModule_ProvideRetrofitFactory.create(
 *               networkModule, okHttpClientProvider);
 *
 *           // Singleton: wrapped in DoubleCheck for thread-safe caching
 *           userManagerProvider = DoubleCheck.provider(UserManager_Factory.create());
 *       }
 *
 *       // --- Provision methods ---
 *       @Override public Car getCar() {
 *           // Unscoped: creates new Engine, Transmission, Car each time
 *           return carProvider.get();
 *       }
 *
 *       @Override public Retrofit getRetrofit() {
 *           return retrofitProvider.get();
 *       }
 *
 *       // --- Builder ---
 *       public static Builder builder() { return new Builder(); }
 *
 *       public static final class Builder {
 *           private NetworkModule networkModule;
 *           public Builder networkModule(NetworkModule module) { ... }
 *           public AppComponent build() { return new DaggerAppComponent(networkModule); }
 *       }
 *   }
 *
 *
 * FACTORY CLASS EXAMPLE (Engine_Factory):
 *
 *   public final class Engine_Factory implements Factory<Engine> {
 *       // No dependencies, so no constructor parameters
 *       private static final Engine_Factory INSTANCE = new Engine_Factory();
 *
 *       @Override public Engine get() {
 *           return new Engine();
 *       }
 *
 *       public static Engine_Factory create() {
 *           return INSTANCE;  // Singleton factory (the factory itself, not Engine)
 *       }
 *   }
 *
 *
 * FACTORY CLASS EXAMPLE (Car_Factory — with dependencies):
 *
 *   public final class Car_Factory implements Factory<Car> {
 *       private final Provider<Engine> engineProvider;
 *       private final Provider<Transmission> transmissionProvider;
 *
 *       public Car_Factory(Provider<Engine> engine, Provider<Transmission> trans) {
 *           this.engineProvider = engine;
 *           this.transmissionProvider = trans;
 *       }
 *
 *       @Override public Car get() {
 *           return new Car(engineProvider.get(), transmissionProvider.get());
 *       }
 *
 *       public static Car_Factory create(Provider<Engine> e, Provider<Transmission> t) {
 *           return new Car_Factory(e, t);
 *       }
 *   }
 *
 *
 * DOUBLECHECK (for @Singleton):
 *
 *   public final class DoubleCheck<T> implements Provider<T> {
 *       private volatile Object instance = UNINITIALIZED;
 *       private final Provider<T> delegate;
 *
 *       public T get() {
 *           Object result = instance;
 *           if (result == UNINITIALIZED) {
 *               synchronized (this) {
 *                   result = instance;
 *                   if (result == UNINITIALIZED) {
 *                       instance = delegate.get();
 *                       result = instance;
 *                   }
 *               }
 *           }
 *           return (T) result;
 *       }
 *   }
 *
 *
 * ASCII DIAGRAM — Full Dagger Code Generation Flow:
 *
 *   +------------------+        +------------------+        +----------------------+
 *   |  Your Kotlin/    |        |  Dagger Annotation|       |  Generated Java      |
 *   |  Java Source     | -----> |  Processor (kapt) | ----> |  Source Files         |
 *   +------------------+        +------------------+        +----------------------+
 *   | @Inject          |        | Reads annotations |       | Xxx_Factory.java     |
 *   | @Module          |        | Validates graph   |       | Module_ProvideXxxFactory |
 *   | @Component       |        | Resolves deps     |       | DaggerXxxComponent   |
 *   | @Singleton       |        | Checks scopes     |       | (+ DoubleCheck wrap) |
 *   +------------------+        +------------------+        +----------------------+
 *                                      |
 *                               Compile error if:
 *                               - Missing binding
 *                               - Scope mismatch
 *                               - Dependency cycle
 */

// =====================================================
// 10. SUMMARY & INTERVIEW TIPS
// =====================================================

/**
 * DAGGER 2 CHEAT SHEET:
 *
 * +-------------------+------------------------------------------------------------+
 * | Annotation        | Purpose                                                    |
 * +-------------------+------------------------------------------------------------+
 * | @Inject           | Mark constructor/field/method for injection                 |
 * | @Module           | Class containing @Provides/@Binds methods                  |
 * | @Provides         | Factory method in a Module (concrete)                      |
 * | @Binds            | Interface-to-impl mapping in a Module (abstract)           |
 * | @Component        | Root injector interface — Dagger generates impl            |
 * | @Subcomponent     | Child component inheriting parent's bindings               |
 * | @Singleton        | One instance per component lifetime                        |
 * | @Scope            | Meta-annotation to define custom scopes                    |
 * | @Named / @Qualifier | Distinguish between multiple bindings of same type       |
 * +-------------------+------------------------------------------------------------+
 *
 * HILT ADDITIONS:
 * +-------------------------+--------------------------------------------------+
 * | Annotation              | Purpose                                          |
 * +-------------------------+--------------------------------------------------+
 * | @HiltAndroidApp         | Triggers Hilt generation on Application class    |
 * | @AndroidEntryPoint      | Enables injection in Activity/Fragment/Service   |
 * | @HiltViewModel          | Enables constructor injection in ViewModels      |
 * | @InstallIn              | Specifies which Hilt component a module lives in |
 * | @ViewModelScoped        | Scoped to ViewModel lifecycle                    |
 * | @ActivityScoped         | Scoped to Activity lifecycle                     |
 * +-------------------------+--------------------------------------------------+
 *
 *
 * INTERVIEW Q&A:
 *
 * Q1: What is Dependency Injection?
 * A:  A design pattern where a class receives its dependencies from the
 *     outside rather than creating them internally. This promotes loose
 *     coupling, testability, and separation of concerns.
 *
 * Q2: How does Dagger 2 work? Does it use reflection?
 * A:  No, Dagger 2 uses compile-time annotation processing (kapt/ksp)
 *     to generate plain Java factory classes. There is ZERO reflection
 *     at runtime, making it very fast. The tradeoff is longer build times.
 *
 * Q3: What is the difference between @Provides and @Binds?
 * A:  @Provides is a concrete factory method — you write the body that
 *     creates the instance. @Binds is an abstract method that maps an
 *     interface to its implementation — Dagger generates no extra factory,
 *     making it more efficient. Use @Binds when you're just connecting
 *     an interface to a class that has an @Inject constructor.
 *
 * Q4: What is a Component in Dagger?
 * A:  A Component is an interface annotated with @Component that serves
 *     as the root of the dependency graph. It lists the Modules it uses
 *     and exposes provision methods (to get instances) or inject methods
 *     (to inject into existing objects). Dagger generates the implementation.
 *
 * Q5: What is the difference between @Singleton in Dagger and a Kotlin object?
 * A:  A Kotlin `object` is a true JVM singleton — one instance per process,
 *     always. @Singleton in Dagger means one instance per Component instance.
 *     If you create two components, you get two "singletons." In practice,
 *     since AppComponent is usually created once in Application.onCreate(),
 *     @Singleton acts like a process-wide singleton.
 *
 * Q6: What is a Subcomponent and why use it?
 * A:  A Subcomponent is a child of a Component that inherits the parent's
 *     bindings and adds its own. Use it for shorter-lived scopes, like
 *     per-Activity or per-Fragment scoping. When the Subcomponent is GC'd,
 *     all its scoped instances are released.
 *
 * Q7: What happens if you forget to scope a dependency?
 * A:  Without a scope, Dagger creates a NEW instance every time it's
 *     requested. This is often fine for lightweight objects, but problematic
 *     for things like repositories or managers that should be shared.
 *
 * Q8: How does Hilt simplify Dagger?
 * A:  Hilt provides predefined Components tied to Android lifecycle classes
 *     (Application, Activity, Fragment, ViewModel, Service). You don't write
 *     @Component interfaces — just annotate your classes and modules with
 *     @AndroidEntryPoint and @InstallIn. Hilt handles the wiring.
 *
 * Q9: Can Dagger detect errors at compile time?
 * A:  Yes! Dagger validates the entire dependency graph at compile time.
 *     Missing bindings, scope mismatches, and dependency cycles all cause
 *     compile errors with clear messages — this is one of Dagger's biggest
 *     advantages over runtime DI frameworks.
 *
 * Q10: What is the @Named annotation used for?
 * A:   When you have multiple bindings of the same type (e.g., two Strings:
 *      a base URL and an API key), @Named("baseUrl") and @Named("apiKey")
 *      let Dagger distinguish between them. You can also create custom
 *      @Qualifier annotations for type-safe alternatives to @Named.
 */

// =====================================================
// main() — MANUAL DI DEMONSTRATING DAGGER PATTERNS
// =====================================================

/**
 * Since we don't run annotation processing, we can't call DaggerAppComponent.
 * Instead, we manually wire dependencies exactly the way Dagger would,
 * demonstrating each concept from the sections above.
 */
fun main() {

    println("=====================================================")
    println("  DAGGER 2 — DEPENDENCY INJECTION GUIDE")
    println("=====================================================")

    // -------------------------------------------------
    // Section 1: Before vs After DI
    // -------------------------------------------------
    println("\n--- Section 1: Before vs After DI ---")

    // Before DI: tightly coupled (uses real deps internally)
    val coupledRepo = CoupledUserRepository()
    println("Coupled (cannot swap deps): ${coupledRepo.getUser("1")}")

    // After DI: loosely coupled (deps injected from outside)
    val fakeApi = FakeApiService()
    val testCache = InMemoryCache()
    val decoupledRepo = DecoupledUserRepository(fakeApi, testCache)
    println("Decoupled with FakeApi:     ${decoupledRepo.getUser("1")}")

    val realApi = RealApiService()
    val prodRepo = DecoupledUserRepository(realApi, InMemoryCache())
    println("Decoupled with RealApi:     ${prodRepo.getUser("1")}")

    // -------------------------------------------------
    // Section 2: @Inject — Constructor Injection
    // (Manually doing what Dagger generates)
    // -------------------------------------------------
    println("\n--- Section 2: @Inject Constructor Injection ---")

    // Dagger would generate Engine_Factory, Transmission_Factory, Car_Factory.
    // We simulate the same thing manually:
    val engine = Engine()                           // Engine_Factory.get()
    val transmission = Transmission()               // Transmission_Factory.get()
    val car = Car(engine, transmission)             // Car_Factory.get()
    println("Car created via DI chain: $car")

    // Without scoping, every call creates new instances:
    val car2 = Car(Engine(), Transmission())
    println("Second car (different instances): $car2")
    println("Same engine? ${car.engine === car2.engine}")  // false — unscoped

    // -------------------------------------------------
    // Section 3: @Module + @Provides
    // (Manually calling what Dagger would generate)
    // -------------------------------------------------
    println("\n--- Section 3: @Module + @Provides ---")

    // Dagger calls the Module's @Provides methods in dependency order.
    // We do the same manually:
    val networkModule = NetworkModule()
    val okHttpClient = networkModule.provideOkHttpClient()   // no deps
    val retrofit = networkModule.provideRetrofit(okHttpClient) // depends on client
    println("OkHttpClient: $okHttpClient")
    println("Retrofit:     $retrofit")

    // -------------------------------------------------
    // Section 4: @Component — Simulated
    // -------------------------------------------------
    println("\n--- Section 4: @Component (simulated) ---")

    // In a real app, you'd call:
    //   val component = DaggerAppComponent.builder()
    //       .networkModule(NetworkModule())
    //       .build()
    //   val car = component.getCar()
    //
    // The generated DaggerAppComponent does EXACTLY what we did above:
    // instantiate modules, create factories, wire providers.
    // Here's a manual "component" that mimics the generated code:

    class ManualAppComponent {
        // Module instance
        private val networkModule = NetworkModule()

        // Providers (each call creates a new instance — unscoped)
        fun getCar(): Car = Car(Engine(), Transmission())
        fun getRetrofit(): Retrofit {
            val client = networkModule.provideOkHttpClient()
            return networkModule.provideRetrofit(client)
        }
    }

    val component = ManualAppComponent()
    println("Component.getCar():      ${component.getCar()}")
    println("Component.getRetrofit(): ${component.getRetrofit()}")

    // -------------------------------------------------
    // Section 5: Scoping — @Singleton simulation
    // -------------------------------------------------
    println("\n--- Section 5: Scoping (@Singleton) ---")

    // Unscoped: new instance every time
    println("Unscoped Engine: ${Engine()} vs ${Engine()} — different objects")

    // Scoped (singleton): Dagger wraps with DoubleCheck. We simulate with lazy:
    class ScopedComponent {
        // DoubleCheck.provider(...) is essentially lazy { ... } in Kotlin
        val userManager: UserManager by lazy { UserManager() }
        fun getEngine(): Engine = Engine()  // unscoped — new each time
    }

    val scopedComponent = ScopedComponent()
    val um1 = scopedComponent.userManager
    val um2 = scopedComponent.userManager
    println("Singleton UserManager — same instance? ${um1 === um2}")  // true

    um1.addUser("Alice")
    um2.addUser("Bob")
    println("UserManager state (shared): ${um1.getUsers()}")  // [Alice, Bob]

    val e1 = scopedComponent.getEngine()
    val e2 = scopedComponent.getEngine()
    println("Unscoped Engine — same instance? ${e1 === e2}")  // false

    // -------------------------------------------------
    // Section 6: Subcomponent simulation
    // -------------------------------------------------
    println("\n--- Section 6: Subcomponents ---")

    // Child component (ActivitySubcomponent equivalent)
    class ManualActivitySubcomponent(
        private val parentUserManager: UserManager  // inherited from parent
    ) {
        // Own scoped dependency
        val navigator: Navigator by lazy { Navigator() }

        fun provideUserManager(): UserManager = parentUserManager  // from parent
        fun provideNavigator(): Navigator = navigator              // own scope
    }

    // Parent component (AppComponent equivalent)
    class ManualAppComponentWithSub {
        val userManager: UserManager by lazy { UserManager() }

        // Subcomponent factory — child inherits parent's userManager
        fun createActivitySubcomponent(): ManualActivitySubcomponent {
            return ManualActivitySubcomponent(parentUserManager = userManager)
        }
    }

    val appComp = ManualAppComponentWithSub()
    val activityComp = appComp.createActivitySubcomponent()

    appComp.userManager.addUser("Charlie")
    println("Activity sees parent's UserManager: ${activityComp.provideUserManager().getUsers()}")
    println("Activity's Navigator: ${activityComp.provideNavigator().navigateTo("ProfileScreen")}")

    // When activity is destroyed, activityComp is GC'd along with its Navigator
    // But appComp.userManager survives

    // -------------------------------------------------
    // Section 7: @Binds vs @Provides
    // -------------------------------------------------
    println("\n--- Section 7: @Binds vs @Provides ---")

    // @Binds scenario: interface to implementation
    // Dagger simply records: AnalyticsService -> FirebaseAnalytics
    // No extra factory generated — just uses FirebaseAnalytics_Factory directly
    val analytics: AnalyticsService = FirebaseAnalytics()  // what @Binds does
    analytics.trackEvent("app_opened")
    analytics.trackEvent("screen_view")

    // @Provides scenario: complex construction (Retrofit, OkHttp, etc.)
    // Generates a full factory class with construction logic
    val providedRetrofit = NetworkModule().let { module ->
        val client = module.provideOkHttpClient()
        module.provideRetrofit(client)
    }
    println("@Provides result: $providedRetrofit")

    // -------------------------------------------------
    // Section 9: Full manual DI graph (mimicking generated code)
    // -------------------------------------------------
    println("\n--- Section 9: Full Generated DI Graph Simulation ---")

    // This is exactly what DaggerAppComponent does internally:
    class FullDaggerSimulation {
        // Module instances
        private val networkModule = NetworkModule()

        // Singleton providers (DoubleCheck equivalent)
        private val userManagerInstance: UserManager by lazy { UserManager() }

        // Unscoped providers (new instance each time)
        private fun createEngine() = Engine()
        private fun createTransmission() = Transmission()
        private fun createCar() = Car(createEngine(), createTransmission())

        // Module-based providers
        private fun createOkHttpClient() = networkModule.provideOkHttpClient()
        private fun createRetrofit() = networkModule.provideRetrofit(createOkHttpClient())

        // Public API (matches @Component interface methods)
        fun getCar(): Car = createCar()
        fun getRetrofit(): Retrofit = createRetrofit()
        fun getUserManager(): UserManager = userManagerInstance  // singleton
    }

    val dagger = FullDaggerSimulation()
    println("Car:         ${dagger.getCar()}")
    println("Retrofit:    ${dagger.getRetrofit()}")
    println("UserManager: ${dagger.getUserManager()}")
    dagger.getUserManager().addUser("Dave")
    println("UserManager (same instance): ${dagger.getUserManager()}")

    // -------------------------------------------------
    // Summary
    // -------------------------------------------------
    println("\n=====================================================")
    println("  KEY TAKEAWAYS")
    println("=====================================================")
    println("  1. @Inject       -> Dagger generates a Factory that calls your constructor")
    println("  2. @Module       -> Groups @Provides methods for things you can't @Inject")
    println("  3. @Provides     -> Factory method for third-party / complex creation")
    println("  4. @Binds        -> Efficient interface-to-impl mapping (abstract method)")
    println("  5. @Component    -> Root injector; Dagger generates DaggerXxxComponent")
    println("  6. @Subcomponent -> Child component; inherits parent bindings, own scope")
    println("  7. @Singleton    -> Cached instance via DoubleCheck (one per component)")
    println("  8. Hilt          -> Opinionated layer on Dagger for Android; use for new projects")
    println("  9. Generated code -> Factories + DaggerComponent + DoubleCheck; no reflection")
    println("=====================================================")
}
