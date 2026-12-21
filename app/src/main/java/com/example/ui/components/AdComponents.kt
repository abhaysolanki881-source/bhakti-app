package com.example.ui.components

import androidx.activity.compose.LocalActivity
import android.os.Handler
import android.os.Looper
import android.content.Context
import android.graphics.Typeface
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.material3.CircularProgressIndicator
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ads.PlacementAdLoader
import com.example.ads.AdMobConfig
import com.example.ads.AdMobManager
import com.example.ui.strings.AppStrings
import com.example.ui.strings.LocalAppLanguage
import com.example.ui.theme.SaffronDark
import com.example.ui.theme.SaffronPrimary
import com.google.android.libraries.ads.mobile.sdk.banner.AdSize
import com.google.android.libraries.ads.mobile.sdk.banner.AdView
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAd
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAdRequest
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.nativead.MediaView
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAd
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdView

/**
 * Reusable Adaptive Banner Ad container for Jetpack Compose.
 * Resizes dynamically according to screen width and anchors cleanly without layout jumps.
 */
private class AdPlacementBinding {
    var dispose: (() -> Unit)? = null
    fun close() {
        val action = dispose
        dispose = null
        runCatching { action?.invoke() }.onFailure { Log.w("AdPlacementBinding", "Ad cleanup failed", it) }
    }
}

@Composable
fun BannerAdView(modifier: Modifier = Modifier) {
    if (!AdMobManager.adsAllowed) return
    val activity = LocalActivity.current
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    BoxWithConstraints(
        modifier = modifier.fillMaxWidth().heightIn(min = 50.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
            .testTag("banner_ad_container"),
        contentAlignment = Alignment.Center
    ) {
        val widthDp = maxWidth.value.toInt().coerceAtLeast(1)
        key(context, owner, activity, widthDp) {
            val binding = remember { AdPlacementBinding() }
            DisposableEffect(binding) { onDispose { binding.close() } }
            AndroidView(
                modifier = Modifier.fillMaxWidth(),
                factory = { ctx ->
                    val view = AdView(ctx)
                    val size = try {
                        AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(ctx, widthDp)
                    } catch (_: Exception) { AdSize(320, 50) }
                    view.resize(size)
                    var disposed = false
                    var requested = false
                    val mainHandler = Handler(Looper.getMainLooper())
                    fun requestOnce() {
                        if (disposed || requested || !AdMobManager.adsAllowed) return
                        requested = true
                        val cached = if (activity != null) AdMobManager.takeStartupBanner(widthDp) else null
                        if (cached != null && activity != null) {
                            try {
                                view.registerBannerAd(cached, activity)
                                return
                            } catch (error: Exception) {
                                cached.destroy()
                                Log.w("BannerAdView", "Cached banner unavailable", error)
                            }
                        }
                        try {
                            view.loadAd(
                                BannerAdRequest.Builder(AdMobConfig.getBannerAdUnitId(), size).build(),
                                object : AdLoadCallback<BannerAd> {
                                    override fun onAdLoaded(ad: BannerAd) {
                                        mainHandler.post {
                                            if (disposed) ad.destroy()
                                            else Log.d("BannerAdView", "Banner loaded for active placement")
                                        }
                                    }
                                    override fun onAdFailedToLoad(adError: LoadAdError) {
                                        // This unit has AdMob auto-refresh enabled. The SDK owns retries.
                                        Log.w("BannerAdView", "Banner failed; SDK auto-refresh retained: ${adError.message}")
                                    }
                                }
                            )
                        } catch (error: Exception) {
                            requested = false
                            Log.w("BannerAdView", "Banner request unavailable", error)
                        }
                    }
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) requestOnce()
                    }
                    owner.lifecycle.addObserver(observer)
                    binding.dispose = {
                        disposed = true
                        owner.lifecycle.removeObserver(observer)
                        view.destroy()
                    }
                    if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) requestOnce()
                    view
                },
                onRelease = { binding.close() }
            )
        }
    }
}

/**
 * AdaptiveBannerAd: Alias for BannerAdView for clear naming across screens.
 */
@Composable
fun AdaptiveBannerAd(modifier: Modifier = Modifier) {
    BannerAdView(modifier = modifier)
}

/**
 * BottomBannerAd: Bottom-anchored banner respecting navigation insets to prevent UI overlap.
 */
@Composable
fun BottomBannerAd(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        BannerAdView(modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun rememberPlacementNativeAd(): NativeAd? {
    val context = LocalContext.current.applicationContext
    val owner = LocalLifecycleOwner.current
    val allowed = AdMobManager.adsAllowed
    var ad by remember(context) { mutableStateOf<NativeAd?>(null) }
    DisposableEffect(context, owner, allowed) {
        if (!allowed) {
            ad = null
            onDispose {}
        } else {
            val loader = PlacementAdLoader<NativeAd>(
                request = { loaded, failed -> AdMobManager.loadNativeAd(context, failed, loaded) },
                destroy = { it.destroy() },
                onAdChanged = { ad = it }
            )
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> loader.resume()
                    Lifecycle.Event.ON_PAUSE -> loader.pause()
                    else -> Unit
                }
            }
            owner.lifecycle.addObserver(observer)
            if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) loader.resume()
            onDispose { owner.lifecycle.removeObserver(observer); loader.close() }
        }
    }
    return if (allowed) ad else null
}

