package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.DailyBonusState
import com.example.ui.theme.AmberPending
import com.example.ui.theme.ArenaInkDark
import com.example.ui.theme.ArenaInkMuted
import com.example.ui.theme.ArenaLightBorder
import com.example.ui.theme.ArenaLightSurface
import com.example.ui.theme.ArenaObsidian
import com.example.ui.theme.ArenaSlateBorder
import com.example.ui.theme.ArenaSlateDark
import com.example.ui.theme.ArenaSlateSurface
import com.example.ui.theme.ArenaWhiteCard
import com.example.ui.theme.BlazeOrange
import com.example.ui.theme.CoinGold
import com.example.ui.theme.EmeraldWin
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.random.Random

@Composable
fun MysteryScratchPromoCard(
    dailyBonusState: DailyBonusState?,
    isBusy: Boolean,
    darkTheme: Boolean,
    onOpenScratch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val nowMs = System.currentTimeMillis()
    val canScratch = dailyBonusState?.canScratchNow(nowMs) ?: true
    val totalEarned = dailyBonusState?.totalScratchEarnings ?: 0L

    val cardColor = if (darkTheme) ArenaSlateDark else ArenaLightSurface
    val borderColor = if (canScratch) {
        CoinGold.copy(alpha = 0.85f)
    } else if (darkTheme) {
        ArenaSlateBorder
    } else {
        ArenaLightBorder
    }
    val titleColor = if (darkTheme) TextPrimary else ArenaInkDark
    val subtitleColor = if (darkTheme) TextSecondary else ArenaInkMuted

    Surface(
        color = cardColor,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.2.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .testTag("mystery_scratch_promo_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(CoinGold.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.ConfirmationNumber,
                    contentDescription = "Daily Mystery Scratch",
                    tint = CoinGold,
                    modifier = Modifier.size(28.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Daily Mystery Scratch",
                        style = MaterialTheme.typography.titleSmall,
                        color = titleColor,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Surface(
                        color = BlazeOrange.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "WIN ₹1–₹10",
                            style = MaterialTheme.typography.labelSmall,
                            color = BlazeOrange,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                val detailText = when {
                    canScratch && totalEarned > 0L ->
                        "1 Free Card Ready! Rub foil to reveal • Total Won: ₹$totalEarned"
                    canScratch ->
                        "1 Free Scratch Card Ready! Rub foil to win instant match bonus"
                    else -> {
                        val resetIn = formatScratchCountdown(dailyBonusState?.millisUntilScratchReset(nowMs) ?: 0L)
                        "Claimed today (Total ₹$totalEarned) • Next card in $resetIn"
                    }
                }
                Text(
                    text = detailText,
                    style = MaterialTheme.typography.bodySmall,
                    color = subtitleColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Button(
                onClick = onOpenScratch,
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (canScratch) CoinGold else ArenaSlateSurface,
                    contentColor = if (canScratch) ArenaInkDark else TextSecondary
                ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("open_mystery_scratch_button")
            ) {
                Text(
                    text = if (canScratch) "SCRATCH" else "VIEW",
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
fun MysteryScratchDialog(
    dailyBonusState: DailyBonusState?,
    isBusy: Boolean,
    onClaimScratch: (Long) -> Unit,
    onFeedback: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val nowMs = System.currentTimeMillis()
    val canScratch = dailyBonusState?.canScratchNow(nowMs) ?: true
    val mysteryPrize = remember { pickWeightedScratchPrize() }
    val brushPoints = remember { mutableStateListOf<Offset>() }
    var cardSize by remember { mutableStateOf(IntSize.Zero) }
    var scratchedCells by remember { mutableStateOf(emptySet<Int>()) }
    var isRevealed by remember { mutableStateOf(false) }
    var claimedAmount by remember { mutableLongStateOf(0L) }

    fun triggerRevealAndClaim() {
        if (isRevealed || !canScratch || isBusy) return
        if (!hasInternetConnection(context)) {
            onFeedback("Turn on internet to claim your scratch card bonus.")
            return
        }
        isRevealed = true
        claimedAmount = mysteryPrize
        onClaimScratch(mysteryPrize)
    }

    Dialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = ArenaSlateDark,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.5.dp, CoinGold.copy(alpha = 0.78f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .widthIn(max = 400.dp)
                .testTag("mystery_scratch_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "🎟️ Mystery Scratch Card",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = if (canScratch) {
                                "Rub your finger across the gold card to reveal ₹1–₹10 bonus!"
                            } else {
                                "You already scratched today's card. Come back tomorrow!"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    IconButton(
                        onClick = { if (!isBusy) onDismiss() },
                        enabled = !isBusy,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("close_mystery_scratch_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close Scratch Card",
                            tint = TextSecondary
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(ArenaObsidian, ArenaSlateSurface, ArenaObsidian)
                            )
                        )
                        .onSizeChanged { cardSize = it }
                        .pointerInput(canScratch, isRevealed, isBusy) {
                            if (!canScratch || isRevealed || isBusy) return@pointerInput
                            detectDragGestures { change, _ ->
                                change.consume()
                                val pos = change.position
                                brushPoints.add(pos)
                                if (cardSize.width > 0 && cardSize.height > 0) {
                                    val cols = 8
                                    val rows = 4
                                    val cx = ((pos.x / cardSize.width.toFloat()) * cols).toInt().coerceIn(0, cols - 1)
                                    val cy = ((pos.y / cardSize.height.toFloat()) * rows).toInt().coerceIn(0, rows - 1)
                                    val updated = scratchedCells + (cy * cols + cx)
                                    scratchedCells = updated
                                    if (updated.size >= 11) {
                                        triggerRevealAndClaim()
                                    }
                                }
                            }
                        }
                        .testTag("scratch_foil_area"),
                    contentAlignment = Alignment.Center
                ) {
                    // Hidden Reward Layer
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = CoinGold,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = if (canScratch) "₹$mysteryPrize BONUS" else "CLAIMED TODAY",
                            style = MaterialTheme.typography.headlineMedium,
                            color = if (canScratch) EmeraldWin else CoinGold,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = if (canScratch) {
                                "Instant Tournament Wallet Credit"
                            } else {
                                val nextReset = formatScratchCountdown(dailyBonusState?.millisUntilScratchReset(nowMs) ?: 0L)
                                "Next free scratch unlocks in $nextReset"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }

                    // Interactive Metallic Scratch Foil Overlay
                    if (canScratch && !isRevealed) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                        ) {
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(CoinGold, BlazeOrange, AmberPending, CoinGold)
                                )
                            )
                            val stripeGap = 24.dp.toPx()
                            var x = -size.height
                            while (x < size.width + size.height) {
                                drawLine(
                                    color = ArenaWhiteCard.copy(alpha = 0.2f),
                                    start = Offset(x, 0f),
                                    end = Offset(x + size.height, size.height),
                                    strokeWidth = 8.dp.toPx()
                                )
                                x += stripeGap
                            }
                            val radius = 26.dp.toPx()
                            brushPoints.forEach { pt ->
                                drawCircle(
                                    color = Color.Transparent,
                                    radius = radius,
                                    center = pt,
                                    blendMode = BlendMode.Clear
                                )
                            }
                        }
                        if (brushPoints.isEmpty()) {
                            Surface(
                                color = ArenaObsidian.copy(alpha = 0.78f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = "👆 SCRATCH FOIL HERE",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CoinGold,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = isRevealed && claimedAmount > 0L,
                    enter = fadeIn() + scaleIn(animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                ) {
                    Surface(
                        color = EmeraldWin.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.2.dp, EmeraldWin),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("scratch_win_banner")
                    ) {
                        Text(
                            text = "🎉 Revealed! +₹$claimedAmount Bonus added to your wallet!",
                            style = MaterialTheme.typography.titleSmall,
                            color = EmeraldWin,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }

                if (canScratch && !isRevealed) {
                    Button(
                        onClick = { triggerRevealAndClaim() },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldWin,
                            contentColor = ArenaObsidian
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("scratch_quick_reveal_button")
                    ) {
                        Text(
                            text = if (isBusy) "CREDITING BONUS..." else "✨ QUICK REVEAL & CLAIM",
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                OutlinedButton(
                    onClick = { if (!isBusy) onDismiss() },
                    enabled = !isBusy,
                    border = BorderStroke(1.dp, ArenaSlateBorder),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text(
                        text = if (isRevealed) "Done" else "Close",
                        color = TextSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

private fun pickWeightedScratchPrize(): Long {
    val pool = listOf(1L, 1L, 1L, 2L, 2L, 2L, 3L, 3L, 5L, 7L, 10L)
    return pool[Random.nextInt(pool.size)]
}

private fun formatScratchCountdown(millis: Long): String {
    val totalMins = ((millis + 59_999L) / 60_000L).coerceAtLeast(1L)
    val hours = totalMins / 60L
    val mins = totalMins % 60L
    return if (hours > 0L) "${hours}h ${mins}m" else "${mins}m"
}
