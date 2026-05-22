package dev.triliumnova.android.ui

import android.webkit.WebView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Badge
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.triliumnova.android.data.local.RecentNoteEntity
import dev.triliumnova.android.data.model.LanguagePreference
import dev.triliumnova.android.data.model.NoteContent
import dev.triliumnova.android.data.model.NoteDto
import dev.triliumnova.android.data.model.ThemePreference
import org.json.JSONArray
import kotlinx.coroutines.launch

private enum class NovaTab {
    Tree,
    Search,
    Today,
    Recent,
    Settings,
}

private enum class LoginMode {
    Token,
    Password,
}

@Composable
fun TriliumNovaApp(
    state: NovaUiState,
    viewModel: NovaViewModel,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val strings = stringsFor(resolveLanguage(state.languagePreference))
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        if (!state.isLoggedIn) {
            LoginScreen(
                isBusy = state.isBusy,
                strings = strings,
                onTokenLogin = viewModel::login,
                onPasswordLogin = viewModel::loginWithPassword,
            )
        } else {
            MainScreen(
                state = state,
                viewModel = viewModel,
                snackbarHostState = snackbarHostState,
                strings = strings,
            )
        }
    }
}

@Composable
private fun LoginScreen(
    isBusy: Boolean,
    strings: NovaStrings,
    onTokenLogin: (String, String) -> Unit,
    onPasswordLogin: (String, String, String?) -> Unit,
) {
    var serverUrl by rememberSaveable { mutableStateOf("") }
    var token by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var totpToken by rememberSaveable { mutableStateOf("") }
    var loginMode by rememberSaveable { mutableStateOf(LoginMode.Token) }
    val secret = if (loginMode == LoginMode.Token) token else password

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text("N", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(24.dp))
        Text("Trilium Nova", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.SemiBold)
        Text(
            strings.connectKnowledgeBase,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(28.dp))
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            LoginMode.entries.forEachIndexed { index, mode ->
                SegmentedButton(
                    selected = loginMode == mode,
                    onClick = { loginMode = mode },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = LoginMode.entries.size),
                ) {
                    Text(if (mode == LoginMode.Token) "ETAPI Token" else strings.passwordLogin)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = serverUrl,
            onValueChange = { serverUrl = it },
            label = { Text(strings.serverAddress) },
            leadingIcon = { Icon(Icons.Rounded.Wifi, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        if (loginMode == LoginMode.Token) {
            OutlinedTextField(
                value = token,
                onValueChange = { token = it },
                label = { Text("ETAPI Token") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text(strings.triliumPassword) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = totpToken,
                onValueChange = { value ->
                    totpToken = value.filter(Char::isDigit).take(6)
                },
                label = { Text(strings.twoFactorCode) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(20.dp))
        Button(
            enabled = !isBusy && serverUrl.isNotBlank() && secret.isNotBlank(),
            onClick = {
                if (loginMode == LoginMode.Token) {
                    onTokenLogin(serverUrl, token)
                } else {
                    onPasswordLogin(serverUrl, password, totpToken.ifBlank { null })
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (isBusy) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
            }
            Text(if (loginMode == LoginMode.Token) strings.connect else strings.loginAndConnect)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainScreen(
    state: NovaUiState,
    viewModel: NovaViewModel,
    snackbarHostState: SnackbarHostState,
    strings: NovaStrings,
) {
    var selectedTab by rememberSaveable { mutableStateOf(NovaTab.Tree) }

    LaunchedEffect(state.isLoggedIn) {
        if (state.isLoggedIn && state.root == null) {
            viewModel.refreshRoot()
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Trilium Nova", style = MaterialTheme.typography.titleMedium)
                        Text(
                            state.session.appVersion.ifBlank { strings.onlineFirst },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::refreshRoot) {
                        Icon(Icons.Rounded.Refresh, contentDescription = strings.refresh)
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (state.selectedNote == null) {
                NavigationBar {
                    NovaTab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = selectedTab == tab,
                            onClick = {
                                selectedTab = tab
                            },
                            icon = { TabIcon(tab) },
                            label = { Text(tabLabel(tab, strings)) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            if (state.selectedNote != null) {
                NoteDetailScreen(
                    content = state.selectedNote,
                    state = state,
                    viewModel = viewModel,
                    strings = strings,
                )
            } else {
                when (selectedTab) {
                    NovaTab.Tree -> TreeScreen(state, viewModel, strings)
                    NovaTab.Search -> SearchScreen(state, viewModel, strings)
                    NovaTab.Today -> TodayScreen(state, viewModel, strings)
                    NovaTab.Recent -> RecentScreen(state.recentNotes, viewModel::openNote, strings)
                    NovaTab.Settings -> SettingsScreen(state, viewModel, strings)
                }
            }
            if (state.isBusy) {
                LinearProgressIndicator(Modifier.fillMaxWidth().align(Alignment.TopCenter))
            }
        }
    }
}

private fun tabLabel(tab: NovaTab, strings: NovaStrings): String =
    when (tab) {
        NovaTab.Tree -> strings.notes
        NovaTab.Search -> strings.search
        NovaTab.Today -> strings.today
        NovaTab.Recent -> strings.recent
        NovaTab.Settings -> strings.settings
    }

@Composable
private fun TabIcon(tab: NovaTab) {
    val icon = when (tab) {
        NovaTab.Tree -> Icons.Rounded.Folder
        NovaTab.Search -> Icons.Rounded.Search
        NovaTab.Today -> Icons.Rounded.CalendarToday
        NovaTab.Recent -> Icons.Rounded.History
        NovaTab.Settings -> Icons.Rounded.Settings
    }
    Icon(icon, contentDescription = null)
}

@Composable
private fun TreeScreen(state: NovaUiState, viewModel: NovaViewModel, strings: NovaStrings) {
    val root = state.root
    Column(Modifier.fillMaxSize()) {
        SectionHeader(
            title = strings.noteTree,
            subtitle = strings.lazyLoadRoot,
            action = {
                FilledTonalButton(onClick = viewModel::refreshRoot) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.refresh)
                }
            },
        )
        if (root == null) {
            EmptyState(strings.treeNotLoaded)
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                item {
                    TreeNodeRow(
                        note = root,
                        depth = 0,
                        expanded = root.noteId in state.expandedNodeIds,
                        childCount = root.childNoteIds.size,
                        onToggle = { viewModel.toggleNode(root.noteId) },
                        onOpen = { viewModel.openNote(root.noteId) },
                        onAdd = { viewModel.createChild(root.noteId, strings.newNote) },
                        strings = strings,
                    )
                }
                state.treeNodes[root.noteId]?.childNoteIds.orEmpty().forEach { childId ->
                    treeItems(childId, 1, state, viewModel, strings)
                }
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.treeItems(
    noteId: String,
    depth: Int,
    state: NovaUiState,
    viewModel: NovaViewModel,
    strings: NovaStrings,
) {
    val note = state.treeNodes[noteId] ?: return
    item(key = noteId) {
        TreeNodeRow(
            note = note,
            depth = depth,
            expanded = noteId in state.expandedNodeIds,
            childCount = note.childNoteIds.size,
            onToggle = { viewModel.toggleNode(noteId) },
            onOpen = { viewModel.openNote(noteId) },
            onAdd = { viewModel.createChild(noteId, strings.newNote) },
            strings = strings,
        )
    }
    if (noteId in state.expandedNodeIds) {
        note.childNoteIds.forEach { childId ->
            treeItems(childId, depth + 1, state, viewModel, strings)
        }
    }
}

@Composable
private fun TreeNodeRow(
    note: NoteDto,
    depth: Int,
    expanded: Boolean,
    childCount: Int,
    onToggle: () -> Unit,
    onOpen: () -> Unit,
    onAdd: () -> Unit,
    strings: NovaStrings,
) {
    val primaryAction = if (childCount > 0) onToggle else onOpen
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = (12 + depth * 18).dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onToggle,
            enabled = childCount > 0,
            modifier = Modifier.size(36.dp),
        ) {
            Icon(
                if (expanded) Icons.Rounded.ExpandMore else Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = if (childCount > 0) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.outline,
            )
        }
        Icon(
            if (note.type == "book") Icons.Rounded.Folder else Icons.AutoMirrored.Rounded.Article,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column(
            Modifier
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = primaryAction)
                .padding(horizontal = 4.dp, vertical = 6.dp),
        ) {
            Text(note.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "${note.type.ifBlank { "note" }} · $childCount ${strings.children}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        FilledTonalIconButton(onClick = onOpen, modifier = Modifier.size(44.dp)) {
            Icon(Icons.Rounded.OpenInFull, contentDescription = strings.openNote)
        }
        IconButton(onClick = onAdd, modifier = Modifier.size(44.dp)) {
            Icon(Icons.Rounded.Add, contentDescription = strings.createChildNote)
        }
    }
}

@Composable
private fun SearchScreen(state: NovaUiState, viewModel: NovaViewModel, strings: NovaStrings) {
    Column(Modifier.fillMaxSize()) {
        SectionHeader(strings.search, strings.searchSubtitle)
        Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = viewModel::updateSearchQuery,
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                label = { Text(strings.searchNotes) },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(10.dp))
            FilledIconButton(onClick = viewModel::search) {
                Icon(Icons.Rounded.Search, contentDescription = strings.search)
            }
        }
        SearchHistoryChips(state, viewModel)
        NoteList(state.searchResults, viewModel::openNote, strings)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SearchHistoryChips(state: NovaUiState, viewModel: NovaViewModel) {
    if (state.searchHistory.isEmpty()) return
    FlowRow(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        state.searchHistory.forEach { history ->
            AssistChip(
                onClick = {
                    viewModel.updateSearchQuery(history.query)
                    viewModel.search()
                },
                label = { Text(history.query, maxLines = 1) },
            )
        }
    }
}

@Composable
private fun TodayScreen(state: NovaUiState, viewModel: NovaViewModel, strings: NovaStrings) {
    Column(Modifier.fillMaxSize()) {
        SectionHeader(
            title = strings.today,
            subtitle = strings.todaySubtitle,
            action = {
                FilledTonalButton(onClick = viewModel::openToday) {
                    Icon(Icons.Rounded.CalendarToday, contentDescription = null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.openToday)
                }
            },
        )
        state.dayNote?.let {
            NoteList(listOf(it), viewModel::openNote, strings)
        } ?: EmptyState(strings.todayEmpty)
    }
}

@Composable
private fun RecentScreen(recentNotes: List<RecentNoteEntity>, onOpen: (String) -> Unit, strings: NovaStrings) {
    Column(Modifier.fillMaxSize()) {
        SectionHeader(strings.recent, strings.recentSubtitle)
        if (recentNotes.isEmpty()) {
            EmptyState(strings.recentEmpty)
        } else {
            LazyColumn {
                items(recentNotes, key = { it.noteId }) { note ->
                    ListItem(
                        headlineContent = { Text(note.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        supportingContent = { Text("${note.type} · ${note.utcDateModified}") },
                        leadingContent = { Icon(Icons.Rounded.History, contentDescription = null) },
                        modifier = Modifier.clickable { onOpen(note.noteId) },
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(state: NovaUiState, viewModel: NovaViewModel, strings: NovaStrings) {
    var showLogoutConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text(strings.settings, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        }
        item {
            SettingsGroup(title = strings.connection, icon = Icons.Rounded.Wifi) {
                SettingsInfoRow(strings.server, state.session.serverUrl.ifBlank { strings.notConnected })
                SettingsInfoRow(strings.triliumVersion, state.session.appVersion.ifBlank { strings.unknown })
                SettingsInfoRow(strings.authMethod, strings.savedEtapiToken)
                Spacer(Modifier.height(10.dp))
                FilledTonalButton(onClick = viewModel::refreshRoot, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Sync, contentDescription = null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.resyncTree)
                }
            }
        }
        item {
            SettingsGroup(title = strings.appearance, icon = Icons.Rounded.Settings) {
                Text(
                    strings.theme,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                ThemeSelector(state.themePreference, viewModel::setTheme, strings)
                Spacer(Modifier.height(14.dp))
                Text(
                    strings.language,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                LanguageSelector(state.languagePreference, viewModel::setLanguage, strings)
            }
        }
        item {
            SettingsGroup(title = strings.localData, icon = Icons.Rounded.Storage) {
                SettingsInfoRow(strings.recentCache, "${state.recentNotes.size} ${strings.itemCountSuffix}")
                SettingsInfoRow(strings.searchHistory, "${state.searchHistory.size} ${strings.itemCountSuffix}")
                SettingsInfoRow(strings.expandedState, "${state.expandedNodeIds.size} ${strings.nodeCountSuffix}")
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = viewModel::clearRecentCache,
                        enabled = state.recentNotes.isNotEmpty(),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.clearRecent)
                    }
                    FilledTonalButton(
                        onClick = viewModel::clearSearchHistory,
                        enabled = state.searchHistory.isNotEmpty(),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.clearSearch)
                    }
                }
                Spacer(Modifier.height(8.dp))
                FilledTonalButton(
                    onClick = viewModel::collapseAllNodes,
                    enabled = state.expandedNodeIds.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.ExpandMore, contentDescription = null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.collapseAllNodes)
                }
            }
        }
        item {
            SettingsGroup(title = strings.featureStatus, icon = Icons.Rounded.Info) {
                SettingsInfoRow(strings.syncMode, strings.onlineFirstCache)
                SettingsInfoRow(strings.textNotes, strings.textNotesStatus)
                SettingsInfoRow(strings.protectedComplexTypes, strings.readonlyUnsupportedStatus)
            }
        }
        item {
            SettingsGroup(title = strings.account, icon = Icons.AutoMirrored.Rounded.Logout) {
                Text(
                    strings.logoutHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                FilledTonalButton(onClick = { showLogoutConfirm = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.logout)
                }
            }
        }
    }

    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            title = { Text(strings.logoutTitle) },
            text = { Text(strings.logoutBody) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutConfirm = false
                        viewModel.logout()
                    },
                ) { Text(strings.logout) }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutConfirm = false }) { Text(strings.cancel) }
            },
        )
    }
}

@Composable
private fun SettingsGroup(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable ColumnScope.() -> Unit,
) {
    ElevatedCard(
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(10.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(14.dp))
            content()
        }
    }
}

@Composable
private fun SettingsInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(104.dp),
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ThemeSelector(selected: ThemePreference, onSelect: (ThemePreference) -> Unit, strings: NovaStrings) {
    SingleChoiceSegmentedButtonRow {
        ThemePreference.entries.forEachIndexed { index, preference ->
            SegmentedButton(
                selected = selected == preference,
                onClick = { onSelect(preference) },
                shape = SegmentedButtonDefaults.itemShape(index, ThemePreference.entries.size),
            ) {
                Text(
                    when (preference) {
                        ThemePreference.System -> strings.system
                        ThemePreference.Light -> strings.light
                        ThemePreference.Dark -> strings.dark
                    },
                )
            }
        }
    }
}

@Composable
private fun LanguageSelector(
    selected: LanguagePreference,
    onSelect: (LanguagePreference) -> Unit,
    strings: NovaStrings,
) {
    SingleChoiceSegmentedButtonRow {
        LanguagePreference.entries.forEachIndexed { index, preference ->
            SegmentedButton(
                selected = selected == preference,
                onClick = { onSelect(preference) },
                shape = SegmentedButtonDefaults.itemShape(index, LanguagePreference.entries.size),
            ) {
                Text(
                    when (preference) {
                        LanguagePreference.System -> strings.followSystem
                        LanguagePreference.ZhHans -> strings.simplifiedChinese
                        LanguagePreference.English -> strings.english
                    },
                )
            }
        }
    }
}

@Composable
private fun NoteList(notes: List<NoteDto>, onOpen: (String) -> Unit, strings: NovaStrings) {
    if (notes.isEmpty()) {
        EmptyState(strings.noResults)
        return
    }
    LazyColumn {
        items(notes, key = { it.noteId }) { note ->
            ListItem(
                headlineContent = { Text(note.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                supportingContent = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${note.type} · ${note.utcDateModified}")
                        if (note.isProtected) {
                            Spacer(Modifier.width(8.dp))
                            Badge { Text(strings.protected) }
                        }
                    }
                },
                leadingContent = { Icon(Icons.AutoMirrored.Rounded.Article, contentDescription = null) },
                modifier = Modifier.clickable { onOpen(note.noteId) },
            )
            HorizontalDivider()
        }
    }
}

@Composable
private fun NoteDetailScreen(
    content: NoteContent,
    state: NovaUiState,
    viewModel: NovaViewModel,
    strings: NovaStrings,
) {
    var title by remember(content.note.noteId) { mutableStateOf(content.note.title) }
    var editMode by remember(content.note.noteId) { mutableStateOf(false) }
    var webView by remember { mutableStateOf<WebView?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var currentHtml by remember(content.note.noteId, content.html) { mutableStateOf(content.html) }
    val scope = rememberCoroutineScope()
    val canEdit = !content.note.isProtected && content.note.type == "text"

    BackHandler(onBack = viewModel::closeNote)

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = viewModel::closeNote) {
                    Icon(Icons.Rounded.Close, contentDescription = strings.close)
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    readOnly = !editMode,
                    label = { Text(strings.title) },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.Title, contentDescription = null) },
                    modifier = Modifier.weight(1f),
                )
            }
        },
        bottomBar = {
            Column(Modifier.background(MaterialTheme.colorScheme.surfaceContainerLow)) {
                if (!canEdit) {
                    Text(
                        strings.unsupportedType + content.note.type,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilledTonalButton(
                        enabled = canEdit,
                        onClick = { editMode = !editMode },
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (editMode) strings.preview else strings.edit)
                    }
                    FilledTonalButton(
                        enabled = canEdit && editMode,
                        onClick = {
                            scope.launch {
                                webView?.evaluateJavascript("window.TriliumNova.getHtml();") { encoded ->
                                    decodeJavascriptString(encoded)?.let { html ->
                                        currentHtml = html
                                        viewModel.saveSelectedNote(title, html)
                                        editMode = false
                                    }
                                }
                            }
                        },
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.save)
                    }
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(Icons.Rounded.Delete, contentDescription = strings.delete)
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        content.note.type.ifBlank { "note" },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.surface),
        ) {
            NoteWebView(
                html = currentHtml,
                session = state.session,
                editable = editMode,
                loadAttachment = { attachmentId -> viewModel.repositoryAttachmentResource(attachmentId) },
                modifier = Modifier.fillMaxSize(),
                onWebViewReady = { webView = it },
            )
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(strings.deleteNoteTitle) },
            text = { Text(strings.deleteNoteBodyPrefix + content.note.title + strings.deleteNoteBodySuffix) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    viewModel.deleteSelectedNote()
                }) { Text(strings.delete) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text(strings.cancel) }
            },
        )
    }
}

private fun decodeJavascriptString(encoded: String?): String? =
    encoded
        ?.takeUnless { it == "null" || it == "undefined" }
        ?.let { value -> runCatching { JSONArray("[$value]").getString(0) }.getOrNull() }

@Composable
private fun SectionHeader(
    title: String,
    subtitle: String,
    action: @Composable (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        action?.invoke()
    }
}

@Composable
private fun EmptyState(message: String) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
