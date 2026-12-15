package com.ketabkhaneh.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.ketabkhaneh.app.BuildConfig
import com.ketabkhaneh.app.core.*
import com.ketabkhaneh.app.database.*
import com.ketabkhaneh.app.designsystem.*
import com.ketabkhaneh.app.search.SearchResultsBundle
import com.ketabkhaneh.app.settings.AppPreferences
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun ProfileAvatarView(
    avatarPath: String?,
    previewUri: Uri? = null,
    size: Dp = 84.dp,
    styleOverride: ProfilePresentationStyle? = null
) {
    val c = LocalKetabkhanehColors.current
    val activeStyle = styleOverride ?: LocalProfileStyle.current
    val isMagical = activeStyle == ProfilePresentationStyle.MAGICAL
    val hasLocalFile = !avatarPath.isNullOrBlank() && File(avatarPath).exists()
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(c.surface)
            .border(
                width = if (isMagical) 2.dp else 1.dp,
                color = if (isMagical) c.primaryGold.copy(alpha = 0.78f) else c.hairlineBorder,
                shape = CircleShape
            )
            .then(
                if (isMagical) {
                    Modifier
                        .padding(3.dp)
                        .border(0.75.dp, c.primaryGold.copy(alpha = 0.35f), CircleShape)
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        when {
            previewUri != null -> AsyncImage(
                model = previewUri,
                contentDescription = "پیش‌نمایش تصویر پروفایل",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            hasLocalFile -> AsyncImage(
                model = File(avatarPath!!),
                contentDescription = "تصویر پروفایل",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            else -> Icon(
                imageVector = Icons.Outlined.Person,
                contentDescription = null,
                tint = c.primaryGold,
                modifier = Modifier.size(size * 0.48f)
            )
        }
    }
}

@Composable
fun ProfileScreen(
    activeProfile: UserProfileEntity?,
    allProfiles: List<UserProfileEntity>,
    stats: ReadingStatsSummary,
    unlockedAchievementCount: Int,
    prefs: AppPreferences,
    onCreateProfile: suspend (String, String, ProfilePresentationStyle, Uri?) -> Result<Long>,
    onUpdateProfile: suspend (UserProfileEntity, String, String, ProfilePresentationStyle, Uri?, Boolean) -> Result<Unit>,
    onUpdateProfilePhoto: (Uri?) -> Unit,
    onDeleteProfile: (UserProfileEntity) -> Unit,
    onSwitchProfile: (Long) -> Unit,
    onOpenGoals: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAurelius: () -> Unit,
    onOpenReadingRoom: () -> Unit,
    onOpenDiary: () -> Unit
) {
    val c = LocalKetabkhanehColors.current
    val isModernStyle = (activeProfile?.presentationStyle ?: LocalProfileStyle.current) == ProfilePresentationStyle.MODERN
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingProfile by remember { mutableStateOf<UserProfileEntity?>(null) }
    var deletingProfile by remember { mutableStateOf<UserProfileEntity?>(null) }
    var pendingPhotoPreviewUri by remember { mutableStateOf<Uri?>(null) }

    val quickPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) pendingPhotoPreviewUri = uri
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 24.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Outlined.Settings, contentDescription = "تنظیمات", tint = c.primaryText)
                }
                Text("پروفایل", style = MaterialTheme.typography.headlineMedium, color = c.primaryText)
                IconButton(onClick = { showCreateDialog = true }) {
                    Icon(Icons.Outlined.PersonAdd, contentDescription = "افزودن پروفایل", tint = c.primaryGold)
                }
            }

            Spacer(Modifier.height(16.dp))

            if (isModernStyle) {
                ModernProfileHeaderCard(
                    activeProfile = activeProfile,
                    onCreateProfile = { showCreateDialog = true },
                    onPickPhoto = {
                        quickPhotoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onRemovePhoto = { onUpdateProfilePhoto(null) },
                    onEditProfile = { editingProfile = activeProfile },
                    onDeleteProfile = { deletingProfile = activeProfile }
                )
            } else {
                MagicalProfileHeaderCard(
                    activeProfile = activeProfile,
                    onCreateProfile = { showCreateDialog = true },
                    onPickPhoto = {
                        quickPhotoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onRemovePhoto = { onUpdateProfilePhoto(null) },
                    onEditProfile = { editingProfile = activeProfile },
                    onDeleteProfile = { deletingProfile = activeProfile }
                )
            }

            Spacer(Modifier.height(if (isModernStyle) 14.dp else 20.dp))

            if (isModernStyle) {
                ModernProfileStatStrip(
                    booksCount = PersianDigits.formatNumber(stats.totalBooks, prefs.usePersianDigits),
                    achievementsCount = PersianDigits.formatNumber(unlockedAchievementCount, prefs.usePersianDigits),
                    pagesCount = PersianDigits.formatNumber(stats.totalPagesRead, prefs.usePersianDigits)
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ProfileStatTile("کتاب‌ها", PersianDigits.formatNumber(stats.totalBooks, prefs.usePersianDigits), Icons.Outlined.MenuBook, Modifier.weight(1f))
                    ProfileStatTile("دستاوردها", PersianDigits.formatNumber(unlockedAchievementCount, prefs.usePersianDigits), Icons.Outlined.EmojiEvents, Modifier.weight(1f))
                    ProfileStatTile("صفحات", PersianDigits.formatNumber(stats.totalPagesRead, prefs.usePersianDigits), Icons.Outlined.AutoStories, Modifier.weight(1f))
                }
            }

            Spacer(Modifier.height(18.dp))
        }

        if (allProfiles.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("پروفایل‌های ذخیره‌شده", style = MaterialTheme.typography.titleMedium, color = c.primaryText)
                    TextButton(onClick = { showCreateDialog = true }) {
                        Text("+ جدید", color = c.primaryGold)
                    }
                }
                Spacer(Modifier.height(6.dp))
                if (isModernStyle) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = c.surface,
                        border = BorderStroke(1.dp, c.hairlineBorder)
                    ) {
                        Column {
                            allProfiles.forEachIndexed { idx, profile ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSwitchProfile(profile.id) }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        ProfileAvatarView(
                                            avatarPath = profile.avatarPath,
                                            size = 36.dp,
                                            styleOverride = profile.presentationStyle
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column {
                                            Text(profile.displayName, color = c.primaryText, fontWeight = FontWeight.Medium)
                                            Text(
                                                text = if (profile.nickname.isNotBlank()) {
                                                    "${profile.nickname} · ${profile.presentationStyle.labelFa}"
                                                } else {
                                                    profile.presentationStyle.labelFa
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = c.secondaryText
                                            )
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (profile.id == activeProfile?.id) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(c.primaryGold)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text("فعال", color = c.primaryGold, style = MaterialTheme.typography.labelMedium)
                                        }
                                        IconButton(onClick = { editingProfile = profile }) {
                                            Icon(Icons.Outlined.Edit, contentDescription = "ویرایش", tint = c.secondaryText, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                                if (idx < allProfiles.lastIndex) {
                                    HorizontalDivider(color = c.hairlineBorder, thickness = 0.8.dp)
                                }
                            }
                        }
                    }
                } else {
                    allProfiles.forEach { profile ->
                        EditorialCard(
                            modifier = Modifier.padding(bottom = 8.dp),
                            onClick = { onSwitchProfile(profile.id) }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    ProfileAvatarView(
                                        avatarPath = profile.avatarPath,
                                        size = 40.dp,
                                        styleOverride = profile.presentationStyle
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(profile.displayName, color = c.primaryText, fontWeight = FontWeight.Medium)
                                        Text(
                                            text = if (profile.nickname.isNotBlank()) {
                                                "${profile.nickname} · ${profile.presentationStyle.labelFa}"
                                            } else {
                                                profile.presentationStyle.labelFa
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = c.secondaryText
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (profile.id == activeProfile?.id) {
                                        Text("فعال", color = c.primaryGold, style = MaterialTheme.typography.labelMedium)
                                        Spacer(Modifier.width(4.dp))
                                    }
                                    IconButton(onClick = { editingProfile = profile }) {
                                        Icon(Icons.Outlined.Edit, contentDescription = "ویرایش", tint = c.secondaryText, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }

        item {
            val menuItems = listOf(
                Triple("اهداف و چالش‌ها", Icons.Outlined.TrackChanges, onOpenGoals),
                Triple("آمار و تحلیل‌ها", Icons.Outlined.BarChart, onOpenStats),
                Triple("اورلیوس (همراه مطالعه آفلاین)", Icons.Outlined.AutoAwesome, onOpenAurelius),
                Triple("اتاق مطالعه و فضای صوتی", Icons.Outlined.NightsStay, onOpenReadingRoom),
                Triple("خاطرات و خط زمانی مطالعه", Icons.Outlined.Timeline, onOpenDiary),
                Triple("تنظیمات و پشتیبان‌گیری", Icons.Outlined.Settings, onOpenSettings)
            )
            if (isModernStyle) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = c.surface,
                    border = BorderStroke(1.dp, c.hairlineBorder)
                ) {
                    Column {
                        menuItems.forEachIndexed { idx, (title, icon, action) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = action)
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(icon, contentDescription = null, tint = c.primaryGold, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(12.dp))
                                    Text(title, style = MaterialTheme.typography.bodyLarge, color = c.primaryText)
                                }
                                Icon(Icons.Outlined.ChevronLeft, contentDescription = null, tint = c.secondaryText, modifier = Modifier.size(18.dp))
                            }
                            if (idx < menuItems.lastIndex) {
                                HorizontalDivider(color = c.hairlineBorder, thickness = 0.8.dp)
                            }
                        }
                    }
                }
            } else {
                menuItems.forEach { (title, icon, action) ->
                    ProfileMenuRow(title, icon, action)
                }
            }
        }
    }

    if (showCreateDialog) {
        ProfileFormDialog(
            title = "ایجاد پروفایل جدید",
            confirmLabel = "ایجاد پروفایل",
            initialName = "",
            initialNickname = "",
            initialStyle = ProfilePresentationStyle.MAGICAL,
            existingAvatarPath = null,
            onDismiss = { showCreateDialog = false },
            onSubmit = { name, nick, style, photoUri, _ ->
                onCreateProfile(name, nick, style, photoUri).map { Unit }
            }
        )
    }

    editingProfile?.let { target ->
        ProfileFormDialog(
            title = "ویرایش پروفایل",
            confirmLabel = "ذخیره تغییرات",
            initialName = target.displayName,
            initialNickname = target.nickname,
            initialStyle = target.presentationStyle,
            existingAvatarPath = target.avatarPath,
            onDismiss = { editingProfile = null },
            onSubmit = { name, nick, style, photoUri, removePhoto ->
                onUpdateProfile(target, name, nick, style, photoUri, removePhoto)
            }
        )
    }

    pendingPhotoPreviewUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingPhotoPreviewUri = null },
            containerColor = c.surface,
            titleContentColor = c.primaryText,
            textContentColor = c.secondaryText,
            tonalElevation = 0.dp,
            title = { Text("پیش‌نمایش تصویر پروفایل", color = c.primaryText) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ProfileAvatarView(avatarPath = null, previewUri = uri, size = 120.dp)
                    Spacer(Modifier.height(10.dp))
                    Text("آیا مایل به ذخیره این تصویر برای پروفایل خود هستید؟", color = c.secondaryText)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateProfilePhoto(uri)
                        pendingPhotoPreviewUri = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = c.primaryGold, contentColor = c.background)
                ) { Text("تایید و ذخیره") }
            },
            dismissButton = {
                TextButton(onClick = { pendingPhotoPreviewUri = null }) { Text("انصراف", color = c.secondaryText) }
            }
        )
    }

    deletingProfile?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingProfile = null },
            containerColor = c.surface,
            titleContentColor = c.primaryText,
            textContentColor = c.secondaryText,
            tonalElevation = 0.dp,
            title = { Text("حذف پروفایل", color = c.primaryText) },
            text = {
                Text(
                    "با حذف پروفایل «${target.displayName}»، تمام کتاب‌ها، یادداشت‌ها، فایل‌های PDF واردشده و جلسات مطالعه مربوط به این پروفایل نیز حذف می‌شوند. آیا مطمئن هستید؟",
                    color = c.secondaryText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteProfile(target)
                        deletingProfile = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = c.danger, contentColor = c.background)
                ) { Text("حذف پروفایل") }
            },
            dismissButton = {
                TextButton(onClick = { deletingProfile = null }) { Text("انصراف", color = c.secondaryText) }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MagicalProfileHeaderCard(
    activeProfile: UserProfileEntity?,
    onCreateProfile: () -> Unit,
    onPickPhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    onEditProfile: () -> Unit,
    onDeleteProfile: () -> Unit
) {
    val c = LocalKetabkhanehColors.current
    EditorialCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                contentAlignment = Alignment.BottomEnd,
                modifier = Modifier.clickable(enabled = activeProfile != null, onClick = onPickPhoto)
            ) {
                ProfileAvatarView(
                    avatarPath = activeProfile?.avatarPath,
                    size = 88.dp,
                    styleOverride = ProfilePresentationStyle.MAGICAL
                )
                if (activeProfile != null) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(c.primaryGold)
                            .border(1.5.dp, c.background, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PhotoCamera,
                            contentDescription = "تغییر تصویر پروفایل",
                            tint = c.background,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = activeProfile?.displayName ?: "کاربر عزیز",
                style = MaterialTheme.typography.titleLarge,
                color = c.primaryText
            )
            Text(
                text = activeProfile?.nickname?.takeIf { it.isNotBlank() } ?: "به کتابخانه شخصی خود خوش آمدید",
                style = MaterialTheme.typography.bodyMedium,
                color = c.secondaryText
            )
            if (activeProfile != null) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = c.elevatedSurface,
                    border = BorderStroke(1.dp, c.primaryGold.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoStories,
                            contentDescription = null,
                            tint = c.primaryGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = ProfilePresentationStyle.MAGICAL.labelFa,
                            style = MaterialTheme.typography.labelMedium,
                            color = c.primaryGold
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            if (activeProfile == null) {
                Button(
                    onClick = onCreateProfile,
                    colors = ButtonDefaults.buttonColors(containerColor = c.primaryGold, contentColor = c.background)
                ) {
                    Text("ساخت پروفایل شخصی")
                }
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    OutlinedButton(onClick = onPickPhoto) {
                        Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (activeProfile.avatarPath != null) "تغییر عکس" else "افزودن عکس")
                    }
                    if (activeProfile.avatarPath != null) {
                        TextButton(onClick = onRemovePhoto) {
                            Text("حذف عکس", color = c.secondaryText)
                        }
                    }
                    IconButton(onClick = onEditProfile) {
                        Icon(Icons.Outlined.Edit, contentDescription = "ویرایش پروفایل", tint = c.primaryGold)
                    }
                    IconButton(onClick = onDeleteProfile) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف پروفایل", tint = c.danger)
                    }
                }
            }
        }
    }
}

