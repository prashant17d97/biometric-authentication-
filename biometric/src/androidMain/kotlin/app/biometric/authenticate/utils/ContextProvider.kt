package app.biometric.authenticate.utils

import android.app.Application
import android.content.Context
import app.biometric.authenticate.utils.ContextProvider.register

/**
 * Provides access to the Android application context
 * This is a singleton that must be initialized at application startup
 */
object ContextProvider {
    @Volatile
    private var appContext: Context? = null

    private val lock = Any()
    private var refCount: Int = 0

    /**
     * Registers the Android application context for biometric authentication.
     *
     * This function is an extension on the `Application` class and provides a convenient way
     * to register the application context with the `AndroidContextProvider`.
     * Registering the context is necessary for biometric authentication to function correctly.
     *
     * It is recommended to call this function in your `Application.onCreate()` method.
     *
     * @return `true` if this call performed the initial registration (i.e., ref-count went from 0 -> 1), `false` otherwise.
     * @see ContextProvider.register
     */
    fun Application.registerBiometricContext(): Boolean = register(this)

    /**
     * Register using any Context; we persist the applicationContext.
     * Returns true if this call performed the initial registration.
     *
     * Safe to call multiple times—even from different modules. Internally ref-counted.
     */
    fun register(context: Context): Boolean {
        synchronized(lock) {
            val ctx = context.applicationContext
            return if (appContext == null) {
                appContext = ctx
                refCount = 1
                true
            } else {
                // If a different context is passed after initialization, we keep the original.
                // We still bump the ref-count so the caller can later unregister safely.
                refCount += 1
                false
            }
        }
    }

    /** True if at least one successful [register] call is in effect. */
    val isRegistered: Boolean
        get() = appContext != null

    /** The stored Application Context (throws if not registered). */
    val context: Context
        get() =
            appContext
                ?: error(
                    "PermissionContextRegistry is not registered. Call `PermissionContextRegistry.register(application)` in your Application.onCreate()."
                )

    /** Convenience helper to run a block with the stored context. */
    inline fun <T> withContext(block: (Context) -> T): T = block(context)
}
