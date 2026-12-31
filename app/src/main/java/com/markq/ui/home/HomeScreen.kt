package com.markq.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NoteAlt
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.markq.LocaleHelper
import cn.sysu.kcb.R
import com.markq.core.MarkColor
import com.markq.core.MarkLastModified
import com.markq.core.MarkListFilter
import com.markq.core.MarkPlace
import com.markq.core.MarkTags
import com.markq.core.SyncErrors
import com.markq.data.local.EntryWithAttachments
import com.markq.ui.CompactTopAppBar
import com.markq.ui.ImageViewer
import com.markq.ui.formatWhen
import com.markq.ui.MapsAppChooser
import com.markq.ui.MapsNavTarget
import com.markq.ui.appViewModel
import com.markq.ui.theme.LocalMarkQUiColors
import com.markq.ui.theme.exclusiveHorizontalScroll
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlinx.coroutines.yield

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onAdd: () -> Unit,
    onTemplates: (scope: String) -> Unit,
    onOpen: (String) -> Unit,
    onSettings: () -> Unit,
    onAddIndependent: () -> Unit = onAdd,
    active: Boolean = true,
    vm: HomeViewModel = appViewModel(),
) {
    val entries by vm.entries.collectAsStateWithLifecycle()
    val listsReady by vm.listsReady.collectAsStateWithLifecycle()
    val hasAnyMarks by vm.hasAnyMarks.collectAsStateWithLifecycle()
    val hasCompleted by vm.hasCompleted.collectAsStateWithLifecycle()
    val availableTags by vm.availableTags.collectAsStateWithLifecycle()
    val listFilter by vm.listFilter.collectAsStateWithLifecycle()
    val scopeFilter by vm.scopeFilter.collectAsStateWithLifecycle()
    val searchQuery by vm.searchQuery.collectAsStateWithLifecycle()
    val searchOpen by vm.searchOpen.collectAsStateWithLifecycle()
    val pulling by vm.pulling.collectAsStateWithLifecycle()
    val sync by vm.syncState.collectAsStateWithLifecycle()
    val pendingCount by vm.pendingCount.collectAsStateWithLifecycle()
    val lastSyncEpochMs by vm.lastSyncEpochMs.collectAsStateWithLifecycle()
    val saveHint by vm.saveHint.collectAsStateWithLifecycle()
    val justCompletedNonce by vm.justCompletedNonce.collectAsStateWithLifecycle()
    val ui = LocalMarkQUiColors.current
    val snackbar = remember { SnackbarHostState() }
    var pendingDelete by remember { mutableStateOf<String?>(null) }
    var viewing by remember { mutableStateOf<Pair<File, String>?>(null) }
    var mapsTarget by remember { mutableStateOf<MapsNavTarget?>(null) }
    var syncErrorDetail by remember { mutableStateOf<String?>(null) }
    val searchFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    BackHandler(enabled = active && searchOpen) { vm.closeSearch() }
    LaunchedEffect(searchOpen) {
        if (searchOpen) {
            yield()
            runCatching { searchFocus.requestFocus() }
            keyboard?.show()
        } else {
            keyboard?.hide()
        }
    }

    LaunchedEffect(sync.error) {
        val err = sync.error
        if (err != null && !SyncErrors.isSilent(err)) snackbar.showSnackbar(err)
    }
    LaunchedEffect(saveHint) {
        val msg = saveHint ?: return@LaunchedEffect
        snackbar.showSnackbar(msg)
        vm.consumeSaveHint()
    }
    val completedMoved = stringResource(R.string.completed_moved)
    val completedView = stringResource(R.string.completed_view)
    LaunchedEffect(justCompletedNonce) {
        if (justCompletedNonce == 0) return@LaunchedEffect
        // With actionLabel, Material3 defaults to Indefinite and never auto-dismisses.
        val result = snackbar.showSnackbar(
            message = completedMoved,
            actionLabel = completedView,
            withDismissAction = true,
            duration = SnackbarDuration.Long,
        )
        if (result == SnackbarResult.ActionPerformed) vm.showCompleted()
    }

    val lastSuccess = maxOf(sync.lastSuccessEpochMs, lastSyncEpochMs)
    val statusLine = syncStatusLine(sync.running, sync.error, pendingCount, lastSuccess)
    val statusClick = if (!sync.error.isNullOrBlank() && !SyncErrors.isSilent(sync.error)) {
        { syncErrorDetail = sync.error }
    } else {
        null
    }

    Scaffold(
        topBar = {
            CompactTopAppBar(
                title = stringResource(R.string.app_name),
                subtitle = statusLine,
                onSubtitleClick = statusClick,
                titleContent = {
                    ScopeSwitchRow(
                        selected = scopeFilter,
                        onSelect = vm::setScopeFilter,
                    )
                },
                actions = {
                    IconButton(onClick = vm::refresh, enabled = !sync.running) {
                        Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.sync))
                    }
                    IconButton(onClick = onSettings) {
                        Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.settings))
                    }
                    if (searchOpen) {
                        IconButton(onClick = vm::closeSearch) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.search_close))
                        }
                    } else {
                        IconButton(onClick = vm::openSearch) {
                            Icon(Icons.Default.Search, contentDescription = stringResource(R.string.search_open))
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SmallFloatingActionButton(
                    onClick = { onTemplates(scopeFilter) },
                    containerColor = ui.fab,
                    contentColor = ui.onFab,
                    elevation = FloatingActionButtonDefaults.elevation(
                        defaultElevation = 6.dp,
                        pressedElevation = 8.dp,
                    ),
                ) {
                    Icon(
                        Icons.Filled.NoteAlt,
                        contentDescription = stringResource(R.string.from_template),
                    )
                }
                FloatingActionButton(
                    onClick = {
                        if (scopeFilter == com.markq.core.MarkScope.INDEPENDENT) onAddIndependent() else onAdd()
                    },
                    containerColor = ui.fab,
                    contentColor = ui.onFab,
                    elevation = FloatingActionButtonDefaults.elevation(
                        defaultElevation = 6.dp,
                        pressedElevation = 8.dp,
                    ),
                ) {
                    Icon(Icons.Default.Add, contentDescription = stringResource(R.string.add_mark))
                }
            }
        },
        containerColor = ui.background,
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            if (searchOpen) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = vm::setSearchQuery,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .focusRequester(searchFocus),
                    singleLine = true,
                    label = { Text(stringResource(R.string.search_marks)) },
                    trailingIcon = {
                        IconButton(onClick = vm::closeSearch) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.search_close))
                        }
                    },
                )
            }
            TagFilterRow(
                tags = availableTags,
                selected = listFilter,
                onSelect = vm::setListFilter,
            )
            if (hasAnyMarks) {
                Text(
                    stringResource(R.string.swipe_hint),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = ui.onBackground.copy(alpha = 0.7f),
                )
            }
            PullToRefreshBox(
                isRefreshing = pulling,
                onRefresh = { vm.refresh(fromPull = true) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                if (!listsReady) {
                    Box(Modifier.fillMaxSize())
                } else if (entries.isEmpty()) {
                    Box(
                        Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            when {
                                sync.running && !hasAnyMarks -> stringResource(R.string.syncing)
                                searchQuery.isNotBlank() -> stringResource(R.string.empty_search)
                                listFilter is MarkListFilter.Completed -> stringResource(R.string.empty_completed)
                                listFilter is MarkListFilter.RecentlyDeleted -> stringResource(R.string.empty_recently_deleted)
                                listFilter is MarkListFilter.Tag -> stringResource(R.string.empty_tag_filter)
                                hasCompleted -> stringResource(R.string.empty_active_marks)
                                else -> stringResource(R.string.empty_marks)
                            },
                            color = ui.onBackground.copy(alpha = 0.7f),
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(entries, key = { it.entry.id }) { row ->
                            if (listFilter is MarkListFilter.RecentlyDeleted) {
                                Column {
                                    MarkCard(
                                        row = row,
                                        onOpen = { onOpen(row.entry.id) },
                                        onOpenImage = { file, name -> viewing = file to name },
                                        onOpenMaps = { lat, lng, name ->
                                            mapsTarget = MapsNavTarget(lat, lng, name)
                                        },
                                    )
                                    TextButton(onClick = { vm.restore(row.entry.id) }) {
                                        Text(stringResource(R.string.restore_mark))
                                    }
                                }
                            } else {
                                SwipeMarkRow(
                                    row = row,
                                    onToggleComplete = { vm.complete(row.entry.id) },
                                    onDeleteRequest = { pendingDelete = row.entry.id },
                                    onOpen = { onOpen(row.entry.id) },
                                    onOpenImage = { file, name -> viewing = file to name },
                                    onOpenMaps = { lat, lng, name ->
                                        mapsTarget = MapsNavTarget(lat, lng, name)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val deleteId = pendingDelete
    if (deleteId != null) {
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(R.string.delete_title)) },
            text = { Text(stringResource(R.string.delete_body)) },
            confirmButton = {
                TextButton(onClick = {
                    vm.delete(deleteId)
                    pendingDelete = null
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    val openImage = viewing
    if (openImage != null) {
        ImageViewer(
            model = openImage.first,
            contentDescription = openImage.second,
            onDismiss = { viewing = null },
        )
    }

    MapsAppChooser(
        target = mapsTarget,
        onDismiss = { mapsTarget = null },
    )

    val errorDetail = syncErrorDetail
    if (errorDetail != null) {
        AlertDialog(
            onDismissRequest = { syncErrorDetail = null },
            title = { Text(stringResource(R.string.sync_error_title)) },
            text = { Text(errorDetail) },
            confirmButton = {
                TextButton(onClick = { syncErrorDetail = null }) {
                    Text(stringResource(R.string.ok))
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeMarkRow(
    row: EntryWithAttachments,
    onToggleComplete: () -> Unit,
    onDeleteRequest: () -> Unit,
    onOpen: () -> Unit,
    onOpenImage: (File, String) -> Unit,
    onOpenMaps: (Double, Double, String?) -> Unit,
) {
    val density = LocalDensity.current
    val minDismissPx = with(density) { 160.dp.toPx() }
    val stateHolder = remember { arrayOfNulls<androidx.compose.material3.SwipeToDismissBoxState>(1) }
    val state = rememberSwipeToDismissBoxState(
        positionalThreshold = { distance ->
            maxOf(distance * 0.55f, minDismissPx).coerceAtMost(distance * 0.8f)
        },
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.Settled) return@rememberSwipeToDismissBoxState true
            val travelled = abs(stateHolder[0]?.requireOffset() ?: 0f)
            travelled >= minDismissPx
        },
    )
    stateHolder[0] = state
    LaunchedEffect(state.currentValue, row.entry.id) {
        when (state.currentValue) {
            SwipeToDismissBoxValue.StartToEnd -> {
                onToggleComplete()
                state.snapTo(SwipeToDismissBoxValue.Settled)
            }
            SwipeToDismissBoxValue.EndToStart -> {
                onDeleteRequest()
                state.snapTo(SwipeToDismissBoxValue.Settled)
            }
            else -> Unit
        }
    }
    val completed = row.entry.completed
    var rowWidth by remember { mutableFloatStateOf(1f) }
    SwipeToDismissBox(
        state = state,
        modifier = Modifier.onSizeChanged { rowWidth = it.width.toFloat().coerceAtLeast(1f) },
        backgroundContent = {
            val offset = runCatching { state.requireOffset() }.getOrDefault(0f)
            val fraction = (offset / rowWidth).coerceIn(-1f, 1f)
            val revealingComplete = fraction > 0.02f
            val revealingDelete = fraction < -0.02f
            val color by animateColorAsState(
                when {
                    revealingComplete -> Color(0xFF0B6E4F)
                    revealingDelete -> Color(0xFFB42318)
                    else -> Color.Transparent
                },
                label = "swipe-bg",
            )
            val align = when {
                revealingComplete -> Alignment.CenterStart
                revealingDelete -> Alignment.CenterEnd
                else -> Alignment.Center
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(color)
                    .padding(horizontal = 20.dp),
                contentAlignment = align,
            ) {
                if (abs(fraction) > 0.12f) {
                    if (revealingComplete) {
                        if (completed) {
                            Icon(
                                Icons.AutoMirrored.Filled.Undo,
                                contentDescription = stringResource(R.string.uncomplete),
                                tint = Color.White,
                            )
                        } else {
                            Icon(
                                painterResource(R.drawable.ic_check),
                                contentDescription = stringResource(R.string.complete),
                                tint = Color.White,
                            )
                        }
                    } else if (revealingDelete) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = stringResource(R.string.delete),
                            tint = Color.White,
                        )
                    }
                }
            }
        },
    ) {
        MarkCard(row = row, onOpen = onOpen, onOpenImage = onOpenImage, onOpenMaps = onOpenMaps)
    }
}

@Composable
internal fun MarkCard(
    row: EntryWithAttachments,
    onOpen: () -> Unit,
    onOpenImage: (File, String) -> Unit,
    onOpenMaps: (Double, Double, String?) -> Unit,
) {
    val completed = row.entry.completed
    val ui = LocalMarkQUiColors.current
    val accent = MarkColor.parseArgb(row.entry.color)?.let { Color(it.toInt()) }
    val surface = MaterialTheme.colorScheme.surface
    val container = if (accent != null) {
        accent.copy(alpha = if (completed) 0.12f else 0.22f).compositeOver(surface)
    } else {
        surface
    }
    val textStyle: TextStyle = if (completed) {
        MaterialTheme.typography.bodyLarge.copy(
            textDecoration = TextDecoration.LineThrough,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    } else {
        MaterialTheme.typography.bodyLarge
    }
    val borderColor = when {
        accent == null -> ui.cardBorder
        completed -> accent.copy(alpha = 0.55f)
        else -> accent
    }
    Card(
        onClick = onOpen,
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (completed) 0.72f else 1f),
        colors = CardDefaults.cardColors(containerColor = container),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 4.dp),
        border = BorderStroke(1.5.dp, borderColor),
        shape = RoundedCornerShape(16.dp),
    ) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            Box(
                Modifier
                    .width(8.dp)
                    .fillMaxHeight()
                    .background(accent ?: MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            )
            Column(Modifier.padding(16.dp).weight(1f)) {
                Row(verticalAlignment = Alignment.Top) {
                    if (completed) {
                        Icon(
                            painterResource(R.drawable.ic_check),
                            contentDescription = stringResource(R.string.complete),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(end = 8.dp, top = 2.dp)
                                .size(18.dp),
                        )
                    }
                    Text(
                        text = row.entry.text.ifBlank { stringResource(R.string.no_text) },
                        style = textStyle,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    formatWhen(row.entry.occurredAt),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    if (com.markq.core.MarkScope.isIndependent(row.entry.scope)) {
                        stringResource(R.string.scope_independent)
                    } else {
                        stringResource(R.string.scope_shared)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                row.entry.targetAt?.let { target ->
                    Text(
                        stringResource(R.string.target_time_value, formatWhen(target)),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    stringResource(
                        R.string.last_modified,
                        formatWhen(
                            MarkLastModified.epochMs(
                                row.entry.contentUpdatedAt,
                                row.entry.statusUpdatedAt,
                            ),
                        ),
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    attributionText(row),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val place = MarkPlace.formatOrNull(
                    row.entry.latitude,
                    row.entry.longitude,
                    row.entry.placeName,
                )
                if (place != null) {
                    Spacer(Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable {
                            val lat = row.entry.latitude
                            val lng = row.entry.longitude
                            if (lat != null && lng != null) {
                                onOpenMaps(lat, lng, row.entry.placeName)
                            }
                        },
                    ) {
                        Icon(
                            Icons.Filled.Place,
                            contentDescription = stringResource(R.string.location_open_maps),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            place,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 4.dp),
                        )
                    }
                }
                val tags = remember(row.entry.tags) { MarkTags.decode(row.entry.tags) }
                if (tags.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                    ) {
                        tags.forEach { tag ->
                            Text(
                                tag,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                val images = remember(row.attachments) {
                    row.attachments.filter { it.kind == "image" && !it.localPath.isNullOrBlank() }
                }
                val files = remember(row.attachments) { row.attachments.filter { it.kind != "image" } }
                if (images.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    val context = LocalContext.current
                    val thumbPx = with(LocalDensity.current) { 64.dp.roundToPx() }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        images.take(3).forEach { att ->
                            val path = att.localPath!!
                            AsyncImage(
                                model = remember(path, thumbPx) {
                                    ImageRequest.Builder(context)
                                        .data(File(path))
                                        .size(thumbPx)
                                        .crossfade(false)
                                        .build()
                                },
                                contentDescription = att.name,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clickable { onOpenImage(File(path), att.name) },
                                contentScale = ContentScale.Crop,
                            )
                        }
                    }
                }
                if (files.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        files.joinToString { it.name },
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun attributionText(row: EntryWithAttachments): String {
    val created = row.entry.createdBy
    return if (row.entry.completed) {
        val who = row.entry.completedBy?.takeIf { it.isNotBlank() }
        if (who != null) stringResource(R.string.attr_completed_by, created, who)
        else stringResource(R.string.attr_completed, created)
    } else {
        stringResource(R.string.attr_by, created)
    }
}

@Composable
private fun syncStatusLine(
    running: Boolean,
    error: String?,
    pendingCount: Int,
    lastSuccessEpochMs: Long,
): String {
    return when {
        running -> stringResource(R.string.sync_status_running)
        !error.isNullOrBlank() && !SyncErrors.isSilent(error) -> stringResource(R.string.sync_status_error)
        pendingCount > 0 -> stringResource(R.string.sync_status_pending, pendingCount)
        lastSuccessEpochMs > 0L -> stringResource(R.string.sync_status_last, formatLastSync(lastSuccessEpochMs))
        else -> stringResource(R.string.sync_status_never)
    }
}

private val lastSyncFmt: DateTimeFormatter =
    DateTimeFormatter.ofPattern("HH:mm")
        .withLocale(LocaleHelper.appLocale)
        .withZone(ZoneId.systemDefault())

private val lastSyncDayFmt: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MM-dd HH:mm")
        .withLocale(LocaleHelper.appLocale)
        .withZone(ZoneId.systemDefault())

fun formatLastSync(epochMs: Long): String {
    val then = Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault())
    return if (then.toLocalDate() == java.time.LocalDate.now()) {
        lastSyncFmt.format(then)
    } else {
        lastSyncDayFmt.format(then)
    }
}

@Composable
private fun ScopeSwitchRow(
    selected: String,
    onSelect: (String) -> Unit,
) {
    val ui = LocalMarkQUiColors.current
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ScopeSwitchLabel(
            text = stringResource(R.string.scope_shared_short),
            selected = selected == com.markq.core.MarkScope.SHARED,
            selectedColor = ui.onBar,
            onClick = { onSelect(com.markq.core.MarkScope.SHARED) },
        )
        ScopeSwitchLabel(
            text = stringResource(R.string.scope_independent_short),
            selected = selected == com.markq.core.MarkScope.INDEPENDENT,
            selectedColor = ui.onBar,
            onClick = { onSelect(com.markq.core.MarkScope.INDEPENDENT) },
        )
    }
}

@Composable
private fun ScopeSwitchLabel(
    text: String,
    selected: Boolean,
    selectedColor: Color,
    onClick: () -> Unit,
) {
    Text(
        text = text,
        color = selectedColor.copy(alpha = if (selected) 1f else 0.62f),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = if (selected) androidx.compose.ui.text.font.FontWeight.SemiBold else androidx.compose.ui.text.font.FontWeight.Normal,
        maxLines = 1,
        modifier = Modifier.clickable(onClick = onClick),
    )
}

@Composable
private fun TagFilterRow(
    tags: List<String>,
    selected: MarkListFilter,
    onSelect: (MarkListFilter) -> Unit,
) {
    val scroll = rememberScrollState()
    Row(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .then(Modifier.exclusiveHorizontalScroll(scroll)),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilterChip(
            selected = selected is MarkListFilter.All,
            onClick = { onSelect(MarkListFilter.All) },
            label = { Text(stringResource(R.string.tags_all)) },
        )
        tags.forEach { tag ->
            val active = selected is MarkListFilter.Tag &&
                selected.name.equals(tag, ignoreCase = true)
            FilterChip(
                selected = active,
                onClick = { onSelect(if (active) MarkListFilter.All else MarkListFilter.Tag(tag)) },
                label = { Text(tag) },
            )
        }
        FilterChip(
            selected = selected is MarkListFilter.Completed,
            onClick = { onSelect(MarkListFilter.Completed) },
            label = { Text(stringResource(R.string.filter_completed)) },
        )
        FilterChip(
            selected = selected is MarkListFilter.RecentlyDeleted,
            onClick = { onSelect(MarkListFilter.RecentlyDeleted) },
            label = { Text(stringResource(R.string.filter_recently_deleted)) },
        )
    }
}