@Composable
private fun ModernProfileHeaderCard(
    activeProfile: UserProfileEntity?,
    onCreateProfile: () -> Unit,
    onPickPhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    onEditProfile: () -> Unit,
    onDeleteProfile: () -> Unit
) {
    val c = LocalKetabkhanehColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = c.surface,
        border = BorderStroke(1.dp, c.hairlineBorder),
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    contentAlignment = Alignment.BottomEnd,
                    modifier = Modifier.clickable(enabled = activeProfile != null, onClick = onPickPhoto)
                ) {
                    ProfileAvatarView(
                        avatarPath = activeProfile?.avatarPath,
                        size = 64.dp,
                        styleOverride = ProfilePresentationStyle.MODERN
                    )
                    if (activeProfile != null) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(c.primaryGold)
                                .border(1.5.dp, c.surface, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoCamera,
                                contentDescription = "تغییر تصویر پروفایل",
                                tint = c.background,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = activeProfile?.displayName ?: "کاربر عزیز",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = c.primaryText
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = activeProfile?.nickname?.takeIf { it.isNotBlank() } ?: "کتابخانه شخصی شما",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.secondaryText
                    )
                    if (activeProfile != null) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = ProfilePresentationStyle.MODERN.labelFa,
                            style = MaterialTheme.typography.labelSmall,
                            color = c.primaryGold
                        )
                    }
                }
                if (activeProfile != null) {
                    IconButton(onClick = onEditProfile) {
                        Icon(Icons.Outlined.Edit, contentDescription = "ویرایش پروفایل", tint = c.primaryText)
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = c.hairlineBorder, thickness = 0.8.dp)
            Spacer(Modifier.height(10.dp))

            if (activeProfile == null) {
                Button(
                    onClick = onCreateProfile,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = c.primaryGold, contentColor = c.background)
                ) {
                    Text("ساخت پروفایل شخصی")
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = onPickPhoto, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                            Icon(Icons.Outlined.Image, contentDescription = null, tint = c.primaryGold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (activeProfile.avatarPath != null) "تغییر عکس" else "انتخاب عکس", color = c.primaryGold)
                        }
                        if (activeProfile.avatarPath != null) {
                            TextButton(onClick = onRemovePhoto, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                                Text("حذف عکس", color = c.secondaryText)
                            }
                        }
                    }
                    TextButton(onClick = onDeleteProfile, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = c.danger, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("حذف", color = c.danger)
                    }
                }
            }
        }
    }
}

