package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.InAppAlertEvent
import com.example.domain.model.RiskTier
import com.example.domain.model.TokenRiskAssessment
import com.example.ui.AppScreen
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.EmberAmbientGlow
import com.example.ui.theme.EmberDeep
import com.example.ui.theme.EmberGlowBright
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.ObsidianBackdropBottom
import com.example.ui.theme.ObsidianBackdropMid
import com.example.ui.theme.ObsidianBackdropTop
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OrbCyan
import com.example.ui.theme.OrbIndigo
import com.example.ui.theme.OrbMagenta
import com.example.ui.theme.OrbViolet
import com.example.ui.theme.PearlAuroraBlue
import com.example.ui.theme.PearlAuroraLavender
import com.example.ui.theme.PearlAuroraPeach
import com.example.ui.theme.PearlBackdropBottom
import com.example.ui.theme.PearlBackdropMid
import com.example.ui.theme.PearlBackdropTop
import com.example.ui.theme.SolanaMint
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Obsidian + Warm Ember Orange atmospheric glass backdrop matching the user's mockup aesthetic
 * (or Frosted Pearl light glass when toggled).
 */
@Composable
fun LiquidGlassBackground(
    modifier: Modifier = Modifier,
    focusOrbGlow: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalGlassTokens.current
    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (tokens.isLightGlass) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(PearlBackdropTop, PearlBackdropMid, PearlBackdropBottom)
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(PearlAuroraPeach.copy(alpha = 0.55f), Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.24f),
                        radius = size.maxDimension * 0.45f
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.24f),
                    radius = size.maxDimension * 0.45f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(PearlAuroraBlue.copy(alpha = 0.52f), Color.Transparent),
                        center = Offset(size.width * 0.16f, size.height * 0.46f),
                        radius = size.maxDimension * 0.46f
                    ),
                    center = Offset(size.width * 0.16f, size.height * 0.46f),
                    radius = size.maxDimension * 0.46f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(PearlAuroraLavender.copy(alpha = 0.45f), Color.Transparent),
                        center = Offset(size.width * 0.58f, size.height * 0.82f),
                        radius = size.maxDimension * 0.44f
                    ),
                    center = Offset(size.width * 0.58f, size.height * 0.82f),
                    radius = size.maxDimension * 0.44f
                )
            } else {
                // Deep obsidian base
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(ObsidianBackdropTop, ObsidianBackdropMid, ObsidianBackdropBottom, ObsidianVoid)
                    )
                )
                // Warm Ember Orange top horizon illumination
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            EmberOrange.copy(alpha = 0.48f),
                            EmberAmbientGlow.copy(alpha = 0.22f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.06f),
                        radius = size.maxDimension * 0.55f
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.06f),
                    radius = size.maxDimension * 0.55f
                )
                // Left/Right side ember rim glow (mirrors dark obsidian perimeter haze)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(EmberDeep.copy(alpha = 0.34f), Color.Transparent),
                        center = Offset(size.width * 0.05f, size.height * 0.58f),
                        radius = size.maxDimension * 0.42f
                    ),
                    center = Offset(size.width * 0.05f, size.height * 0.58f),
                    radius = size.maxDimension * 0.42f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(EmberDeep.copy(alpha = 0.30f), Color.Transparent),
                        center = Offset(size.width * 0.96f, size.height * 0.62f),
                        radius = size.maxDimension * 0.40f
                    ),
                    center = Offset(size.width * 0.96f, size.height * 0.62f),
                    radius = size.maxDimension * 0.40f
                )
                // Subtle violet/blue center aura behind Voice Orb Stage
                if (focusOrbGlow) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                OrbViolet.copy(alpha = 0.24f),
                                OrbIndigo.copy(alpha = 0.14f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.5f, size.height * 0.36f),
                            radius = size.maxDimension * 0.42f
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.36f),
                        radius = size.maxDimension * 0.42f
                    )
                }
            }
        }
        content()
    }
}

