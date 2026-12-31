package io.github.marckuku.listentime.shared.book

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.marckuku.listentime.core.book.model.AggregatedSearchBook
import io.github.marckuku.listentime.core.book.model.Book
import io.github.marckuku.listentime.core.designsystem.LocalWindowSpec
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_back
import io.github.marckuku.listentime.shared.generated.resources.action_clear
import io.github.marckuku.listentime.shared.generated.resources.book_search_clear_history
import io.github.marckuku.listentime.shared.generated.resources.book_search_empty
import io.github.marckuku.listentime.shared.generated.resources.book_search_hint
import io.github.marckuku.listentime.shared.generated.resources.book_search_history
import io.github.marckuku.listentime.shared.generated.resources.book_search_progress
import io.github.marckuku.listentime.shared.generated.resources.book_search_ready
import io.github.marckuku.listentime.shared.generated.resources.book_search_results_count
import io.github.marckuku.listentime.shared.generated.resources.book_search_source_count
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/**
 * Aggregated multi-source Legado v3 book search screen following `harness/rules/ui.md` §4.2 & §4.3:
 * - Slim 2dp top progress bar directly beneath the search bar while querying sources;
 * - Live searched/total source count and merged source badge per result;
 * - Persists merged origins before opening detail so one-tap source switching works immediately.
 */
@Composable
fun SharedBookSearchScreen(
    graph: AppGraph,
    onBack: () -> Unit,
    onOpenBook: (Book) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spec = LocalWindowSpec.current
    val scope = rememberCoroutineScope()
    val history by graph.books.searchHistory.collectAsState()
    val sources by graph.books.sources.collectAsState()
    val enabledCount = remember(sources) { sources.count { it.enabled && it.isTextSource() } }

    var query by remember { mutableStateOf("") }
    var submittedQuery by remember { mutableStateOf("") }
    var progress by remember { mutableStateOf<SharedBookSearchProgress?>(null) }
    var searchJob by remember { mutableStateOf<Job?>(null) }

    fun submit(keyword: String) {
        val trimmed = keyword.trim()
        if (trimmed.isEmpty()) return
        query = trimmed
        submittedQuery = trimmed
        searchJob?.cancel()
        searchJob = scope.launch {
            graph.books.searchBooks(trimmed).collect { snapshot ->
                progress = snapshot
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose { searchJob?.cancel() }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = spec.pagePadding, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = SharedIcons.Outlined.ArrowBack,
                    contentDescription = stringResource(Res.string.action_back),
                )
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(stringResource(Res.string.book_search_hint)) },
                leadingIcon = {
                    Icon(SharedIcons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                searchJob?.cancel()
                                query = ""
                                submittedQuery = ""
                                progress = null
                            },
                        ) {
                            Icon(
                                imageVector = SharedIcons.Outlined.Close,
                                contentDescription = stringResource(Res.string.action_clear),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(22.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { submit(query) }),
                modifier = Modifier.weight(1f),
            )
        }

        val currentProgress = progress
        if (currentProgress != null && !currentProgress.done && currentProgress.totalSources > 0) {
            LinearProgressIndicator(
                progress = {
                    (currentProgress.completedSources.toFloat() / currentProgress.totalSources.toFloat()).coerceIn(0f, 1f)
                },
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp).height(2.dp),
                drawStopIndicator = {},
            )
        }

        Spacer(Modifier.height(10.dp))

        if (submittedQuery.isEmpty()) {
            Text(
                text = stringResource(Res.string.book_search_ready, enabledCount),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (history.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(Res.string.book_search_history),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = graph.books::clearSearchHistory) {
                        Text(stringResource(Res.string.book_search_clear_history))
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(history, key = { it }) { item ->
                        BookFilterPill(
                            label = item,
                            selected = false,
                            onClick = { submit(item) },
                        )
                    }
                }
            }
        } else {
            val statusText = when {
                currentProgress == null -> stringResource(Res.string.book_search_progress, 0, enabledCount)
                !currentProgress.done -> stringResource(
                    Res.string.book_search_progress,
                    currentProgress.completedSources,
                    currentProgress.totalSources,
                )
                else -> stringResource(Res.string.book_search_results_count, currentProgress.results.size)
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))

            val results = currentProgress?.results.orEmpty()
            if (currentProgress?.done == true && results.isEmpty()) {
                Text(
                    text = stringResource(Res.string.book_search_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 18.dp),
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 84.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(results, key = { "${it.primary.origin}:${it.primary.bookUrl}" }) { item ->
                        BookSearchResultRow(
                            item = item,
                            onClick = {
                                val book = item.primary.toBook().copy(
                                    coverUrl = item.coverUrl ?: item.primary.coverUrl,
                                    intro = item.intro ?: item.primary.intro,
                                    latestChapterTitle = item.latestChapterTitle ?: item.primary.latestChapterTitle,
                                )
                                graph.books.saveSwitchSources(book, item.origins)
                                onOpenBook(book)
                            },
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 66.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.24f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BookSearchResultRow(
    item: AggregatedSearchBook,
    onClick: () -> Unit,
) {
    val previewBook = remember(item) {
        item.primary.toBook().copy(coverUrl = item.coverUrl ?: item.primary.coverUrl)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        BookCoverTile(
            book = previewBook,
            modifier = Modifier.width(52.dp).aspectRatio(3f / 4f),
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Text(
                        text = if (item.origins.size > 1) {
                            stringResource(Res.string.book_search_source_count, item.origins.size)
                        } else {
                            item.primary.originName
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            val meta = buildString {
                if (item.author.isNotBlank()) append(item.author)
                item.kind?.takeIf { it.isNotBlank() }?.let {
                    if (isNotEmpty()) append(" · ")
                    append(it)
                }
            }
            if (meta.isNotBlank()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            item.latestChapterTitle?.takeIf { it.isNotBlank() }?.let { latest ->
                Text(
                    text = latest,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            item.intro?.takeIf { it.isNotBlank() }?.let { intro ->
                Text(
                    text = intro.replace("\n", " ").trim(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