@Composable
private fun ModernProfileStatStrip(
    booksCount: String,
    achievementsCount: String,
    pagesCount: String
) {
    val c = LocalKetabkhanehColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = c.surface,
        border = BorderStroke(1.dp, c.hairlineBorder),
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ModernStatCell("کتاب‌ها", booksCount, Modifier.weight(1f))
            VerticalDivider(color = c.hairlineBorder, thickness = 0.8.dp, modifier = Modifier.fillMaxHeight().padding(vertical = 4.dp))
            ModernStatCell("دستاوردها", achievementsCount, Modifier.weight(1f))
            VerticalDivider(color = c.hairlineBorder, thickness = 0.8.dp, modifier = Modifier.fillMaxHeight().padding(vertical = 4.dp))
            ModernStatCell("صفحات", pagesCount, Modifier.weight(1f))
        }
    }
}

@Composable
private fun ModernStatCell(label: String, value: String, modifier: Modifier) {
    val c = LocalKetabkhanehColors.current
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = c.primaryText, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(2.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = c.secondaryText)
    }
}

@Composable
private fun ProfileStatTile(label: String, value: String, icon: ImageVector, modifier: Modifier) {
    val c = LocalKetabkhanehColors.current
    val isMagical = LocalProfileStyle.current == ProfilePresentationStyle.MAGICAL
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(if (isMagical) 16.dp else 12.dp),
        color = c.surface,
        border = BorderStroke(1.dp, if (isMagical) c.primaryGold.copy(alpha = 0.28f) else c.hairlineBorder)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = null, tint = c.primaryGold, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, color = c.primaryText, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelMedium, color = c.secondaryText)
        }
    }
}

