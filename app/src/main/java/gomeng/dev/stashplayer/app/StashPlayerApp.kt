package gomeng.dev.stashplayer.app

import android.app.Activity
import android.app.Application
import android.annotation.TargetApi
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.view.WindowManager
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.key
import gomeng.dev.stashplayer.core.local.StashLocalLibraryRepository
import gomeng.dev.stashplayer.core.local.libraryStorage
import gomeng.dev.stashplayer.core.network.StashServerProfile
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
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

class StashPlayerApp : Application(), ImageLoaderFactory {
    internal val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onCreate() {
        super.onCreate()
        updateStashStringContext(this)
        StashDebugLogBuffer.initialize(this)
        // Application is created once per process, unlike activities or Compose routes.
        applicationScope.launch {
            try {
                StashSettingsRepository(this@StashPlayerApp).recordDeveloperPromoProcessLaunch()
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

    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .okHttpClient { OkHttpClient().withStashOriginGuard() }
        .components {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                add(ImageDecoderDecoder.Factory())
            } else {
                add(GifDecoder.Factory())
            }
        }
        .build()
}

internal data class StashSession(
    val saved: StashServerProfile?,
    val active: StashServerProfile?,
    val library: StashLocalLibraryRepository,
)

internal val LocalStashSession = compositionLocalOf<StashSession> { error("Missing Stash session") }

@Composable
fun StashPlayerAppRoot() {
    val context = LocalContext.current
    val localView = LocalView.current
    val deviceConfiguration = LocalConfiguration.current
    val repository = remember(context) { StashSettingsRepository(context) }
    // A successful first connection replaces the entire account-specific navigation tree.
    // Finish the save and own the optional lock offer above that boundary.
    val appScope = rememberCoroutineScope()
    var offerForLibrary by remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
    val themeMode by repository.themeMode.collectAsState(
        initial = StashSettingsRepository.DEFAULT_THEME_MODE,
    )
    val appLanguage by repository.appLanguage.collectAsState(
        initial = StashSettingsRepository.DEFAULT_APP_LANGUAGE,
    )
    val accentColor by repository.accentColor.collectAsState(
        initial = StashSettingsRepository.DEFAULT_ACCENT_COLOR,
    )
    val uiScale by repository.uiScale.collectAsState(
        initial = StashSettingsRepository.DEFAULT_UI_SCALE,
    )
    val recentAppsPrivacyEnabled by repository.recentAppsPrivacyEnabled.collectAsState(
        initial = StashSettingsRepository.DEFAULT_RECENT_APPS_PRIVACY_ENABLED,
    )
    val binding by remember(repository) {
        repository.savedServerProfile.distinctUntilChanged().map { profile ->
            profile to context.libraryStorage(profile)
        }
    }.collectAsState(initial = null)
    val biometricAppLockEnabledState = repository.biometricAppLockEnabled.collectAsState(initial = null as Boolean?)
    val biometricAppLockEnabled = biometricAppLockEnabledState.value
    var appSessionUnlocked by rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    LaunchedEffect(biometricAppLockEnabled) {
        if (biometricAppLockEnabled == false) {
            appSessionUnlocked = true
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
        hideRecentAppsPreview = recentAppsPrivacyEnabled,
    )

    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalConfiguration provides localizedConfiguration,
    ) {
        StashPlayerTheme(
            darkTheme = darkTheme,
            accentColor = accentColor,
        ) {
            val background = MaterialTheme.colorScheme.background
            Surface(modifier = Modifier.fillMaxSize(), color = background) {
                val (savedProfile, storage) = binding ?: return@Surface
                biometricAppLockEnabled?.let { appLockEnabled ->
                    BiometricAppLockGate(
                        hasSavedProfile = savedProfile != null,
                        appLockEnabled = appLockEnabled,
                        appSessionUnlocked = appSessionUnlocked,
                        onUnlocked = { appSessionUnlocked = true },
                    ) {
                        key(storage.id) {
                            val library = remember { StashLocalLibraryRepository(context, storage) }
                            val activeProfile by remember(savedProfile) {
                                repository.reachableProfile(savedProfile)
                            }.collectAsState(initial = null)
                            val session = StashSession(savedProfile, activeProfile, library)
                            CompositionLocalProvider(LocalStashSession provides session) {
                                StashNavHost(
                                    isFoldLikeLayout = isFoldLikeLayout,
                                    uiScale = uiScale,
                                    onSaveVerified = { profile, offer ->
                                        appScope.async {
                                            runCatching {
                                                repository.saveServerProfile(profile)
                                                offerForLibrary = if (offer) profile.localStorageScope() else null
                                            }
                                        }.await().getOrThrow()
                                    },
                                )
                                if (offerForLibrary == storage.id && !appLockEnabled) {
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
            setRecentsScreenshotEnabled(activity, enabled = false)
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        RecentsPrivacyProtection.SecureWindowFlag -> {
            activity.window.setFlags(
                WindowManager.LayoutParams.FLAG_SECURE,
                WindowManager.LayoutParams.FLAG_SECURE,
            )
        }
    }
}

@TargetApi(Build.VERSION_CODES.TIRAMISU)
private fun setRecentsScreenshotEnabled(activity: Activity, enabled: Boolean) {
    activity.setRecentsScreenshotEnabled(enabled)
}

internal tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}