/**
 * Smoked-obsidian Apple Liquid Glass container with specular highlight edge and optional radial corner glow.
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    elevated: Boolean = false,
    accentGlow: Color? = null,
    cornerGlow: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalGlassTokens.current
    val fillBrush = if (elevated) {
        Brush.verticalGradient(colors = listOf(tokens.cardElevatedFill, tokens.cardFillBottom))
    } else {
        Brush.verticalGradient(colors = listOf(tokens.cardFillTop, tokens.cardFillBottom))
    }
    val rimBrush = Brush.linearGradient(
        colors = listOf(
            accentGlow?.copy(alpha = 0.55f) ?: tokens.borderHighlight,
            tokens.borderShadowEdge,
            (accentGlow ?: tokens.borderHighlight).copy(alpha = 0.22f)
        )
    )
    val shadowColor = accentGlow?.copy(alpha = 0.22f)
        ?: if (tokens.isLightGlass) Color(0x2035496E) else Color(0x66000000)

    val base = modifier
        .shadow(
            elevation = if (elevated) 14.dp else 8.dp,
            shape = shape,
            ambientColor = shadowColor,
            spotColor = shadowColor
        )
        .clip(shape)
        .background(fillBrush, shape)
        .border(BorderStroke(1.dp, rimBrush), shape)

    Box(
        modifier = if (onClick != null) base.clickable(onClick = onClick) else base
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            // Subtle Apple Liquid Glass inner top specular sheen
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (tokens.isLightGlass) 0.28f else 0.08f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = size.height * 0.36f
                )
            )
            if (cornerGlow != null) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(cornerGlow.copy(alpha = 0.28f), Color.Transparent),
                        center = Offset(size.width * 0.14f, size.height * 0.14f),
                        radius = size.maxDimension * 0.65f
                    ),
                    center = Offset(size.width * 0.14f, size.height * 0.14f),
                    radius = size.maxDimension * 0.65f
                )
            }
        }
        content()
    }
}

/**
 * Translucent rounded capsule pill chip.
 */
@Composable
fun LiquidGlassPill(
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
    filledAccent: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalGlassTokens.current
    val shape = CircleShape
    val fill = if (filledAccent) {
        Brush.linearGradient(
            colors = listOf(
                (accentColor ?: tokens.emberAccent),
                EmberDeep
            )
        )
    } else {
        Brush.verticalGradient(colors = listOf(tokens.cardElevatedFill, tokens.pillFill))
    }
    val border = Brush.linearGradient(
        colors = listOf(
            accentColor?.copy(alpha = 0.65f) ?: tokens.borderHighlight,
            tokens.borderShadowEdge
        )
    )
    val base = modifier
        .shadow(6.dp, shape, ambientColor = Color(0x28000000), spotColor = Color(0x28000000))
        .clip(shape)
        .background(fill, shape)
        .border(BorderStroke(1.dp, border), shape)

    Box(
        modifier = if (onClick != null) base.clickable(onClick = onClick) else base,
        contentAlignment = Alignment.Center,
        content = content
    )
}

/**
 * Tactile 3D Icon Display pedestal wrapping 3D vector icons in a dark smoked-glass bezel.
 */
@Composable
fun Apple3DIconBadge(
    @DrawableRes iconRes: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    containerSize: Dp = 44.dp,
    iconSize: Dp = 28.dp,
    shape: Shape = RoundedCornerShape(14.dp),
    glowColor: Color? = null
) {
    val tokens = LocalGlassTokens.current
    val glow = glowColor?.copy(alpha = 0.28f)
        ?: if (tokens.isLightGlass) Color(0x24334D7B) else EmberOrange.copy(alpha = 0.25f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(containerSize)
            .shadow(elevation = 8.dp, shape = shape, ambientColor = glow, spotColor = glow)
            .clip(shape)
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(tokens.iconPedestalTop, tokens.iconPedestalBottom)
                ),
                shape = shape
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        glowColor?.copy(alpha = 0.45f) ?: tokens.borderHighlight,
                        tokens.borderShadowEdge
                    )
                ),
                shape = shape
            )
    ) {
        Image(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Miniature glowing 3D orb avatar used next to Gemini replies in the Chat Box (mirrors mockup #2 Screen 3).
 */
@Composable
fun Mini3DOrbAvatar(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    isActive: Boolean = false
) {
    Canvas(modifier = modifier.size(size)) {
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val radius = this.size.minDimension * 0.44f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    EmberGlowBright,
                    EmberOrange,
                    if (isActive) OrbViolet else EmberDeep,
                    Color(0xFF280B04)
                ),
                center = Offset(center.x - radius * 0.25f, center.y - radius * 0.25f),
                radius = radius * 1.4f
            ),
            radius = radius,
            center = center
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.42f),
            radius = radius * 0.24f,
            center = Offset(center.x - radius * 0.30f, center.y - radius * 0.30f)
        )
    }
}

/**
 * Signature Iridescent Blue-Violet-Magenta 3D Glass Orb with animated pixelated bottom equalizer ring,
 * faithful to the user's attached hero orb image (`still-b7e9c37c8f9276ff9aca0e4619fb8af8_8260b702.png`).
 */
