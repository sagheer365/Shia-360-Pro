package com.example.ui.components

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.JameelNooriNastaliqFontFamily
import com.example.ui.theme.ScheherazadeNewFontFamily
import com.example.ui.theme.containsUrduScript
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class QuranSavedNote(
    val id: String,
    val content: String,
    val updatedAtMillis: Long,
    val timestampLabel: String
)

/**
 * 100% offline persistent notepad store for Quran screen.
 * Stores a simple list of notes in SharedPreferences AND internal device file storage
 * (`quran_offline_notepad_v1.json`) with instant auto-save on typing and back navigation.
 */
object QuranOfflineNotepadStore {
    private const val PREFS_NAME = "noor_quran_notepad_prefs"
    private const val KEY_ACTIVE_DRAFT = "quran_notepad_active_draft"
    private const val KEY_SAVED_NOTES_JSON = "quran_notepad_saved_notes_json"
    private const val FILE_NAME = "quran_offline_notepad_v1.json"

    private val _activeDraftFlow = MutableStateFlow("")
    val activeDraftFlow: StateFlow<String> = _activeDraftFlow.asStateFlow()

    private val _savedNotesFlow = MutableStateFlow<List<QuranSavedNote>>(emptyList())
    val savedNotesFlow: StateFlow<List<QuranSavedNote>> = _savedNotesFlow.asStateFlow()

    @Volatile
    private var isInitialized = false

    fun ensureLoaded(context: Context) {
        if (isInitialized) return
        synchronized(this) {
            if (isInitialized) return
            val appContext = context.applicationContext
            val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            var draft = prefs.getString(KEY_ACTIVE_DRAFT, null)
            var notesJsonStr = prefs.getString(KEY_SAVED_NOTES_JSON, null)

            val backupFile = File(appContext.filesDir, FILE_NAME)
            if ((draft.isNullOrEmpty() && notesJsonStr.isNullOrEmpty()) && backupFile.exists()) {
                runCatching {
                    val root = JSONObject(backupFile.readText(Charsets.UTF_8))
                    draft = root.optString("activeDraft", "")
                    notesJsonStr = root.optJSONArray("savedNotes")?.toString() ?: "[]"
                }
            }

            val parsedNotes = parseNotesJson(notesJsonStr.orEmpty()).toMutableList()
            val cleanDraft = draft.orEmpty().trim()
            if (cleanDraft.isNotEmpty() && parsedNotes.none { it.content.trim() == cleanDraft }) {
                val now = System.currentTimeMillis()
                val timeLabel = SimpleDateFormat("dd MMM yyyy • hh:mm a", Locale.getDefault()).format(Date(now))
                parsedNotes.add(
                    0,
                    QuranSavedNote(
                        id = "note_$now",
                        content = cleanDraft,
                        updatedAtMillis = now,
                        timestampLabel = timeLabel
                    )
                )
            }

            _activeDraftFlow.value = ""
            _savedNotesFlow.value = parsedNotes
            isInitialized = true
            persistToOfflineMemory(appContext, "", parsedNotes)
        }
    }

    /**
     * Auto-saves a note by [noteId] immediately as the user types or navigates back.
     * If [newContent] is blank, removes the empty placeholder note so blank notes don't clutter the list.
     */
    fun autoSaveNoteById(context: Context, noteId: String, newContent: String) {
        ensureLoaded(context)
        val trimmed = newContent.trim()
        val currentList = _savedNotesFlow.value.toMutableList()
        val existingIdx = currentList.indexOfFirst { it.id == noteId }

        if (trimmed.isEmpty()) {
            if (existingIdx >= 0) {
                currentList.removeAt(existingIdx)
                _savedNotesFlow.value = currentList
                persistToOfflineMemory(context.applicationContext, "", currentList)
            }
            return
        }

        val now = System.currentTimeMillis()
        val timeLabel = SimpleDateFormat("dd MMM yyyy • hh:mm a", Locale.getDefault()).format(Date(now))
        val updatedNote = QuranSavedNote(
            id = noteId,
            content = newContent,
            updatedAtMillis = now,
            timestampLabel = timeLabel
        )
        if (existingIdx >= 0) {
            currentList[existingIdx] = updatedNote
        } else {
            currentList.add(0, updatedNote)
        }
        _savedNotesFlow.value = currentList
        persistToOfflineMemory(context.applicationContext, "", currentList)
    }

