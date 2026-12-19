package org.verseplanner.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { VersePlannerApp() }
    }
}

@Composable
private fun VersePlannerApp() {
    val context = LocalContext.current
    val repository = remember { ScriptureRepository(File(context.cacheDir, "scripture")) }
    val readerStore = remember { ReaderStore(context) }
    val recentLanguageStore = remember { RecentLanguageStore(context) }
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var commonReaders by remember { mutableStateOf(readerStore.load()) }
    var readerDraft by remember { mutableStateOf(commonReaders.joinToString("\n")) }
    val selectedReaders = remember {
        mutableStateListOf<String>().apply { addAll(commonReaders) }
    }
    var guestDraft by remember { mutableStateOf("") }
    var startReference by remember { mutableStateOf("Alma 32:28") }
    var languages by remember {
        mutableStateOf(
            listOf(
                LanguageChoice("English", "eng", "en"),
                LanguageChoice("Russian", "rus", "ru"),
                LanguageChoice("Spanish", "spa", "es"),
                LanguageChoice("Chinese (Simplified)", "zhs", "cmn-Hans"),
                LanguageChoice("Chinese (Traditional)", "zho", "cmn-Hant"),
            ),
        )
    }
    var selectedLanguage by remember { mutableStateOf(languages.first()) }
    var recentLanguageCodes by remember { mutableStateOf(recentLanguageStore.load()) }
    var languageMenuExpanded by remember { mutableStateOf(false) }
    var catalogMessage by remember { mutableStateOf<String?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var assignments by remember { mutableStateOf<List<ReaderAssignment>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        runCatching { repository.languages() }
            .onSuccess { loaded ->
                languages = loaded
                selectedLanguage = loaded.firstOrNull { it.websiteCode == selectedLanguage.websiteCode }
                    ?: loaded.firstOrNull { it.websiteCode == "eng" }
                    ?: loaded.first()
                catalogMessage = null
            }
            .onFailure { error ->
                catalogMessage = error.message ?: "Language list unavailable. Showing common languages."
            }
    }

    val recentLanguages = recentLanguageCodes.mapNotNull { code ->
        languages.firstOrNull { it.websiteCode == code }
    }
    val selectLanguage: (LanguageChoice) -> Unit = { language ->
        selectedLanguage = language
        recentLanguageCodes = recentLanguageStore.record(language.websiteCode)
        assignments = emptyList()
    }

    MaterialTheme(
        colorScheme = lightColorScheme(),
    ) {
        Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { contentPadding ->
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(contentPadding).verticalScroll(rememberScrollState()).padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                Text("Verse Planner", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("Assign the next verse to each reader by verse length.")

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Common readers", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text("Enter one name per line, from least experienced to most experienced.")
                        OutlinedTextField(
                            value = readerDraft,
                            onValueChange = { readerDraft = it },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2,
                            label = { Text("Reader names") },
                            placeholder = { Text("Dad\nJoJo\nJakey\nMoMo") },
                        )
                        Button(onClick = {
                            val parsed = readerDraft.lines().map(String::trim).filter(String::isNotEmpty).distinct()
                            val selectedGuests = selectedReaders.filter { it !in commonReaders }
                            commonReaders = parsed
                            readerDraft = parsed.joinToString("\n")
                            selectedReaders.clear()
                            selectedReaders.addAll(parsed + selectedGuests.filter { it !in parsed })
                            readerStore.save(parsed)
                            assignments = emptyList()
                            if (parsed.isEmpty()) {
                                statusMessage = "Add at least one reader."
                            } else {
                                statusMessage = null
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar("Common readers have been updated")
                                }
                            }
                        }) { Text("Save readers") }
                    }
                }

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Session", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text("Language")
                        if (recentLanguages.isNotEmpty()) {
                            Text("Recently used", style = MaterialTheme.typography.bodySmall)
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                recentLanguages.forEach { language ->
                                    FilterChip(
                                        selected = language.websiteCode == selectedLanguage.websiteCode,
                                        onClick = { selectLanguage(language) },
                                        label = { Text(language.name, maxLines = 1) },
                                    )
                                }
                            }
                        }
                        OutlinedButton(onClick = { languageMenuExpanded = true }) {
                            Text(if (selectedLanguage.videoOnly) "${selectedLanguage.name} (video only)" else selectedLanguage.name)
                        }
                        DropdownMenu(
                            expanded = languageMenuExpanded,
                            onDismissRequest = { languageMenuExpanded = false },
                        ) {
                            languages.forEach { language ->
                                DropdownMenuItem(
                                    text = { Text(if (language.videoOnly) "${language.name} (video only)" else language.name) },
                                    enabled = !language.videoOnly,
                                    onClick = {
                                        selectLanguage(language)
                                        languageMenuExpanded = false
                                    },
                                )
                            }
                        }

                        OutlinedTextField(
                            value = startReference,
                            onValueChange = { startReference = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Starting verse") },
                            placeholder = { Text("Alma 32:28") },
                            singleLine = true,
                        )

                        Text("Choose readers", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        if (commonReaders.isEmpty()) Text("Save common readers above to get started.")
                        commonReaders.forEach { reader ->
                            ReaderCheckRow(
                                name = reader,
                                checked = reader in selectedReaders,
                                onCheckedChange = { checked ->
                                    if (checked && reader !in selectedReaders) selectedReaders.add(reader)
                                    if (!checked) selectedReaders.remove(reader)
                                    val orderedCommon = commonReaders.filter { it in selectedReaders }
                                    val guests = selectedReaders.filter { it !in commonReaders }
                                    selectedReaders.clear()
                                    selectedReaders.addAll(orderedCommon + guests)
                                    assignments = emptyList()
                                },
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = guestDraft,
                                onValueChange = { guestDraft = it },
                                modifier = Modifier.weight(1f),
                                label = { Text("Add a guest") },
                                singleLine = true,
                            )
                            Spacer(Modifier.width(8.dp))
                            OutlinedButton(onClick = {
                                val guest = guestDraft.trim()
                                if (guest.isNotEmpty() && guest !in selectedReaders) {
                                    selectedReaders.add(guest)
                                    guestDraft = ""
                                    assignments = emptyList()
                                }
                            }) { Text("Add") }
                        }

                        if (selectedReaders.isNotEmpty()) {
                            SessionOrderEditor(
                                readers = selectedReaders.toList(),
                                commonReaders = commonReaders,
                                onMove = { from, to ->
                                    if (from in selectedReaders.indices && to in selectedReaders.indices && from != to) {
                                        val reader = selectedReaders.removeAt(from)
                                        selectedReaders.add(to, reader)
                                        assignments = emptyList()
                                    }
                                },
                                onRemoveGuest = { reader ->
                                    selectedReaders.remove(reader)
                                    assignments = emptyList()
                                },
                            )
                        }

                        Button(
                            enabled = !loading && selectedReaders.isNotEmpty() && !selectedLanguage.videoOnly,
                            onClick = {
                                val reference = ScriptureReference.parse(startReference)
                                if (reference == null) {
                                    statusMessage = "Enter a Book of Mormon reference such as Alma 32:28."
                                    assignments = emptyList()
                                } else {
                                    loading = true
                                    statusMessage = null
                                    assignments = emptyList()
                                    coroutineScope.launch {
                                        try {
                                            val verses = repository.passage(selectedLanguage, reference, selectedReaders.size)
                                            assignments = VerseAssigner.assign(selectedReaders.toList(), verses, selectedLanguage.localeTag)
                                            statusMessage = null
                                        } catch (error: Exception) {
                                            statusMessage = error.message ?: "Could not create the assignment."
                                        } finally {
                                            loading = false
                                        }
                                    }
                                }
                            },
                        ) { Text(if (loading) "Loading scripture…" else "Assign verses") }
                    }
                }

                catalogMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                statusMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }

                if (assignments.isNotEmpty()) {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Assignments", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            assignments.forEachIndexed { index, assignment ->
                                if (index > 0) HorizontalDivider()
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(assignment.reader, fontWeight = FontWeight.SemiBold)
                                        Text("${assignment.countedVerse.verse.reference.label} · ${assignment.countedVerse.wordCount} words")
                                    }
                                    OutlinedButton(onClick = {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(buildVerseLink(selectedLanguage.websiteCode, assignment.countedVerse.verse.reference)))
                                        runCatching { context.startActivity(intent) }
                                            .onFailure { statusMessage = "Could not open the scripture link." }
                                    }) { Text("Open") }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun SessionOrderEditor(
    readers: List<String>,
    commonReaders: List<String>,
    onMove: (Int, Int) -> Unit,
    onRemoveGuest: (String) -> Unit,
) {
    val listState = rememberLazyListState()
    var draggedReader by remember { mutableStateOf<String?>(null) }
    var draggedOffset by remember { mutableFloatStateOf(0f) }
    val currentReaders by rememberUpdatedState(readers)

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Session order (least experienced first)", style = MaterialTheme.typography.titleSmall)
        Text("Hold the handle and drag to reorder.", style = MaterialTheme.typography.bodySmall)
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxWidth().heightIn(max = 240.dp),
            userScrollEnabled = draggedReader == null,
        ) {
            items(readers, key = { it }) { reader ->
                val isDragged = draggedReader == reader
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem()
                        .graphicsLayer {
                            translationY = if (isDragged) draggedOffset else 0f
                            shadowElevation = if (isDragged) 8.dp.toPx() else 0f
                        }
                        .zIndex(if (isDragged) 1f else 0f)
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("${readers.indexOf(reader) + 1}. $reader", modifier = Modifier.weight(1f), maxLines = 1)
                    if (reader !in commonReaders) {
                        OutlinedButton(onClick = { onRemoveGuest(reader) }) { Text("Remove") }
                    }
                    Text(
                        text = "☰",
                        modifier = Modifier
                            .semantics { contentDescription = "Drag to reorder $reader" }
                            .pointerInput(reader) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        draggedReader = reader
                                        draggedOffset = 0f
                                    },
                                    onDragEnd = {
                                        draggedReader = null
                                        draggedOffset = 0f
                                    },
                                    onDragCancel = {
                                        draggedReader = null
                                        draggedOffset = 0f
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        val activeReader = draggedReader
                                        val visibleItems = listState.layoutInfo.visibleItemsInfo
                                        val activeInfo = visibleItems.firstOrNull { it.key == activeReader }
                                        if (activeReader != null && activeInfo != null) {
                                            val proposedOffset = draggedOffset + dragAmount.y
                                            val draggedCenter = activeInfo.offset + proposedOffset + activeInfo.size / 2f
                                            val crossedItems = visibleItems.filter { item ->
                                                if (item.key == activeReader) return@filter false
                                                val itemCenter = item.offset + item.size / 2f
                                                if (proposedOffset > 0f) {
                                                    item.offset > activeInfo.offset && draggedCenter > itemCenter
                                                } else if (proposedOffset < 0f) {
                                                    item.offset < activeInfo.offset && draggedCenter < itemCenter
                                                } else {
                                                    false
                                                }
                                            }
                                            val crossedItem = if (proposedOffset > 0f) {
                                                crossedItems.maxByOrNull { it.offset }
                                            } else {
                                                crossedItems.minByOrNull { it.offset }
                                            }

                                            if (crossedItem == null) {
                                                draggedOffset = proposedOffset
                                            } else {
                                                val from = currentReaders.indexOf(activeReader)
                                                val to = currentReaders.indexOf(crossedItem.key.toString())
                                                if (from >= 0 && to >= 0 && from != to) {
                                                    draggedOffset = proposedOffset + activeInfo.offset - crossedItem.offset
                                                    onMove(from, to)
                                                } else {
                                                    draggedOffset = proposedOffset
                                                }
                                            }
                                        }
                                    },
                                )
                            },
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun ReaderCheckRow(name: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(name)
    }
}

