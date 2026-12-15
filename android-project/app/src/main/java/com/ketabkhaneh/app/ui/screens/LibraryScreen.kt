package com.ketabkhaneh.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.ketabkhaneh.app.core.PersianDigits
import com.ketabkhaneh.app.database.*
import com.ketabkhaneh.app.designsystem.*
import com.ketabkhaneh.app.library.PdfMetadataInspection
import com.ketabkhaneh.app.settings.AppPreferences
import kotlinx.coroutines.launch

enum class LibraryFilter(
    val shortLabelFa: String,
    val accessibilityLabelFa: String
) {
    ALL("همه", "همه کتاب‌ها"),
    READING("مطالعه", "در حال مطالعه"),
    COMPLETED("تمام‌شده", "کتاب‌های تمام‌شده"),
    PDF("PDF", "کتاب‌های پی‌دی‌اف"),
    FAVORITES("علاقه", "علاقه‌مندی‌ها")
}

fun filterLibraryBooks(books: List<BookEntity>, filter: LibraryFilter): List<BookEntity> = when (filter) {
    LibraryFilter.ALL -> books
    LibraryFilter.READING -> books.filter { it.status == ReadingStatus.CURRENTLY_READING }
    LibraryFilter.COMPLETED -> books.filter { it.status == ReadingStatus.COMPLETED }
    LibraryFilter.PDF -> books.filter { it.format == BookFormat.PDF }
    LibraryFilter.FAVORITES -> books.filter { it.isFavorite }
}

