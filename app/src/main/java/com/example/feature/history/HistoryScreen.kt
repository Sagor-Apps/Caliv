package com.example.feature.history

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.model.CalculatorType
import com.example.domain.model.HistoryItem
import com.example.ui.components.CalivTopBar
import com.example.ui.feedback.LocalFeedbackController
import com.example.ui.icons.CalivIcons
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.LocalUseBanglaDigits
import com.example.ui.localization.localizeDigits
import com.example.ui.neumorphic.NeuButton
import com.example.ui.neumorphic.NeuCard
import com.example.ui.neumorphic.NeuIconButton
import com.example.ui.neumorphic.NeuInsetField
import com.example.ui.neumorphic.NeuToggle
import com.example.ui.theme.LocalNeuColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    onOpenDrawer: () -> Unit,
    onReuseCalculator: (CalculatorType) -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: HistoryViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val useBanglaDigits = LocalUseBanglaDigits.current
    val neu = LocalNeuColors.current
    val clipboard = LocalClipboardManager.current
    val feedback = LocalFeedbackController.current

    var showClearDialog by remember { mutableStateOf(false) }
    val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CalivTopBar(
            title = strings.history,
            onOpenDrawer = onOpenDrawer,
            actions = {
                if (!state.isEmptyTotal) {
                    NeuIconButton(
                        icon = CalivIcons.DeleteSweep,
                        contentDescription = stringResource(R.string.cd_clear_history),
                        onClick = { showClearDialog = true },
                        tint = neu.error,
                        modifier = Modifier.testTag("history_clear_all")
                    )
                }
            }
        )

        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // History Saving Option Toggle Card
            NeuCard(
                cornerRadius = 18.dp,
                elevation = 4.dp,
                contentPadding = 12.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = strings.historySavingLabel,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = neu.textPrimary
                        )
                        Text(
                            text = if (state.historySavingEnabled) {
                                strings.historySavingActiveDesc
                            } else {
                                strings.historySavingPausedDesc
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (state.historySavingEnabled) neu.accentSecondary else neu.textSecondary
                        )
                    }
                    NeuToggle(
                        checked = state.historySavingEnabled,
                        onCheckedChange = viewModel::setHistorySavingEnabled,
                        contentDescription = strings.historySavingLabel,
                        modifier = Modifier.testTag("history_saving_toggle")
                    )
                }
            }

            // Search input
            NeuInsetField(
                cornerRadius = 18.dp,
                depth = 4.dp,
                contentPadding = 12.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = stringResource(R.string.cd_search),
                        tint = neu.textSecondary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (state.searchQuery.isEmpty()) {
                            Text(
                                text = strings.searchHistoryHint,
                                style = MaterialTheme.typography.bodyMedium,
                                color = neu.textSecondary
                            )
                        }
                        BasicTextField(
                            value = state.searchQuery,
                            onValueChange = viewModel::setSearchQuery,
                            singleLine = true,
                            cursorBrush = SolidColor(neu.accent),
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = neu.textPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("history_search_field")
                        )
                    }
                }
            }

            // Calculator Type Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NeuButton(
                    onClick = { viewModel.selectTypeFilter(null) },
                    selected = state.selectedType == null,
                    cornerRadius = 14.dp,
                    elevation = 3.dp,
                    modifier = Modifier.height(48.dp)
                ) { color ->
                    val allText = if (state.totalItemCount > 0) {
                        "${strings.allFilter} (${state.totalItemCount})".localizeDigits(useBanglaDigits)
                    } else {
                        strings.allFilter
                    }
                    Text(
                        text = allText,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = color,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    )
                }
                CalculatorType.entries.forEach { type ->
                    NeuButton(
                        onClick = { viewModel.selectTypeFilter(type) },
                        selected = state.selectedType == type,
                        cornerRadius = 14.dp,
                        elevation = 3.dp,
                        modifier = Modifier.height(48.dp)
                    ) { color ->
                        Text(
                            text = strings.calculatorTitle(type),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = color,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )
                    }
                }
            }

            if (state.groups.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = CalivIcons.History,
                            contentDescription = null,
                            tint = neu.textSecondary.copy(alpha = 0.5f),
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = strings.emptyHistoryTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = neu.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = strings.emptyHistorySubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = neu.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                Text(
                    text = strings.tapToReuseHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = neu.textSecondary
                )
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    state.groups.forEach { group ->
                        item(key = "header_${group.bucket.name}", contentType = "history_header") {
                            val title = when (group.bucket) {
                                DateBucket.TODAY -> strings.today
                                DateBucket.YESTERDAY -> strings.yesterday
                                DateBucket.EARLIER -> strings.earlier
                            }
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = neu.accentSecondary,
                                modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                            )
                        }
                        items(group.items, key = { it.id }, contentType = { "history_card" }) { item ->
                            val timeText = remember(item.timestampMs) {
                                timeFormatter.format(Date(item.timestampMs))
                            }
                            SwipeableHistoryCard(
                                item = item,
                                timeText = timeText,
                                categoryLabel = strings.calculatorTitle(item.calculatorType),
                                useBanglaDigits = useBanglaDigits,
                                onTapReuse = {
                                    viewModel.prepareReuse(item)
                                    onReuseCalculator(item.calculatorType)
                                },
                                onCopy = {
                                    clipboard.setText(AnnotatedString(item.result.localizeDigits(useBanglaDigits)))
                                    feedback?.confirm()
                                    onShowMessage(strings.copiedToClipboard)
                                },
                                onDelete = { viewModel.deleteItem(item.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = neu.base,
            title = { Text(strings.clearHistoryConfirmTitle, color = neu.textPrimary) },
            text = { Text(strings.clearHistoryConfirmBody, color = neu.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.clearAll()
                    showClearDialog = false
                }) {
                    Text(strings.clearAll, color = neu.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(strings.cancel, color = neu.textPrimary)
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableHistoryCard(
    item: HistoryItem,
    timeText: String,
    categoryLabel: String,
    useBanglaDigits: Boolean,
    onTapReuse: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit
) {
    val neu = LocalNeuColors.current
    val currentDelete by rememberUpdatedState(onDelete)
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart || value == SwipeToDismissBoxValue.StartToEnd) {
                currentDelete()
                true
            } else {
                false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = {
            Box(
                contentAlignment = Alignment.CenterEnd,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(20.dp))
                    .background(neu.error.copy(alpha = 0.2f))
                    .padding(horizontal = 20.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = stringResource(R.string.cd_delete_item),
                    tint = neu.error
                )
            }
        }
    ) {
        NeuCard(
            onClick = onTapReuse,
            cornerRadius = 20.dp,
            elevation = 4.dp,
            contentPadding = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("history_item_${item.id}")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(neu.accent.copy(alpha = 0.14f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = categoryLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = neu.accent
                        )
                    }
                    Text(
                        text = timeText.localizeDigits(useBanglaDigits),
                        style = MaterialTheme.typography.labelSmall,
                        color = neu.textSecondary
                    )
                }

                IconButton(
                    onClick = onCopy,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = CalivIcons.ContentCopy,
                        contentDescription = stringResource(R.string.cd_copy_result),
                        tint = neu.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = item.expression.localizeDigits(useBanglaDigits),
                style = MaterialTheme.typography.bodyMedium,
                color = neu.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "= ${item.result}".localizeDigits(useBanglaDigits),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = neu.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