@Composable
private fun ProfileMenuRow(title: String, icon: ImageVector, onClick: () -> Unit) {
    val c = LocalKetabkhanehColors.current
    EditorialCard(modifier = Modifier.padding(bottom = 10.dp), onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = c.primaryGold)
                Spacer(Modifier.width(12.dp))
                Text(title, style = MaterialTheme.typography.bodyLarge, color = c.primaryText)
            }
            Icon(Icons.Outlined.ChevronLeft, contentDescription = null, tint = c.secondaryText)
        }
    }
}

@Composable
private fun ProfileFormDialog(
    title: String,
    confirmLabel: String,
    initialName: String,
    initialNickname: String,
    initialStyle: ProfilePresentationStyle,
    existingAvatarPath: String?,
    onDismiss: () -> Unit,
    onSubmit: suspend (name: String, nickname: String, style: ProfilePresentationStyle, pickedAvatarUri: Uri?, removeExistingAvatar: Boolean) -> Result<Unit>
) {
    val c = LocalKetabkhanehColors.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(initialName) }
    var nickname by remember { mutableStateOf(initialNickname) }
    var style by remember { mutableStateOf(initialStyle) }
    var pickedPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var removePhoto by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedPhotoUri = uri
            removePhoto = false
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        containerColor = c.surface,
        titleContentColor = c.primaryText,
        textContentColor = c.secondaryText,
        tonalElevation = 0.dp,
        title = { Text(title, color = c.primaryText) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ProfileAvatarView(
                        avatarPath = if (removePhoto) null else existingAvatarPath,
                        previewUri = pickedPhotoUri,
                        size = 76.dp,
                        styleOverride = style
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(
                            enabled = !isSaving,
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        ) {
                            Text(
                                if (pickedPhotoUri != null || (!removePhoto && existingAvatarPath != null)) "تغییر عکس" else "انتخاب عکس پروفایل",
                                color = c.primaryGold
                            )
                        }
                        if (pickedPhotoUri != null || (!removePhoto && existingAvatarPath != null)) {
                            TextButton(
                                enabled = !isSaving,
                                onClick = {
                                    pickedPhotoUri = null
                                    removePhoto = true
                                }
                            ) {
                                Text("حذف", color = c.danger)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorMessage = null
                    },
                    label = { Text("نام نمایشی *") },
                    singleLine = true,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nickname,
                    onValueChange = { nickname = it },
                    label = { Text("لقب ادبی یا شعار (اختیاری)") },
                    singleLine = true,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "ظاهر پروفایل (مستقل از پوسته روشن/تاریک)",
                    style = MaterialTheme.typography.labelMedium,
                    color = c.secondaryText
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProfilePresentationStyle.entries.forEach { option ->
                        val selected = style == option
                        val isMagicalOption = option == ProfilePresentationStyle.MAGICAL
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable(enabled = !isSaving) { style = option },
                            shape = RoundedCornerShape(if (isMagicalOption) 14.dp else 10.dp),
                            color = if (selected) c.primaryGold.copy(alpha = 0.16f) else c.elevatedSurface,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) c.primaryGold else c.hairlineBorder
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (isMagicalOption) Icons.Outlined.AutoStories else Icons.Outlined.Tune,
                                        contentDescription = null,
                                        tint = if (selected) c.primaryGold else c.secondaryText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Outlined.CheckCircle,
                                            contentDescription = "انتخاب‌شده",
                                            tint = c.primaryGold,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = option.labelFa,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) c.primaryGold else c.primaryText,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                                Text(
                                    text = if (isMagicalOption) "قاب دوتایی و شیرازه کلاسیک" else "چیدمان مینیمال و خطوط ساده",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.secondaryText
                                )
                            }
                        }
                    }
                }
                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.danger
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.length < 2) {
                        errorMessage = "نام نمایشی باید حداقل ۲ کاراکتر باشد."
                        return@Button
                    }
                    isSaving = true
                    errorMessage = null
                    scope.launch {
                        val res = onSubmit(trimmed, nickname.trim(), style, pickedPhotoUri, removePhoto)
                        isSaving = false
                        if (res.isSuccess) {
                            onDismiss()
                        } else {
                            errorMessage = res.exceptionOrNull()?.message ?: "خطا در ذخیره پروفایل رخ داد."
                        }
                    }
                },
                enabled = !isSaving && name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = c.primaryGold, contentColor = c.background)
            ) {
                Text(if (isSaving) "در حال ذخیره..." else confirmLabel)
            }
        },
        dismissButton = {
            TextButton(enabled = !isSaving, onClick = onDismiss) {
                Text("انصراف", color = c.secondaryText)
            }
        }
    )
}