@Composable
fun LibraryScreen(
    books: List<BookEntity>,
    prefs: AppPreferences,
    onAddBook: (title: String, author: String, pages: Int, genre: String, isbn: String, format: BookFormat, coverUri: Uri?) -> Unit,
    onInspectPdfUri: suspend (Uri) -> Result<PdfMetadataInspection>,
    onImportPdfBook: suspend (pdfUri: Uri, originalFileName: String, title: String, author: String, genre: String, coverUri: Uri?) -> Result<Long>,
    onOpenBookDetail: (Long) -> Unit,
    onOpenPdfReader: (Long) -> Unit,
    onOpenSearch: () -> Unit,
    showAddDialogInitially: Boolean = false,
    onDismissInitialAdd: () -> Unit = {}
) {
    val c = LocalKetabkhanehColors.current
    val scope = rememberCoroutineScope()
    var selectedFilter by remember { mutableStateOf(LibraryFilter.ALL) }
    var viewMode by remember { mutableStateOf(LibraryViewMode.GRID) }
    var showAddDialog by remember(showAddDialogInitially) { mutableStateOf(showAddDialogInitially) }
    var pendingPdfUri by remember { mutableStateOf<Uri?>(null) }
    var pendingPdfInspection by remember { mutableStateOf<PdfMetadataInspection?>(null) }
    var pdfInspectError by remember { mutableStateOf<String?>(null) }

    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = onInspectPdfUri(uri)
                if (res.isSuccess) {
                    pendingPdfUri = uri
                    pendingPdfInspection = res.getOrThrow()
                    pdfInspectError = null
                } else {
                    pdfInspectError = res.exceptionOrNull()?.message ?: "فایل انتخاب‌شده یک PDF معتبر نیست."
                }
            }
        }
    }

    val filterOptions = remember {
        LibraryFilter.entries.map { filter ->
            SegmentedFilterOption(
                value = filter,
                label = filter.shortLabelFa,
                accessibilityLabel = filter.accessibilityLabelFa
            )
        }
    }
    val filteredBooks = remember(books, selectedFilter) {
        filterLibraryBooks(books, selectedFilter)
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0),
        floatingActionButton = {
            if (books.isNotEmpty()) {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = c.primaryGold,
                    contentColor = c.background
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "افزودن کتاب")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.MenuBook, contentDescription = null, tint = c.primaryGold)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "کتابخانه",
                        style = MaterialTheme.typography.headlineMedium,
                        color = c.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        border = BorderStroke(1.dp, c.primaryGold.copy(alpha = 0.6f))
                    ) {
                        Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, tint = c.primaryGold, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("PDF", style = MaterialTheme.typography.labelMedium, color = c.primaryGold)
                    }
                    IconButton(onClick = {
                        viewMode = when (viewMode) {
                            LibraryViewMode.GRID -> LibraryViewMode.LIST
                            LibraryViewMode.LIST -> LibraryViewMode.SHELF
                            LibraryViewMode.SHELF -> LibraryViewMode.GRID
                        }
                    }) {
                        Icon(
                            imageVector = when (viewMode) {
                                LibraryViewMode.GRID -> Icons.Outlined.GridView
                                LibraryViewMode.LIST -> Icons.Outlined.ViewList
                                LibraryViewMode.SHELF -> Icons.Outlined.ViewColumn
                            },
                            contentDescription = "نمای کتابخانه",
                            tint = c.primaryGold
                        )
                    }
                    IconButton(onClick = onOpenSearch) {
                        Icon(Icons.Outlined.Search, contentDescription = "جستجو", tint = c.primaryText)
                    }
                }
            }

            if (!pdfInspectError.isNullOrBlank()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = c.danger.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, c.danger.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(pdfInspectError!!, color = c.danger, style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                        IconButton(onClick = { pdfInspectError = null }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Outlined.Close, contentDescription = "بستن", tint = c.danger, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            SegmentedFilterBar(
                options = filterOptions,
                selected = selectedFilter,
                onSelect = { selectedFilter = it },
                modifier = Modifier.padding(horizontal = 20.dp)
            )

            Spacer(Modifier.height(12.dp))

            if (filteredBooks.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    LiteraryEmptyState(
                        icon = Icons.Outlined.LocalLibrary,
                        title = if (books.isEmpty()) "کتابخانه شما خالی است" else "کتابی در این دسته یافت نشد",
                        subtitle = if (books.isEmpty()) "برای شروع، اولین کتاب خود را اضافه کنید یا یک فایل PDF از دستگاه وارد نمایید." else "فیلتر دیگری را امتحان کنید یا کتاب تازه‌ای بیفزایید.",
                        actionLabel = "+ افزودن کتاب",
                        onAction = { showAddDialog = true }
                    )
                    OutlinedButton(onClick = { pdfPicker.launch(arrayOf("application/pdf")) }) {
                        Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, tint = c.primaryGold, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("وارد کردن کتاب PDF از دستگاه", color = c.primaryGold)
                    }
                }
            } else when (viewMode) {
                LibraryViewMode.GRID, LibraryViewMode.SHELF -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 88.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(filteredBooks, key = { it.id }) { book ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenBookDetail(book.id) },
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    BookCoverView(
                                        coverPath = book.coverPath,
                                        title = book.title,
                                        width = null,
                                        height = null,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(0.68f)
                                    )
                                    if (book.format == BookFormat.PDF) {
                                        Surface(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(6.dp),
                                            shape = RoundedCornerShape(6.dp),
                                            color = c.primaryGold
                                        ) {
                                            Text(
                                                text = "PDF",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = c.background,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = book.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = c.primaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (viewMode == LibraryViewMode.SHELF) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 4.dp)
                                            .fillMaxWidth()
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(c.softGold.copy(alpha = 0.45f))
                                    )
                                }
                            }
                        }
                    }
                }
                LibraryViewMode.LIST -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredBooks, key = { it.id }) { book ->
                            EditorialCard(onClick = { onOpenBookDetail(book.id) }) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    BookCoverView(book.coverPath, book.title, width = 56.dp, height = 82.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                book.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = c.primaryText,
                                                modifier = Modifier.weight(1f, fill = false),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (book.format == BookFormat.PDF) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = c.primaryGold.copy(alpha = 0.2f),
                                                    border = BorderStroke(1.dp, c.primaryGold.copy(alpha = 0.6f))
                                                ) {
                                                    Text(
                                                        "PDF",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = c.primaryGold,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        if (book.author.isNotBlank()) {
                                            Text(book.author, style = MaterialTheme.typography.bodyMedium, color = c.secondaryText)
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = "${book.status.labelFa} · ${PersianDigits.formatNumber((book.progressFraction * 100).toInt(), prefs.usePersianDigits)}٪",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = c.primaryGold
                                        )
                                    }
                                    if (book.format == BookFormat.PDF && !book.pdfFilePath.isNullOrBlank()) {
                                        IconButton(onClick = { onOpenPdfReader(book.id) }) {
                                            Icon(Icons.Outlined.MenuBook, contentDescription = "مطالعه PDF", tint = c.primaryGold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddBookDialog(
            onDismiss = {
                showAddDialog = false
                onDismissInitialAdd()
            },
            onConfirm = { title, author, pages, genre, isbn, format, uri ->
                onAddBook(title, author, pages, genre, isbn, format, uri)
                showAddDialog = false
                onDismissInitialAdd()
            }
        )
    }

    val activePdfUri = pendingPdfUri
    val activePdfInfo = pendingPdfInspection
    if (activePdfUri != null && activePdfInfo != null) {
        ImportPdfDialog(
            pdfUri = activePdfUri,
            inspection = activePdfInfo,
            usePersianDigits = prefs.usePersianDigits,
            onDismiss = {
                pendingPdfUri = null
                pendingPdfInspection = null
            },
            onImport = { title, author, genre, coverUri ->
                onImportPdfBook(activePdfUri, activePdfInfo.originalFileName, title, author, genre, coverUri)
            },
            onImported = { bookId ->
                pendingPdfUri = null
                pendingPdfInspection = null
                onOpenBookDetail(bookId)
            }
        )
    }
}

@Composable
private fun ImportPdfDialog(
    pdfUri: Uri,
    inspection: PdfMetadataInspection,
    usePersianDigits: Boolean,
    onDismiss: () -> Unit,
    onImport: suspend (title: String, author: String, genre: String, coverUri: Uri?) -> Result<Long>,
    onImported: (Long) -> Unit
) {
    val c = LocalKetabkhanehColors.current
    val scope = rememberCoroutineScope()
    val suggestedTitle = remember(inspection.originalFileName) {
        inspection.originalFileName.removeSuffix(".pdf").removeSuffix(".PDF").trim()
    }
    var title by remember { mutableStateOf(suggestedTitle) }
    var author by remember { mutableStateOf("") }
    var genre by remember { mutableStateOf("") }
    var coverUri by remember { mutableStateOf<Uri?>(null) }
    var isImporting by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val coverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) coverUri = uri
    }

    val formattedSize = remember(inspection.sizeBytes, usePersianDigits) {
        val mb = inspection.sizeBytes / (1024f * 1024f)
        if (mb >= 1f) {
            "${PersianDigits.formatDecimal(mb, 1, usePersianDigits)} مگابایت"
        } else {
            val kb = (inspection.sizeBytes / 1024L).coerceAtLeast(1L)
            "${PersianDigits.formatNumber(kb.toInt(), usePersianDigits)} کیلوبایت"
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isImporting) onDismiss() },
        containerColor = c.surface,
        titleContentColor = c.primaryText,
        textContentColor = c.secondaryText,
        tonalElevation = 0.dp,
        title = { Text("وارد کردن کتاب PDF", color = c.primaryText) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = c.elevatedSurface,
                    border = BorderStroke(1.dp, c.hairlineBorder)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, tint = c.primaryGold)
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(inspection.originalFileName, style = MaterialTheme.typography.labelMedium, color = c.primaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("حجم فایل: $formattedSize", style = MaterialTheme.typography.labelSmall, color = c.secondaryText)
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        errorMsg = null
                    },
                    label = { Text("عنوان کتاب *") },
                    singleLine = true,
                    enabled = !isImporting,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = author,
                    onValueChange = { author = it },
                    label = { Text("نویسنده (اختیاری)") },
                    singleLine = true,
                    enabled = !isImporting,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = genre,
                    onValueChange = { genre = it },
                    label = { Text("موضوع / دسته‌بندی (اختیاری)") },
                    singleLine = true,
                    enabled = !isImporting,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (coverUri != null) {
                        AsyncImage(
                            model = coverUri,
                            contentDescription = "پیش‌نمایش جلد",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(width = 40.dp, height = 56.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, c.hairlineBorder, RoundedCornerShape(8.dp))
                        )
                    }
                    OutlinedButton(
                        enabled = !isImporting,
                        onClick = {
                            coverPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (coverUri != null) "تغییر تصویر جلد" else "انتخاب جلد (اختیاری)")
                    }
                }

                if (!errorMsg.isNullOrBlank()) {
                    Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = c.danger)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) {
                        errorMsg = "عنوان کتاب نمی‌تواند خالی باشد."
                        return@Button
                    }
                    isImporting = true
                    errorMsg = null
                    scope.launch {
                        val res = onImport(title, author, genre, coverUri)
                        isImporting = false
                        if (res.isSuccess) {
                            onImported(res.getOrThrow())
                        } else {
                            errorMsg = res.exceptionOrNull()?.message ?: "خطا در وارد کردن فایل PDF."
                        }
                    }
                },
                enabled = !isImporting && title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = c.primaryGold, contentColor = c.background)
            ) {
                Text(if (isImporting) "در حال وارد کردن..." else "وارد کردن کتاب")
            }
        },
        dismissButton = {
            TextButton(enabled = !isImporting, onClick = onDismiss) {
                Text("انصراف", color = c.secondaryText)
            }
        }
    )
}