/**
 * Dedicated Next-Gen Native Ad Card for content feeds (Home, Bhajans, Gita chapters, Temples).
 * Complies with Google AdMob policy with clear "Ad • પ્રાયોજિત" badge, headline, body, and CTA.
 */
@Composable
fun NativeAdCard(
    modifier: Modifier = Modifier
) {
    val nativeAd = rememberPlacementNativeAd() ?: return

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .testTag("native_ad_card"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        AndroidView(
            modifier = Modifier.fillMaxWidth(),
            factory = { ctx ->
                createNativeAdView(ctx, nativeAd, isCompact = false)
            },
            onRelease = { view ->
                try {
                    view.destroy()
                } catch (_: Exception) {}
            }
        )
    }
}

/**
 * InlineNativeAd: Compact inline native ad row designed to sit cleanly inside LazyColumn content lists.
 */
@Composable
fun InlineNativeAd(
    modifier: Modifier = Modifier
) {
    val nativeAd = rememberPlacementNativeAd() ?: return

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .testTag("inline_native_ad"),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        ),
        border = CardDefaults.outlinedCardBorder()
    ) {
        AndroidView(
            modifier = Modifier.fillMaxWidth(),
            factory = { ctx ->
                createNativeAdView(ctx, nativeAd, isCompact = true)
            },
            onRelease = { view ->
                try {
                    view.destroy()
                } catch (_: Exception) {}
            }
        )
    }
}

private fun createNativeAdView(context: Context, ad: NativeAd, isCompact: Boolean = false): NativeAdView {
    val nativeAdView = NativeAdView(context)
    val rootLayout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(20, 16, 20, 16)
        layoutParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    // Row 1: Ad Badge & Advertiser/Store
    val headerRow = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    val adBadge = TextView(context).apply {
        text = "Ad • પ્રાયોજિત"
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
        setTypeface(null, Typeface.BOLD)
        setTextColor(android.graphics.Color.parseColor("#9A3412"))
        setBackgroundColor(android.graphics.Color.parseColor("#FFEDD5"))
        setPadding(10, 3, 10, 3)
    }
    headerRow.addView(adBadge)

    val advertiserText = TextView(context).apply {
        text = ad.advertiser ?: ""
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
        setTextColor(android.graphics.Color.GRAY)
        setPadding(14, 0, 0, 0)
        visibility = if (ad.advertiser.isNullOrEmpty()) View.GONE else View.VISIBLE
    }
    headerRow.addView(advertiserText)
    rootLayout.addView(headerRow)

    val iconView = ImageView(context).apply {
        setImageDrawable(ad.icon?.drawable)
        visibility = if (ad.icon == null) View.GONE else View.VISIBLE
        val size = (48 * context.resources.displayMetrics.density).toInt()
        layoutParams = LinearLayout.LayoutParams(size, size)
    }
    rootLayout.addView(iconView)
    nativeAdView.iconView = iconView

    // Row 2: Headline
    val headlineText = TextView(context).apply {
        text = ad.headline ?: ""
        setTextSize(TypedValue.COMPLEX_UNIT_SP, if (isCompact) 13f else 14f)
        setTypeface(null, Typeface.BOLD)
        setTextColor(android.graphics.Color.parseColor("#1F1206"))
        setPadding(0, 8, 0, 2)
    }
    rootLayout.addView(headlineText)

    // Row 3: Body (omitted or 1 line in compact mode)
    val bodyText = TextView(context).apply {
        text = ad.body ?: ""
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
        setTextColor(android.graphics.Color.DKGRAY)
        maxLines = if (isCompact) 1 else 2
        setPadding(0, 0, 0, 8)
        visibility = if (ad.body.isNullOrEmpty()) View.GONE else View.VISIBLE
    }
    rootLayout.addView(bodyText)

    // MediaView for Next-Gen NativeAdView
    val mediaView = MediaView(context).apply {
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            (160 * context.resources.displayMetrics.density).toInt()
        ).apply { bottomMargin = (10 * context.resources.displayMetrics.density).toInt() }
    }
    rootLayout.addView(mediaView)

    // Call To Action Button
    val ctaButton = Button(context).apply {
        text = ad.callToAction ?: ""
        visibility = if (ad.callToAction.isNullOrEmpty()) View.GONE else View.VISIBLE
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        setTypeface(null, Typeface.BOLD)
        setTextColor(android.graphics.Color.WHITE)
        setBackgroundColor(android.graphics.Color.parseColor("#EA580C"))
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }
    rootLayout.addView(ctaButton)

    // Register views with Next-Gen NativeAdView
    nativeAdView.headlineView = headlineText
    nativeAdView.bodyView = bodyText
    nativeAdView.callToActionView = ctaButton
    nativeAdView.advertiserView = advertiserText

    nativeAdView.addView(rootLayout)
    nativeAdView.registerNativeAd(ad, mediaView)

    return nativeAdView
}