    fun updateDraftAndAutoSave(context: Context, newText: String) {
        ensureLoaded(context)
        _activeDraftFlow.value = newText
        persistToOfflineMemory(context.applicationContext, newText, _savedNotesFlow.value)
    }

    fun saveNoteToList(context: Context, textToSave: String = _activeDraftFlow.value): Boolean {
        ensureLoaded(context)
        val trimmed = textToSave.trim()
        if (trimmed.isEmpty()) return false
        val now = System.currentTimeMillis()
        val noteId = "note_$now"
        autoSaveNoteById(context, noteId, trimmed)
        return true
    }

    fun appendSnippetAndSave(context: Context, snippet: String) {
        ensureLoaded(context)
        val cleanSnippet = snippet.trim()
        if (cleanSnippet.isEmpty()) return
        val now = System.currentTimeMillis()
        autoSaveNoteById(context, "note_$now", cleanSnippet)
    }

    fun deleteSavedNote(context: Context, noteId: String) {
        ensureLoaded(context)
        val updated = _savedNotesFlow.value.filterNot { it.id == noteId }
        _savedNotesFlow.value = updated
        persistToOfflineMemory(context.applicationContext, _activeDraftFlow.value, updated)
    }

    private fun persistToOfflineMemory(
        appContext: Context,
        draft: String,
        notes: List<QuranSavedNote>
    ) {
        val notesArray = JSONArray()
        notes.forEach { note ->
            val obj = JSONObject().apply {
                put("id", note.id)
                put("content", note.content)
                put("updatedAtMillis", note.updatedAtMillis)
                put("timestampLabel", note.timestampLabel)
            }
            notesArray.put(obj)
        }
        val notesJsonString = notesArray.toString()

        runCatching {
            appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_ACTIVE_DRAFT, draft)
                .putString(KEY_SAVED_NOTES_JSON, notesJsonString)
                .apply()
        }

        runCatching {
            val root = JSONObject().apply {
                put("activeDraft", draft)
                put("savedNotes", notesArray)
            }
            File(appContext.filesDir, FILE_NAME).writeText(root.toString(), Charsets.UTF_8)
        }
    }

    private fun parseNotesJson(jsonStr: String): List<QuranSavedNote> {
        if (jsonStr.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(jsonStr)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val content = obj.optString("content", "").trim()
                    if (content.isNotEmpty()) {
                        add(
                            QuranSavedNote(
                                id = obj.optString("id", "note_$i"),
                                content = content,
                                updatedAtMillis = obj.optLong("updatedAtMillis", 0L),
                                timestampLabel = obj.optString("timestampLabel", "")
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }
}

private fun containsArabicOrUrduScript(text: String): Boolean {
    for (ch in text) {
        val code = ch.code
        if (code in 0x0600..0x06FF || code in 0x0750..0x077F || code in 0xFB50..0xFDFF || code in 0xFE70..0xFEFF) {
            return true
        }
    }
    return false
}

/**
 * Compact Notepad button for the top-right corner of Quran screens.
 */
@Composable
fun CompactQuranNotepadButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isCircularToolbarStyle: Boolean = false,
    testTagName: String = "quran_notepad_button"
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        QuranOfflineNotepadStore.ensureLoaded(context)
    }
    val savedNotes by QuranOfflineNotepadStore.savedNotesFlow.collectAsStateWithLifecycle()
    val hasSavedContent = savedNotes.isNotEmpty()
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val goldAccent = Color(0xFFD4AF37)

    if (isCircularToolbarStyle) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
            border = BorderStroke(
                width = 1.dp,
                color = if (hasSavedContent) goldAccent.copy(alpha = 0.75f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
            ),
            shadowElevation = 1.dp,
            modifier = modifier
                .size(38.dp)
                .clip(CircleShape)
                .clickable(onClick = onClick)
                .testTag(testTagName)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.EditNote,
                    contentDescription = "Quran Notepad",
                    tint = if (hasSavedContent) goldAccent else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp)
                )
                if (hasSavedContent) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(goldAccent)
                    )
                }
            }
        }
    } else {
        Surface(
            shape = RoundedCornerShape(50),
            color = if (isDark) Color(0xFF1A160B) else Color(0xFFFFF9E6),
            border = BorderStroke(
                width = 1.dp,
                color = if (hasSavedContent) goldAccent else goldAccent.copy(alpha = 0.55f)
            ),
            shadowElevation = 1.dp,
            modifier = modifier
                .clip(RoundedCornerShape(50))
                .clickable(onClick = onClick)
                .testTag(testTagName)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.EditNote,
                    contentDescription = "Quran Notepad",
                    tint = if (isDark) goldAccent else Color(0xFF8C6500),
                    modifier = Modifier.size(17.dp)
                )
                Text(
                    text = "Note",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isDark) goldAccent else Color(0xFF5C4200)
                )
                if (hasSavedContent) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF2E7D32))
                    )
                }
            }
        }
    }
}

