package app.frame.video.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.text.HtmlCompat
import app.frame.video.ui.theme.frameColors
import coil.compose.AsyncImage
import java.io.File

/** Header used on Home, Subscriptions and Library. */
@Composable
fun FrameTopBar(actions: @Composable RowScope.() -> Unit) {
    val c = frameColors
    Row(
        Modifier.fillMaxWidth().background(c.bg).statusBarsPadding().height(72.dp)
            .padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "frame",
                color = c.fg,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.8).sp
            )
            Text(
                "tube",
                color = Color(0xFFFF5C7A),
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.8).sp
            )
        }
        actions()
    }
}

@Composable
fun FrameTopBarButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(44.dp)) {
        Icon(icon, contentDescription = description, tint = frameColors.fg, modifier = Modifier.size(24.dp))
    }
}

/** Accent app bar used on list and settings screens. */
@Composable
fun AccentHeader(
    title: String,
    onBack: () -> Unit,
    action: (@Composable () -> Unit)? = null
) {
    val c = frameColors
    Row(
        Modifier.fillMaxWidth().background(c.accent).statusBarsPadding().height(72.dp)
            .padding(start = 4.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
            Icon(
                Icons.Default.ArrowBack,
                contentDescription = "Back",
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
        Text(
            title,
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(start = 4.dp)
        )
        action?.invoke()
    }
}

/** Rounded card with the refresh design's soft layered shadow. */
@Composable
fun FrameCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val c = frameColors
    val base = modifier
        .shadow(4.dp, shape, clip = false, ambientColor = Color.Black.copy(alpha = 0.10f), spotColor = Color.Black.copy(alpha = 0.08f))
        .clip(shape)
        .background(c.card)
    val clickable = if (onClick != null) base.clickable(onClickLabel = onClickLabel, onClick = onClick) else base
    Box(clickable, content = content)
}

@Composable
fun FrameButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    container: Color = frameColors.accent,
    contentColor: Color = Color.White
) {
    Box(
        modifier.defaultMinSize(minHeight = 44.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(if (enabled) container else container.copy(alpha = 0.4f))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = contentColor, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun FrameAvatar(
    imageUrl: String?,
    name: String,
    size: Dp,
    modifier: Modifier = Modifier,
    background: Color = frameColors.soft,
    textColor: Color = frameColors.accentText
) {
    val initial = name.trim().takeIf { it.isNotEmpty() }?.take(1)?.uppercase() ?: "?"
    Box(
        modifier.size(size).clip(CircleShape).background(background),
        contentAlignment = Alignment.Center
    ) {
        if (!imageUrl.isNullOrBlank()) {
            AsyncImage(
                model = if (imageUrl.startsWith("/")) File(imageUrl) else imageUrl,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                initial,
                color = textColor,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.38f).sp
            )
        }
    }
}

@Composable
fun FrameSectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier,
        color = frameColors.fg,
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold
    )
}

@Composable
fun FrameLinkRow(
    label: String,
    onClick: () -> Unit,
    showDivider: Boolean = true
) {
    val c = frameColors
    Box(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().height(52.dp).clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween
        ) {
            Text(label, color = c.fg, fontSize = 14.sp)
            Text("›", color = c.dim, fontSize = 20.sp)
        }
        if (showDivider) {
            Box(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 16.dp).height(1.dp)
                    .background(c.line)
            )
        }
    }
}

/** Neutral loading block sized to the content that will replace it. */
@Composable
fun FrameSkeleton(
    modifier: Modifier = Modifier,
    radius: Dp = 8.dp
) {
    Box(
        modifier.clip(RoundedCornerShape(radius)).background(frameColors.skeleton)
    )
}

/** Top and bottom readability scrims for controls and captions over media. */
@Composable
fun MediaScrim(modifier: Modifier = Modifier) {
    Box(
        modifier.background(
            Brush.verticalGradient(
                colorStops = arrayOf(
                    0f to Color.Black.copy(alpha = 0.65f),
                    0.14f to Color.Transparent,
                    0.60f to Color.Transparent,
                    1f to Color.Black.copy(alpha = 0.80f)
                )
            )
        )
    )
}

/** Decodes common HTML entities in titles returned by metadata providers. */
fun decodeHtmlEntities(value: String?): String {
    val text = value?.trim().orEmpty()
    if (text.isEmpty() || (!text.contains('&') && !text.contains('<'))) return text
    return HtmlCompat.fromHtml(text, HtmlCompat.FROM_HTML_MODE_LEGACY).toString().trim()
}

/** Turns provider or player failure details into readable copy without exposing error codes. */
fun playbackErrorMessage(raw: String?): String {
    val message = raw?.trim().orEmpty()
    val looksTechnical = message.isEmpty() ||
        message.contains("ERROR_CODE_", ignoreCase = true) ||
        message.contains("Exception", ignoreCase = true) ||
        message.contains("Source error", ignoreCase = true) ||
        message.contains("Response code", ignoreCase = true) ||
        message.contains("http", ignoreCase = true) && message.contains("code", ignoreCase = true)
    return when {
        message.contains("on this device", ignoreCase = true) -> message
        message.contains("connect", ignoreCase = true) ||
            message.contains("network", ignoreCase = true) ||
            message.contains("internet", ignoreCase = true) ||
            message.contains("offline", ignoreCase = true) ->
            "Check your internet connection and try again."
        message.contains("restricted", ignoreCase = true) ||
            message.contains("sign in", ignoreCase = true) ||
            message.contains("age", ignoreCase = true) ||
            message.contains("login", ignoreCase = true) ->
            "This video is restricted and can't be played here."
        message.contains("unavailable", ignoreCase = true) ||
            message.contains("not available", ignoreCase = true) ||
            message.contains("removed", ignoreCase = true) ||
            message.contains("private", ignoreCase = true) ->
            "This video isn't available right now."
        looksTechnical -> "Something went wrong while starting this video. Check your connection and try again."
        else -> message
    }
}

/** Pill-shaped action used on the watch page. */
@Composable
fun FrameActionPill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    leading: (@Composable () -> Unit)? = null
) {
    val c = frameColors
    Row(
        modifier.height(36.dp).clip(RoundedCornerShape(18.dp))
            .background(if (active) c.soft else c.card)
            .border(1.dp, if (active) c.accent.copy(alpha = 0.35f) else c.line, RoundedCornerShape(18.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)
    ) {
        leading?.invoke()
        Text(text, color = if (active) c.accentText else c.fg, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}
