package com.ketabkhaneh.app.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.ketabkhaneh.app.R
import com.ketabkhaneh.app.core.*
import com.ketabkhaneh.app.database.*
import com.ketabkhaneh.app.designsystem.*
import com.ketabkhaneh.app.settings.AppPreferences
import java.io.File

@Composable
fun HomeScreen(
    profile: UserProfileEntity?,
    books: List<BookEntity>,
    stats: ReadingStatsSummary,
    diaryEntries: List<ReadingDiaryEntity>,
    prefs: AppPreferences,
    effectiveReducedMotion: Boolean = prefs.reducedMotion,
    onToggleTheme: () -> Unit,
    onOpenSearch: () -> Unit,
    onNavigateLibrary: () -> Unit,
    onNavigateTimer: () -> Unit,
    onNavigateNotebook: () -> Unit,
    onNavigateProfile: () -> Unit,
    onOpenAddBook: () -> Unit,
    onOpenBookDetail: (Long) -> Unit,
    onOpenAurelius: () -> Unit,
    onHeroInteract: () -> Unit = {}
) {
    val c = LocalKetabkhanehColors.current
    val worldConfig = LocalReadingWorldConfig.current
    val todayJalali = remember { JalaliCalendar.fromEpochMillis(System.currentTimeMillis()) }
    val currentBook = books.firstOrNull { it.status == ReadingStatus.CURRENTLY_READING }
    val hasAvatarFile = !profile?.avatarPath.isNullOrBlank() && File(profile!!.avatarPath!!).exists()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // Wide Atmospheric Library Hero Banner + Top Controls
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                val env = worldConfig.envColors
                val isHeroDark = env.isDark
                // Wide hero image expressing either the active Reading World or ordinary app theme
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .heightIn(min = 156.dp, max = 210.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .border(1.dp, env.hairlineBorder, RoundedCornerShape(20.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onHeroInteract
                        )
                ) {
                    Crossfade(
                        targetState = worldConfig.heroDrawableRes,
                        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
                        label = "home_hero_crossfade"
                    ) { heroRes ->
                        Image(
                            painter = painterResource(id = heroRes),
                            contentDescription = worldConfig.world?.titleFa ?: "کتابخانه شخصی",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    // Scrim adapts cleanly to world's fixed dark palette or ordinary Light/Dark palette
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = if (isHeroDark) {
                                        listOf(
                                            Color.Black.copy(alpha = 0.08f),
                                            env.background.copy(alpha = 0.34f),
                                            env.background.copy(alpha = 0.88f)
                                        )
                                    } else {
                                        listOf(
                                            Color.Transparent,
                                            env.surface.copy(alpha = 0.36f),
                                            env.surface.copy(alpha = 0.90f)
                                        )
                                    }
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
                    val heroPrimaryText = env.primaryText
                    val heroSecondaryText = env.secondaryText
                    val heroButtonContainer = env.surface.copy(alpha = if (isHeroDark) 0.78f else 0.88f)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .clickable(onClick = onNavigateProfile)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(env.surface.copy(alpha = 0.92f))
                                    .border(1.dp, env.primaryGold.copy(alpha = 0.72f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (hasAvatarFile) {
                                    AsyncImage(
                                        model = File(profile!!.avatarPath!!),
                                        contentDescription = "تصویر پروفایل",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.Person,
                                        contentDescription = "پروفایل",
                                        tint = env.primaryGold
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = if (profile != null) "سلام، ${profile.displayName}" else "سلام!",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = heroPrimaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (profile != null) todayJalali.formatFull(prefs.usePersianDigits)
                                    else "به دنیای کتاب‌ها خوش آمدید",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = heroSecondaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(
                                onClick = onOpenAurelius,
                                colors = IconButtonDefaults.iconButtonColors(
                                    containerColor = heroButtonContainer
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = "اورلیوس",
                                    tint = env.primaryGold
                                )
                            }
                            if (!prefs.isImmersiveWorldActive) {
                                IconButton(
                                    onClick = onToggleTheme,
                                    colors = IconButtonDefaults.iconButtonColors(
                                        containerColor = heroButtonContainer
                                    )
                                ) {
                                    Icon(
                                        imageVector = if (c.isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                        contentDescription = "تغییر پوسته",
                                        tint = env.primaryGold
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Global Search Trigger
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenSearch),
                    shape = RoundedCornerShape(16.dp),
                    color = c.surface,
                    border = BorderStroke(1.dp, c.hairlineBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = "جستجو",
                            tint = c.secondaryText
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "جستجو در کتاب‌ها، یادداشت‌ها و ...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.secondaryText
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Quick Actions Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile("کتابخانه", Icons.Outlined.MenuBook, onNavigateLibrary, Modifier.weight(1f))
                    QuickActionTile("تایمر مطالعه", Icons.Outlined.Timer, onNavigateTimer, Modifier.weight(1f))
                    QuickActionTile("دفترچه", Icons.Outlined.EditNote, onNavigateNotebook, Modifier.weight(1f))
                    QuickActionTile("پروفایل", Icons.Outlined.PersonOutline, onNavigateProfile, Modifier.weight(1f))
                }
            }
        }

        // Zero-Data Empty State OR Active Reading World
        if (books.isEmpty()) {
            item {
                LiteraryEmptyState(
                    icon = Icons.Outlined.AutoStories,
                    title = "هنوز کتابی اضافه نکرده‌اید",
                    subtitle = "اولین کتاب خود را به کتابخانه اضافه کنید تا مسیر مطالعه شما آغاز شود.",
                    actionLabel = "+ افزودن کتاب",
                    onAction = onOpenAddBook
                )
            }
        } else {
            if (currentBook != null) {
                item {
                    EditorialCard(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                        onClick = { onOpenBookDetail(currentBook.id) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BookCoverView(
                                coverPath = currentBook.coverPath,
                                title = currentBook.title,
                                width = 88.dp,
                                height = 128.dp
                            )
                            Spacer(Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = currentBook.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = c.primaryText,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (currentBook.author.isNotBlank()) {
                                    Text(
                                        text = currentBook.author,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = c.secondaryText
                                    )
                                }
                                Spacer(Modifier.height(12.dp))
                                LinearProgressIndicator(
                                    progress = { currentBook.progressFraction },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = c.primaryGold,
                                    trackColor = c.elevatedSurface
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "صفحه ${PersianDigits.formatNumber(currentBook.currentPage, prefs.usePersianDigits)} از ${PersianDigits.formatNumber(currentBook.totalPages, prefs.usePersianDigits)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = c.secondaryText
                                )
                                Spacer(Modifier.height(12.dp))
                                Button(
                                    onClick = onNavigateTimer,
                                    shape = RoundedCornerShape(20.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = c.primaryGold,
                                        contentColor = c.background
                                    ),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                                ) {
                                    Text("ادامه مطالعه", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }

            // Daily Summary calculated strictly from real session records
            item {
                EditorialCard(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    Text(
                        text = "خلاصه امروز",
                        style = MaterialTheme.typography.titleMedium,
                        color = c.primaryText
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SummaryStatColumn(
                            value = PersianDigits.formatNumber(stats.pagesToday, prefs.usePersianDigits),
                            label = "صفحه امروز",
                            modifier = Modifier.weight(1f)
                        )
                        SummaryStatColumn(
                            value = PersianDigits.formatDuration(stats.minutesToday, prefs.usePersianDigits),
                            label = "مدت مطالعه",
                            modifier = Modifier.weight(1f)
                        )
                        SummaryStatColumn(
                            value = "${PersianDigits.formatNumber(stats.currentStreakDays, prefs.usePersianDigits)} روز",
                            label = "رشته پیوسته",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Recently Added Books
            item {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "کتاب‌های اخیر اضافه شده",
                            style = MaterialTheme.typography.titleMedium,
                            color = c.primaryText
                        )
                        TextButton(onClick = onNavigateLibrary) {
                            Text("مشاهده همه", color = c.primaryGold)
                        }
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(books.take(10), key = { it.id }) { book ->
                            Column(
                                modifier = Modifier
                                    .width(92.dp)
                                    .clickable { onOpenBookDetail(book.id) },
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                BookCoverView(
                                    coverPath = book.coverPath,
                                    title = book.title,
                                    width = 88.dp,
                                    height = 126.dp
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = book.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = c.primaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            if (diaryEntries.isNotEmpty()) {
                item {
                    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
                        Text(
                            text = "فعالیت‌های اخیر",
                            style = MaterialTheme.typography.titleMedium,
                            color = c.primaryText
                        )
                        Spacer(Modifier.height(8.dp))
                        diaryEntries.take(3).forEach { entry ->
                            EditorialCard(modifier = Modifier.padding(bottom = 8.dp)) {
                                Text(entry.title, style = MaterialTheme.typography.bodyLarge, color = c.primaryText)
                                Text(
                                    JalaliCalendar.fromEpochMillis(entry.createdAt).formatShort(prefs.usePersianDigits),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = c.secondaryText
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalKetabkhanehColors.current
    val isMagical = LocalProfileStyle.current == ProfilePresentationStyle.MAGICAL
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(if (isMagical) 16.dp else 12.dp),
        color = c.surface,
        border = BorderStroke(1.dp, if (isMagical) c.primaryGold.copy(alpha = 0.26f) else c.hairlineBorder)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = label, tint = c.primaryGold, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = c.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SummaryStatColumn(value: String, label: String, modifier: Modifier = Modifier) {
    val c = LocalKetabkhanehColors.current
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = c.primaryGold,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = c.secondaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