@Composable
fun StatisticsScreen(
    stats: ReadingStatsSummary,
    sessions: List<ReadingSessionEntity>,
    prefs: AppPreferences,
    onBack: () -> Unit
) {
    val c = LocalKetabkhanehColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Outlined.ArrowForward, contentDescription = "بازگشت", tint = c.primaryText) }
            Text("آمار و تحلیل‌ها", style = MaterialTheme.typography.headlineMedium, color = c.primaryText)
        }

        Spacer(Modifier.height(16.dp))

        if (sessions.isEmpty() && stats.totalBooks == 0) {
            LiteraryEmptyState(
                icon = Icons.Outlined.BarChart,
                title = "هنوز داده‌ای برای نمایش وجود ندارد",
                subtitle = "با افزودن کتاب و ثبت جلسات مطالعه، آمار واقعی شما اینجا نمایش داده می‌شود."
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ProfileStatTile("کتاب‌ها", PersianDigits.formatNumber(stats.totalBooks, prefs.usePersianDigits), Icons.Outlined.MenuBook, Modifier.weight(1f))
            ProfileStatTile("ساعت مطالعه", PersianDigits.formatNumber(stats.totalReadingMinutes / 60, prefs.usePersianDigits), Icons.Outlined.Schedule, Modifier.weight(1f))
            ProfileStatTile("صفحات", PersianDigits.formatNumber(stats.totalPagesRead, prefs.usePersianDigits), Icons.Outlined.Description, Modifier.weight(1f))
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun GoalsAndChallengesScreen(
    goals: List<GoalEntity>,
    challenges: List<ChallengeEntity>,
    achievements: List<AchievementUnlockEntity>,
    prefs: AppPreferences,
    onCreateGoal: (String, GoalType, Int) -> Unit,
    onBack: () -> Unit
) {
    val c = LocalKetabkhanehColors.current
    var tab by remember { mutableIntStateOf(0) }
    var showCreate by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Outlined.ArrowForward, contentDescription = "بازگشت", tint = c.primaryText) }
            Text(
                text = "اهداف، چالش‌ها و دستاوردها",
                style = MaterialTheme.typography.titleLarge,
                color = c.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("اهداف", "چالش‌ها", "دستاوردها").forEachIndexed { idx, label ->
                FilterChip(selected = tab == idx, onClick = { tab = idx }, label = { Text(label) })
            }
        }
        Spacer(Modifier.height(16.dp))

        when (tab) {
            0 -> {
                if (goals.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        LiteraryEmptyState(
                            icon = Icons.Outlined.TrackChanges,
                            title = "هنوز هدفی تعریف نکرده‌اید",
                            subtitle = "یک هدف مطالعه روزانه، ماهانه یا سالانه برای خود تعیین کنید.",
                            actionLabel = "+ ساخت هدف جدید",
                            onAction = { showCreate = true }
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(goals, key = { it.id }) { goal ->
                            EditorialCard {
                                Text(goal.title, style = MaterialTheme.typography.titleMedium, color = c.primaryText)
                                Text(
                                    "${goal.type.labelFa} · هدف: ${PersianDigits.formatNumber(goal.targetValue, prefs.usePersianDigits)} ${goal.type.unitFa}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = c.primaryGold
                                )
                            }
                        }
                    }
                }
            }
            1 -> {
                if (challenges.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        LiteraryEmptyState(
                            icon = Icons.Outlined.EmojiEvents,
                            title = "چالش فعالی وجود ندارد",
                            subtitle = "چالش‌های مطالعه به مرور و با انتخاب شما آغاز می‌شوند."
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(challenges, key = { it.id }) { challenge ->
                            EditorialCard {
                                Text(challenge.title, style = MaterialTheme.typography.titleMedium, color = c.primaryText)
                                if (challenge.description.isNotBlank()) {
                                    Text(challenge.description, style = MaterialTheme.typography.bodyMedium, color = c.secondaryText)
                                }
                            }
                        }
                    }
                }
            }
            2 -> {
                val unlockedKeys = achievements.map { it.achievementKey }.toSet()
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(AchievementCatalog.all.filter { !it.isHidden || unlockedKeys.contains(it.key) }) { item ->
                        val unlocked = unlockedKeys.contains(item.key)
                        EditorialCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.titleMedium, color = if (unlocked) c.primaryGold else c.primaryText)
                                    Text(item.description, style = MaterialTheme.typography.bodyMedium, color = c.secondaryText)
                                }
                                Icon(
                                    imageVector = if (unlocked) Icons.Outlined.Verified else Icons.Outlined.Lock,
                                    contentDescription = null,
                                    tint = if (unlocked) c.primaryGold else c.secondaryText
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        var title by remember { mutableStateOf("") }
        var target by remember { mutableStateOf("20") }
        var type by remember { mutableStateOf(GoalType.DAILY_PAGES) }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            containerColor = c.surface,
            titleContentColor = c.primaryText,
            textContentColor = c.secondaryText,
            tonalElevation = 0.dp,
            title = { Text("ساخت هدف جدید") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان هدف") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = target, onValueChange = { target = it.filter { ch -> ch.isDigit() } }, label = { Text("مقدار هدف") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateGoal(title.ifBlank { type.labelFa }, type, target.toIntOrNull() ?: 20)
                        showCreate = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = c.primaryGold, contentColor = c.background)
                ) { Text("ثبت") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("انصراف") } }
        )
    }
}

