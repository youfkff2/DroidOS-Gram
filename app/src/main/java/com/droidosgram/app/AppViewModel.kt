package com.droidosgram.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.droidosgram.app.core.data.AuthState
import com.droidosgram.app.core.data.SettingsStore
import com.droidosgram.app.core.data.TdLibTelegramRepository
import com.droidosgram.app.core.data.TelegramRepository
import com.droidosgram.app.demo.DemoSupport
import com.droidosgram.app.ui.theme.ThemeMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class SessionMode { Boot, Onboarding, Demo, Real, MissingConfig }

data class UiBanner(
    val id: Long,
    val message: String,
    val isError: Boolean = false,
)

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application
    private val settings = SettingsStore(application)

    val themeMode: StateFlow<ThemeMode> = settings.themeMode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = ThemeMode.System,
    )

    val hapticsEnabled: StateFlow<Boolean> = settings.hapticsEnabled.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = true,
    )

    private val _session = MutableStateFlow(SessionMode.Boot)
    val session: StateFlow<SessionMode> = _session.asStateFlow()

    private val _repository = MutableStateFlow<TelegramRepository?>(null)
    val repository: StateFlow<TelegramRepository?> = _repository.asStateFlow()

    private val _banner = MutableStateFlow<UiBanner?>(null)
    val banner: StateFlow<UiBanner?> = _banner.asStateFlow()

    private var bannerJob: Job? = null
    private var bannerCounter = 0L
    private var sessionObserverJob: Job? = null

    init {
        viewModelScope.launch { restoreSession() }
    }

    private suspend fun restoreSession() {
        val savedMode = settings.lastSessionMode.first()
        when (savedMode) {
            "demo" -> if (DemoSupport.available) {
                startDemo(persist = false)
            } else {
                _session.value = SessionMode.Onboarding
            }
            "real" -> {
                val credentials = resolveCredentials()
                if (credentials != null) {
                    startReal(credentials.first, credentials.second, persist = false)
                } else {
                    _session.value = SessionMode.MissingConfig
                }
            }
            else -> _session.value = SessionMode.Onboarding
        }
    }

    fun enterDemoMode() {
        viewModelScope.launch {
            if (DemoSupport.available) {
                startDemo(persist = true)
            } else {
                showBanner("Demo Mode is only available in debug builds", isError = true)
            }
        }
    }

    fun signInWithTelegram() {
        viewModelScope.launch {
            val credentials = resolveCredentials()
            if (credentials == null) {
                _session.value = SessionMode.MissingConfig
            } else {
                startReal(credentials.first, credentials.second, persist = true)
            }
        }
    }

    /**
     * Debug-only credential entry. Returns null on success or a user-facing error message.
     */
    fun saveCredentialsAndSignIn(apiIdText: String, apiHashText: String): String? {
        if (!BuildConfig.DEBUG) return "Entering credentials is disabled in this build."
        val apiId = apiIdText.trim().toIntOrNull()
        if (apiId == null || apiId <= 0) return "API ID must be a positive number."
        val apiHash = apiHashText.trim()
        if (apiHash.length < 16) return "API hash looks too short."
        viewModelScope.launch {
            settings.saveCredentials(apiId, apiHash)
            startReal(apiId, apiHash, persist = true)
        }
        return null
    }

    fun cancelMissingConfig() {
        viewModelScope.launch {
            settings.setSessionMode(null)
            _session.value = SessionMode.Onboarding
        }
    }

    private suspend fun resolveCredentials(): Pair<Int, String>? {
        val buildId = BuildConfig.TELEGRAM_API_ID
        val buildHash = BuildConfig.TELEGRAM_API_HASH
        if (buildId > 0 && buildHash.isNotBlank()) return buildId to buildHash
        if (!BuildConfig.DEBUG) return null
        val savedId = settings.savedApiId()
        val savedHash = settings.savedApiHash()
        return if (savedId > 0 && savedHash.isNotBlank()) savedId to savedHash else null
    }

    private suspend fun startDemo(persist: Boolean) {
        closeRepository()
        val repo = DemoSupport.create(viewModelScope) ?: run {
            _session.value = SessionMode.Onboarding
            return
        }
        if (persist) settings.setSessionMode("demo")
        _repository.value = repo
        _session.value = SessionMode.Demo
    }

    private suspend fun startReal(apiId: Int, apiHash: String, persist: Boolean) {
        closeRepository()
        if (persist) settings.setSessionMode("real")
        val repo = TdLibTelegramRepository(app, apiId, apiHash)
        _repository.value = repo
        _session.value = SessionMode.Real
        sessionObserverJob = viewModelScope.launch {
            repo.authState.collect { state ->
                if (state is AuthState.LoggedOut) {
                    settings.setSessionMode(null)
                    _session.value = SessionMode.Onboarding
                    closeRepository()
                }
            }
        }
    }

    fun retryRealSession() {
        viewModelScope.launch {
            val credentials = resolveCredentials()
            if (credentials == null) {
                _session.value = SessionMode.MissingConfig
            } else {
                startReal(credentials.first, credentials.second, persist = true)
            }
        }
    }

    fun leaveSession() {
        closeRepository()
        viewModelScope.launch { settings.setSessionMode(null) }
        _session.value = SessionMode.Onboarding
    }

    fun leaveDemo() {
        leaveSession()
    }

    fun submitPhoneNumber(phoneNumber: String) {
        viewModelScope.launch { _repository.value?.submitPhoneNumber(phoneNumber) }
    }

    fun submitCode(code: String) {
        viewModelScope.launch { _repository.value?.submitCode(code) }
    }

    fun submitPassword(password: String) {
        viewModelScope.launch { _repository.value?.submitPassword(password) }
    }

    fun signOut(allDevices: Boolean = false) {
        val repo = _repository.value ?: return
        if (repo.mode == com.droidosgram.app.core.data.RepositoryMode.Demo) {
            leaveSession()
            return
        }
        viewModelScope.launch {
            runCatching { repo.logout(allDevices) }
                .onFailure { showBanner(it.message ?: "Sign out failed", isError = true) }
        }
    }

    fun resetDemoData() {
        viewModelScope.launch {
            val repo = _repository.value ?: return@launch
            if (repo.resetDemoData()) showBanner("Demo data reset")
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settings.setThemeMode(mode) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { settings.setHapticsEnabled(enabled) }
    }

    fun showBanner(message: String, isError: Boolean = false) {
        bannerJob?.cancel()
        val banner = UiBanner(id = ++bannerCounter, message = message, isError = isError)
        _banner.value = banner
        bannerJob = viewModelScope.launch {
            delay(2400)
            if (_banner.value?.id == banner.id) _banner.value = null
        }
    }

    fun dismissBanner() {
        bannerJob?.cancel()
        _banner.value = null
    }

    private fun closeRepository() {
        sessionObserverJob?.cancel()
        sessionObserverJob = null
        val repo = _repository.value
        _repository.value = null
        runCatching { repo?.close() }
    }

    override fun onCleared() {
        closeRepository()
        super.onCleared()
    }
}

val AuthState.isReady: Boolean get() = this is AuthState.Ready
