package gomeng.dev.stashplayer.app

import android.app.Activity
import android.app.Application
import androidx.annotation.RequiresApi
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.view.WindowManager
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.basic.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.key
import gomeng.dev.stashplayer.core.local.StashLocalLibraryRepository
import gomeng.dev.stashplayer.core.local.libraryStorage
import gomeng.dev.stashplayer.core.network.StashServerProfile
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.gif.AnimatedImageDecoder
import gomeng.dev.stashplayer.core.player.PlaybackSessionStore
import gomeng.dev.stashplayer.core.network.withStashOriginGuard
import okhttp3.OkHttpClient
import gomeng.dev.stashplayer.app.navigation.StashNavHost
import gomeng.dev.stashplayer.app.navigation.isFoldLikeLayoutBySmallestWidthDp
import gomeng.dev.stashplayer.core.debug.StashDebugLogBuffer
import gomeng.dev.stashplayer.core.network.StashSettingsRepository
import gomeng.dev.stashplayer.core.security.RecentsPrivacyProtection
import gomeng.dev.stashplayer.core.security.resolveRecentsPrivacyProtection
import gomeng.dev.stashplayer.core.ui.i18n.updateStashStringContext
import gomeng.dev.stashplayer.core.ui.i18n.withStashAppLanguage
import gomeng.dev.stashplayer.core.ui.theme.StashPlayerTheme
import gomeng.dev.stashplayer.core.ui.theme.resolveStashDarkTheme
import gomeng.dev.stashplayer.feature.security.BiometricAppLockGate
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.async
import androidx.compose.runtime.rememberCoroutineScope
import gomeng.dev.stashplayer.feature.setup.BiometricOnboardingOffer
import gomeng.dev.stashplayer.core.network.localStorageScope

class StashPlayerApp : Application(), SingletonImageLoader.Factory {
    internal val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onCreate() {
        super.onCreate()
        updateStashStringContext(this)
        StashDebugLogBuffer.initialize(this)
        // Application is created once per process, unlike activities or Compose routes.
        applicationScope.launch {
            try {
                settings.recordDeveloperPromoProcessLaunch()
            } catch (_: IOException) {
                StashDebugLogBuffer.record("DeveloperPromo", "Could not persist process launch")
            }
        }
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            StashDebugLogBuffer.record("Uncaught", "Thread ${thread.name}", throwable)
            previousHandler?.uncaughtException(thread, throwable)
        }
    }

    internal val settings by lazy { StashSettingsRepository(this) }
    internal val playbackSessions by lazy { PlaybackSessionStore(this, applicationScope) }

    override fun newImageLoader(context: Context): ImageLoader = ImageLoader.Builder(context)
        .components {
            add(OkHttpNetworkFetcherFactory(callFactory = { OkHttpClient().withStashOriginGuard() }))
            add(AnimatedImageDecoder.Factory())
        }
        .build()
}

// The credential repair signal and the Keystore cipher belong to one application instance.
internal val Context.stashSettings: StashSettingsRepository
    get() = (applicationContext as StashPlayerApp).settings

internal data class StashSession(
    val saved: StashServerProfile?,
    val active: StashServerProfile?,
    val library: StashLocalLibraryRepository,
    val lockNow: (() -> Unit)? = null,
)

internal val LocalStashSession = compositionLocalOf<StashSession> { error("Missing Stash session") }

// A rotation may retain the unlock. A recreated process must authenticate again.
internal class AppLockSession : ViewModel() {
    var unlocked by mutableStateOf(false)
}

