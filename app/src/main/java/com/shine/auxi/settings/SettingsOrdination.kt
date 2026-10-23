package com.shine.auxi.settings

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
class SettingsOrdination(
    private val settingsConfig: SettingsConfig,
    private val scope: CoroutineScope
) {
    private val _activeSettings =
        MutableStateFlow(SettingsValues())
    val activeSettings: StateFlow<SettingsValues> =
        _activeSettings.asStateFlow()
    private var observationJob: Job? = null
    fun start() {
        if (observationJob?.isActive == true) return
        observationJob = scope.launch {
            settingsConfig.current.collect { settings ->
                _activeSettings.value = settings
            }
        }
    }
    fun stop() {
        observationJob?.cancel()
        observationJob = null
    }
}
