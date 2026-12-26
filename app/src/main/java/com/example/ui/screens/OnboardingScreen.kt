package com.example.ui.screens

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.LocalVigiliaPalette
import com.example.ui.theme.VigiliaPalette
import com.example.ui.theme.vigiliaPressScale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Immutable
private data class OnboardingStep(
    val title: String,
    val description: String,
    val artKind: OnboardingArtKind
)

private enum class OnboardingArtKind {
    COMMUNITY_LUNAR,
    GROUPS_VOICE,
    EMPRESS_TAROT,
    PRIVACY_SHIELD
}

private val ONBOARDING_STEPS = listOf(
    OnboardingStep(
        title = "Comunidad",
        description = "Publica notas, guarda apuntes y puedes seguir el ciclo lunar directamente.",
        artKind = OnboardingArtKind.COMMUNITY_LUNAR
    ),
    OnboardingStep(
        title = "Grupos y mensajes",
        description = "Conversa en círculos o por privado con notas de voz y envíos programados :)",
        artKind = OnboardingArtKind.GROUPS_VOICE
    ),
    OnboardingStep(
        title = "Servicios y reservas",
        description = "Explora mentorías, servicios, lecturas o talleres y gestiona solicitudes con facilidad.",
        artKind = OnboardingArtKind.EMPRESS_TAROT
    ),
    OnboardingStep(
        title = "Privacidad y control",
        description = "Tu correo es privado; bloquea, reporta o elimina tu cuenta cuando quieras.",
        artKind = OnboardingArtKind.PRIVACY_SHIELD
    )
)

private val CinematicEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