@Composable
fun Iridescent3DEqualizerOrb(
    isListening: Boolean,
    isSpeaking: Boolean,
    isThinking: Boolean,
    amplitude: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    orbSize: Dp = 232.dp
) {
    val isActive = isListening || isSpeaking || isThinking
    val transition = rememberInfiniteTransition(label = "iridescentOrb")

    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isActive) 2200 else 4400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbPhase"
    )
    val breathe by transition.animateFloat(
        initialValue = 0.97f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orbBreathe"
    )
    val smoothAmp by animateFloatAsState(
        targetValue = when {
            isListening || isSpeaking -> (0.35f + amplitude * 0.65f).coerceIn(0.35f, 1f)
            isThinking -> 0.55f
            else -> 0.22f
        },
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 280f),
        label = "orbAmp"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(orbSize)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("voice_orb_button")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val sphereRadius = size.minDimension * 0.305f * (if (isActive) 1f + smoothAmp * 0.05f else breathe)

            // 1. Deep outer violet / cyan / magenta halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        OrbViolet.copy(alpha = 0.32f + smoothAmp * 0.16f),
                        OrbCyan.copy(alpha = 0.22f),
                        if (isListening) EmberOrange.copy(alpha = 0.18f) else Color.Transparent,
                        Color.Transparent
                    ),
                    center = center,
                    radius = size.minDimension * 0.49f
                ),
                radius = size.minDimension * 0.49f,
                center = center
            )

            // 2. Pixelated radial equalizer matrix around the lower arc (matches user's hero orb graphic)
            val barCount = 34
            val startDeg = 18.0
            val endDeg = 162.0
            val cellSize = size.minDimension * 0.0155f
            val cellStep = cellSize * 1.45f

            for (i in 0 until barCount) {
                val t = i.toFloat() / (barCount - 1).toFloat()
                val angleDeg = startDeg + (endDeg - startDeg) * t
                val angleRad = Math.toRadians(angleDeg)
                val cosA = cos(angleRad).toFloat()
                val sinA = sin(angleRad).toFloat()

                // Bell-curve weighting strongest at the bottom center (t ~ 0.5)
                val bell = sin(t * PI).toFloat()
                val wave = (0.5f + 0.5f * sin(phase * 1.5f + i * 0.55f))
                val maxCells = (2 + (bell * (3.0f + smoothAmp * 5.2f) * (0.55f + 0.45f * wave))).toInt()
                    .coerceIn(1, 9)

                for (step in 0 until maxCells) {
                    val radialDist = sphereRadius * 1.07f + step * cellStep
                    val px = center.x + cosA * radialDist
                    val py = center.y + sinA * radialDist

                    val fade = (1f - step.toFloat() / (maxCells + 1).toFloat()).coerceIn(0.25f, 1f)
                    val baseColor = when {
                        t < 0.35f -> lerp(OrbCyan, OrbIndigo, t / 0.35f)
                        t < 0.7f -> lerp(OrbIndigo, OrbMagenta, (t - 0.35f) / 0.35f)
                        else -> lerp(OrbMagenta, OrbCyan, (t - 0.7f) / 0.3f)
                    }
                    val cellColor = if (step == 0 && bell > 0.65f) {
                        lerp(EmberGlowBright, Color.White, 0.35f).copy(alpha = 0.92f)
                    } else {
                        baseColor.copy(alpha = 0.85f * fade)
                    }

                    drawRoundRect(
                        color = cellColor,
                        topLeft = Offset(px - cellSize / 2f, py - cellSize / 2f),
                        size = Size(cellSize, cellSize),
                        cornerRadius = CornerRadius(cellSize * 0.28f, cellSize * 0.28f)
                    )
                }
            }

            // 3. Outer iridescent chromatic ring
            val ringCenter = Offset(
                center.x + cos(phase.toDouble()).toFloat() * 3f,
                center.y + sin(phase.toDouble()).toFloat() * 3f
            )
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        OrbCyan,
                        OrbIndigo,
                        OrbViolet,
                        OrbMagenta,
                        EmberGlowBright,
                        OrbMagenta,
                        OrbCyan
                    ),
                    center = ringCenter
                ),
                radius = sphereRadius * 1.045f,
                center = center,
                style = Stroke(width = sphereRadius * 0.085f)
            )

            // 4. Translucent glossy obsidian 3D sphere body
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF191224),
                        Color(0xFF0A0610),
                        Color(0xFF030205)
                    ),
                    center = Offset(center.x - sphereRadius * 0.22f, center.y - sphereRadius * 0.25f),
                    radius = sphereRadius * 1.25f
                ),
                radius = sphereRadius,
                center = center
            )

            // 5. Internal iridescent plasma wave ribbon inside the dark glass orb
            val wavePath = Path().apply {
                val left = center.x - sphereRadius * 0.82f
                val right = center.x + sphereRadius * 0.82f
                val ampPx = sphereRadius * (0.14f + smoothAmp * 0.16f)
                moveTo(left, center.y)
                cubicTo(
                    center.x - sphereRadius * 0.3f,
                    center.y - ampPx * sin(phase),
                    center.x + sphereRadius * 0.3f,
                    center.y + ampPx * cos(phase),
                    right,
                    center.y
                )
            }
            drawPath(
                path = wavePath,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        OrbMagenta.copy(alpha = 0.55f),
                        OrbCyan.copy(alpha = 0.65f),
                        Color.Transparent
                    )
                ),
                style = Stroke(width = sphereRadius * 0.06f, cap = StrokeCap.Round)
            )

            // 6. Upper crisp pink-white glass crescent rim reflection
            drawArc(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        OrbMagenta.copy(alpha = 0.88f),
                        Color.White.copy(alpha = 0.90f),
                        OrbCyan.copy(alpha = 0.75f),
                        Color.Transparent
                    )
                ),
                startAngle = 212f,
                sweepAngle = 116f,
                useCenter = false,
                topLeft = Offset(center.x - sphereRadius * 0.94f, center.y - sphereRadius * 0.94f),
                size = Size(sphereRadius * 1.88f, sphereRadius * 1.88f),
                style = Stroke(width = sphereRadius * 0.055f, cap = StrokeCap.Round)
            )
        }
    }
}

