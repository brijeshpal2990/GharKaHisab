package com.gharkahisab.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.HomeRepairService
import androidx.compose.material.icons.rounded.Iron
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.gharkahisab.app.UndoBanner
import com.gharkahisab.app.data.db.DailyLogEntity
import com.gharkahisab.app.domain.model.LogStatus
import com.gharkahisab.app.export.ProofPhotoStore
import com.gharkahisab.app.i18n.HisabStrings
import com.gharkahisab.app.i18n.Strings
import com.gharkahisab.app.motion.LocalMotionSettings
import com.gharkahisab.app.ui.theme.LocalMattePalette
import java.time.LocalDate

enum class HisabTab { TODAY, CALENDAR, REPORTS, SETTINGS }

/**
 * Architectural flat matte "G / Ledger Notch" vector mark matching ic_launcher_foreground.xml.
 */
@Composable
fun GharLogoMark(size: Dp = 44.dp, modifier: Modifier = Modifier) {
    val p = LocalMattePalette.current
    Canvas(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.26f))
            .background(Color(0xFFF3F0EA))
            .border(1.dp, p.border, RoundedCornerShape(size * 0.26f))
    ) {
        val s = this.size.minDimension
        // Outer ledger body
        drawRoundRect(
            color = Color(0xFF151412),
            topLeft = Offset(s * 0.20f, s * 0.34f),
            size = Size(s * 0.60f, s * 0.48f),
            cornerRadius = CornerRadius(s * 0.12f, s * 0.12f)
        )
        // Architectural terracotta roof fold
        val roof = Path().apply {
            moveTo(s * 0.14f, s * 0.40f)
            lineTo(s * 0.50f, s * 0.16f)
            lineTo(s * 0.86f, s * 0.40f)
            lineTo(s * 0.72f, s * 0.44f)
            lineTo(s * 0.50f, s * 0.28f)
            lineTo(s * 0.28f, s * 0.44f)
            close()
        }
        drawPath(roof, color = Color(0xFFC45C3E))
        // Two clean ledger bars
        drawRoundRect(
            color = Color(0xFFF3F0EA),
            topLeft = Offset(s * 0.32f, s * 0.49f),
            size = Size(s * 0.26f, s * 0.075f),
            cornerRadius = CornerRadius(s * 0.04f, s * 0.04f)
        )
        drawRoundRect(
            color = Color(0xFFF3F0EA),
            topLeft = Offset(s * 0.32f, s * 0.625f),
            size = Size(s * 0.18f, s * 0.075f),
            cornerRadius = CornerRadius(s * 0.04f, s * 0.04f)
        )
        // Settlement emerald dot & balance slate dot
        drawCircle(color = Color(0xFF1E784B), radius = s * 0.055f, center = Offset(s * 0.67f, s * 0.528f))
        drawCircle(color = Color(0xFF285C8B), radius = s * 0.055f, center = Offset(s * 0.67f, s * 0.663f))
    }
}

fun serviceIconFor(iconKey: String): ImageVector = when (iconKey.lowercase()) {
    "milk" -> Icons.Rounded.LocalDrink
    "maid" -> Icons.Rounded.Person
    "water" -> Icons.Rounded.WaterDrop
    "news" -> Icons.Rounded.Newspaper
    "tiffin" -> Icons.Rounded.Restaurant
    "iron" -> Icons.Rounded.Iron
    "driver" -> Icons.Rounded.DirectionsCar
    else -> Icons.Rounded.HomeRepairService
}

@Composable
fun ServiceGlyph(iconKey: String, size: Dp = 40.dp, tint: Color? = null, bg: Color? = null) {
    val p = LocalMattePalette.current
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(bg ?: p.elev)
            .border(1.dp, p.border, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = serviceIconFor(iconKey),
            contentDescription = iconKey,
            tint = tint ?: p.ink,
            modifier = Modifier.size(size * 0.52f)
        )
    }
}

/**
 * Tactile matte flat card with ZERO shadowElevation (smooth 60-120Hz scrolling!) and crisp 1dp hairline border.
 */
@Composable
fun MatteCard(
    modifier: Modifier = Modifier,
    containerColor: Color? = null,
    borderColor: Color? = null,
    cornerRadius: Dp = 20.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val p = LocalMattePalette.current
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clip(shape).clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = containerColor ?: p.card,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
        border = BorderStroke(1.dp, borderColor ?: p.border)
    ) {
        Column(modifier = Modifier.padding(14.dp), content = content)
    }
}