@Composable
fun OnboardingScreen(
    isReplay: Boolean = false,
    onOpenThemeSheet: () -> Unit,
    onFinish: (dontShowAgain: Boolean) -> Unit
) {
    val palette = LocalVigiliaPalette.current
    var currentStep by remember { mutableIntStateOf(0) }
    var transitionDirection by remember { mutableIntStateOf(1) }
    var dontShowAgain by remember { mutableStateOf(true) }

    val isLastPage = currentStep == ONBOARDING_STEPS.lastIndex
    val isFirstPage = currentStep == 0

    fun goToStep(target: Int) {
        val clamped = target.coerceIn(0, ONBOARDING_STEPS.lastIndex)
        if (clamped != currentStep) {
            transitionDirection = if (clamped > currentStep) 1 else -1
            currentStep = clamped
        }
    }

    BackHandler(enabled = !isFirstPage || isReplay) {
        if (!isFirstPage) {
            goToStep(currentStep - 1)
        } else if (isReplay) {
            onFinish(false)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg),
        contentAlignment = Alignment.Center
    ) {
        // Living atmospheric backdrop synced to active step & VigiliaPalette
        AtmosphericBackdropCanvas(
            stepIndex = currentStep,
            palette = palette,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .widthIn(max = 500.dp)
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar: step counter + theme toggle + skip/close
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${currentStep + 1} / ${ONBOARDING_STEPS.size}",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                    color = palette.textSecondary,
                    modifier = Modifier.testTag("onboarding_step_counter")
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onOpenThemeSheet,
                        modifier = Modifier.testTag("onboarding_theme_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Palette,
                            contentDescription = "Cambiar tema visual",
                            tint = palette.textSecondary
                        )
                    }
                    TextButton(
                        onClick = { onFinish(if (isReplay) false else dontShowAgain) },
                        modifier = Modifier.testTag("onboarding_skip_button")
                    ) {
                        Text(
                            text = if (isReplay) "Cerrar" else "Omitir",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.textSecondary
                        )
                    }
                }
            }

            // Cinematic non-sliding scene switcher (scale + optical focus blur + staggered reveal)
            AnimatedContent(
                targetState = currentStep,
                transitionSpec = {
                    val forward = transitionDirection >= 0
                    val enter = fadeIn(animationSpec = tween(460, easing = CinematicEasing)) +
                        scaleIn(
                            initialScale = if (forward) 1.12f else 0.88f,
                            animationSpec = tween(560, easing = CinematicEasing)
                        )
                    val exit = fadeOut(animationSpec = tween(260, easing = FastOutSlowInEasing)) +
                        scaleOut(
                            targetScale = if (forward) 0.88f else 1.10f,
                            animationSpec = tween(320, easing = FastOutSlowInEasing)
                        )
                    enter togetherWith exit
                },
                label = "onboardingCinematicScene",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { pageIndex ->
                val step = ONBOARDING_STEPS[pageIndex]
                CinematicStepContent(
                    step = step,
                    palette = palette
                )
            }

            // Interactive capsule indicator dots (clickable to jump directly)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 10.dp)
            ) {
                repeat(ONBOARDING_STEPS.size) { index ->
                    val isSelected = index == currentStep
                    val dotWidth by animateDpAsState(
                        targetValue = if (isSelected) 26.dp else 7.dp,
                        animationSpec = tween(durationMillis = 320, easing = CinematicEasing),
                        label = "onboardingDotWidth"
                    )
                    val dotColor by animateColorAsState(
                        targetValue = if (isSelected) palette.accent else palette.border.copy(alpha = 0.85f),
                        animationSpec = tween(durationMillis = 280),
                        label = "onboardingDotColor"
                    )
                    Box(
                        modifier = Modifier
                            .height(7.dp)
                            .width(dotWidth)
                            .clip(CircleShape)
                            .background(dotColor)
                            .clickable { goToStep(index) }
                    )
                }
            }

            // Step 4: "No mostrar de nuevo" checkbox (only outside replay mode)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = isLastPage && !isReplay,
                    enter = fadeIn(tween(300, delayMillis = 120)),
                    exit = fadeOut(tween(150))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(
                                role = Role.Checkbox,
                                onClick = { dontShowAgain = !dontShowAgain }
                            )
                            .padding(end = 12.dp)
                            .testTag("onboarding_dont_show_checkbox")
                    ) {
                        Checkbox(
                            checked = dontShowAgain,
                            onCheckedChange = { dontShowAgain = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = palette.accent,
                                uncheckedColor = palette.textSecondary,
                                checkmarkColor = palette.onAccent
                            )
                        )
                        Text(
                            text = "No mostrar de nuevo",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            // Bottom navigation buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AnimatedVisibility(
                    visible = !isFirstPage,
                    enter = fadeIn(tween(220)),
                    exit = fadeOut(tween(160))
                ) {
                    TextButton(
                        onClick = { goToStep(currentStep - 1) },
                        modifier = Modifier
                            .height(52.dp)
                            .vigiliaPressScale(0.95f)
                            .testTag("onboarding_prev_button")
                    ) {
                        Text(
                            text = "Anterior",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                            color = palette.textSecondary
                        )
                    }
                }

                Button(
                    onClick = {
                        if (isLastPage) {
                            onFinish(if (isReplay) false else dontShowAgain)
                        } else {
                            goToStep(currentStep + 1)
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .vigiliaPressScale(0.965f, enableHaptic = true)
                        .testTag(if (isLastPage) "onboarding_finish_button" else "onboarding_next_button")
                ) {
                    Text(
                        text = when {
                            isLastPage && isReplay -> "Listo"
                            isLastPage -> "Ir a iniciar sesión"
                            else -> "Siguiente"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }
    }
}

@Composable
private fun CinematicStepContent(
    step: OnboardingStep,
    palette: VigiliaPalette
) {
    // Staggered entrance animation driven per scene composition
    val artFocus = remember(step.artKind) { Animatable(0f) }
    val titleProgress = remember(step.artKind) { Animatable(0f) }
    val bodyProgress = remember(step.artKind) { Animatable(0f) }

    LaunchedEffect(step.artKind) {
        launch {
            artFocus.animateTo(1f, animationSpec = tween(durationMillis = 560, easing = CinematicEasing))
        }
        launch {
            delay(100L)
            titleProgress.animateTo(1f, animationSpec = tween(durationMillis = 480, easing = CinematicEasing))
        }
        launch {
            delay(200L)
            bodyProgress.animateTo(1f, animationSpec = tween(durationMillis = 500, easing = CinematicEasing))
        }
    }

    val supportsBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val artBlurModifier = if (supportsBlur) {
        Modifier.blur(((1f - artFocus.value) * 18f).dp)
    } else {
        Modifier
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(310.dp)
                .graphicsLayer {
                    val s = 0.88f + 0.12f * artFocus.value
                    scaleX = s
                    scaleY = s
                    alpha = artFocus.value
                    translationY = (1f - artFocus.value) * 24.dp.toPx()
                }
                .then(artBlurModifier),
            contentAlignment = Alignment.Center
        ) {
            when (step.artKind) {
                OnboardingArtKind.EMPRESS_TAROT -> {
                    EmpressTarotCard(palette = palette)
                }
                else -> {
                    Box(
                        modifier = Modifier
                            .size(240.dp)
                            .aspectRatio(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        OnboardingAnimatedArt(
                            kind = step.artKind,
                            palette = palette,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(28.dp))

        Text(
            text = step.title,
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = palette.textPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.graphicsLayer {
                alpha = titleProgress.value
                translationY = (1f - titleProgress.value) * 22.dp.toPx()
                val s = 0.96f + 0.04f * titleProgress.value
                scaleX = s
                scaleY = s
            }
        )

        Spacer(Modifier.height(12.dp))

        Text(
            text = step.description,
            style = MaterialTheme.typography.bodyLarge,
            color = palette.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .widthIn(max = 340.dp)
                .graphicsLayer {
                    alpha = bodyProgress.value
                    translationY = (1f - bodyProgress.value) * 18.dp.toPx()
                }
        )
    }
}

@Composable
private fun EmpressTarotCard(
    palette: VigiliaPalette
) {
    val transition = rememberInfiniteTransition(label = "empressTarotTransition")
    val floatY by transition.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "empressFloatY"
    )
    val tiltZ by transition.animateFloat(
        initialValue = -1.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "empressTiltZ"
    )
    val auraPulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "empressAuraPulse"
    )
    val shimmerProgress by transition.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "empressShimmer"
    )

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_tarot_empress_1798255447597)
    } else {
        null
    }

    Box(
        modifier = Modifier
            .size(width = 240.dp, height = 310.dp)
            .testTag("onboarding_empress_tarot_card"),
        contentAlignment = Alignment.Center
    ) {
        // Soft breathing halo behind the floating tarot card
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val haloR = size.maxDimension * (0.44f + 0.06f * auraPulse)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.accentSecondary.copy(alpha = 0.24f + 0.14f * auraPulse),
                        palette.accent.copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    center = c,
                    radius = haloR
                ),
                radius = haloR,
                center = c
            )

            // Orbiting four-point glints around the card
            val angles = listOf(-0.6f, 2.5f, 3.8f, 0.9f)
            angles.forEachIndexed { idx, baseAngle ->
                val radiusX = size.width * 0.48f
                val radiusY = size.height * 0.46f
                val pos = Offset(
                    c.x + radiusX * cos(baseAngle + auraPulse * 0.12f).toFloat(),
                    c.y + radiusY * sin(baseAngle + auraPulse * 0.12f).toFloat()
                )
                val starAlpha = if (idx % 2 == 0) 0.45f + 0.55f * auraPulse else 0.95f - 0.5f * auraPulse
                val starSize = (4.5f + if (idx % 2 == 0) 2f * auraPulse else 2f * (1f - auraPulse)).dp.toPx()
                val starColor = if (idx % 2 == 0) palette.accentSecondary else palette.accent
                drawLine(
                    color = starColor.copy(alpha = starAlpha),
                    start = Offset(pos.x - starSize, pos.y),
                    end = Offset(pos.x + starSize, pos.y),
                    strokeWidth = 1.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = starColor.copy(alpha = starAlpha),
                    start = Offset(pos.x, pos.y - starSize),
                    end = Offset(pos.x, pos.y + starSize),
                    strokeWidth = 1.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        // Floating tarot card with double gold frame + editorial illustration + diagonal sheen
        Box(
            modifier = Modifier
                .width(196.dp)
                .aspectRatio(3f / 4f)
                .graphicsLayer {
                    translationY = floatY.dp.toPx()
                    rotationZ = tiltZ
                    cameraDistance = 12f * density
                }
                .shadow(
                    elevation = 16.dp,
                    shape = RoundedCornerShape(18.dp),
                    ambientColor = palette.accentSecondary.copy(alpha = 0.35f),
                    spotColor = palette.accent.copy(alpha = 0.35f)
                )
                .clip(RoundedCornerShape(18.dp))
                .background(palette.surfaceElevated)
                .border(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            palette.accentSecondary.copy(alpha = 0.9f),
                            palette.accent.copy(alpha = 0.7f),
                            palette.accentSecondary.copy(alpha = 0.9f)
                        )
                    ),
                    shape = RoundedCornerShape(18.dp)
                )
                .padding(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(12.dp))
                    .border(
                        width = 0.75.dp,
                        color = palette.accentSecondary.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp)
                    )
            ) {
                AsyncImage(
                    model = R.drawable.img_tarot_empress_1798255447597,
                    contentDescription = "Carta de tarot La Emperatriz",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            // Cleanly trim outer white print margin from source artwork
                            scaleX = 1.18f
                            scaleY = 1.18f
                        }
                        .drawWithContent {
                            drawContent()
                            // Soft periodic diagonal metallic sheen
                            val bandStart = size.width * shimmerProgress
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.24f),
                                        Color.Transparent
                                    ),
                                    start = Offset(bandStart - size.width * 0.25f, 0f),
                                    end = Offset(bandStart + size.width * 0.15f, size.height)
                                ),
                                blendMode = BlendMode.Screen
                            )
                        }
                )

                // Refined Roman numeral nameplate anchored at the bottom
                Surface(
                    shape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp),
                    color = palette.bg.copy(alpha = 0.84f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                ) {
                    Text(
                        text = "III · THE EMPRESS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.8.sp
                        ),
                        color = palette.accentSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AtmosphericBackdropCanvas(
    stepIndex: Int,
    palette: VigiliaPalette,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "backdropParticles")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "backdropDrift"
    )

    val primaryGlowColor by animateColorAsState(
        targetValue = when (stepIndex % 4) {
            0 -> palette.accent.copy(alpha = 0.13f)
            1 -> palette.accentSecondary.copy(alpha = 0.14f)
            2 -> palette.accentSecondary.copy(alpha = 0.17f)
            else -> palette.accent.copy(alpha = 0.14f)
        },
        animationSpec = tween(durationMillis = 650),
        label = "primaryGlowColor"
    )

    val glowAnchorX by androidx.compose.animation.core.animateFloatAsState(
        targetValue = when (stepIndex % 4) {
            0 -> 0.72f
            1 -> 0.25f
            2 -> 0.50f
            else -> 0.35f
        },
        animationSpec = tween(durationMillis = 750, easing = CinematicEasing),
        label = "glowAnchorX"
    )

    val glowAnchorY by androidx.compose.animation.core.animateFloatAsState(
        targetValue = when (stepIndex % 4) {
            0 -> 0.22f
            1 -> 0.32f
            2 -> 0.36f
            else -> 0.26f
        },
        animationSpec = tween(durationMillis = 750, easing = CinematicEasing),
        label = "glowAnchorY"
    )

    val particles = remember {
        listOf(
            Triple(0.14f, 0.18f, 2.2f),
            Triple(0.84f, 0.15f, 1.8f),
            Triple(0.28f, 0.48f, 1.5f),
            Triple(0.76f, 0.54f, 2.4f),
            Triple(0.18f, 0.76f, 1.9f),
            Triple(0.88f, 0.72f, 2.1f),
            Triple(0.52f, 0.14f, 1.6f),
            Triple(0.42f, 0.68f, 1.4f),
            Triple(0.64f, 0.80f, 1.8f),
            Triple(0.08f, 0.40f, 1.5f)
        )
    }

    Canvas(modifier = modifier) {
        val anchor = Offset(size.width * glowAnchorX, size.height * glowAnchorY)
        val glowRadius = size.maxDimension * 0.56f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primaryGlowColor, Color.Transparent),
                center = anchor,
                radius = glowRadius
            ),
            radius = glowRadius,
            center = anchor
        )

        particles.forEachIndexed { idx, (fx, fy, rDp) ->
            val phase = drift + idx * 0.73f
            val px = size.width * fx + sin(phase) * 10.dp.toPx()
            val py = size.height * fy + cos(phase * 0.8f) * 12.dp.toPx()
            val alpha = 0.16f + 0.28f * ((sin(phase * 1.4f) + 1f) * 0.5f)
            drawCircle(
                color = (if (idx % 2 == 0) palette.accentSecondary else palette.accent).copy(alpha = alpha),
                radius = rDp.dp.toPx(),
                center = Offset(px, py)
            )
        }
    }
}