@Composable
fun SettingsScreen(
    prefs: AppPreferences,
    pdfStorageBytes: Long = 0L,
    onToggleTheme: () -> Unit,
    onLeaveReadingWorld: () -> Unit,
    onTogglePersianDigits: (Boolean) -> Unit,
    onFontScaleChange: (Float) -> Unit,
    onToggleReminder: (Boolean) -> Unit,
    onExportBackup: (String?) -> String,
    onBack: () -> Unit
) {
    val c = LocalKetabkhanehColors.current
    var backupResult by remember { mutableStateOf<String?>(null) }
    val storageText = remember(pdfStorageBytes, prefs.usePersianDigits) {
        if (pdfStorageBytes <= 0L) "${PersianDigits.formatNumber(0, prefs.usePersianDigits)} کیلوبایت"
        else {
            val mb = pdfStorageBytes / (1024f * 1024f)
            if (mb >= 1f) "${PersianDigits.formatDecimal(mb, 1, prefs.usePersianDigits)} مگابایت"
            else "${PersianDigits.formatNumber((pdfStorageBytes / 1024L).coerceAtLeast(1L).toInt(), prefs.usePersianDigits)} کیلوبایت"
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.Outlined.ArrowForward, contentDescription = "بازگشت", tint = c.primaryText) }
                Text("تنظیمات", style = MaterialTheme.typography.headlineMedium, color = c.primaryText)
            }
        }

        item {
            EditorialCard {
                Text("ظاهر و نما", style = MaterialTheme.typography.titleMedium, color = c.primaryText)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (prefs.isThemeLocked) {
                                "ظاهر فعال: ${prefs.activeReadingWorld?.titleFa ?: ""}"
                            } else {
                                "حالت نمایش: ${prefs.themeMode.labelFa}"
                            },
                            color = c.primaryText
                        )
                        if (prefs.isThemeLocked) {
                            Text(
                                text = "این محیط دارای ظاهر اختصاصی و ثابت است.",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.primaryGold
                            )
                        }
                    }
                    Button(
                        onClick = onToggleTheme,
                        enabled = !prefs.isThemeLocked,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = c.primaryGold,
                            contentColor = c.background,
                            disabledContainerColor = c.elevatedSurface,
                            disabledContentColor = c.secondaryText.copy(alpha = 0.6f)
                        )
                    ) { Text(if (prefs.isThemeLocked) "قفل‌شده" else "تغییر پوسته") }
                }
                if (prefs.isThemeLocked) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onLeaveReadingWorld,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("بازگشت به ظاهر عادی برنامه (${prefs.themeMode.labelFa})", color = c.primaryGold)
                    }
                } else {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "حالت عادی برنامه از پوسته ${prefs.themeMode.labelFa} استفاده می‌کند.",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.secondaryText
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text("اندازه فونت: ${(prefs.fontScale * 100).toInt()}٪", color = c.secondaryText)
                Slider(
                    value = prefs.fontScale,
                    onValueChange = onFontScaleChange,
                    valueRange = 0.85f..1.3f
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("استفاده از اعداد فارسی", color = c.primaryText)
                    Switch(checked = prefs.usePersianDigits, onCheckedChange = onTogglePersianDigits)
                }
            }
        }

        item {
            EditorialCard {
                Text("اعلانات و یادآور مطالعه", style = MaterialTheme.typography.titleMedium, color = c.primaryText)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("یادآور روزانه مطالعه (پیش‌فرض خاموش)", color = c.secondaryText)
                    Switch(checked = prefs.dailyReadingReminderEnabled, onCheckedChange = onToggleReminder)
                }
            }
        }

        item {
            EditorialCard {
                Text("مدیریت حافظه فایل‌های PDF", style = MaterialTheme.typography.titleMedium, color = c.primaryText)
                Spacer(Modifier.height(6.dp))
                Text(
                    "فضای اشغال‌شده توسط کتاب‌های PDF این پروفایل: $storageText",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.secondaryText
                )
            }
        }

        item {
            EditorialCard {
                Text("پشتیبان‌گیری محلی (JSON)", style = MaterialTheme.typography.titleMedium, color = c.primaryText)
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { backupResult = onExportBackup(null) },
                    colors = ButtonDefaults.buttonColors(containerColor = c.primaryGold, contentColor = c.background)
                ) { Text("ایجاد فایل پشتیبان") }
                if (backupResult != null) {
                    Spacer(Modifier.height(6.dp))
                    Text("فایل ذخیره شد: $backupResult", style = MaterialTheme.typography.labelMedium, color = c.primaryGold)
                }
            }
        }

        item {
            EditorialCard {
                Text("درباره Aurelius", style = MaterialTheme.typography.titleMedium, color = c.primaryText)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Aurelius — کتابخانه‌ای فراتر از تصور",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.primaryGold,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(4.dp))
                val versionText = if (prefs.usePersianDigits) {
                    PersianDigits.toPersian(BuildConfig.VERSION_NAME)
                } else {
                    BuildConfig.VERSION_NAME
                }
                Text(
                    text = "نسخه $versionText · همدم مطالعه، کتابخانه شخصی و دفترچه آفلاین",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.secondaryText
                )
            }
        }
    }
}