@Composable
fun MatteChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentSelected: Boolean = false
) {
    val p = LocalMattePalette.current
    val bg = when {
        selected && accentSelected -> p.brand
        selected -> p.accent
        else -> p.card
    }
    val fg = when {
        selected && accentSelected -> Color.White
        selected -> p.onAccent
        else -> p.muted
    }
    val brd = when {
        selected && accentSelected -> p.brand
        selected -> p.accent
        else -> p.border
    }
    Box(
        modifier = modifier
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .border(1.dp, brd, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text = label, color = fg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
fun StatusPill(
    label: String,
    fg: Color,
    bg: Color,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(12.dp))
        }
        Text(text = label, color = fg, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

/**
 * Brand-new inverted floating matte capsule dock + detached terracotta "+" orb.
 */
@Composable
fun FloatingCapsuleDock(
    activeTab: HisabTab,
    strings: HisabStrings,
    onSelectTab: (HisabTab) -> Unit,
    onQuickAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalMattePalette.current
    val motion = LocalMotionSettings.current

    val items = listOf(
        Triple(HisabTab.TODAY, strings.tabToday, Icons.Rounded.Today),
        Triple(HisabTab.CALENDAR, strings.tabDates, Icons.Rounded.CalendarMonth),
        Triple(HisabTab.REPORTS, strings.tabHisab, Icons.AutoMirrored.Rounded.ReceiptLong),
        Triple(HisabTab.SETTINGS, strings.tabMore, Icons.Rounded.Tune)
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .height(60.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(p.dock)
                .border(1.dp, if (p.isDark) Color(0xFFDCD7CE) else Color(0xFF2E2D29), RoundedCornerShape(999.dp))
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            items.forEach { (tab, label, icon) ->
                val selected = activeTab == tab
                val scale by animateFloatAsState(
                    targetValue = if (selected) 1.0f else 0.96f,
                    animationSpec = motion.quickSpring(),
                    label = "dockScale"
                )
                Box(
                    modifier = Modifier
                        .weight(if (selected) 1.35f else 0.9f)
                        .height(48.dp)
                        .graphicsLayer { scaleX = scale; scaleY = scale }
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (selected) p.dockActive else Color.Transparent)
                        .clickable { onSelectTab(tab) },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 8.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = if (selected) p.dockActiveInk else p.dockMuted,
                            modifier = Modifier.size(19.dp)
                        )
                        if (selected) {
                            Text(
                                text = label,
                                color = p.dockActiveInk,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Detached terracotta "+" orb
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(CircleShape)
                .background(p.brand)
                .border(1.dp, Color(0x33FFFFFF), CircleShape)
                .clickable(onClick = onQuickAdd),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Add, contentDescription = strings.quickAction, tint = Color.White, modifier = Modifier.size(28.dp))
        }
    }
}

/**
 * Clean matte semicircular budget gauge arc inside Today hero card.
 */
@Composable
fun BudgetArcGauge(
    progress: Float,
    modifier: Modifier = Modifier
) {
    val p = LocalMattePalette.current
    val clamped = progress.coerceIn(0f, 1.25f)
    val animated by animateFloatAsState(
        targetValue = clamped.coerceAtMost(1f),
        animationSpec = tween(420),
        label = "arc"
    )
    val strokeColor = when {
        clamped >= 1f -> p.err
        clamped >= 0.85f -> p.warn
        else -> p.brand
    }
    Box(modifier = modifier.size(width = 88.dp, height = 56.dp), contentAlignment = Alignment.BottomCenter) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 9.dp.toPx()
            val d = size.width - stroke
            val topLeft = Offset(stroke / 2f, stroke / 2f)
            val arcSize = Size(d, d)
            drawArc(
                color = p.border,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = strokeColor,
                startAngle = 180f,
                sweepAngle = 180f * animated,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Text(
            text = "${(progress * 100).toInt()}%",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = strokeColor,
            modifier = Modifier.padding(bottom = 4.dp)
        )
    }
}

/**
 * 7-day dot strip for each Today service card (Mon-Sun style last 7 days).
 */
@Composable
fun WeekDotStrip(
    serviceId: String,
    todayIso: String,
    logs: List<DailyLogEntity>
) {
    val p = LocalMattePalette.current
    val today = remember(todayIso) { LocalDate.parse(todayIso) }
    val statusByDate = remember(serviceId, logs) {
        logs.filter { it.serviceId == serviceId }.associateBy { it.logDate }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        for (offset in 6 downTo 0) {
            val date = today.minusDays(offset.toLong())
            val log = statusByDate[date.toString()]
            val dotColor = when (log?.status) {
                LogStatus.DELIVERED.name -> p.ok
                LogStatus.MISSED.name -> p.err
                LogStatus.HOLIDAY.name -> p.warn
                LogStatus.SKIPPED.name -> p.soft
                else -> p.border
            }
            Box(
                modifier = Modifier
                    .size(if (offset == 0) 9.dp else 7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
                    .then(
                        if (offset == 0) Modifier.border(1.5.dp, p.ink, CircleShape) else Modifier
                    )
            )
        }
    }
}

/**
 * Global modal blur wrapper — strictly OFF by default on Standard/Low devices (0.dp static!).
 * When enabled (Flagship auto or user-approved override), subtly blurs background behind open sheets/modals.
 */
fun Modifier.globalModalBlur(active: Boolean, radius: Dp): Modifier =
    if (active && radius > 0.dp) this.blur(radius) else this

@Composable
fun UndoToastHost(
    banner: UndoBanner?,
    undoLabel: String,
    onUndo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalMattePalette.current
    AnimatedVisibility(
        visible = banner != null,
        enter = slideInVertically { it / 2 } + fadeIn(tween(180)),
        exit = slideOutVertically { it / 2 } + fadeOut(tween(160)),
        modifier = modifier
    ) {
        banner?.let { item ->
            val progress = remember(item.id) { Animatable(1f) }
            LaunchedEffect(item.id) {
                progress.snapTo(1f)
                progress.animateTo(0f, tween(4000))
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF171614))
                    .border(1.dp, Color(0xFF2E2D29), RoundedCornerShape(16.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = item.message,
                        color = Color(0xFFF5F2EC),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (item.undoAction != null) {
                        Spacer(Modifier.width(12.dp))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onUndo)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = undoLabel, tint = Color(0xFFDF7A5B), modifier = Modifier.size(15.dp))
                            Text(text = undoLabel.uppercase(), color = Color(0xFFDF7A5B), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.value.coerceIn(0f, 1f))
                        .height(3.dp)
                        .background(Color(0xFFDF7A5B))
                )
            }
        }
    }
}

@Composable
fun BlurWarningModal(
    strings: HisabStrings,
    onCancel: () -> Unit,
    onConfirm: () -> Unit
) {
    val p = LocalMattePalette.current
    Dialog(onDismissRequest = onCancel) {
        MatteCard(cornerRadius = 24.dp, containerColor = p.card) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier.size(40.dp).clip(CircleShape).background(p.warnBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = p.warn, modifier = Modifier.size(22.dp))
                }
                Text(strings.warningTitle, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = p.ink)
            }
            Spacer(Modifier.height(10.dp))
            Text(strings.warningBody, fontSize = 13.sp, color = p.muted, lineHeight = 19.sp)
            Spacer(Modifier.height(18.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, p.border)
                ) {
                    Text(strings.cancel, color = p.ink, fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = onConfirm,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = p.brand, contentColor = Color.White)
                ) {
                    Text(strings.enableAnyway, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun MoreLanguagesDialog(
    selectedCode: String,
    strings: HisabStrings,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalMattePalette.current
    Dialog(onDismissRequest = onDismiss) {
        MatteCard(cornerRadius = 24.dp, containerColor = p.card) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.moreLanguages, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = p.ink)
                Box(
                    modifier = Modifier.size(36.dp).clip(CircleShape).clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = strings.close, tint = p.muted)
                }
            }
            Spacer(Modifier.height(8.dp))
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(Strings.supportedLanguages, key = { it.code }) { lang ->
                    val active = lang.code == selectedCode
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (active) p.brandBg else p.elev)
                            .border(1.dp, if (active) p.brand else p.border, RoundedCornerShape(14.dp))
                            .clickable {
                                onSelect(lang.code)
                                onDismiss()
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(lang.nativeName, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = p.ink)
                            Text(lang.englishName, fontSize = 11.sp, color = p.muted)
                        }
                        if (active) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = p.brand, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProofPhotoViewerDialog(
    photoPath: String,
    title: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val p = LocalMattePalette.current
    val bitmap = remember(photoPath) { ProofPhotoStore.loadBitmap(context, photoPath, 1600) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    Dialog(onDismissRequest = onDismiss) {
        MatteCard(cornerRadius = 22.dp, containerColor = p.card) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = p.ink)
                Box(
                    modifier = Modifier.size(36.dp).clip(CircleShape).clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = p.muted)
                }
            }
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(p.elev)
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (scale * zoom).coerceIn(1f, 3.5f)
                            scale = newScale
                            if (newScale > 1f) {
                                offsetX += pan.x
                                offsetY += pan.y
                            } else {
                                offsetX = 0f; offsetY = 0f
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = title,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offsetX
                                translationY = offsetY
                            }
                    )
                } else {
                    Text("Proof photo not found on device", fontSize = 12.sp, color = p.muted)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("Pinch to zoom · Stored offline on device", fontSize = 11.sp, color = p.muted)
        }
    }
}

@Composable
fun AnimatedSheetSpacer(height: Dp = 88.dp) {
    val h by animateDpAsState(targetValue = height, animationSpec = tween(200), label = "sp")
    Spacer(Modifier.height(h))
}
