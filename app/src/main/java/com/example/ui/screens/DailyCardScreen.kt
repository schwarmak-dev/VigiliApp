package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.tarot.DailyCardState
import com.example.domain.tarot.DailyTarotCard
import com.example.ui.theme.LocalVigiliaPalette
import com.example.ui.theme.vigiliaPressScale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyCardScreen(
    dailyCardState: DailyCardState,
    onRevealToday: () -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalVigiliaPalette.current
    val isRevealed = dailyCardState.isRevealedToday
    val card = dailyCardState.revealedCard
    val density = LocalDensity.current

    val rotation by animateFloatAsState(
        targetValue = if (isRevealed) 180f else 0f,
        animationSpec = tween(durationMillis = 660, easing = FastOutSlowInEasing),
        label = "dailyCardFlip"
    )
    val ambientTransition = rememberInfiniteTransition(label = "dailyCardAmbient")
    val auraPulse by ambientTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dailyCardAura"
    )
    val shimmerProgress by ambientTransition.animateFloat(
        initialValue = -0.7f,
        targetValue = 1.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "dailyCardShimmer"
    )

    BackHandler(onBack = onBack)

    Scaffold(
        containerColor = palette.bg,
        topBar = {
            TopAppBar(
                title = { Text("Carta del día", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .vigiliaPressScale(0.90f)
                            .testTag("daily_card_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Volver"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = palette.bg,
                    titleContentColor = palette.textPrimary,
                    navigationIconContentColor = palette.textPrimary
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.widthIn(max = 360.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    // Subtle breathing aura behind the flipping card
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(0.64f)
                    ) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val r = size.maxDimension * (0.50f + 0.06f * auraPulse)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    palette.accentSecondary.copy(alpha = 0.16f + 0.12f * auraPulse),
                                    palette.accent.copy(alpha = 0.07f),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = r
                            ),
                            radius = r,
                            center = center
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = palette.surface,
                        border = BorderStroke(1.2.dp, palette.accentSecondary.copy(alpha = 0.65f)),
                        shadowElevation = 12.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(0.64f)
                            .vigiliaPressScale(0.97f, enabled = !isRevealed, enableHaptic = true)
                            .graphicsLayer {
                                rotationY = rotation
                                cameraDistance = 14f * density.density
                            }
                            .clickable(
                                enabled = !isRevealed,
                                indication = null,
                                interactionSource = remember { MutableInteractionSource() },
                                onClick = onRevealToday
                            )
                            .testTag("daily_tarot_card")
                    ) {
                        if (rotation <= 90f) {
                            DailyCardBackContent(
                                accent = palette.accent,
                                gold = palette.accentSecondary,
                                surfaceTop = palette.surfaceElevated,
                                surfaceBottom = palette.surface,
                                textPrimary = palette.textPrimary,
                                textSecondary = palette.textSecondary
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer { rotationY = 180f }
                            ) {
                                card?.let {
                                    DailyCardFrontContent(
                                        card = it,
                                        accent = palette.accent,
                                        gold = palette.accentSecondary,
                                        surfaceTop = palette.surfaceElevated,
                                        surfaceBottom = palette.surface,
                                        textPrimary = palette.textPrimary,
                                        textSecondary = palette.textSecondary,
                                        shimmerProgress = shimmerProgress
                                    )
                                }
                            }
                        }
                    }
                }

                Text(
                    text = if (isRevealed) {
                        "1 carta por día · Disponible nuevamente mañana"
                    } else {
                        "Solo se revela 1 carta por día."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun DailyCardBackContent(
    accent: Color,
    gold: Color,
    surfaceTop: Color,
    surfaceBottom: Color,
    textPrimary: Color,
    textSecondary: Color
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(surfaceTop, surfaceBottom)))
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val center = Offset(w / 2f, h * 0.44f)
            val radius = minOf(w, h) * 0.24f

            drawRoundRect(
                color = gold.copy(alpha = 0.28f),
                style = Stroke(width = 1.5.dp.toPx()),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(16.dp.toPx(), 16.dp.toPx())
            )

            drawCircle(
                color = gold.copy(alpha = 0.55f),
                radius = radius,
                center = center,
                style = Stroke(width = 1.4.dp.toPx())
            )
            drawCircle(
                color = accent.copy(alpha = 0.35f),
                radius = radius * 0.68f,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )

            // Eight-point celestial star inside the circle
            for (i in 0 until 8) {
                val angle = i * (PI / 4.0)
                val innerR = radius * 0.14f
                val outerR = if (i % 2 == 0) radius * 0.54f else radius * 0.34f
                val start = Offset(
                    x = center.x + (innerR * cos(angle)).toFloat(),
                    y = center.y + (innerR * sin(angle)).toFloat()
                )
                val end = Offset(
                    x = center.x + (outerR * cos(angle)).toFloat(),
                    y = center.y + (outerR * sin(angle)).toFloat()
                )
                drawLine(
                    color = gold.copy(alpha = 0.78f),
                    start = start,
                    end = end,
                    strokeWidth = 1.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Bottom
        ) {
            Text(
                text = "VIGILIA",
                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 3.sp),
                color = gold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Toca para revelar tu carta de hoy",
                style = MaterialTheme.typography.titleSmall,
                color = textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Pausa breve y una sola lectura diaria",
                style = MaterialTheme.typography.bodySmall,
                color = textSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun DailyCardFrontContent(
    card: DailyTarotCard,
    accent: Color,
    gold: Color,
    surfaceTop: Color,
    surfaceBottom: Color,
    textPrimary: Color,
    textSecondary: Color,
    shimmerProgress: Float
) {
    val isEmpress = card.numeral == "III"
    val previewPainter = if (LocalInspectionMode.current && isEmpress) {
        painterResource(R.drawable.img_tarot_empress_1798255447597)
    } else {
        null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(surfaceTop, surfaceBottom)))
            .padding(horizontal = 20.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = card.numeral,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.5.sp
            ),
            color = gold
        )

        if (isEmpress) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .aspectRatio(3f / 4f)
                    .clip(RoundedCornerShape(14.dp))
                    .border(
                        width = 1.25.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                gold.copy(alpha = 0.9f),
                                accent.copy(alpha = 0.65f),
                                gold.copy(alpha = 0.9f)
                            )
                        ),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .padding(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(10.dp))
                        .border(0.75.dp, gold.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                ) {
                    AsyncImage(
                        model = R.drawable.img_tarot_empress_1798255447597,
                        contentDescription = "Ilustración editorial de La Emperatriz",
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                // Cleanly crop outer white print margin from source illustration
                                scaleX = 1.18f
                                scaleY = 1.18f
                            }
                            .drawWithContent {
                                drawContent()
                                val bandStart = size.width * shimmerProgress
                                drawRect(
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            gold.copy(alpha = 0.16f),
                                            Color.White.copy(alpha = 0.22f),
                                            gold.copy(alpha = 0.12f),
                                            Color.Transparent
                                        ),
                                        start = Offset(bandStart - size.width * 0.35f, 0f),
                                        end = Offset(bandStart + size.width * 0.25f, size.height)
                                    ),
                                    blendMode = BlendMode.Screen
                                )
                            }
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .size(132.dp)
                    .drawWithContent {
                        drawContent()
                        val bandStart = size.width * shimmerProgress
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    gold.copy(alpha = 0.18f),
                                    Color.Transparent
                                ),
                                start = Offset(bandStart - size.width * 0.35f, 0f),
                                end = Offset(bandStart + size.width * 0.25f, size.height)
                            ),
                            blendMode = BlendMode.Screen
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val outerR = size.minDimension * 0.44f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(gold.copy(alpha = 0.14f), Color.Transparent),
                            center = c,
                            radius = outerR
                        ),
                        radius = outerR,
                        center = c
                    )
                    drawCircle(
                        color = gold.copy(alpha = 0.58f),
                        radius = outerR,
                        center = c,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                    drawCircle(
                        color = accent.copy(alpha = 0.42f),
                        radius = outerR * 0.72f,
                        center = c,
                        style = Stroke(width = 1.dp.toPx())
                    )

                    val diamond = Path().apply {
                        val d = outerR * 0.52f
                        moveTo(c.x, c.y - d)
                        lineTo(c.x + d * 0.68f, c.y)
                        lineTo(c.x, c.y + d)
                        lineTo(c.x - d * 0.68f, c.y)
                        close()
                    }
                    drawPath(
                        path = diamond,
                        color = gold.copy(alpha = 0.88f),
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = card.name,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = textPrimary,
                textAlign = TextAlign.Center
            )
            HorizontalDivider(
                color = gold.copy(alpha = 0.45f),
                thickness = 0.75.dp,
                modifier = Modifier.width(72.dp)
            )
            Text(
                text = card.briefDescription,
                style = MaterialTheme.typography.bodyMedium,
                color = textSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}
