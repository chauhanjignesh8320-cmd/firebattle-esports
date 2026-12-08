package com.example.ads

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppSettings
import com.example.ui.theme.ArenaHeaderNavy
import com.example.ui.theme.TextMuted
import com.unity3d.ads.IUnityAdsInitializationListener
import com.unity3d.ads.IUnityAdsLoadListener
import com.unity3d.ads.IUnityAdsShowListener
import com.unity3d.ads.UnityAds
import com.unity3d.ads.UnityAdsLoadOptions
import com.unity3d.ads.UnityAdsShowOptions
import com.unity3d.services.banners.BannerErrorInfo
import com.unity3d.services.banners.BannerView
import com.unity3d.services.banners.UnityBannerSize
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object UnityAdsController {
    private const val TAG = "UnityAdsController"
    private const val INTERSTITIAL_COOLDOWN_MS = 90_000L

    private var initializedGameId: String? = null
    private var initializedTestMode: Boolean? = null
    private var isInitializing = false
    private var loadedInterstitialPlacement: String? = null
    private var isLoadingInterstitial = false
    private var lastInterstitialShownAtMs = 0L

    private val _sdkReady = MutableStateFlow(false)
    val sdkReady: StateFlow<Boolean> = _sdkReady.asStateFlow()

    private val _initError = MutableStateFlow<String?>(null)
    val initError: StateFlow<String?> = _initError.asStateFlow()

    private val _interstitialStatus = MutableStateFlow("Not loaded yet")
    val interstitialStatus: StateFlow<String> = _interstitialStatus.asStateFlow()

    fun syncAndPreload(context: Context, settings: AppSettings) {
        val gameId = settings.unityGameId.trim()
        if (!settings.adsEnabled || gameId.isBlank()) return

        if (UnityAds.isInitialized) {
            if (!_sdkReady.value) {
                _sdkReady.value = true
                _initError.value = null
            }
            if (initializedGameId == null) {
                initializedGameId = gameId
                initializedTestMode = settings.adsTestMode
            }
            preloadInterstitial(settings.unityInterstitialPlacementId)
            return
        }

        if (isInitializing && initializedGameId == gameId && initializedTestMode == settings.adsTestMode) {
            return
        }

        initializedGameId = gameId
        initializedTestMode = settings.adsTestMode
        isInitializing = true
        _sdkReady.value = false
        _initError.value = null
        _interstitialStatus.value = "Initializing Unity SDK..."
        loadedInterstitialPlacement = null

        UnityAds.initialize(
            context.applicationContext,
            gameId,
            settings.adsTestMode,
            object : IUnityAdsInitializationListener {
                override fun onInitializationComplete() {
                    isInitializing = false
                    _sdkReady.value = true
                    _initError.value = null
                    _interstitialStatus.value = "SDK Ready — loading video ad..."
                    preloadInterstitial(settings.unityInterstitialPlacementId)
                }

                override fun onInitializationFailed(
                    error: UnityAds.UnityAdsInitializationError?,
                    message: String?
                ) {
                    isInitializing = false
                    _sdkReady.value = false
                    val errText = message ?: error?.name ?: "Initialization failed"
                    _initError.value = errText
                    _interstitialStatus.value = "SDK Init Failed: $errText"
                    Log.w(TAG, "Unity Ads init failed: $error - $message")
                }
            }
        )
    }

    private fun preloadInterstitial(
        rawPlacementId: String,
        onLoadedCallback: (() -> Unit)? = null
    ) {
        val placementId = rawPlacementId.trim().ifBlank { "Interstitial_Android" }
        if (!UnityAds.isInitialized) return
        if (loadedInterstitialPlacement == placementId) {
            _interstitialStatus.value = "Video Ad Ready ($placementId)"
            onLoadedCallback?.invoke()
            return
        }
        if (isLoadingInterstitial) return
        isLoadingInterstitial = true
        _interstitialStatus.value = "Loading video ad ($placementId)..."
        UnityAds.load(
            placementId,
            UnityAdsLoadOptions(),
            object : IUnityAdsLoadListener {
                override fun onUnityAdsAdLoaded(placementIdLoaded: String?) {
                    isLoadingInterstitial = false
                    loadedInterstitialPlacement = placementIdLoaded ?: placementId
                    _interstitialStatus.value = "Video Ad Ready ($placementId)"
                    onLoadedCallback?.invoke()
                }

                override fun onUnityAdsFailedToLoad(
                    placementIdFailed: String?,
                    error: UnityAds.UnityAdsLoadError?,
                    message: String?
                ) {
                    isLoadingInterstitial = false
                    loadedInterstitialPlacement = null
                    val errText = message?.takeIf { it.isNotBlank() } ?: error?.name ?: "No fill"
                    _interstitialStatus.value = "Video ($placementId): $errText"
                    Log.w(TAG, "Interstitial preload failed ($placementIdFailed): $error - $message")
                }
            }
        )
    }

    fun showInterstitialNow(context: Context, settings: AppSettings) {
        val gameId = settings.unityGameId.trim()
        if (gameId.isBlank()) {
            _interstitialStatus.value = "Enter Unity Android Game ID first."
            return
        }
        val activity = context.findActivity()
        if (activity == null) {
            _interstitialStatus.value = "Activity unavailable."
            return
        }
        val placementId = settings.unityInterstitialPlacementId.trim().ifBlank { "Interstitial_Android" }
        val activeSettings = settings.copy(adsEnabled = true)
        syncAndPreload(context, activeSettings)
        if (!UnityAds.isInitialized) {
            _interstitialStatus.value = _initError.value?.let { "SDK Init: $it" }
                ?: "Initializing Unity SDK — tap again in 2s..."
            return
        }
        if (loadedInterstitialPlacement == placementId) {
            launchInterstitial(activity, placementId)
        } else {
            preloadInterstitial(placementId) {
                launchInterstitial(activity, placementId)
            }
        }
    }

    fun maybeShowInterstitial(context: Context, settings: AppSettings) {
        if (!settings.adsEnabled || settings.unityGameId.trim().isBlank()) return
        val placementId = settings.unityInterstitialPlacementId.trim().ifBlank { "Interstitial_Android" }
        val activity = context.findActivity() ?: return

        syncAndPreload(context, settings)
        if (!UnityAds.isInitialized) return

        val now = System.currentTimeMillis()
        if (now - lastInterstitialShownAtMs < INTERSTITIAL_COOLDOWN_MS) return

        if (loadedInterstitialPlacement != placementId) {
            preloadInterstitial(placementId)
            return
        }

        lastInterstitialShownAtMs = now
        launchInterstitial(activity, placementId)
    }

    private fun launchInterstitial(activity: Activity, placementId: String) {
        loadedInterstitialPlacement = null
        UnityAds.show(
            activity,
            placementId,
            UnityAdsShowOptions(),
            object : IUnityAdsShowListener {
                override fun onUnityAdsShowFailure(
                    id: String?,
                    error: UnityAds.UnityAdsShowError?,
                    message: String?
                ) {
                    val errText = message?.takeIf { it.isNotBlank() } ?: error?.name ?: "Show failed"
                    _interstitialStatus.value = "Show failed ($placementId): $errText"
                    Log.w(TAG, "Interstitial show failed: $error - $message")
                    preloadInterstitial(placementId)
                }

                override fun onUnityAdsShowStart(id: String?) {
                    _interstitialStatus.value = "Video ad played ($placementId) ✓"
                }

                override fun onUnityAdsShowClick(id: String?) = Unit

                override fun onUnityAdsShowComplete(
                    id: String?,
                    state: UnityAds.UnityAdsShowCompletionState?
                ) {
                    _interstitialStatus.value = "Video ad completed ($placementId) ✓"
                    preloadInterstitial(placementId)
                }
            }
        )
    }
}