/**
 * Floating matte-black capsule bottom navigation bar matching the attached reference mockup:
 * active item expands into an ember-orange pill with icon + text, while inactive items render
 * as crisp circular white icon discs.
 */
data class DockTabItem(
    val screen: AppScreen,
    val label: String,
    val icon: ImageVector
)

@Composable
fun AppleFloatingTabBar(
    activeScreen: AppScreen,
    tabs: List<DockTabItem>,
    onSelectScreen: (AppScreen) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = Color(0xFF0E0D0E),
            shape = CircleShape,
            border = BorderStroke(1.dp, Color(0x28FFFFFF)),
            shadowElevation = 16.dp,
            modifier = Modifier
                .animateContentSize(animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f))
                .testTag("bottom_nav_dock")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEach { tab ->
                    val selected = activeScreen == tab.screen
                    if (selected) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(EmberGlowBright, EmberOrange, Color(0xFFE05212))
                                    )
                                )
                                .clickable { onSelectScreen(tab.screen) }
                                .padding(horizontal = 18.dp, vertical = 12.dp)
                                .testTag("nav_tab_${tab.screen.name.lowercase()}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label,
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(modifier = Modifier.width(7.dp))
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }
                    } else {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(46.dp)
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(Color.White)
                                .clickable { onSelectScreen(tab.screen) }
                                .testTag("nav_tab_${tab.screen.name.lowercase()}")
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = Color(0xFF141414),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RugPullShieldBadge(
    assessment: TokenRiskAssessment,
    symbol: String,
    modifier: Modifier = Modifier
) {
    val badgeColor = when (assessment.tier) {
        RiskTier.SAFE -> SolanaMint
        RiskTier.CAUTION -> EmberGlowBright
        RiskTier.HIGH_RISK -> AlertCrimson
    }
    Surface(
        color = badgeColor.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.45f)),
        shape = CircleShape,
        modifier = modifier.testTag("shield_badge_$symbol")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Shield,
                contentDescription = "Liquidity Risk Shield Score ${assessment.score}",
                tint = badgeColor,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = "Shield ${assessment.score}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = badgeColor,
                maxLines = 1
            )
        }
    }
}

@Composable
fun FloatingInAppAlertBanner(
    alert: InAppAlertEvent,
    onAction: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    LiquidGlassCard(
        elevated = true,
        accentGlow = EmberOrange,
        cornerGlow = EmberGlowBright,
        shape = RoundedCornerShape(22.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("in_app_alert_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(EmberOrange.copy(alpha = 0.22f))
            ) {
                Icon(
                    imageVector = Icons.Default.NotificationsActive,
                    contentDescription = "Real-time alert",
                    tint = EmberGlowBright,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = alert.title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = alert.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            LiquidGlassPill(
                accentColor = EmberOrange,
                filledAccent = true,
                onClick = onAction,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("act_alert_banner_button")
            ) {
                Text(
                    text = if (alert.isAlertOnly) "Inspect" else "Stage",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("dismiss_alert_banner_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Dismiss alert",
                    tint = tokens.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun CoinGeckoAttributionBadge(
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val tokens = LocalGlassTokens.current
    val cgGreen = Color(0xFF65B72A)
    Surface(
        color = cgGreen.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, cgGreen.copy(alpha = 0.35f)),
        shape = CircleShape,
        modifier = modifier.testTag("coingecko_attribution_badge")
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 8.dp else 10.dp,
                vertical = if (compact) 3.dp else 5.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (compact) 6.dp else 7.dp)
                    .clip(CircleShape)
                    .background(cgGreen)
            )
            Text(
                text = if (compact) "Data by CoinGecko" else "Powered by CoinGecko API",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (tokens.isLightGlass) Color(0xFF3E7A14) else cgGreen,
                maxLines = 1
            )
        }
    }
}

