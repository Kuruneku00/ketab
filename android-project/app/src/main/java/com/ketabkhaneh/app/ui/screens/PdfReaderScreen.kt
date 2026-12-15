package com.ketabkhaneh.app.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ketabkhaneh.app.core.PersianDigits
import com.ketabkhaneh.app.database.BookEntity
import com.ketabkhaneh.app.designsystem.LocalKetabkhanehColors
import com.ketabkhaneh.app.library.PdfFileStorage
import com.ketabkhaneh.app.settings.AppPreferences
import kotlinx.coroutines.delay
import java.io.File

@Composable
fun PdfReaderScreen(
    book: BookEntity?,
    pdfStorage: PdfFileStorage,
    prefs: AppPreferences,
    onSaveProgress: (BookEntity, Int, Float, Long) -> Unit,
    onBack: () -> Unit
) {
    val c = LocalKetabkhanehColors.current
    if (book == null || book.pdfFilePath.isNullOrBlank() || !File(book.pdfFilePath).exists()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(c.background)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = c.danger, modifier = Modifier.size(48.dp))
            Spacer(Modifier.height(12.dp))
            Text("فایل PDF در حافظه داخلی یافت نشد یا قابل دسترسی نیست.", color = c.primaryText)
            Spacer(Modifier.height(16.dp))
            Button(onClick = onBack) { Text("بازگشت به کتابخانه") }
        }
        return
    }

    val totalPages = book.totalPages.coerceAtLeast(1)
    var currentPage by remember(book.id) {
        mutableIntStateOf(book.currentPage.coerceIn(1, totalPages))
    }
    var renderedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var elapsedSeconds by remember { mutableLongStateOf(0L) }
    val scrollState = rememberScrollState()

    val screenWidthPx = with(LocalDensity.current) {
        LocalConfiguration.current.screenWidthDp.dp.toPx().toInt()
    }

    LaunchedEffect(book.id) {
        while (true) {
            delay(1000L)
            elapsedSeconds += 1L
        }
    }

    LaunchedEffect(book.pdfFilePath, currentPage) {
        isLoading = true
        val bmp = pdfStorage.renderSinglePageBitmap(
            filePath = book.pdfFilePath,
            pageIndex = (currentPage - 1).coerceAtLeast(0),
            targetWidthPx = screenWidthPx
        )
        renderedBitmap?.recycle()
        renderedBitmap = bmp
        isLoading = false
    }

    DisposableEffect(book.id) {
        onDispose {
            onSaveProgress(book, currentPage, scrollState.value.toFloat(), elapsedSeconds)
            renderedBitmap?.recycle()
        }
    }

    val progressPct = ((currentPage.toFloat() / totalPages) * 100).toInt().coerceIn(0, 100)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        // Top Reader Bar
        Surface(color = c.surface) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = {
                    onSaveProgress(book, currentPage, scrollState.value.toFloat(), elapsedSeconds)
                    onBack()
                }) {
                    Icon(Icons.Outlined.ArrowForward, contentDescription = "بازگشت", tint = c.primaryText)
                }
                Column(modifier = Modifier.weight(1f).padding(horizontal = 8.dp)) {
                    Text(
                        text = book.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = c.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "صفحه ${PersianDigits.formatNumber(currentPage, prefs.usePersianDigits)} از ${PersianDigits.formatNumber(totalPages, prefs.usePersianDigits)} (${PersianDigits.formatNumber(progressPct, prefs.usePersianDigits)}٪)",
                        style = MaterialTheme.typography.labelMedium,
                        color = c.primaryGold
                    )
                }
                Text(
                    text = PersianDigits.formatTimerClock(elapsedSeconds, prefs.usePersianDigits),
                    style = MaterialTheme.typography.labelMedium,
                    color = c.secondaryText
                )
            }
        }

        LinearProgressIndicator(
            progress = { (currentPage.toFloat() / totalPages).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(3.dp),
            color = c.primaryGold,
            trackColor = c.surface
        )

        // Page Viewport (Memory-safe single-page rendering)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(12.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator(color = c.primaryGold)
            } else if (renderedBitmap != null) {
                Image(
                    bitmap = renderedBitmap!!.asImageBitmap(),
                    contentDescription = "صفحه $currentPage",
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                )
            } else {
                Text("خطا در نمایش این صفحه", color = c.danger)
            }
        }

        // Bottom Page Controls
        Surface(color = c.surface) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { if (currentPage > 1) currentPage -= 1 },
                    enabled = currentPage > 1
                ) {
                    Text("صفحه قبل")
                }

                Text(
                    text = "${PersianDigits.formatNumber(currentPage, prefs.usePersianDigits)} / ${PersianDigits.formatNumber(totalPages, prefs.usePersianDigits)}",
                    fontWeight = FontWeight.SemiBold,
                    color = c.primaryText
                )

                Button(
                    onClick = { if (currentPage < totalPages) currentPage += 1 },
                    enabled = currentPage < totalPages,
                    colors = ButtonDefaults.buttonColors(containerColor = c.primaryGold, contentColor = c.background)
                ) {
                    Text("صفحه بعد")
                }
            }
        }
    }
}
