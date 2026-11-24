package com.shine.auxi.remote

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Shared status and gate for database requests, so cloud work runs one request at a time. */
object SyncStatus {
    private val requestGate = Mutex()
    private val activeRequests = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = activeRequests

    suspend fun <T> run(block: suspend () -> T): T = requestGate.withLock {
        activeRequests.value = true
        try {
            block()
        } finally {
            activeRequests.value = false
        }
    }
}
