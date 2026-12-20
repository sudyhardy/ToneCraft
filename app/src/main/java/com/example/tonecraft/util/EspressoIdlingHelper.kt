package com.example.tonecraft.util

import java.util.concurrent.atomic.AtomicInteger

/**
 * Signals async AI work to Espresso tests via a counting idling resource
 * when the espresso-idling-resource artifact is on the classpath.
 *
 * Uses reflection so unit tests and plain JVM code never hard-depend on Espresso.
 */
object EspressoIdlingHelper {

    private val counter = AtomicInteger(0)
    private val resource: Any? by lazy { createCountingResource() }

    @JvmStatic
    fun getIdlingResource(): Any? = resource

    fun increment() {
        counter.incrementAndGet()
        invokeResource("increment")
    }

    fun decrement() {
        if (counter.get() > 0) counter.decrementAndGet()
        invokeResource("decrement")
    }

    val isIdle: Boolean
        get() = counter.get() == 0

    private fun createCountingResource(): Any? = try {
        val clazz = Class.forName("androidx.test.espresso.idling.CountingIdlingResource")
        clazz.getConstructor(String::class.java).newInstance("ToneCraftAI")
    } catch (_: Throwable) {
        null
    }

    private fun invokeResource(method: String) {
        val target = resource ?: return
        runCatching { target.javaClass.getMethod(method).invoke(target) }
    }
}
