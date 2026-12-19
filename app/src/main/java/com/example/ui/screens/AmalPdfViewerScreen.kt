package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.LruCache
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AmalTozihRepository
import com.example.ui.components.AdaptiveScreenBox
import com.example.ui.components.adaptiveCenteredHorizontalPadding
import com.example.ui.components.adaptiveMaxWidth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs

private class PdfRendererHolder(
    val fileDescriptor: ParcelFileDescriptor,
    val renderer: PdfRenderer
) {
    val mutex = Mutex()
    @Volatile
    private var isClosed: Boolean = false
    val pageCount: Int = renderer.pageCount

    // Cache rendered bitmaps (~32 MB max in KB units) for smooth scrolling without native heap bloat
    val bitmapCache = object : LruCache<Int, Bitmap>(32 * 1024) {
        override fun sizeOf(key: Int, value: Bitmap): Int =
            (value.allocationByteCount / 1024).coerceAtLeast(1)
    }

    suspend fun renderPage(pageIndex: Int, renderWidthPx: Int = 1360): Bitmap? =
        withContext(Dispatchers.IO) {
            if (isClosed || pageIndex !in 0 until pageCount) return@withContext null
            synchronized(bitmapCache) {
                bitmapCache.get(pageIndex)?.let { cached ->
                    if (!cached.isRecycled) return@withContext cached
                }
            }
            mutex.withLock {
                if (isClosed) return@withLock null
                synchronized(bitmapCache) {
                    bitmapCache.get(pageIndex)?.let { cached ->
                        if (!cached.isRecycled) return@withLock cached
                    }
                }
                var bitmap: Bitmap? = null
                runCatching {
                    renderer.openPage(pageIndex).use { page ->
                        val aspect = if (page.width > 0) page.height.toFloat() / page.width.toFloat() else 1.45f
                        val width = renderWidthPx.coerceIn(720, 2160)
                        val height = (width * aspect).toInt().coerceAtLeast(1)
                        // Android PdfRenderer.Page.render() strictly requires ARGB_8888 (RGB_565 throws IllegalArgumentException)
                        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        bitmap = bmp
                        val canvas = Canvas(bmp)
                        canvas.drawColor(android.graphics.Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        synchronized(bitmapCache) {
                            bitmapCache.put(pageIndex, bmp)
                        }
                        bmp
                    }
                }.onFailure {
                    bitmap?.let { failed ->
                        if (!failed.isRecycled) failed.recycle()
                    }
                }.getOrNull()
            }
        }

    fun close() {
        isClosed = true
        synchronized(bitmapCache) {
            bitmapCache.evictAll()
        }
        runCatching { renderer.close() }
        runCatching { fileDescriptor.close() }
    }
}

private suspend fun prepareCachedPdfFile(
    context: Context,
    forceOverwrite: Boolean = false
): File = withContext(Dispatchers.IO) {
    val cacheRoot = context.cacheDir
    if (!cacheRoot.exists()) {
        cacheRoot.mkdirs()
    }
    val outFile = File(cacheRoot, AmalTozihRepository.PDF_ASSET_NAME)
    if (forceOverwrite || !outFile.exists() || outFile.length() < 100_000L) {
        val tmpFile = File(cacheRoot, "${AmalTozihRepository.PDF_ASSET_NAME}.tmp")
        runCatching {
            if (tmpFile.exists()) tmpFile.delete()
            context.assets.open(AmalTozihRepository.PDF_ASSET_NAME).use { input ->
                FileOutputStream(tmpFile).use { output ->
                    input.copyTo(output, bufferSize = 32 * 1024)
                    output.flush()
                }
            }
            if (outFile.exists()) outFile.delete()
            if (!tmpFile.renameTo(outFile)) {
                tmpFile.copyTo(outFile, overwrite = true)
                tmpFile.delete()
            }
        }.onFailure { err ->
            runCatching { tmpFile.delete() }
            throw err
        }
    }
    outFile
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AmalPdfViewerScreen(
    initialPageNumber: Int,
    selectedTitle: String = "",
    selectedQuestion: String = "",
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var pdfHolder by remember { mutableStateOf<PdfRendererHolder?>(null) }
    var isLoadingPdf by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }

    val safeTargetPage = initialPageNumber.coerceIn(1, AmalTozihRepository.TOTAL_PDF_PAGES)
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = (safeTargetPage - 1).coerceAtLeast(0)
    )

    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffsetX by remember { mutableFloatStateOf(0f) }
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    var showJumpDialog by remember { mutableStateOf(false) }
    var jumpInputText by remember { mutableStateOf(safeTargetPage.toString()) }

    LaunchedEffect(Unit) {
        isLoadingPdf = true
        loadError = null
        val openResult = runCatching {
            val file = prepareCachedPdfFile(context, forceOverwrite = false)
            val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            val renderer = PdfRenderer(pfd)
            PdfRendererHolder(pfd, renderer)
        }.recoverCatching {
            val freshFile = prepareCachedPdfFile(context, forceOverwrite = true)
            val pfd = ParcelFileDescriptor.open(freshFile, ParcelFileDescriptor.MODE_READ_ONLY)
            val renderer = PdfRenderer(pfd)
            PdfRendererHolder(pfd, renderer)
        }
        openResult.onSuccess { holder ->
            pdfHolder = holder
            isLoadingPdf = false
            val targetIdx = (safeTargetPage - 1).coerceIn(0, (holder.pageCount - 1).coerceAtLeast(0))
            listState.scrollToItem(targetIdx)
        }.onFailure { err ->
            isLoadingPdf = false
            loadError = err.localizedMessage ?: "PDF فائل کھولنے میں دشواری پیش آئی"
        }
    }

    LaunchedEffect(initialPageNumber, pdfHolder) {
        val holder = pdfHolder ?: return@LaunchedEffect
        val targetIdx = (initialPageNumber - 1).coerceIn(0, (holder.pageCount - 1).coerceAtLeast(0))
        listState.scrollToItem(targetIdx)
    }

    DisposableEffect(Unit) {
        onDispose {
            pdfHolder?.close()
        }
    }

    val totalPages = pdfHolder?.pageCount ?: AmalTozihRepository.TOTAL_PDF_PAGES
    val currentVisiblePage by remember {
        derivedStateOf {
            (listState.firstVisibleItemIndex + 1).coerceIn(1, totalPages)
        }
    }

    fun updateZoom(newScale: Float) {
        val clamped = newScale.coerceIn(1f, 4f)
        zoomScale = clamped
        if (clamped <= 1.01f) {
            panOffsetX = 0f
        } else {
            val maxPanX = (viewportSize.width * (clamped - 1f)) / 2f
            panOffsetX = panOffsetX.coerceIn(-maxPanX, maxPanX)
        }
    }

    fun jumpToPage(pageNumber: Int) {
        val holder = pdfHolder ?: return
        val targetIdx = (pageNumber - 1).coerceIn(0, (holder.pageCount - 1).coerceAtLeast(0))
        coroutineScope.launch {
            listState.scrollToItem(targetIdx)
        }
    }

    if (showJumpDialog) {
        AlertDialog(
            onDismissRequest = { showJumpDialog = false },
            title = {
                Text(
                    text = "صفحہ نمبر پر جائیں",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        textDirection = TextDirection.Rtl
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Right
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = "۱ سے $totalPages کے درمیان صفحہ نمبر درج کریں:",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            textDirection = TextDirection.Rtl
                        ),
                        textAlign = TextAlign.Right,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = jumpInputText,
                        onValueChange = { value ->
                            jumpInputText = value.filter { it.isDigit() }.take(3)
                        },
                        singleLine = true,
                        label = { Text("صفحہ نمبر (1 - $totalPages)") },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                val parsed = jumpInputText.toIntOrNull()
                                if (parsed != null) {
                                    jumpToPage(parsed)
                                    showJumpDialog = false
                                }
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("amal_pdf_jump_input")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val parsed = jumpInputText.toIntOrNull()
                        if (parsed != null) {
                            jumpToPage(parsed)
                        }
                        showJumpDialog = false
                    },
                    modifier = Modifier.testTag("amal_pdf_jump_confirm")
                ) {
                    Text("جائیں")
                }
            },
            dismissButton = {
                TextButton(onClick = { showJumpDialog = false }) {
                    Text("منسوخ")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = selectedTitle.ifBlank { "توضیح المسائل (اردو PDF)" },
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                textDirection = TextDirection.Rtl
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "صفحہ $currentVisiblePage از $totalPages • زوم ${(zoomScale * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("amal_pdf_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "واپس جائیں"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { updateZoom(zoomScale - 0.5f) },
                        enabled = zoomScale > 1.01f,
                        modifier = Modifier.testTag("amal_pdf_zoom_out")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Remove,
                            contentDescription = "Zoom Out"
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .clickable { updateZoom(1f) }
                            .testTag("amal_pdf_zoom_reset")
                    ) {
                        Text(
                            text = "${(zoomScale * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    IconButton(
                        onClick = { updateZoom(zoomScale + 0.5f) },
                        enabled = zoomScale < 4.0f,
                        modifier = Modifier.testTag("amal_pdf_zoom_in")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Zoom In"
                        )
                    }
                    IconButton(
                        onClick = {
                            jumpInputText = currentVisiblePage.toString()
                            showJumpDialog = true
                        },
                        modifier = Modifier.testTag("amal_pdf_open_jump_dialog")
                    ) {
                        Icon(
                            imageVector = Icons.Default.FindInPage,
                            contentDescription = "صفحہ نمبر منتخب کریں"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 4.dp,
                shadowElevation = 6.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier
                            .adaptiveMaxWidth(860.dp)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                    IconButton(
                        onClick = { jumpToPage((currentVisiblePage - 1).coerceAtLeast(1)) },
                        enabled = currentVisiblePage > 1,
                        modifier = Modifier.testTag("amal_pdf_prev_page")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "پچھلا صفحہ"
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.clickable {
                                jumpInputText = currentVisiblePage.toString()
                                showJumpDialog = true
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MenuBook,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "صفحہ $currentVisiblePage / $totalPages",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }

                        if (currentVisiblePage != safeTargetPage) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clickable { jumpToPage(safeTargetPage) }
                                    .testTag("amal_pdf_return_target_page")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Bookmark,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "مسئلہ صفحہ $safeTargetPage",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }
                    }

                    IconButton(
                        onClick = { jumpToPage((currentVisiblePage + 1).coerceAtMost(totalPages)) },
                        enabled = currentVisiblePage < totalPages,
                        modifier = Modifier.testTag("amal_pdf_next_page")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "اگلا صفحہ"
                        )
                    }
                }
                }
            }
        }
    ) { innerPadding ->
        AdaptiveScreenBox(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color(0xFFECEFF1))
        ) { metrics ->
            val pdfSidePad = adaptiveCenteredHorizontalPadding(
                availableWidth = metrics.maxWidth,
                basePadding = if (metrics.isNarrowPhone) 6.dp else 10.dp,
                maxContentWidth = 860.dp
            )
            Column(modifier = Modifier.fillMaxSize()) {
                if (selectedTitle.isNotBlank() || selectedQuestion.isNotBlank()) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Card(
                            modifier = Modifier
                                .adaptiveMaxWidth(860.dp)
                                .padding(horizontal = if (metrics.isNarrowPhone) 8.dp else 10.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f)
                            )
                        ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    text = "اصل PDF صفحہ $safeTargetPage",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            if (selectedTitle.isNotBlank()) {
                                Text(
                                    text = selectedTitle,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        textDirection = TextDirection.Rtl
                                    ),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    textAlign = TextAlign.Right
                                )
                            }
                        }
                        if (selectedQuestion.isNotBlank()) {
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = selectedQuestion,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    textDirection = TextDirection.Rtl,
                                    lineHeight = 19.sp
                                ),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                textAlign = TextAlign.Right,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    }
                }
            }

            when {
                isLoadingPdf -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator()
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "توضیح المسائل PDF صفحہ $safeTargetPage کھل رہا ہے...",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    textDirection = TextDirection.Rtl
                                )
                            )
                        }
                    }
                }

                loadError != null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = loadError ?: "",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                pdfHolder != null -> {
                    val holder = pdfHolder!!
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clipToBounds()
                            .onSizeChanged { viewportSize = it }
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        if (zoomScale > 1.05f) {
                                            updateZoom(1f)
                                        } else {
                                            updateZoom(2.25f)
                                        }
                                    }
                                )
                            }
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    do {
                                        val event = awaitPointerEvent()
                                        val pressedCount = event.changes.count { it.pressed }
                                        if (pressedCount >= 2) {
                                            val zoomChange = event.calculateZoom()
                                            val panChange = event.calculatePan()
                                            if (zoomChange != 1f || panChange.x != 0f || panChange.y != 0f) {
                                                val newScale = (zoomScale * zoomChange).coerceIn(1f, 4f)
                                                zoomScale = newScale
                                                val maxPanX = (viewportSize.width * (newScale - 1f)) / 2f
                                                panOffsetX = (panOffsetX + panChange.x).coerceIn(-maxPanX, maxPanX)
                                                if (abs(panChange.y) > 0.5f) {
                                                    listState.dispatchRawDelta(-panChange.y / newScale)
                                                }
                                                event.changes.forEach { change ->
                                                    if (change.positionChanged()) change.consume()
                                                }
                                            }
                                        } else if (pressedCount == 1 && zoomScale > 1.02f) {
                                            val panChange = event.calculatePan()
                                            if (abs(panChange.x) > 0.5f) {
                                                val maxPanX = (viewportSize.width * (zoomScale - 1f)) / 2f
                                                panOffsetX = (panOffsetX + panChange.x).coerceIn(-maxPanX, maxPanX)
                                            }
                                        }
                                    } while (event.changes.any { it.pressed })
                                }
                            }
                    ) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = zoomScale
                                    scaleY = zoomScale
                                    translationX = panOffsetX
                                }
                                .testTag("amal_pdf_page_list"),
                            contentPadding = PaddingValues(horizontal = pdfSidePad, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(
                                count = holder.pageCount,
                                key = { pageIndex -> pageIndex }
                            ) { pageIndex ->
                                val pageNumber = pageIndex + 1
                                PdfSinglePageCard(
                                    holder = holder,
                                    pageIndex = pageIndex,
                                    pageNumber = pageNumber,
                                    isTargetPage = (pageNumber == safeTargetPage),
                                    highRes = zoomScale > 1.5f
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

@Composable
private fun PdfSinglePageCard(
    holder: PdfRendererHolder,
    pageIndex: Int,
    pageNumber: Int,
    isTargetPage: Boolean,
    highRes: Boolean
) {
    val renderWidth = if (highRes) 1920 else 1360
    var retryToken by remember(holder, pageIndex) { mutableIntStateOf(0) }
    var isFailed by remember(holder, pageIndex, renderWidth, retryToken) { mutableStateOf(false) }
    val bitmap by produceState<Bitmap?>(initialValue = null, holder, pageIndex, renderWidth, retryToken) {
        isFailed = false
        val rendered = holder.renderPage(pageIndex, renderWidthPx = renderWidth)
        if (rendered == null) {
            isFailed = true
        }
        value = rendered
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isTargetPage) {
                    Modifier.border(
                        width = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(10.dp)
                    )
                } else {
                    Modifier
                }
            ),
        shape = RoundedCornerShape(10.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        if (isTargetPage) MaterialTheme.colorScheme.primaryContainer
                        else Color(0xFFF5F7F8)
                    )
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "PDF Page $pageNumber",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isTargetPage) MaterialTheme.colorScheme.onPrimaryContainer else Color(0xFF546E7A)
                )
                Text(
                    text = if (isTargetPage) "★ منتخب مسئلہ — صفحہ نمبر $pageNumber" else "صفحہ نمبر $pageNumber",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (isTargetPage) FontWeight.Bold else FontWeight.Medium,
                        textDirection = TextDirection.Rtl
                    ),
                    color = if (isTargetPage) MaterialTheme.colorScheme.primary else Color(0xFF37474F)
                )
            }

            val bmp = bitmap
            if (bmp != null && !bmp.isRecycled) {
                val aspect = if (bmp.height > 0) bmp.width.toFloat() / bmp.height.toFloat() else 0.7f
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "توضیح المسائل صفحہ $pageNumber",
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(aspect)
                )
            } else if (isFailed) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.70f)
                        .background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "صفحہ $pageNumber لوڈ نہ ہو سکا",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        TextButton(onClick = { retryToken++ }) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "دوبارہ کوشش کریں",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("دوبارہ کوشش کریں")
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.70f)
                        .background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "صفحہ $pageNumber لوڈ ہو رہا ہے...",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.Gray
                        )
                    }
                }
            }
        }
    }
}