@Composable
fun UnityBannerAdSlot(
    settings: AppSettings,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val gameId = settings.unityGameId.trim()
    val placementId = settings.unityBannerPlacementId.trim().ifBlank { "Banner_Android" }

    if (!settings.adsEnabled || gameId.isBlank() || activity == null) {
        return
    }

    val isSdkReady by UnityAdsController.sdkReady.collectAsStateWithLifecycle()
    val sdkInitError by UnityAdsController.initError.collectAsStateWithLifecycle()

    LaunchedEffect(gameId, settings.adsTestMode, settings.unityInterstitialPlacementId) {
        UnityAdsController.syncAndPreload(activity, settings)
    }

    var isBannerLoaded by remember(gameId, placementId, settings.adsTestMode) { mutableStateOf(false) }
    var bannerStatusText by remember(gameId, placementId, settings.adsTestMode) {
        mutableStateOf("Loading Unity Test Ad...")
    }
    var retryCount by remember(gameId, placementId, settings.adsTestMode) { mutableIntStateOf(0) }

    val bannerView = remember(activity, gameId, placementId, settings.adsTestMode) {
        BannerView(activity, placementId, UnityBannerSize(320, 50))
    }

    DisposableEffect(bannerView) {
        bannerView.setListener(object : BannerView.IListener {
            override fun onBannerLoaded(bannerAdView: BannerView?) {
                isBannerLoaded = true
                bannerStatusText = ""
            }

            override fun onBannerFailedToLoad(
                bannerAdView: BannerView?,
                errorInfo: BannerErrorInfo?
            ) {
                isBannerLoaded = false
                val msg = errorInfo?.errorMessage?.takeIf { it.isNotBlank() } ?: "No fill"
                bannerStatusText = "Banner ($placementId): $msg"
                Log.w("UnityBannerAdSlot", "Banner load failed ($placementId): $msg")
                if (retryCount < 3) {
                    retryCount += 1
                }
            }

            override fun onBannerShown(bannerAdView: BannerView?) {
                isBannerLoaded = true
                bannerStatusText = ""
            }

            override fun onBannerClick(bannerAdView: BannerView?) = Unit
            override fun onBannerLeftApplication(bannerAdView: BannerView?) = Unit
        })
        onDispose {
            bannerView.listener = null
            runCatching { bannerView.destroy() }
        }
    }

    LaunchedEffect(isSdkReady, bannerView, retryCount) {
        if (!isSdkReady) {
            if (sdkInitError != null) {
                bannerStatusText = "Unity SDK error: $sdkInitError"
            }
            return@LaunchedEffect
        }
        if (retryCount > 0 && !isBannerLoaded) {
            delay(4_000L)
        }
        if (!isBannerLoaded) {
            bannerStatusText = "Loading Unity Ad ($placementId)..."
            bannerView.load()
        }
    }

    val shouldReserveVisualHeight = isBannerLoaded || settings.adsTestMode

    Box(
        modifier = modifier
            .fillMaxWidth()
            .layout { measurable, constraints ->
                val targetHeightPx = if (shouldReserveVisualHeight) {
                    54.dp.roundToPx()
                } else {
                    50.dp.roundToPx()
                }
                val placeable = measurable.measure(
                    constraints.copy(minHeight = targetHeightPx, maxHeight = targetHeightPx)
                )
                val layoutHeight = if (shouldReserveVisualHeight) placeable.height else 0
                layout(placeable.width, layoutHeight) {
                    if (shouldReserveVisualHeight) {
                        placeable.placeRelative(0, 0)
                    }
                }
            }
            .height(54.dp)
            .background(ArenaHeaderNavy),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .alpha(if (isBannerLoaded) 1f else 0f),
            factory = { ctx ->
                val widthPx = TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_DIP,
                    320f,
                    ctx.resources.displayMetrics
                ).toInt()
                val heightPx = TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_DIP,
                    50f,
                    ctx.resources.displayMetrics
                ).toInt()
                FrameLayout(ctx).apply {
                    (bannerView.parent as? ViewGroup)?.removeView(bannerView)
                    addView(
                        bannerView,
                        FrameLayout.LayoutParams(widthPx, heightPx, Gravity.CENTER)
                    )
                }
            },
            update = { container ->
                if (bannerView.parent !== container) {
                    val widthPx = TypedValue.applyDimension(
                        TypedValue.COMPLEX_UNIT_DIP,
                        320f,
                        container.resources.displayMetrics
                    ).toInt()
                    val heightPx = TypedValue.applyDimension(
                        TypedValue.COMPLEX_UNIT_DIP,
                        50f,
                        container.resources.displayMetrics
                    ).toInt()
                    (bannerView.parent as? ViewGroup)?.removeView(bannerView)
                    container.removeAllViews()
                    container.addView(
                        bannerView,
                        FrameLayout.LayoutParams(widthPx, heightPx, Gravity.CENTER)
                    )
                }
            }
        )
        if (!isBannerLoaded && settings.adsTestMode) {
            Text(
                text = sdkInitError?.let { "Unity Init: $it" } ?: bannerStatusText,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
