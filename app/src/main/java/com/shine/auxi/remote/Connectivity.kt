package com.shine.auxi.remote

import android.content.Context
import android.content.Context.CONNECTIVITY_SERVICE
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume

private fun NetworkCapabilities.hasValidatedInternet(): Boolean =
    hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)

fun hasValidatedInternet(context: Context): Boolean {
    val manager = context.getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager
    val network = manager.activeNetwork ?: return false
    return manager.getNetworkCapabilities(network)?.hasValidatedInternet() == true
}

object NetworkStatus {
    private val onlineState = MutableStateFlow(false)
    val online: StateFlow<Boolean> = onlineState
    fun refresh(context: Context) { onlineState.value = hasValidatedInternet(context) }
    fun update(capabilities: NetworkCapabilities?) {
        onlineState.value = capabilities?.hasValidatedInternet() == true
    }
}

suspend fun awaitValidatedInternet(context: Context) {
    val manager = context.getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager
    if (hasValidatedInternet(context)) return

    suspendCancellableCoroutine { continuation ->
        val resumed = AtomicBoolean(false)
        lateinit var callback: ConnectivityManager.NetworkCallback

        fun resumeWhenOnline() {
            if (resumed.compareAndSet(false, true)) {
                runCatching { manager.unregisterNetworkCallback(callback) }
                if (continuation.isActive) continuation.resume(Unit)
            }
        }

        callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                if (manager.getNetworkCapabilities(network)?.hasValidatedInternet() == true) {
                    resumeWhenOnline()
                }
            }

            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities
            ) {
                if (networkCapabilities.hasValidatedInternet()) resumeWhenOnline()
            }
        }

        continuation.invokeOnCancellation {
            if (resumed.compareAndSet(false, true)) {
                runCatching { manager.unregisterNetworkCallback(callback) }
            }
        }

        try {
            manager.registerDefaultNetworkCallback(callback)
            if (hasValidatedInternet(context)) resumeWhenOnline()
        } catch (error: Exception) {
            runCatching { manager.unregisterNetworkCallback(callback) }
            if (resumed.compareAndSet(false, true) && continuation.isActive) {
                continuation.resumeWith(Result.failure(error))
            }
        }
    }
}
