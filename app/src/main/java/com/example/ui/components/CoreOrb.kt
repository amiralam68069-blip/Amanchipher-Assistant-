package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.CoreState
import com.example.R
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.VoidObsidian

@Composable
fun CoreOrb(
    coreState: CoreState,
    rmsLevel: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 196.dp
) {
    val transition = rememberInfiniteTransition(label = "core_orb")
    val spinFast by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spin_fast"
    )
    val spinSlow by transition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spin_slow"
    )
    val breathe by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathe"
    )

    val ringColor = when (coreState) {
        CoreState.Listening -> SignalEmerald
        CoreState.Thinking -> ArcCyan
        CoreState.Speaking -> Color(0xFF38BDF8)
        else -> ArcCyan
    }

    val dynamicScale = when (coreState) {
        CoreState.Listening -> 1f + (rmsLevel * 0.14f)
        CoreState.Thinking -> 0.98f + ((breathe - 0.94f) * 0.6f)
        CoreState.Speaking -> breathe
        else -> breathe
    }

    val rotationAngle = if (coreState == CoreState.Thinking) spinFast else spinSlow
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = ringColor),
                role = Role.Button,
                onClick = onClick
            )
            .testTag("core_orb_button"),
        contentAlignment = Alignment.Center
    ) {
        // Outer luminous radial glow & gyroscope arcs
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .scale(dynamicScale)
        ) {
            val radius = this.size.minDimension / 2f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(ringColor.copy(alpha = 0.30f), Color.Transparent),
                    center = center,
                    radius = radius
                ),
                radius = radius
            )

            rotate(rotationAngle) {
                val strokeW = 2.5.dp.toPx()
                val arcInset = 10.dp.toPx()
                val arcSize = Size(this.size.width - arcInset * 2, this.size.height - arcInset * 2)
                drawArc(
                    color = ringColor.copy(alpha = 0.78f),
                    startAngle = 15f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(arcInset, arcInset),
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
                drawArc(
                    color = ringColor.copy(alpha = 0.38f),
                    startAngle = 195f,
                    sweepAngle = 95f,
                    useCenter = false,
                    topLeft = Offset(arcInset, arcInset),
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
            }

            rotate(-spinSlow * 0.7f) {
                val outerInset = 4.dp.toPx()
                val outerSize = Size(this.size.width - outerInset * 2, this.size.height - outerInset * 2)
                drawArc(
                    color = ringColor.copy(alpha = 0.25f),
                    startAngle = 80f,
                    sweepAngle = 60f,
                    useCenter = false,
                    topLeft = Offset(outerInset, outerInset),
                    size = outerSize,
                    style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = ringColor.copy(alpha = 0.25f),
                    startAngle = 260f,
                    sweepAngle = 60f,
                    useCenter = false,
                    topLeft = Offset(outerInset, outerInset),
                    size = outerSize,
                    style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        // Bundled high-resolution orbital core sphere artwork
        LocalAssetImage(
            drawableRes = R.drawable.img_core_orb_1798642831098,
            contentDescription = stringResource(R.string.cd_core_orb),
            modifier = Modifier
                .size(size * 0.78f)
                .clip(CircleShape)
                .border(1.5.dp, ringColor.copy(alpha = 0.5f), CircleShape)
                .alpha(0.95f),
            contentScale = ContentScale.Crop
        )

        // Subtle center action badge
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(VoidObsidian.copy(alpha = 0.68f))
                .border(1.dp, ringColor.copy(alpha = 0.7f), CircleShape)
                .padding(8.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (coreState == CoreState.Listening || coreState == CoreState.Speaking) {
                    Icons.Rounded.GraphicEq
                } else {
                    Icons.Rounded.Mic
                },
                contentDescription = null,
                tint = ringColor,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