@Composable
fun SearchScreen(
    onSearch: (String) -> SearchResultsBundle,
    onOpenBook: (Long) -> Unit,
    onBack: () -> Unit
) {
    val c = LocalKetabkhanehColors.current
    var query by remember { mutableStateOf("") }
    val results = remember(query) { onSearch(query) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Outlined.ArrowForward, contentDescription = "بازگشت", tint = c.primaryText) }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("مثلاً: کتاب‌های فانتزی که هنوز نخوانده‌ام") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(14.dp))
        results.naturalLanguageSummary?.let {
            Text(it, style = MaterialTheme.typography.labelMedium, color = c.primaryGold)
            Spacer(Modifier.height(8.dp))
        }
        if (query.isBlank()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                LiteraryEmptyState(
                    icon = Icons.Outlined.Search,
                    title = "جستجوی سراسری و هوشمند آفلاین",
                    subtitle = "در کتاب‌ها، نویسندگان، یادداشت‌ها، نقل‌قول‌ها و برچسب‌ها جستجو کنید."
                )
            }
        } else if (results.isEmpty) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                LiteraryEmptyState(
                    icon = Icons.Outlined.SearchOff,
                    title = "نتیجه‌ای یافت نشد",
                    subtitle = "عبارت دیگری را امتحان کنید."
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(results.books, key = { "b_${it.id}" }) { book ->
                    EditorialCard(onClick = { onOpenBook(book.id) }) {
                        Text(book.title, style = MaterialTheme.typography.titleMedium, color = c.primaryText)
                        Text(book.author, style = MaterialTheme.typography.bodyMedium, color = c.secondaryText)
                    }
                }
                items(results.notes, key = { "n_${it.id}" }) { note ->
                    EditorialCard {
                        Text(note.type.labelFa, style = MaterialTheme.typography.labelMedium, color = c.primaryGold)
                        Text(note.content, style = MaterialTheme.typography.bodyMedium, color = c.primaryText)
                    }
                }
            }
        }
    }
}

