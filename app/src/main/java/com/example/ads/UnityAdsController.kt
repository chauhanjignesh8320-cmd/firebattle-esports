package com.example.ads

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import android.view.Gravity
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.model.AppSettings
import com.example.ui.theme.ArenaHeaderNavy
import com.unity3d.ads.IUnityAdsInitializationListener
import com.unity3d.ads.IUnityAdsLoadListener
import com.unity3d.ads.IUnityAdsShowListener
import com.unity3d.ads.UnityAds
import com.unity3d.ads.UnityAdsLoadOptions
import com.unity3d.ads.UnityAdsShowOptions
import com.unity3d.services.banners.BannerErrorInfo
import com.unity3d.services.banners.BannerView
import com.unity3d.services.banners.UnityBannerSize

object UnityAdsController {
    private const val TAG = "UnityAdsController"
    private const val INTERSTITIAL_COOLDOWN_MS = 90_000L

    private var initializedGameId: String? = null
    private var initializedTestMode: Boolean? = null
    private var isInitialized = false
    private var loadedInterstitialPlacement: String? = null
    private var isLoadingInterstitial = false
    private var lastInterstitialShownAtMs = 0L

    fun syncAndPreload(context: Context, settings: AppSettings) {
        val gameId = settings.unityGameId.trim()
        if (!settings.adsEnabled || gameId.isBlank()) return

        val needsInit = !isInitialized ||
            initializedGameId != gameId ||
            initializedTestMode != settings.adsTestMode

        if (needsInit) {
            initializedGameId = gameId
            initializedTestMode = settings.adsTestMode
            isInitialized = false
            loadedInterstitialPlacement = null
            UnityAds.initialize(
                context.applicationContext,
                gameId,
                settings.adsTestMode,
                object : IUnityAdsInitializationListener {
                    override fun onInitializationComplete() {
                        isInitialized = true
                        preloadInterstitial(settings.unityInterstitialPlacementId)
                    }

                    override fun onInitializationFailed(
                        error: UnityAds.UnityAdsInitializationError?,
                        message: String?
                    ) {
                        isInitialized = false
                        Log.w(TAG, "Unity Ads init failed: $error - $message")
                    }
                }
            )
        } else if (isInitialized) {
            preloadInterstitial(settings.unityInterstitialPlacementId)
        }
    }

    private fun preloadInterstitial(rawPlacementId: String) {
        val placementId = rawPlacementId.trim().ifBlank { "Interstitial_Android" }
        if (!isInitialized || isLoadingInterstitial || loadedInterstitialPlacement == placementId) {
            return
        }
        isLoadingInterstitial = true
        UnityAds.load(
            placementId,
            UnityAdsLoadOptions(),
            object : IUnityAdsLoadListener {
                override fun onUnityAdsAdLoaded(placementIdLoaded: String?) {
                    isLoadingInterstitial = false
                    loadedInterstitialPlacement = placementIdLoaded ?: placementId
                }

                override fun onUnityAdsFailedToLoad(
                    placementIdFailed: String?,
                    error: UnityAds.UnityAdsLoadError?,
                    message: String?
                ) {
                    isLoadingInterstitial = false
                    loadedInterstitialPlacement = null
                    Log.w(TAG, "Interstitial preload failed ($placementIdFailed): $error - $message")
                }
            }
        )
    }

    fun maybeShowInterstitial(context: Context, settings: AppSettings) {
        if (!settings.adsEnabled || settings.unityGameId.trim().isBlank()) return
        val placementId = settings.unityInterstitialPlacementId.trim().ifBlank { "Interstitial_Android" }
        val activity = context.findActivity() ?: return

        syncAndPreload(context, settings)
        if (!isInitialized) return

        val now = System.currentTimeMillis()
        if (now - lastInterstitialShownAtMs < INTERSTITIAL_COOLDOWN_MS) return

        if (loadedInterstitialPlacement != placementId) {
            preloadInterstitial(placementId)
            return
        }

        lastInterstitialShownAtMs = now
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
                    Log.w(TAG, "Interstitial show failed: $error - $message")
                    preloadInterstitial(placementId)
                }

                override fun onUnityAdsShowStart(id: String?) = Unit
                override fun onUnityAdsShowClick(id: String?) = Unit
                override fun onUnityAdsShowComplete(
                    id: String?,
                    state: UnityAds.UnityAdsShowCompletionState?
                ) {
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

    var isBannerLoaded by remember(gameId, placementId, settings.adsTestMode) { mutableStateOf(false) }

    val bannerView = remember(activity, gameId, placementId, settings.adsTestMode) {
        UnityAdsController.syncAndPreload(activity, settings)
        BannerView(activity, placementId, UnityBannerSize(320, 50)).apply {
            setListener(object : BannerView.IListener {
                override fun onBannerLoaded(bannerAdView: BannerView?) {
                    isBannerLoaded = true
                }

                override fun onBannerFailedToLoad(
                    bannerAdView: BannerView?,
                    errorInfo: BannerErrorInfo?
                ) {
                    isBannerLoaded = false
                    Log.w("UnityBannerAdSlot", "Banner load failed: ${errorInfo?.errorMessage}")
                }

                override fun onBannerShown(bannerAdView: BannerView?) = Unit
                override fun onBannerClick(bannerAdView: BannerView?) = Unit
                override fun onBannerLeftApplication(bannerAdView: BannerView?) = Unit
            })
            load()
        }
    }

    DisposableEffect(bannerView) {
        onDispose {
            runCatching { bannerView.destroy() }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(if (isBannerLoaded) Modifier.height(54.dp) else Modifier.height(0.dp))
            .background(ArenaHeaderNavy),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            factory = { ctx ->
                FrameLayout(ctx).apply {
                    (bannerView.parent as? android.view.ViewGroup)?.removeView(bannerView)
                    addView(
                        bannerView,
                        FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.WRAP_CONTENT,
                            FrameLayout.LayoutParams.WRAP_CONTENT,
                            Gravity.CENTER
                        )
                    )
                }
            },
            update = { container ->
                if (bannerView.parent !== container) {
                    (bannerView.parent as? android.view.ViewGroup)?.removeView(bannerView)
                    container.removeAllViews()
                    container.addView(
                        bannerView,
                        FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.WRAP_CONTENT,
                            FrameLayout.LayoutParams.WRAP_CONTENT,
                            Gravity.CENTER
                        )
                    )
                }
            }
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
