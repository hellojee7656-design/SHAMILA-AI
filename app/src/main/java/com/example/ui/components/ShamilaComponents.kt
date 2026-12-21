package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.PendingAction
import com.example.model.VoiceStatus
import com.example.ui.theme.CosmicOutline
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.DeepAmethyst
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.NeonAmethyst
import com.example.ui.theme.PlasmaCyan
import com.example.ui.theme.RoseSpark
import com.example.ui.theme.VoidBlack
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun CosmicBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(VoidBlack)
            .drawBehind {
                // Soft upper violet nebula
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ElectricViolet.copy(alpha = 0.22f),
                            DeepAmethyst.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.16f),
                        radius = size.width * 0.9f
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.16f),
                    radius = size.width * 0.9f
                )
                // Subtle lower cyan-rose accent glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            RoseSpark.copy(alpha = 0.09f),
                            PlasmaCyan.copy(alpha = 0.05f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.85f, size.height * 0.85f),
                        radius = size.width * 0.7f
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.85f),
                    radius = size.width * 0.7f
                )
            }
    ) {
        content()
    }
}

@Composable
fun ShamilaTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("top_bar_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
        } else {
            Spacer(modifier = Modifier.width(4.dp))
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            actions()
        }
    }
}

@Composable
fun StatusPill(
    label: String,
    dotColor: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(999.dp)
    Surface(
        modifier = modifier
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            ),
        shape = shape,
        color = DeepObsidian.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ShamilaAnimatedAvatar(
    voiceStatus: VoiceStatus,
    rmsLevel: Float,
    modifier: Modifier = Modifier,
    size: Dp = 188.dp
) {
    val infinite = rememberInfiniteTransition(label = "shamila_avatar_anim")
    val slowRotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing)
        ),
        label = "outer_orbit"
    )
    val counterRotation by infinite.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8000, easing = LinearEasing)
        ),
        label = "inner_orbit"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val ringPrimary = when (voiceStatus) {
        VoiceStatus.LISTENING -> PlasmaCyan
        VoiceStatus.SPEAKING -> RoseSpark
        VoiceStatus.PROCESSING -> NeonAmethyst
        VoiceStatus.MUTED -> Color(0xFF64748B)
        VoiceStatus.ERROR -> CrimsonAlert
        VoiceStatus.IDLE -> ElectricViolet
    }

    val ringSecondary = when (voiceStatus) {
        VoiceStatus.LISTENING -> ElectricViolet
        VoiceStatus.SPEAKING -> PlasmaCyan
        VoiceStatus.PROCESSING -> RoseSpark
        else -> RoseSpark.copy(alpha = 0.7f)
    }

    val dynamicBoost = if (voiceStatus == VoiceStatus.LISTENING) 1f + (rmsLevel * 0.14f) else pulse

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = this.size.minDimension / 2f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)

            // Outer ambient halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ringPrimary.copy(alpha = if (voiceStatus == VoiceStatus.LISTENING || voiceStatus == VoiceStatus.SPEAKING) 0.48f else 0.28f),
                        ringSecondary.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius * dynamicBoost
                ),
                radius = radius * dynamicBoost,
                center = center
            )

            // Rotating orbital arcs
            rotate(degrees = slowRotation, pivot = center) {
                val strokeWidth = 2.5.dp.toPx()
                val arcInset = 10.dp.toPx()
                val arcSize = Size(this.size.width - arcInset * 2, this.size.height - arcInset * 2)
                drawArc(
                    color = ringPrimary.copy(alpha = 0.85f),
                    startAngle = 15f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(arcInset, arcInset),
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
                drawArc(
                    color = ringSecondary.copy(alpha = 0.75f),
                    startAngle = 195f,
                    sweepAngle = 95f,
                    useCenter = false,
                    topLeft = Offset(arcInset, arcInset),
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }

            rotate(degrees = counterRotation, pivot = center) {
                val strokeWidth = 1.6.dp.toPx()
                val arcInset = 20.dp.toPx()
                val arcSize = Size(this.size.width - arcInset * 2, this.size.height - arcInset * 2)
                drawArc(
                    color = Color.White.copy(alpha = 0.28f),
                    startAngle = 70f,
                    sweepAngle = 60f,
                    useCenter = false,
                    topLeft = Offset(arcInset, arcInset),
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
                drawArc(
                    color = ringPrimary.copy(alpha = 0.55f),
                    startAngle = 250f,
                    sweepAngle = 75f,
                    useCenter = false,
                    topLeft = Offset(arcInset, arcInset),
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }
        }

        // Core avatar portrait
        val coreSize = size - 52.dp
        Box(
            modifier = Modifier
                .size(coreSize)
                .scale(if (voiceStatus == VoiceStatus.LISTENING || voiceStatus == VoiceStatus.SPEAKING) 1f + (rmsLevel * 0.05f) else 1f)
                .clip(CircleShape)
                .border(
                    width = 2.dp,
                    brush = Brush.sweepGradient(listOf(ringPrimary, ringSecondary, ringPrimary)),
                    shape = CircleShape
                )
                .background(VoidBlack)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_shamila_avatar_1797848393462),
                contentDescription = "SHAMILA AI Avatar",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun VoiceWaveformVisualizer(
    voiceStatus: VoiceStatus,
    rmsLevel: Float,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "wave_anim")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing)
        ),
        label = "wave_phase"
    )

    val barColorStart = when (voiceStatus) {
        VoiceStatus.LISTENING -> PlasmaCyan
        VoiceStatus.SPEAKING -> RoseSpark
        VoiceStatus.PROCESSING -> NeonAmethyst
        VoiceStatus.MUTED -> Color(0xFF475569)
        VoiceStatus.ERROR -> CrimsonAlert
        VoiceStatus.IDLE -> ElectricViolet.copy(alpha = 0.65f)
    }
    val barColorEnd = when (voiceStatus) {
        VoiceStatus.LISTENING -> ElectricViolet
        VoiceStatus.SPEAKING -> ElectricViolet
        VoiceStatus.PROCESSING -> PlasmaCyan
        else -> RoseSpark.copy(alpha = 0.55f)
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
    ) {
        val barCount = 24
        val gap = 5.dp.toPx()
        val totalGap = gap * (barCount - 1)
        val barWidth = ((size.width - totalGap) / barCount).coerceAtLeast(3.dp.toPx())
        val maxH = size.height
        val minH = 4.dp.toPx()

        for (i in 0 until barCount) {
            val centerFactor = 1f - kotlin.math.abs((i - (barCount - 1) / 2f) / ((barCount - 1) / 2f))
            val wave = ((sin(phase + i * 0.55f) + 1f) / 2f)
            val amplitude = when (voiceStatus) {
                VoiceStatus.LISTENING -> (0.25f + rmsLevel * 0.75f) * (0.35f + 0.65f * wave) * (0.4f + 0.6f * centerFactor)
                VoiceStatus.SPEAKING -> (0.35f + 0.6f * wave) * (0.45f + 0.55f * centerFactor)
                VoiceStatus.PROCESSING -> (0.18f + 0.42f * wave) * (0.5f + 0.5f * centerFactor)
                VoiceStatus.IDLE -> (0.10f + 0.14f * wave) * (0.4f + 0.6f * centerFactor)
                else -> 0.08f
            }
            val barHeight = (minH + amplitude * (maxH - minH)).coerceIn(minH, maxH)
            val x = i * (barWidth + gap)
            val y = (maxH - barHeight) / 2f

            drawRoundRect(
                brush = Brush.verticalGradient(listOf(barColorStart, barColorEnd)),
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
fun GlowingMicButton(
    voiceStatus: VoiceStatus,
    isMuted: Boolean,
    pushToTalkMode: Boolean,
    onTap: () -> Unit,
    onPressStart: () -> Unit,
    onPressEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isListening = voiceStatus == VoiceStatus.LISTENING
    val infinite = rememberInfiniteTransition(label = "mic_glow")
    val glowScale by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 950, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_scale"
    )

    val buttonBrush = when {
        isMuted -> Brush.linearGradient(listOf(Color(0xFF334155), Color(0xFF1E293B)))
        isListening -> Brush.linearGradient(listOf(PlasmaCyan, ElectricViolet))
        voiceStatus == VoiceStatus.SPEAKING -> Brush.linearGradient(listOf(RoseSpark, ElectricViolet))
        else -> Brush.linearGradient(listOf(ElectricViolet, Color(0xFF7E22CE)))
    }

    Box(
        modifier = modifier.size(84.dp),
        contentAlignment = Alignment.Center
    ) {
        if (isListening || voiceStatus == VoiceStatus.SPEAKING) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .scale(glowScale)
                    .clip(CircleShape)
                    .background(
                        (if (isListening) PlasmaCyan else RoseSpark).copy(alpha = 0.25f)
                    )
            )
        }

        Box(
            modifier = Modifier
                .size(66.dp)
                .clip(CircleShape)
                .background(buttonBrush)
                .border(1.5.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                .then(
                    if (pushToTalkMode) {
                        Modifier.pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    onPressStart()
                                    tryAwaitRelease()
                                    onPressEnd()
                                }
                            )
                        }
                    } else {
                        Modifier.clickable(onClick = onTap)
                    }
                )
                .testTag("main_mic_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = when {
                    isMuted -> Icons.Rounded.MicOff
                    isListening -> Icons.Rounded.GraphicEq
                    voiceStatus == VoiceStatus.SPEAKING -> Icons.Rounded.Stop
                    else -> Icons.Rounded.Mic
                },
                contentDescription = if (isListening) "Stop listening" else "Start voice conversation",
                tint = Color.White,
                modifier = Modifier.size(30.dp)
            )
        }
    }
}