/**
 * Simple Quran Offline Notepad Dialog:
 * - Shows a simple saved notes content list with a `+` (Plus) button for creating a new note.
 * - Tapping `+` or any existing note opens a clean text field with zero Save buttons.
 * - Whatever the user types or pastes is automatically saved in offline memory on every change
 *   and when pressing Back (`←` or system Back).
 */
@Composable
fun QuranOfflineNotepadDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        QuranOfflineNotepadStore.ensureLoaded(context)
    }

    val savedNotes by QuranOfflineNotepadStore.savedNotesFlow.collectAsStateWithLifecycle()

    // null = Simple Content List mode; non-null = Active Note ID being edited
    var editingNoteId by remember { mutableStateOf<String?>(null) }
    var editingText by remember { mutableStateOf("") }

    fun finishEditingAndAutoSave() {
        val currentId = editingNoteId
        if (currentId != null) {
            QuranOfflineNotepadStore.autoSaveNoteById(context, currentId, editingText)
            editingNoteId = null
            editingText = ""
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            val currentId = editingNoteId
            if (currentId != null) {
                QuranOfflineNotepadStore.autoSaveNoteById(context, currentId, editingText)
            }
        }
    }

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val crimsonAccent = if (isDark) Color(0xFFEF5350) else Color(0xFF9E0B0F)
    val goldAccent = Color(0xFFD4AF37)

    Dialog(
        onDismissRequest = {
            if (editingNoteId != null) {
                finishEditingAndAutoSave()
            } else {
                onDismiss()
            }
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler(enabled = editingNoteId != null) {
            finishEditingAndAutoSave()
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, goldAccent.copy(alpha = 0.45f)),
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .testTag("quran_notepad_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (editingNoteId == null) {
                    // =========================================================================
                    // MODE 1: SIMPLE CONTENT LIST + PLUS (+) BUTTON FOR NEW NOTE
                    // =========================================================================
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.EditNote,
                                contentDescription = null,
                                tint = crimsonAccent,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "Notes • نوٹ پیڈ",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Plus (+) Button to create a new note
                            Surface(
                                shape = CircleShape,
                                color = crimsonAccent,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        val newId = "note_${System.currentTimeMillis()}"
                                        editingText = ""
                                        editingNoteId = newId
                                    }
                                    .testTag("quran_notepad_new_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "New Note",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("quran_notepad_close_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close Notepad",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    if (savedNotes.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "نیا نوٹ لکھنے کے لیے اوپر + بٹن دبائیں",
                                    fontFamily = JameelNooriNastaliqFontFamily,
                                    fontSize = 19.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Tap + to add a new note (auto-saves on Back)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 160.dp, max = 380.dp)
                                .testTag("quran_notepad_saved_list"),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 4.dp)
                        ) {
                            items(savedNotes, key = { it.id }) { note ->
                                val noteIsRtl = containsArabicOrUrduScript(note.content)
                                val noteFont = when {
                                    containsUrduScript(note.content) -> JameelNooriNastaliqFontFamily
                                    noteIsRtl -> ScheherazadeNewFontFamily
                                    else -> null
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            editingText = note.content
                                            editingNoteId = note.id
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CompositionLocalProvider(
                                            LocalLayoutDirection provides if (noteIsRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                                        ) {
                                            Text(
                                                text = note.content,
                                                fontFamily = noteFont,
                                                fontSize = if (noteFont != null) 17.sp else 14.sp,
                                                lineHeight = if (noteFont != null) 26.sp else 20.sp,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .padding(end = 8.dp)
                                            )
                                        }

                                        IconButton(
                                            onClick = {
                                                QuranOfflineNotepadStore.deleteSavedNote(context, note.id)
                                            },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.DeleteOutline,
                                                contentDescription = "Delete Note",
                                                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // =========================================================================
                    // MODE 2: SIMPLE AUTO-SAVING NOTE INPUT (NO SAVE BUTTON, AUTO-SAVES ON BACK)
                    // =========================================================================
                    val isRtlScript = remember(editingText) {
                        editingText.isBlank() || containsArabicOrUrduScript(editingText)
                    }
                    val editorFontFamily = remember(editingText) {
                        when {
                            containsUrduScript(editingText) -> JameelNooriNastaliqFontFamily
                            containsArabicOrUrduScript(editingText) -> ScheherazadeNewFontFamily
                            else -> null
                        }
                    }
                    val focusRequester = remember { FocusRequester() }
                    LaunchedEffect(editingNoteId) {
                        runCatching { focusRequester.requestFocus() }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(
                                onClick = { finishEditingAndAutoSave() },
                                modifier = Modifier
                                    .size(34.dp)
                                    .testTag("quran_notepad_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back and Auto-Save",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = "واپس (Auto-Save)",
                                fontFamily = JameelNooriNastaliqFontFamily,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.clickable { finishEditingAndAutoSave() }
                            )
                        }

                        IconButton(
                            onClick = {
                                finishEditingAndAutoSave()
                                onDismiss()
                            },
                            modifier = Modifier
                                .size(32.dp)
                                .testTag("quran_notepad_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close Notepad",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    CompositionLocalProvider(
                        LocalLayoutDirection provides if (isRtlScript) LayoutDirection.Rtl else LayoutDirection.Ltr
                    ) {
                        OutlinedTextField(
                            value = editingText,
                            onValueChange = { updated ->
                                editingText = updated
                                editingNoteId?.let { id ->
                                    QuranOfflineNotepadStore.autoSaveNoteById(context, id, updated)
                                }
                            },
                            placeholder = {
                                Text(
                                    text = "یہاں نوٹ لکھیں یا پیسٹ کریں — بیک کرنے پر خودکار محفوظ ہو جائے گا...",
                                    fontFamily = JameelNooriNastaliqFontFamily,
                                    fontSize = 17.sp,
                                    lineHeight = 26.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                )
                            },
                            textStyle = LocalTextStyle.current.copy(
                                fontFamily = editorFontFamily,
                                fontSize = if (editorFontFamily != null) 19.sp else 15.sp,
                                lineHeight = if (editorFontFamily != null) 31.sp else 22.sp,
                                textAlign = if (isRtlScript) TextAlign.Start else TextAlign.Left
                            ),
                            minLines = 7,
                            maxLines = 14,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 190.dp, max = 320.dp)
                                .focusRequester(focusRequester)
                                .testTag("quran_notepad_input")
                        )
                    }
                }
            }
        }
    }
}