@Composable
fun AureliusScreen(
    onAsk: (String) -> String,
    onBack: () -> Unit
) {
    val c = LocalKetabkhanehColors.current
    var input by remember { mutableStateOf("") }
    var messages by remember {
        mutableStateOf(
            listOf("اورلیوس" to "درود! من اورلیوس، کتابدار و همراه آفلاین مطالعه شما هستم. درباره آمار، کتاب‌های نیمه‌تمام یا پیشنهاد مطالعه از من بپرسید.")
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Outlined.ArrowForward, contentDescription = "بازگشت", tint = c.primaryText) }
            Text("اورلیوس — همراه مطالعه", style = MaterialTheme.typography.titleLarge, color = c.primaryText)
        }
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages) { (sender, text) ->
                EditorialCard {
                    Text(sender, style = MaterialTheme.typography.labelMedium, color = c.primaryGold)
                    Spacer(Modifier.height(4.dp))
                    Text(text, style = MaterialTheme.typography.bodyLarge, color = c.primaryText)
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("پرسش خود را بنویسید...") },
                maxLines = 4,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = {
                    if (input.isNotBlank()) {
                        val q = input.trim()
                        val a = onAsk(q)
                        messages = messages + ("شما" to q) + ("اورلیوس" to a)
                        input = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = c.primaryGold, contentColor = c.background)
            ) { Text("ارسال") }
        }
    }
}