@Composable
fun MasterStopButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag("master_stop_button"),
        shape = RoundedCornerShape(999.dp),
        color = CrimsonContainer.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Stop,
                contentDescription = "Master Stop",
                tint = CrimsonAlert,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "STOP",
                style = MaterialTheme.typography.labelSmall,
                color = CrimsonAlert,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun ApprovalActionDialog(
    action: PendingAction,
    onApprove: () -> Unit,
    onCancel: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCancel,
        containerColor = DeepObsidian,
        titleContentColor = MaterialTheme.colorScheme.onBackground,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Security,
                contentDescription = "User confirmation required",
                tint = ElectricViolet
            )
        },
        title = {
            Text(text = action.title, style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = action.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                when (action) {
                    is PendingAction.PrepareWhatsApp -> {
                        PreviewBox("Message Preview", action.message)
                    }
                    is PendingAction.PrepareSms -> {
                        PreviewBox("SMS Preview", action.message)
                    }
                    is PendingAction.DialNumber -> {
                        PreviewBox("Number", "${action.contactName} — ${action.phoneNumber}")
                    }
                    is PendingAction.AccessibilityGlobalAction -> {
                        PreviewBox("Approved System Action", action.action.replace("_", " ").uppercase())
                    }
                    else -> Unit
                }
                Text(
                    text = "Nothing is sent or executed without your explicit approval.",
                    style = MaterialTheme.typography.labelMedium,
                    color = EmeraldPulse
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onApprove,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                modifier = Modifier.testTag("approval_confirm_button")
            ) {
                Text("Approve & Open")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onCancel,
                border = BorderStroke(1.dp, CosmicOutline),
                modifier = Modifier.testTag("approval_cancel_button")
            ) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun PreviewBox(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF171026),
        border = BorderStroke(1.dp, CosmicOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = NeonAmethyst
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value.ifBlank { "(No text)" },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
    }
}
