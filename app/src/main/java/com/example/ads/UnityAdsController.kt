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
import com.unity3d.mediation.LevelPlay
import com.unity3d.mediation.LevelPlayAdError
import com.unity3d.mediation.LevelPlayAdInfo
import com.unity3d.mediation.LevelPlayAdSize
import com.unity3d.mediation.LevelPlayConfiguration
import com.unity3d.mediation.LevelPlayInitError
import com.unity3d.mediation.LevelPlayInitListener
import com.unity3d.mediation.LevelPlayInitRequest
import com.unity3d.mediation.banner.LevelPlayBannerAdView
import com.unity3d.mediation.banner.LevelPlayBannerAdViewListener
import com.unity3d.mediation.interstitial.LevelPlayInterstitialAd
import com.unity3d.mediation.interstitial.LevelPlayInterstitialAdListener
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

    // Direct Unity Ads state
    private var loadedInterstitialPlacement: String? = null
    private var isLoadingInterstitial = false

    // LevelPlay state
    private var levelPlayInitializedKey: String? = null
    private var isLevelPlayReady = false
    private var isLevelPlayInitializing = false
    private var levelPlayInterstitialAd: LevelPlayInterstitialAd? = null
    private var levelPlayInterstitialUnitId: String? = null
    private var showLevelPlayOnLoad = false

    private var lastInterstitialShownAtMs = 0L

    private val _sdkReady = MutableStateFlow(false)
    val sdkReady: StateFlow<Boolean> = _sdkReady.asStateFlow()

    private val _initError = MutableStateFlow<String?>(null)
    val initError: StateFlow<String?> = _initError.asStateFlow()

    private val _interstitialStatus = MutableStateFlow("Not loaded yet")
    val interstitialStatus: StateFlow<String> = _interstitialStatus.asStateFlow()

    internal fun isLevelPlayKey(keyOrGameId: String): Boolean =
        keyOrGameId.trim().any { it.isLetter() }

    fun syncAndPreload(context: Context, settings: AppSettings) {
        val keyOrGameId = settings.unityGameId.trim()
        if (!settings.adsEnabled || keyOrGameId.isBlank()) return

        if (isLevelPlayKey(keyOrGameId)) {
            initAndPreloadLevelPlay(context, keyOrGameId, settings)
        } else {
            initAndPreloadUnityDirect(context, keyOrGameId, settings)
        }
    }

    private fun initAndPreloadLevelPlay(
        context: Context,
        appKey: String,
        settings: AppSettings
    ) {
        if (isLevelPlayReady && levelPlayInitializedKey == appKey) {
            if (!_sdkReady.value) _sdkReady.value = true
            preloadLevelPlayInterstitial(settings.unityInterstitialPlacementId)
            return
        }
        if (isLevelPlayInitializing && levelPlayInitializedKey == appKey) return

        levelPlayInitializedKey = appKey
        isLevelPlayInitializing = true
        isLevelPlayReady = false
        _sdkReady.value = false
        _initError.value = null
        _interstitialStatus.value = "Initializing LevelPlay ($appKey)..."

        val initRequest = LevelPlayInitRequest.Builder(appKey).build()
        LevelPlay.init(
            context.applicationContext,
            initRequest,
            object : LevelPlayInitListener {
                override fun onInitSuccess(configuration: LevelPlayConfiguration) {
                    isLevelPlayInitializing = false
                    isLevelPlayReady = true
                    _sdkReady.value = true
                    _initError.value = null
                    _interstitialStatus.value = "LevelPlay Ready — loading video ad..."
                    preloadLevelPlayInterstitial(settings.unityInterstitialPlacementId)
                }

                override fun onInitFailed(error: LevelPlayInitError) {
                    isLevelPlayInitializing = false
                    isLevelPlayReady = false
                    _sdkReady.value = false
                    val errText = "${error.errorCode}: ${error.errorMessage}"
                    _initError.value = errText
                    _interstitialStatus.value = "LevelPlay Init Failed ($errText)"
                    Log.w(TAG, "LevelPlay init failed: $errText")
                }
            }
        )
    }

    private fun preloadLevelPlayInterstitial(rawAdUnitId: String) {
        val adUnitId = rawAdUnitId.trim()
        if (!isLevelPlayReady || adUnitId.isBlank()) {
            if (adUnitId.isBlank()) _interstitialStatus.value = "Enter LevelPlay Interstitial Ad Unit ID."
            return
        }
        val existing = levelPlayInterstitialAd
        if (existing != null && levelPlayInterstitialUnitId == adUnitId) {
            if (existing.isAdReady) {
                _interstitialStatus.value = "LevelPlay Video Ready ✓"
                return
            }
        }
        val interstitial = if (existing != null && levelPlayInterstitialUnitId == adUnitId) {
            existing
        } else {
            LevelPlayInterstitialAd(adUnitId).also { created ->
                levelPlayInterstitialAd = created
                levelPlayInterstitialUnitId = adUnitId
                created.setListener(object : LevelPlayInterstitialAdListener {
                    override fun onAdLoaded(adInfo: LevelPlayAdInfo) {
                        _interstitialStatus.value = "LevelPlay Video Ready ✓"
                        if (showLevelPlayOnLoad) {
                            showLevelPlayOnLoad = false
                            val pendingAct = pendingActivityRef?.get()
                            if (pendingAct != null && !pendingAct.isFinishing && created.isAdReady) {
                                created.showAd(pendingAct)
                            }
                        }
                    }

                    override fun onAdLoadFailed(error: LevelPlayAdError) {
                        showLevelPlayOnLoad = false
                        val err = "${error.errorCode}: ${error.errorMessage}"
                        _interstitialStatus.value = "LevelPlay Video ($adUnitId): $err"
                        Log.w(TAG, "LevelPlay interstitial load failed: $err")
                    }

                    override fun onAdDisplayed(adInfo: LevelPlayAdInfo) {
                        _interstitialStatus.value = "LevelPlay Video Played ✓"
                    }

                    override fun onAdDisplayFailed(error: LevelPlayAdError, adInfo: LevelPlayAdInfo) {
                        _interstitialStatus.value = "Show failed (${error.errorMessage})"
                        created.loadAd()
                    }

                    override fun onAdClicked(adInfo: LevelPlayAdInfo) = Unit

                    override fun onAdClosed(adInfo: LevelPlayAdInfo) {
                        _interstitialStatus.value = "Video Ad Completed ✓"
                        created.loadAd()
                    }
                })
            }
        }
        _interstitialStatus.value = "Loading LevelPlay Video ($adUnitId)..."
        interstitial.loadAd()
    }

    private var pendingActivityRef: java.lang.ref.WeakReference<Activity>? = null

    private fun initAndPreloadUnityDirect(
        context: Context,
        gameId: String,
        settings: AppSettings
    ) {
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
        val keyOrGameId = settings.unityGameId.trim()
        if (keyOrGameId.isBlank()) {
            _interstitialStatus.value = "Enter Unity Game ID or LevelPlay App Key first."
            return
        }
        val activity = context.findActivity()
        if (activity == null) {
            _interstitialStatus.value = "Activity unavailable."
            return
        }
        val activeSettings = settings.copy(adsEnabled = true)
        syncAndPreload(context, activeSettings)

        if (isLevelPlayKey(keyOrGameId)) {
            if (!isLevelPlayReady) {
                _interstitialStatus.value = _initError.value?.let { "LevelPlay Init: $it" }
                    ?: "Initializing LevelPlay — tap again in 2s..."
                return
            }
            val adUnitId = settings.unityInterstitialPlacementId.trim()
            if (adUnitId.isBlank()) {
                _interstitialStatus.value = "Enter LevelPlay Interstitial Ad Unit ID."
                return
            }
            val ad = levelPlayInterstitialAd
            if (ad != null && levelPlayInterstitialUnitId == adUnitId && ad.isAdReady) {
                ad.showAd(activity)
            } else {
                pendingActivityRef = java.lang.ref.WeakReference(activity)
                showLevelPlayOnLoad = true
                preloadLevelPlayInterstitial(adUnitId)
            }
            return
        }

        val placementId = settings.unityInterstitialPlacementId.trim().ifBlank { "Interstitial_Android" }
        if (!UnityAds.isInitialized) {
            _interstitialStatus.value = _initError.value?.let { "SDK Init: $it" }
                ?: "Initializing Unity SDK — tap again in 2s..."
            return
        }
        if (loadedInterstitialPlacement == placementId) {
            launchDirectInterstitial(activity, placementId)
        } else {
            preloadInterstitial(placementId) {
                launchDirectInterstitial(activity, placementId)
            }
        }
    }

    fun maybeShowInterstitial(context: Context, settings: AppSettings) {
        val keyOrGameId = settings.unityGameId.trim()
        if (!settings.adsEnabled || keyOrGameId.isBlank()) return
        val activity = context.findActivity() ?: return

        syncAndPreload(context, settings)

        val now = System.currentTimeMillis()
        if (now - lastInterstitialShownAtMs < INTERSTITIAL_COOLDOWN_MS) return

        if (isLevelPlayKey(keyOrGameId)) {
            if (!isLevelPlayReady) return
            val adUnitId = settings.unityInterstitialPlacementId.trim()
            val ad = levelPlayInterstitialAd
            if (ad != null && levelPlayInterstitialUnitId == adUnitId && ad.isAdReady) {
                lastInterstitialShownAtMs = now
                ad.showAd(activity)
            } else {
                preloadLevelPlayInterstitial(adUnitId)
            }
            return
        }

        val placementId = settings.unityInterstitialPlacementId.trim().ifBlank { "Interstitial_Android" }
        if (!UnityAds.isInitialized) return

        if (loadedInterstitialPlacement != placementId) {
            preloadInterstitial(placementId)
            return
        }

        lastInterstitialShownAtMs = now
        launchDirectInterstitial(activity, placementId)
    }

    private fun launchDirectInterstitial(activity: Activity, placementId: String) {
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
    val keyOrGameId = settings.unityGameId.trim()
    val placementId = settings.unityBannerPlacementId.trim().ifBlank { "Banner_Android" }

    if (!settings.adsEnabled || keyOrGameId.isBlank() || activity == null) {
        return
    }

    val useLevelPlay = UnityAdsController.isLevelPlayKey(keyOrGameId)
    val isSdkReady by UnityAdsController.sdkReady.collectAsStateWithLifecycle()
    val sdkInitError by UnityAdsController.initError.collectAsStateWithLifecycle()

    LaunchedEffect(keyOrGameId, settings.adsTestMode, settings.unityInterstitialPlacementId) {
        UnityAdsController.syncAndPreload(activity, settings)
    }

    var isBannerLoaded by remember(keyOrGameId, placementId, settings.adsTestMode) { mutableStateOf(false) }
    var bannerStatusText by remember(keyOrGameId, placementId, settings.adsTestMode) {
        mutableStateOf(if (useLevelPlay) "Loading LevelPlay Banner..." else "Loading Unity Ad...")
    }
    var retryCount by remember(keyOrGameId, placementId, settings.adsTestMode) { mutableIntStateOf(0) }

    val adView: android.view.View = if (useLevelPlay) {
        val lpBanner = remember(activity, keyOrGameId, placementId) {
            val config = LevelPlayBannerAdView.Config.Builder()
                .setAdSize(LevelPlayAdSize.BANNER)
                .build()
            LevelPlayBannerAdView(activity, placementId, config)
        }
        DisposableEffect(lpBanner) {
            lpBanner.setBannerListener(object : LevelPlayBannerAdViewListener {
                override fun onAdLoaded(adInfo: LevelPlayAdInfo) {
                    isBannerLoaded = true
                    bannerStatusText = ""
                }

                override fun onAdLoadFailed(error: LevelPlayAdError) {
                    isBannerLoaded = false
                    val msg = "${error.errorCode}: ${error.errorMessage}"
                    bannerStatusText = "LevelPlay Banner ($placementId): $msg"
                    Log.w("UnityBannerAdSlot", "LevelPlay banner failed: $msg")
                    if (retryCount < 3) retryCount += 1
                }

                override fun onAdDisplayed(adInfo: LevelPlayAdInfo) {
                    isBannerLoaded = true
                    bannerStatusText = ""
                }

                override fun onAdDisplayFailed(adInfo: LevelPlayAdInfo, error: LevelPlayAdError) = Unit
                override fun onAdClicked(adInfo: LevelPlayAdInfo) = Unit
                override fun onAdExpanded(adInfo: LevelPlayAdInfo) = Unit
                override fun onAdCollapsed(adInfo: LevelPlayAdInfo) = Unit
                override fun onAdLeftApplication(adInfo: LevelPlayAdInfo) = Unit
            })
            onDispose {
                runCatching { lpBanner.destroy() }
            }
        }
        LaunchedEffect(isSdkReady, lpBanner, retryCount) {
            if (!isSdkReady) {
                if (sdkInitError != null) bannerStatusText = "LevelPlay Init: $sdkInitError"
                return@LaunchedEffect
            }
            if (retryCount > 0 && !isBannerLoaded) delay(4_000L)
            if (!isBannerLoaded) {
                bannerStatusText = "Loading LevelPlay Banner ($placementId)..."
                lpBanner.loadAd()
            }
        }
        lpBanner
    } else {
        val unityBanner = remember(activity, keyOrGameId, placementId, settings.adsTestMode) {
            BannerView(activity, placementId, UnityBannerSize(320, 50))
        }
        DisposableEffect(unityBanner) {
            unityBanner.setListener(object : BannerView.IListener {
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
                    if (retryCount < 3) retryCount += 1
                }

                override fun onBannerShown(bannerAdView: BannerView?) {
                    isBannerLoaded = true
                    bannerStatusText = ""
                }

                override fun onBannerClick(bannerAdView: BannerView?) = Unit
                override fun onBannerLeftApplication(bannerAdView: BannerView?) = Unit
            })
            onDispose {
                unityBanner.listener = null
                runCatching { unityBanner.destroy() }
            }
        }
        LaunchedEffect(isSdkReady, unityBanner, retryCount) {
            if (!isSdkReady) {
                if (sdkInitError != null) bannerStatusText = "Unity Init: $sdkInitError"
                return@LaunchedEffect
            }
            if (retryCount > 0 && !isBannerLoaded) delay(4_000L)
            if (!isBannerLoaded) {
                bannerStatusText = "Loading Unity Ad ($placementId)..."
                unityBanner.load()
            }
        }
        unityBanner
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
                    (adView.parent as? ViewGroup)?.removeView(adView)
                    addView(
                        adView,
                        FrameLayout.LayoutParams(widthPx, heightPx, Gravity.CENTER)
                    )
                }
            },
            update = { container ->
                if (adView.parent !== container) {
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
                    (adView.parent as? ViewGroup)?.removeView(adView)
                    container.removeAllViews()
                    container.addView(
                        adView,
                        FrameLayout.LayoutParams(widthPx, heightPx, Gravity.CENTER)
                    )
                }
            }
        )
        if (!isBannerLoaded && settings.adsTestMode) {
            Text(
                text = sdkInitError?.let { "Init: $it" } ?: bannerStatusText,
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