@Composable
fun StashPlayerAppRoot() {
    val context = LocalContext.current
    val localView = LocalView.current
    val deviceConfiguration = LocalConfiguration.current
    val repository = context.stashSettings
    // A successful first connection replaces the entire account-specific navigation tree.
    // Finish the save and own the optional lock offer above that boundary.
    val appScope = rememberCoroutineScope()
    var offerForLibrary by remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
    val themeMode by repository.themeMode.collectAsStateWithLifecycle(
        initialValue = StashSettingsRepository.DEFAULT_THEME_MODE,
    )
    val appLanguage by repository.appLanguage.collectAsStateWithLifecycle(
        initialValue = StashSettingsRepository.DEFAULT_APP_LANGUAGE,
    )
    val accentColor by repository.accentColor.collectAsStateWithLifecycle(
        initialValue = StashSettingsRepository.DEFAULT_ACCENT_COLOR,
    )
    val uiScale by repository.uiScale.collectAsStateWithLifecycle(
        initialValue = StashSettingsRepository.DEFAULT_UI_SCALE,
    )
    val recentAppsPrivacyEnabled by repository.recentAppsPrivacyEnabled.collectAsStateWithLifecycle(
        initialValue = null as Boolean?,
    )
    val binding by remember(repository) {
        repository.savedServerState.distinctUntilChanged().map { server ->
            // Never pin unscoped legacy data to a signed-out identity on a temporary read error.
            server to if (server.issue == null) context.libraryStorage(server.profile) else null
        }
    }.collectAsStateWithLifecycle(initialValue = null)
    val biometricAppLockEnabledState = repository.biometricAppLockEnabled.collectAsStateWithLifecycle(initialValue = null as Boolean?)
    val biometricAppLockEnabled = biometricAppLockEnabledState.value
    val lockSession = viewModel<AppLockSession>()
    LaunchedEffect(biometricAppLockEnabled) {
        if (biometricAppLockEnabled == false) {
            lockSession.unlocked = true
        } else if (biometricAppLockEnabled == true) {
            offerForLibrary = null
        }
    }
    val localizedContext = remember(context, appLanguage) {
        context.withStashAppLanguage(appLanguage)
    }
    // Keep the current bounds and orientation when using an app-specific locale.
    val localizedConfiguration = remember(deviceConfiguration, localizedContext) {
        android.content.res.Configuration(deviceConfiguration).apply {
            setLocales(localizedContext.resources.configuration.locales)
        }
    }
    updateStashStringContext(localizedContext)
    val darkTheme = resolveStashDarkTheme(themeMode, isSystemInDarkTheme())
    val isFoldLikeLayout = isFoldLikeLayoutBySmallestWidthDp(deviceConfiguration.smallestScreenWidthDp)
    val activity = remember(context, localView) {
        context.findHostActivity() ?: localView.context.findHostActivity()
    }

    RecentsPrivacyEffect(
        activity = activity,
        hideRecentAppsPreview = recentAppsPrivacyEnabled != false,
    )

    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalConfiguration provides localizedConfiguration,
    ) {
        StashPlayerTheme(
            darkTheme = darkTheme,
            accentColor = accentColor,
        ) {
            val background = MiuixTheme.colorScheme.background
            Surface(modifier = Modifier.fillMaxSize(), color = background) {
                if (recentAppsPrivacyEnabled == null) return@Surface
                val (server, storage) = binding ?: return@Surface
                val savedProfile = server.profile
                val save: suspend (StashServerProfile, Boolean) -> Unit = { profile, offer ->
                    appScope.async {
                        runCatching {
                            repository.saveServerProfile(profile)
                            offerForLibrary = if (offer) profile.localStorageScope() else null
                        }
                    }.await().getOrThrow()
                }
                biometricAppLockEnabled?.let { appLockEnabled ->
                    BiometricAppLockGate(
                        hasSavedProfile = savedProfile != null || server.issue != null,
                        appLockEnabled = appLockEnabled,
                        appSessionUnlocked = lockSession.unlocked,
                        onUnlocked = { lockSession.unlocked = true },
                    ) {
                        key(storage?.id) {
                            ServerAccessGate(server, repository, isFoldLikeLayout, save) { activeProfile ->
                                val local = requireNotNull(storage)
                                val library = remember { StashLocalLibraryRepository(context, local) }
                                val session = StashSession(
                                    saved = savedProfile, active = activeProfile, library = library,
                                    lockNow = if (appLockEnabled && savedProfile != null) ({
                                        (context.applicationContext as StashPlayerApp).playbackSessions.close()
                                        lockSession.unlocked = false
                                    }) else null,
                                )
                                CompositionLocalProvider(LocalStashSession provides session) {
                                    StashNavHost(
                                        isFoldLikeLayout = isFoldLikeLayout,
                                        uiScale = uiScale,
                                        onSaveVerified = save,
                                    )
                                    if (offerForLibrary == local.id && !appLockEnabled) {
                                        BiometricOnboardingOffer(repository) { offerForLibrary = null }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentsPrivacyEffect(
    activity: Activity?,
    hideRecentAppsPreview: Boolean,
) {
    DisposableEffect(activity, hideRecentAppsPreview) {
        applyRecentsPrivacyProtection(activity, hideRecentAppsPreview)
        onDispose {
            applyRecentsPrivacyProtection(activity, hideRecentAppsPreview = false)
        }
    }
}

private fun applyRecentsPrivacyProtection(
    activity: Activity?,
    hideRecentAppsPreview: Boolean,
) {
    if (activity == null) return
    when (
        resolveRecentsPrivacyProtection(
            hideRecentAppsPreview = hideRecentAppsPreview,
            sdkInt = Build.VERSION.SDK_INT,
        )
    ) {
        RecentsPrivacyProtection.None -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                setRecentsScreenshotEnabled(activity, enabled = true)
            }
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        RecentsPrivacyProtection.RecentsScreenshotDisabled -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                setRecentsScreenshotEnabled(activity, enabled = false)
                activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
        RecentsPrivacyProtection.SecureWindowFlag -> {
            activity.window.setFlags(
                WindowManager.LayoutParams.FLAG_SECURE,
                WindowManager.LayoutParams.FLAG_SECURE,
            )
        }
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun setRecentsScreenshotEnabled(activity: Activity, enabled: Boolean) {
    activity.setRecentsScreenshotEnabled(enabled)
}

internal tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}