@Composable
fun AddBookDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, Int, String, String, BookFormat, Uri?) -> Unit
) {
    val c = LocalKetabkhanehColors.current
    var title by remember { mutableStateOf("") }
    var author by remember { mutableStateOf("") }
    var pagesText by remember { mutableStateOf("") }
    var genre by remember { mutableStateOf("") }
    var isbn by remember { mutableStateOf("") }
    var format by remember { mutableStateOf(BookFormat.PRINTED) }
    var pickedCoverUri by remember { mutableStateOf<Uri?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) pickedCoverUri = uri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surface,
        titleContentColor = c.primaryText,
        textContentColor = c.secondaryText,
        tonalElevation = 0.dp,
        title = { Text("افزودن کتاب جدید") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان کتاب *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = author,
                    onValueChange = { author = it },
                    label = { Text("نویسنده") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pagesText,
                        onValueChange = { pagesText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("تعداد صفحات") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = genre,
                        onValueChange = { genre = it },
                        label = { Text("ژانر") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = isbn,
                    onValueChange = { isbn = it },
                    label = { Text("شابک (ISBN)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                val formatOptions = remember {
                    BookFormat.entries
                        .filter { it != BookFormat.PDF }
                        .map { item ->
                            SegmentedFilterOption(
                                value = item,
                                label = item.labelFa,
                                accessibilityLabel = "فرمت ${item.labelFa}"
                            )
                        }
                }
                SegmentedFilterBar(
                    options = formatOptions,
                    selected = format,
                    onSelect = { format = it },
                    itemHeight = 38.dp
                )
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Image, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (pickedCoverUri != null) "تصویر جلد انتخاب شد" else "انتخاب تصویر جلد از گالری")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onConfirm(title, author, pagesText.toIntOrNull() ?: 0, genre, isbn, format, pickedCoverUri)
                    }
                },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = c.primaryGold, contentColor = c.background)
            ) {
                Text("ذخیره کتاب")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف", color = c.secondaryText) }
        }
    )
}
