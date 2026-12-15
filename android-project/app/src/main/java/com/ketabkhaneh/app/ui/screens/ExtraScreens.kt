package com.ketabkhaneh.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ketabkhaneh.app.core.JalaliCalendar
import com.ketabkhaneh.app.core.PersianDigits
import com.ketabkhaneh.app.database.*
import com.ketabkhaneh.app.designsystem.*
import com.ketabkhaneh.app.settings.AppPreferences

@Composable
fun BookDetailScreen(
    book: BookEntity?,
    sessions: List<ReadingSessionEntity>,
    prefs: AppPreferences,
    onUpdateStatus: (BookEntity, ReadingStatus) -> Unit,
    onDeleteBook: (BookEntity) -> Unit,
    onStartTimerForBook: (Long) -> Unit,
    onOpenPdfReader: (Long) -> Unit,
    onBack: () -> Unit
) {
    val c = LocalKetabkhanehColors.current
    var showDeleteConfirm by remember { mutableStateOf(false) }

    if (book == null) {
        Box(Modifier.fillMaxSize().background(c.background), contentAlignment = Alignment.Center) {
            Text("کتاب یافت نشد", color = c.primaryText)
        }
        return
    }

    val isPdf = book.format == BookFormat.PDF && !book.pdfFilePath.isNullOrBlank()
    val formattedPdfSize = remember(book.pdfFileSizeBytes, prefs.usePersianDigits) {
        if (book.pdfFileSizeBytes <= 0L) null
        else {
            val mb = book.pdfFileSizeBytes / (1024f * 1024f)
            if (mb >= 1f) "${PersianDigits.formatDecimal(mb, 1, prefs.usePersianDigits)} مگابایت"
            else "${PersianDigits.formatNumber((book.pdfFileSizeBytes / 1024L).coerceAtLeast(1L).toInt(), prefs.usePersianDigits)} کیلوبایت"
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) { Icon(Icons.Outlined.ArrowForward, contentDescription = "بازگشت", tint = c.primaryText) }
                Text("جزئیات کتاب", style = MaterialTheme.typography.titleLarge, color = c.primaryText)
                IconButton(onClick = { showDeleteConfirm = true }) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف کتاب", tint = c.danger)
                }
            }
        }

        item {
            EditorialCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BookCoverView(book.coverPath, book.title, width = 96.dp, height = 140.dp)
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(book.title, style = MaterialTheme.typography.titleLarge, color = c.primaryText)
                        if (book.author.isNotBlank()) {
                            Text(book.author, style = MaterialTheme.typography.bodyMedium, color = c.secondaryText)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "${book.format.labelFa} · ${book.status.labelFa}",
                            style = MaterialTheme.typography.labelMedium,
                            color = c.primaryGold
                        )
                        if (isPdf && !book.pdfOriginalFileName.isNullOrBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = listOfNotNull(book.pdfOriginalFileName, formattedPdfSize).joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = c.secondaryText
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { book.progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = c.primaryGold,
                            trackColor = c.elevatedSurface
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "صفحه ${PersianDigits.formatNumber(book.currentPage, prefs.usePersianDigits)} از ${PersianDigits.formatNumber(book.totalPages, prefs.usePersianDigits)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = c.secondaryText
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                if (isPdf) {
                    Button(
                        onClick = { onOpenPdfReader(book.id) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = c.primaryGold, contentColor = c.background)
                    ) {
                        Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("مطالعه آفلاین PDF", fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onStartTimerForBook(book.id) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isPdf) c.elevatedSurface else c.primaryGold,
                            contentColor = if (isPdf) c.primaryText else c.background
                        )
                    ) {
                        Text(
                            text = "ادامه مطالعه با تایمر",
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            val next = if (book.status == ReadingStatus.COMPLETED) ReadingStatus.CURRENTLY_READING else ReadingStatus.COMPLETED
                            onUpdateStatus(book, next)
                        }
                    ) {
                        Text(
                            text = if (book.status == ReadingStatus.COMPLETED) "مطالعه مجدد" else "تکمیل کتاب",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        item {
            Text("تاریخچه جلسات این کتاب", style = MaterialTheme.typography.titleMedium, color = c.primaryText)
        }

        if (sessions.isEmpty()) {
            item {
                EditorialCard {
                    Text("هنوز جلسه‌ای برای این کتاب ثبت نشده است.", color = c.secondaryText)
                }
            }
        } else {
            items(sessions, key = { it.id }) { session ->
                EditorialCard {
                    Text(
                        text = "${PersianDigits.formatNumber(session.pagesRead, prefs.usePersianDigits)} صفحه · ${PersianDigits.formatDuration(session.durationMinutes, prefs.usePersianDigits)}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = c.primaryText
                    )
                    Text(
                        text = JalaliCalendar.fromEpochMillis(session.startedAt).formatFull(prefs.usePersianDigits),
                        style = MaterialTheme.typography.labelMedium,
                        color = c.secondaryText
                    )
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = c.surface,
            titleContentColor = c.primaryText,
            textContentColor = c.secondaryText,
            tonalElevation = 0.dp,
            title = { Text("حذف کتاب از کتابخانه", color = c.primaryText) },
            text = {
                Text(
                    text = if (isPdf) {
                        "آیا از حذف کتاب «${book.title}» مطمئن هستید؟ تنها نسخه داخلی ذخیره‌شده در برنامه حذف می‌شود و فایل اصلی در حافظه دستگاه شما دست‌نخورده باقی می‌ماند."
                    } else {
                        "آیا از حذف کتاب «${book.title}» از کتابخانه مطمئن هستید؟"
                    },
                    color = c.secondaryText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteBook(book)
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = c.danger, contentColor = c.background)
                ) {
                    Text("حذف کتاب")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("انصراف", color = c.secondaryText)
                }
            }
        )
    }
}

@Composable
fun ReadingRoomScreen(
    prefs: AppPreferences,
    environmentTimePhase: EnvironmentTimePhase,
    effectiveReducedMotion: Boolean = prefs.reducedMotion,
    sleepTimerMinutes: Int,
    sleepTimerRemainingSeconds: Long,
    onSelectWorld: (ReadingWorld?) -> Unit,
    onSelectAnimationIntensity: (AnimationIntensity) -> Unit,
    onToggleParticles: (Boolean) -> Unit,
    onToggleLightingEffects: (Boolean) -> Unit,
    onRainIntensityChange: (Float) -> Unit,
    onToggleRainLightning: (Boolean) -> Unit,
    onTriggerPageTurn: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onToggleMute: () -> Unit,
    onMasterVolumeChange: (Float) -> Unit,
    onToggleSoundChannel: (AmbientSoundId, Boolean) -> Unit,
    onSoundVolumeChange: (AmbientSoundId, Float) -> Unit,
    onSelectSleepTimer: (Int) -> Unit,
    onBack: () -> Unit
) {
    val c = LocalKetabkhanehColors.current
    val activeWorldConfig = LocalReadingWorldConfig.current
    val activeWorld = prefs.activeReadingWorld
    var showAllSoundChannels by remember { mutableStateOf(false) }
    var personalizationExpanded by remember { mutableStateOf(true) }

    val worldPrimaryIds = remember(prefs.soundscapeWorld) {
        activeWorldConfig.defaultSoundscape.map { it.soundId }
    }
    val extraSoundIds = remember(prefs.soundscapeWorld) {
        AmbientSoundId.entries.filterNot { it in worldPrimaryIds }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Outlined.ArrowForward, contentDescription = "بازگشت", tint = c.primaryText)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "دنیاهای مطالعه و فضای صوتی",
                            style = MaterialTheme.typography.titleLarge,
                            color = c.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "چهار فضای زنده با نورپردازی، صدا و هویت اختصاصی",
                            style = MaterialTheme.typography.labelMedium,
                            color = c.secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // B. Current Active Environment Showcase Card with smooth Crossfade & Atmosphere Overlay
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = c.surface,
                border = BorderStroke(1.5.dp, c.primaryGold.copy(alpha = 0.6f))
            ) {
                Column {
                    val env = activeWorldConfig.envColors
                    val showcaseTitle = activeWorld?.titleFa ?: "ظاهر عادی برنامه"
                    val showcaseSubtitle = activeWorld?.subtitleFa
                        ?: "برای ورود به فضای اختصاصی با ظاهر ثابت، نورپردازی و صدای محیطی، یکی از چهار دنیای مطالعه را انتخاب کنید."
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .heightIn(min = 156.dp, max = 210.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onTriggerPageTurn
                            )
                    ) {
                        Crossfade(
                            targetState = activeWorldConfig.heroDrawableRes,
                            animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
                            label = "showcase_hero_crossfade"
                        ) { heroRes ->
                            Image(
                                painter = painterResource(id = heroRes),
                                contentDescription = showcaseTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Transparent,
                                            env.background.copy(alpha = 0.36f),
                                            env.background.copy(alpha = 0.90f)
                                        )
                                    )
                                )
                        )
                        HeroAtmosphereOverlay(
                            animationIntensity = prefs.animationIntensity,
                            particlesEnabled = prefs.particlesEnabled,
                            lightingEffectsEnabled = prefs.lightingEffectsEnabled,
                            rainIntensity = prefs.rainIntensity,
                            reducedMotion = effectiveReducedMotion
                        )
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(12.dp),
                            shape = RoundedCornerShape(10.dp),
                            color = env.primaryGold
                        ) {
                            Text(
                                text = if (activeWorld != null) {
                                    "فضای فعال · ${activeWorldConfig.effectiveTimeLabelFa}"
                                } else {
                                    activeWorldConfig.effectiveTimeLabelFa
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = env.background,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(14.dp)
                        ) {
                            Text(
                                text = showcaseTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = env.primaryText
                            )
                            Text(
                                text = showcaseSubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = env.secondaryText,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (activeWorld != null) {
                        Text(
                            text = "این محیط دارای ظاهر اختصاصی و ثابت است.",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.primaryGold,
                            modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 10.dp)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onTogglePlayPause,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (prefs.ambientAudioPlaying) c.elevatedSurface else c.primaryGold,
                                contentColor = if (prefs.ambientAudioPlaying) c.primaryGold else c.background
                            )
                        ) {
                            Icon(
                                imageVector = if (prefs.ambientAudioPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (prefs.ambientAudioPlaying) "توقف صدا" else "پخش فضای صوتی",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (activeWorld != null) {
                            OutlinedButton(
                                onClick = { onSelectWorld(null) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ExitToApp,
                                    contentDescription = null,
                                    tint = c.primaryGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "حالت عادی",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    val next = when (prefs.animationIntensity) {
                                        AnimationIntensity.OFF -> AnimationIntensity.SUBTLE
                                        AnimationIntensity.SUBTLE -> AnimationIntensity.FULL
                                        AnimationIntensity.FULL -> AnimationIntensity.OFF
                                    }
                                    onSelectAnimationIntensity(next)
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (prefs.animationIntensity == AnimationIntensity.OFF) {
                                        Icons.Outlined.MotionPhotosOff
                                    } else {
                                        Icons.Outlined.AutoAwesome
                                    },
                                    contentDescription = null,
                                    tint = c.primaryGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "جلوه: ${prefs.animationIntensity.labelFa}",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // A. Environment Selection (4 Fixed-Theme Preview Cards)
        item {
            Text("انتخاب دنیای مطالعه", style = MaterialTheme.typography.titleMedium, color = c.primaryText)
            Spacer(Modifier.height(10.dp))
            val worlds = ReadingWorld.entries
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                worlds.chunked(2).forEach { rowWorlds ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowWorlds.forEach { world ->
                            val previewCfg = ReadingWorldCatalog.resolveWorldPreview(world, environmentTimePhase)
                            val previewEnv = previewCfg.envColors
                            val isSelected = activeWorld == world
                            val interactionSource = remember { MutableInteractionSource() }
                            val isPressed by interactionSource.collectIsPressedAsState()
                            val cardScale by animateFloatAsState(
                                targetValue = when {
                                    isPressed -> 0.965f
                                    isSelected -> 1.0f
                                    else -> 0.99f
                                },
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                label = "world_card_scale"
                            )
                            val borderWidth by animateDpAsState(
                                targetValue = if (isSelected) 2.dp else 1.dp,
                                animationSpec = tween(280),
                                label = "world_card_border_w"
                            )
                            val borderColor by animateColorAsState(
                                targetValue = if (isSelected) previewEnv.primaryGold else previewEnv.hairlineBorder,
                                animationSpec = tween(280),
                                label = "world_card_border_c"
                            )

                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .scale(cardScale)
                                    .clickable(
                                        interactionSource = interactionSource,
                                        indication = LocalIndication.current,
                                        onClick = { onSelectWorld(world) }
                                    ),
                                shape = RoundedCornerShape(16.dp),
                                color = previewEnv.surface,
                                border = BorderStroke(width = borderWidth, color = borderColor)
                            ) {
                                Column {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(84.dp)
                                    ) {
                                        Image(
                                            painter = painterResource(id = previewCfg.heroDrawableRes),
                                            contentDescription = world.titleFa,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    Brush.verticalGradient(
                                                        listOf(Color.Transparent, previewEnv.surface.copy(alpha = 0.88f))
                                                    )
                                                )
                                        )
                                        androidx.compose.animation.AnimatedVisibility(
                                            visible = isSelected,
                                            enter = fadeIn(tween(220)) + androidx.compose.animation.scaleIn(tween(220)),
                                            exit = fadeOut(tween(160)),
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.CheckCircle,
                                                contentDescription = "انتخاب‌شده",
                                                tint = previewEnv.primaryGold,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                        Text(
                                            text = world.titleFa,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = previewEnv.primaryText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            listOf(
                                                previewEnv.background,
                                                previewEnv.primaryGold,
                                                previewCfg.ambientGlowColor
                                            ).forEach { swatch ->
                                                Box(
                                                    modifier = Modifier
                                                        .size(11.dp)
                                                        .clip(CircleShape)
                                                        .background(swatch)
                                                        .border(0.6.dp, previewEnv.hairlineBorder, CircleShape)
                                                )
                                            }
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = world.badgeFa,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = previewEnv.secondaryText
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // E. Playback Controls (Play/Pause, Mute, Master Volume, Sleep Timer)
        item {
            EditorialCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("کنترل پخش و زمان‌سنج خواب", style = MaterialTheme.typography.titleMedium, color = c.primaryText)
                    if (sleepTimerRemainingSeconds > 0L) {
                        Text(
                            text = PersianDigits.formatTimerClock(sleepTimerRemainingSeconds, prefs.usePersianDigits),
                            style = MaterialTheme.typography.labelMedium,
                            color = c.primaryGold,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onTogglePlayPause,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (prefs.ambientAudioPlaying) c.elevatedSurface else c.primaryGold,
                            contentColor = if (prefs.ambientAudioPlaying) c.primaryGold else c.background
                        )
                    ) {
                        Icon(
                            if (prefs.ambientAudioPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (prefs.ambientAudioPlaying) "توقف پخش" else "شروع پخش")
                    }
                    OutlinedButton(
                        onClick = onToggleMute,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            if (prefs.ambientAudioMuted) Icons.Outlined.VolumeOff else Icons.Outlined.VolumeUp,
                            contentDescription = null,
                            tint = if (prefs.ambientAudioMuted) c.danger else c.primaryGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (prefs.ambientAudioMuted) "صدادار کردن" else "بی‌صدا")
                    }
                }
                Spacer(Modifier.height(10.dp))
                val displayedMasterPct by animateFloatAsState(
                    targetValue = prefs.ambientMasterVolume * 100f,
                    animationSpec = tween(120),
                    label = "master_pct"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("صدای اصلی", style = MaterialTheme.typography.bodyMedium, color = c.primaryText)
                    Text(
                        "${PersianDigits.formatNumber(displayedMasterPct.toInt(), prefs.usePersianDigits)}٪",
                        style = MaterialTheme.typography.labelMedium,
                        color = c.primaryGold
                    )
                }
                Slider(
                    value = prefs.ambientMasterVolume,
                    onValueChange = onMasterVolumeChange
                )
                Spacer(Modifier.height(6.dp))
                Text("زمان‌سنج خواب خودکار", style = MaterialTheme.typography.labelMedium, color = c.secondaryText)
                Spacer(Modifier.height(6.dp))
                val sleepOptions = listOf(0, 15, 30, 45, 60).map { mins ->
                    SegmentedFilterOption(
                        value = mins,
                        label = if (mins == 0) "خاموش" else "${PersianDigits.formatNumber(mins, prefs.usePersianDigits)} د",
                        accessibilityLabel = if (mins == 0) "زمان‌سنج خاموش" else "$mins دقیقه"
                    )
                }
                SegmentedFilterBar(
                    options = sleepOptions,
                    selected = sleepTimerMinutes,
                    onSelect = onSelectSleepTimer,
                    itemHeight = 36.dp
                )
            }
        }

        // C. Sound Mixer (Independent enable/disable + real volume slider per track with smooth expand)
        item {
            EditorialCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("میکسر صداهای محیطی آفلاین", style = MaterialTheme.typography.titleMedium, color = c.primaryText)
                        Text(
                            "تغییر نرم صدا هنگام جابه‌جایی فضا و اسلایدرها",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.secondaryText
                        )
                    }
                    TextButton(onClick = { showAllSoundChannels = !showAllSoundChannels }) {
                        Text(if (showAllSoundChannels) "صداهای این دنیا" else "همه ۸ صدا", color = c.primaryGold)
                    }
                }
                Spacer(Modifier.height(8.dp))
                worldPrimaryIds.forEachIndexed { idx, soundId ->
                    SoundChannelControlRow(
                        soundId = soundId,
                        enabled = prefs.soundChannelEnabled[soundId] ?: false,
                        volume = prefs.soundChannelVolume[soundId] ?: 0.25f,
                        usePersianDigits = prefs.usePersianDigits,
                        onToggle = { onToggleSoundChannel(soundId, it) },
                        onVolumeChange = { onSoundVolumeChange(soundId, it) },
                        showDivider = idx < worldPrimaryIds.lastIndex || (showAllSoundChannels && extraSoundIds.isNotEmpty())
                    )
                }
                AnimatedVisibility(
                    visible = showAllSoundChannels,
                    enter = expandVertically(tween(260)) + fadeIn(tween(220)),
                    exit = shrinkVertically(tween(220)) + fadeOut(tween(180))
                ) {
                    Column {
                        extraSoundIds.forEachIndexed { idx, soundId ->
                            SoundChannelControlRow(
                                soundId = soundId,
                                enabled = prefs.soundChannelEnabled[soundId] ?: false,
                                volume = prefs.soundChannelVolume[soundId] ?: 0.25f,
                                usePersianDigits = prefs.usePersianDigits,
                                onToggle = { onToggleSoundChannel(soundId, it) },
                                onVolumeChange = { onSoundVolumeChange(soundId, it) },
                                showDivider = idx < extraSoundIds.lastIndex
                            )
                        }
                    }
                }
            }
        }

        // D. Expandable Environment Personalization & Performance Settings
        item {
            EditorialCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { personalizationExpanded = !personalizationExpanded },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("شخصی‌سازی جزئیات و جلوه‌های محیط", style = MaterialTheme.typography.titleMedium, color = c.primaryText)
                        Text(
                            if (effectiveReducedMotion) "کاهش حرکت یا ذخیره باتری دستگاه فعال است"
                            else "شدت حرکت: ${prefs.animationIntensity.labelFa}",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.secondaryText
                        )
                    }
                    Icon(
                        imageVector = if (personalizationExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = null,
                        tint = c.primaryGold
                    )
                }

                AnimatedVisibility(
                    visible = personalizationExpanded,
                    enter = expandVertically(tween(260)) + fadeIn(tween(220)),
                    exit = shrinkVertically(tween(220)) + fadeOut(tween(180))
                ) {
                    Column(modifier = Modifier.padding(top = 12.dp)) {
                        Text("شدت انیمیشن‌های محیطی", style = MaterialTheme.typography.labelMedium, color = c.secondaryText)
                        Spacer(Modifier.height(6.dp))
                        val intensityOptions = AnimationIntensity.entries.map { level ->
                            SegmentedFilterOption(
                                value = level,
                                label = level.labelFa,
                                accessibilityLabel = "شدت انیمیشن ${level.labelFa}"
                            )
                        }
                        SegmentedFilterBar(
                            options = intensityOptions,
                            selected = prefs.animationIntensity,
                            onSelect = onSelectAnimationIntensity,
                            itemHeight = 36.dp
                        )

                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("نمایش ذرات و بارش محیطی", style = MaterialTheme.typography.bodyLarge, color = c.primaryText)
                                Text(
                                    "ذرات طلایی، قطرات باران و ستارگان آسمان",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.secondaryText
                                )
                            }
                            Switch(
                                checked = prefs.particlesEnabled,
                                onCheckedChange = onToggleParticles,
                                enabled = prefs.animationIntensity != AnimationIntensity.OFF && !effectiveReducedMotion
                            )
                        }

                        Spacer(Modifier.height(8.dp))
                        HorizontalDivider(color = c.hairlineBorder, thickness = 0.6.dp)
                        Spacer(Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("نورپردازی و هاله محیط", style = MaterialTheme.typography.bodyLarge, color = c.primaryText)
                                Text(
                                    "سوسوی شمع، نور چراغ مطالعه و درخشش سحابی",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.secondaryText
                                )
                            }
                            Switch(
                                checked = prefs.lightingEffectsEnabled,
                                onCheckedChange = onToggleLightingEffects
                            )
                        }

                        if (activeWorld == ReadingWorld.RAINY_READING_ROOM) {
                            Spacer(Modifier.height(10.dp))
                            HorizontalDivider(color = c.hairlineBorder, thickness = 0.6.dp)
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("شدت باران", style = MaterialTheme.typography.bodyMedium, color = c.primaryText)
                                Text(
                                    "${PersianDigits.formatNumber((prefs.rainIntensity * 100).toInt(), prefs.usePersianDigits)}٪",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = c.primaryGold
                                )
                            }
                            Slider(
                                value = prefs.rainIntensity,
                                onValueChange = onRainIntensityChange,
                                valueRange = 0.25f..1.0f
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("درخشش خفیف رعدوبرق دوردست", style = MaterialTheme.typography.bodyLarge, color = c.primaryText)
                                    Text(
                                        "به‌صورت پیش‌فرض غیرفعال و بسیار کم‌بسامد است",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.secondaryText
                                    )
                                }
                                Switch(
                                    checked = prefs.rainLightningEnabled,
                                    onCheckedChange = onToggleRainLightning,
                                    enabled = prefs.animationIntensity != AnimationIntensity.OFF && !effectiveReducedMotion
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun SoundChannelControlRow(
    soundId: AmbientSoundId,
    enabled: Boolean,
    volume: Float,
    usePersianDigits: Boolean,
    onToggle: (Boolean) -> Unit,
    onVolumeChange: (Float) -> Unit,
    showDivider: Boolean
) {
    val c = LocalKetabkhanehColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(soundId.titleFa, style = MaterialTheme.typography.bodyLarge, color = c.primaryText)
                Text(
                    "${soundId.descriptionFa} · ${PersianDigits.formatNumber((volume * 100).toInt(), usePersianDigits)}٪",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.secondaryText
                )
            }
            Switch(
                checked = enabled,
                onCheckedChange = onToggle
            )
        }
        Slider(
            value = volume,
            onValueChange = onVolumeChange,
            enabled = enabled
        )
        if (showDivider) {
            HorizontalDivider(color = c.hairlineBorder, thickness = 0.6.dp)
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
fun DiaryScreen(
    entries: List<ReadingDiaryEntity>,
    prefs: AppPreferences,
    onBack: () -> Unit
) {
    val c = LocalKetabkhanehColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Outlined.ArrowForward, contentDescription = "بازگشت", tint = c.primaryText) }
            Text("خاطرات و خط زمانی مطالعه", style = MaterialTheme.typography.titleLarge, color = c.primaryText)
        }
        Spacer(Modifier.height(16.dp))
        if (entries.isEmpty()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                LiteraryEmptyState(
                    icon = Icons.Outlined.Timeline,
                    title = "خط زمانی مطالعه شما خالی است",
                    subtitle = "رویدادهای واقعی مانند شروع کتاب، ثبت نقل‌قول و اتمام مطالعه به صورت خودکار اینجا ثبت می‌شوند."
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(entries, key = { it.id }) { item ->
                    EditorialCard {
                        Text(item.title, style = MaterialTheme.typography.titleMedium, color = c.primaryText)
                        Text(
                            JalaliCalendar.fromEpochMillis(item.createdAt).formatFull(prefs.usePersianDigits),
                            style = MaterialTheme.typography.labelMedium,
                            color = c.primaryGold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun OnboardingScreen(
    onComplete: () -> Unit
) {
    val c = LocalKetabkhanehColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Outlined.AutoStories, contentDescription = null, tint = c.primaryGold, modifier = Modifier.size(64.dp))
        Spacer(Modifier.height(20.dp))
        Text(
            text = "به Aurelius خوش آمدید",
            style = MaterialTheme.typography.headlineMedium,
            color = c.primaryText,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = "کتابخانه‌ای فراتر از تصور؛ فضایی آرام، آفلاین و امن برای مدیریت کتاب‌ها، ثبت جلسات مطالعه، یادداشت‌برداری و همراهی با اورلیوس.",
            style = MaterialTheme.typography.bodyLarge,
            color = c.secondaryText,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(28.dp))
        Button(
            onClick = onComplete,
            shape = RoundedCornerShape(24.dp),
            colors = ButtonDefaults.buttonColors(containerColor = c.primaryGold, contentColor = c.background),
            contentPadding = PaddingValues(horizontal = 32.dp, vertical = 14.dp)
        ) {
            Text("ورود به Aurelius", fontWeight = FontWeight.Bold)
        }
    }
}