/**
 * Optional Bonus Audio Content Unlock Dialog.
 * Clearly explains that the track is a special bonus composition that can be permanently
 * unlocked by voluntarily watching a short video. Standard audio remains 100% free.
 */
@Composable
fun BonusAudioUnlockDialog(
    trackTitle: String,
    onConfirmWatchAd: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    var isWaitingForAd by remember { mutableStateOf(false) }
    var adErrorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        if (!AdMobManager.isRewardedAdReady()) {
            AdMobManager.loadRewardedAd(
                context = context,
                onLoaded = {
                    adErrorMessage = null
                },
                onFailed = { err ->
                    Log.w("BonusAudioUnlock", "Rewarded Ad preload failed: $err")
                }
            )
        }
    }

    val handleWatchClick: () -> Unit = {
        adErrorMessage = null
        if (AdMobManager.isRewardedAdReady()) {
            onConfirmWatchAd()
        } else {
            isWaitingForAd = true
            AdMobManager.loadRewardedAd(
                context = context,
                onLoaded = {
                    isWaitingForAd = false
                    onConfirmWatchAd()
                },
                onFailed = { err ->
                    isWaitingForAd = false
                    adErrorMessage = AppStrings.bonusAudioAdFailed(err, lang)
                }
            )
        }
    }

    AlertDialog(
        onDismissRequest = {
            if (!isWaitingForAd) onDismiss()
        },
        icon = {
            Icon(
                imageVector = Icons.Default.Stars,
                contentDescription = null,
                tint = SaffronPrimary,
                modifier = Modifier.size(36.dp)
            )
        },
        title = {
            Text(
                text = AppStrings.bonusAudioTitle(lang),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = SaffronDark
            )
        },
        text = {
            Column {
                Text(
                    text = AppStrings.bonusAudioMessage(trackTitle, lang),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFFEF3C7))
                        .padding(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Stars,
                        contentDescription = null,
                        tint = SaffronPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = AppStrings.bonusAudioFreeNote(lang),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF92400E),
                        fontWeight = FontWeight.SemiBold
                    )
                }

                adErrorMessage?.let { err ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = handleWatchClick,
                enabled = !isWaitingForAd,
                colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary)
            ) {
                if (isWaitingForAd) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = Color(0xFF1F1206),
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = AppStrings.bonusAudioLoadingAd(lang),
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1F1206)
                    )
                } else {
                    Text(
                        text = AppStrings.bonusAudioWatchAndUnlock(lang),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isWaitingForAd
            ) {
                Text(
                    text = AppStrings.cancel(lang),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    )
}

/**
 * Reusable voluntary Rewarded Ad confirmation dialog for any optional in-app benefit
 * (e.g., +108 Divine Beads Bonus, HD Wallpaper Unlock, etc.).
 * Handles preloading, active loading spinner when waiting, and clear localized error feedback.
 */
@Composable
fun RewardedActionConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    freeNote: String? = null,
    onConfirmWatchAd: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    var isWaitingForAd by remember { mutableStateOf(false) }
    var adErrorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        if (!AdMobManager.isRewardedAdReady()) {
            AdMobManager.loadRewardedAd(
                context = context,
                onLoaded = {
                    adErrorMessage = null
                },
                onFailed = { err ->
                    Log.w("RewardedActionDialog", "Rewarded Ad preload failed: $err")
                }
            )
        }
    }

    val handleWatchClick: () -> Unit = {
        adErrorMessage = null
        if (AdMobManager.isRewardedAdReady()) {
            onConfirmWatchAd()
        } else {
            isWaitingForAd = true
            AdMobManager.loadRewardedAd(
                context = context,
                onLoaded = {
                    isWaitingForAd = false
                    onConfirmWatchAd()
                },
                onFailed = { err ->
                    isWaitingForAd = false
                    adErrorMessage = AppStrings.bonusAudioAdFailed(err, lang)
                }
            )
        }
    }

    AlertDialog(
        onDismissRequest = {
            if (!isWaitingForAd) onDismiss()
        },
        icon = {
            Icon(
                imageVector = Icons.Default.Stars,
                contentDescription = null,
                tint = SaffronPrimary,
                modifier = Modifier.size(36.dp)
            )
        },
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = SaffronDark
            )
        },
        text = {
            Column {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!freeNote.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFFEF3C7))
                            .padding(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Stars,
                            contentDescription = null,
                            tint = SaffronPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = freeNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF92400E),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                adErrorMessage?.let { err ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = handleWatchClick,
                enabled = !isWaitingForAd,
                colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary)
            ) {
                if (isWaitingForAd) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = Color(0xFF1F1206),
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = AppStrings.bonusAudioLoadingAd(lang),
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1F1206)
                    )
                } else {
                    Text(
                        text = confirmLabel,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1F1206)
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isWaitingForAd
            ) {
                Text(
                    text = AppStrings.cancel(lang),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    )
}