@Composable
private fun OnboardingAnimatedArt(
    kind: OnboardingArtKind,
    palette: VigiliaPalette,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "onboardingArtTransition")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "artRotation"
    )
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "artPulse"
    )
    val wavePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "artWavePhase"
    )

    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val unit = size.minDimension / 2f
        val strokeThin = 1.25.dp.toPx()
        val strokeMedium = 2.dp.toPx()

        when (kind) {
            OnboardingArtKind.COMMUNITY_LUNAR -> {
                drawCircle(
                    color = palette.border.copy(alpha = 0.7f),
                    radius = unit * 0.88f,
                    center = center,
                    style = Stroke(width = strokeThin)
                )
                drawCircle(
                    color = palette.accent.copy(alpha = 0.25f + 0.14f * pulse),
                    radius = unit * 0.62f,
                    center = center,
                    style = Stroke(width = strokeThin)
                )
                drawCircle(
                    color = palette.accentSecondary.copy(alpha = 0.10f + 0.08f * pulse),
                    radius = unit * (0.44f + 0.05f * pulse),
                    center = center
                )

                val moonRadius = unit * 0.30f
                drawCircle(
                    color = palette.accentSecondary,
                    radius = moonRadius,
                    center = center
                )
                drawCircle(
                    color = palette.bg,
                    radius = moonRadius * 0.84f,
                    center = Offset(center.x + moonRadius * 0.40f, center.y - moonRadius * 0.22f)
                )

                val orbitAngle = rotation * (PI / 180.0)
                val orbitDot = Offset(
                    x = center.x + (unit * 0.88f * cos(orbitAngle)).toFloat(),
                    y = center.y + (unit * 0.88f * sin(orbitAngle)).toFloat()
                )
                drawCircle(color = palette.accent, radius = 5.dp.toPx(), center = orbitDot)
                drawCircle(color = palette.accent.copy(alpha = 0.28f), radius = 12.dp.toPx(), center = orbitDot)

                val innerAngle = -orbitAngle * 0.55 + PI / 3
                val innerDot = Offset(
                    x = center.x + (unit * 0.62f * cos(innerAngle)).toFloat(),
                    y = center.y + (unit * 0.62f * sin(innerAngle)).toFloat()
                )
                drawCircle(
                    color = palette.accentSecondary.copy(alpha = 0.85f),
                    radius = (3.5f + 1.4f * pulse).dp.toPx(),
                    center = innerDot
                )
            }

            OnboardingArtKind.GROUPS_VOICE -> {
                val shift = (pulse - 0.5f) * unit * 0.08f
                val circleR = unit * 0.50f
                val leftCenter = Offset(center.x - unit * 0.24f + shift, center.y)
                val rightCenter = Offset(center.x + unit * 0.24f - shift, center.y)

                drawCircle(color = palette.accent.copy(alpha = 0.09f), radius = circleR, center = leftCenter)
                drawCircle(color = palette.accent.copy(alpha = 0.58f), radius = circleR, center = leftCenter, style = Stroke(width = strokeThin))
                drawCircle(color = palette.accentSecondary.copy(alpha = 0.08f), radius = circleR, center = rightCenter)
                drawCircle(color = palette.accentSecondary.copy(alpha = 0.58f), radius = circleR, center = rightCenter, style = Stroke(width = strokeThin))

                val barCount = 7
                val barWidth = 5.dp.toPx()
                val gap = 7.dp.toPx()
                val totalWidth = barCount * barWidth + (barCount - 1) * gap
                val startX = center.x - totalWidth / 2f
                val maxBarH = unit * 0.58f
                val minBarH = unit * 0.14f

                for (i in 0 until barCount) {
                    val envelope = 1f - abs(i - (barCount - 1) / 2f) / ((barCount + 1) / 2f)
                    val osc = (sin(wavePhase + i * 0.9f) + 1f) * 0.5f
                    val h = minBarH + (maxBarH - minBarH) * envelope * (0.35f + 0.65f * osc)
                    val x = startX + i * (barWidth + gap)
                    drawRoundRect(
                        color = if (i % 2 == 0) palette.accent else palette.accentSecondary,
                        topLeft = Offset(x, center.y - h / 2f),
                        size = Size(barWidth, h),
                        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                    )
                }

                val tickAngle = rotation * (PI / 180.0)
                val tickCenter = Offset(
                    x = center.x + (unit * 0.86f * cos(tickAngle)).toFloat(),
                    y = center.y + (unit * 0.86f * sin(tickAngle)).toFloat()
                )
                drawCircle(color = palette.border, radius = unit * 0.86f, center = center, style = Stroke(width = 0.8.dp.toPx()))
                drawCircle(color = palette.textSecondary.copy(alpha = 0.72f), radius = 3.5.dp.toPx(), center = tickCenter)
            }

            OnboardingArtKind.PRIVACY_SHIELD -> {
                drawCircle(
                    color = palette.accent.copy(alpha = 0.16f + 0.12f * pulse),
                    radius = unit * (0.72f + 0.09f * pulse),
                    center = center,
                    style = Stroke(width = strokeThin)
                )
                drawCircle(
                    color = palette.border.copy(alpha = 0.65f),
                    radius = unit * 0.88f,
                    center = center,
                    style = Stroke(width = 0.9.dp.toPx())
                )

                val w = unit * 0.44f
                val topY = center.y - unit * 0.46f
                val midY = center.y + unit * 0.04f
                val botY = center.y + unit * 0.50f
                val shield = Path().apply {
                    moveTo(center.x, topY)
                    lineTo(center.x + w, topY + unit * 0.14f)
                    lineTo(center.x + w * 0.94f, midY)
                    quadraticTo(center.x + w * 0.68f, botY - unit * 0.10f, center.x, botY)
                    quadraticTo(center.x - w * 0.68f, botY - unit * 0.10f, center.x - w * 0.94f, midY)
                    lineTo(center.x - w, topY + unit * 0.14f)
                    close()
                }
                drawPath(path = shield, color = palette.accent.copy(alpha = 0.10f))
                drawPath(
                    path = shield,
                    color = palette.accent,
                    style = Stroke(width = strokeMedium, join = StrokeJoin.Round, cap = StrokeCap.Round)
                )

                val checkPath = Path().apply {
                    moveTo(center.x - unit * 0.16f, center.y + unit * 0.01f)
                    lineTo(center.x - unit * 0.03f, center.y + unit * 0.14f)
                    lineTo(center.x + unit * 0.20f, center.y - unit * 0.12f)
                }
                drawPath(
                    path = checkPath,
                    color = palette.accentSecondary,
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            OnboardingArtKind.EMPRESS_TAROT -> Unit
        }
    }
}
