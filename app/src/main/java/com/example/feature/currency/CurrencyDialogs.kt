package com.example.feature.currency

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.CurrencyCatalog
import com.example.domain.engine.CurrencyInfo
import com.example.ui.icons.CalivIcons
import com.example.ui.localization.LocalAppStrings
import com.example.ui.neumorphic.NeuInsetField
import com.example.ui.theme.LocalNeuColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CurrencyPickerBottomSheet(
    favorites: Set<String>,
    recents: List<String>,
    selectedCode: String,
    onToggleFavorite: (String) -> Unit,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val neu = LocalNeuColors.current
    var query by remember { mutableStateOf("") }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val filtered = remember(query) {
        if (query.isBlank()) CurrencyCatalog.currencies
        else {
            val q = query.trim().lowercase()
            CurrencyCatalog.currencies.filter {
                it.code.lowercase().contains(q) || it.name.lowercase().contains(q)
            }
        }
    }

    val favItems = remember(filtered, favorites) { filtered.filter { it.code in favorites } }
    val recentItems = remember(filtered, recents) {
        recents.mapNotNull { code -> filtered.find { it.code == code && it.code !in favorites } }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = neu.base
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(520.dp)
        ) {
            NeuInsetField(
                cornerRadius = 18.dp,
                depth = 4.dp,
                contentPadding = 12.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = neu.textSecondary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (query.isEmpty()) {
                            Text(
                                text = strings.searchCurrencyHint,
                                style = MaterialTheme.typography.bodyMedium,
                                color = neu.textSecondary
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            cursorBrush = SolidColor(neu.accent),
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = neu.textPrimary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (favItems.isNotEmpty()) {
                    item(contentType = "header") {
                        Text(text = strings.favorites, style = MaterialTheme.typography.labelMedium, color = neu.accent)
                    }
                    items(favItems, key = { "fav_${it.code}" }, contentType = { "currency_row" }) { item ->
                        CurrencyRow(
                            info = item,
                            isSelected = item.code == selectedCode,
                            isFavorite = true,
                            onToggleFavorite = { onToggleFavorite(item.code) },
                            onClick = { onSelect(item.code) }
                        )
                    }
                }
                if (recentItems.isNotEmpty()) {
                    item(contentType = "header") {
                        Text(text = strings.recents, style = MaterialTheme.typography.labelMedium, color = neu.textSecondary)
                    }
                    items(recentItems, key = { "rec_${it.code}" }, contentType = { "currency_row" }) { item ->
                        CurrencyRow(
                            info = item,
                            isSelected = item.code == selectedCode,
                            isFavorite = false,
                            onToggleFavorite = { onToggleFavorite(item.code) },
                            onClick = { onSelect(item.code) }
                        )
                    }
                }
                item(contentType = "header") {
                    Text(text = strings.allCurrencies, style = MaterialTheme.typography.labelMedium, color = neu.textSecondary)
                }
                items(filtered, key = { "all_${it.code}" }, contentType = { "currency_row" }) { item ->
                    CurrencyRow(
                        info = item,
                        isSelected = item.code == selectedCode,
                        isFavorite = item.code in favorites,
                        onToggleFavorite = { onToggleFavorite(item.code) },
                        onClick = { onSelect(item.code) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CurrencyRow(
    info: CurrencyInfo,
    isSelected: Boolean,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit
) {
    val neu = LocalNeuColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (isSelected) neu.accent.copy(alpha = 0.14f) else neu.surfaceElevated)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(text = info.flag, fontSize = 22.sp)
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = info.code,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (isSelected) neu.accent else neu.textPrimary
            )
            Text(
                text = info.name,
                style = MaterialTheme.typography.bodyMedium,
                color = neu.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onToggleFavorite) {
            Icon(
                imageVector = if (isFavorite) Icons.Rounded.Star else CalivIcons.StarOutline,
                contentDescription = null,
                tint = if (isFavorite) neu.accent else neu.textSecondary
            )
        }
    }
}

@Composable
internal fun CustomRateDialog(
    fromCode: String,
    toCode: String,
    initialRate: String,
    hasCustomRate: Boolean,
    onConfirm: (String) -> Boolean,
    onResetToFeed: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val fin = strings.suite.fin
    val neu = LocalNeuColors.current
    var text by remember(initialRate) { mutableStateOf(initialRate) }
    var invalid by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = neu.base,
        title = { Text(fin.customRateDialogTitle, color = neu.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "1 $fromCode = ? $toCode",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = neu.accent
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = {
                        text = it
                        invalid = false
                    },
                    label = { Text(fin.customRateHint) },
                    isError = invalid,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth().testTag("currency_custom_rate_input")
                )
                if (hasCustomRate) {
                    TextButton(
                        onClick = {
                            onResetToFeed()
                            onDismiss()
                        },
                        modifier = Modifier.testTag("currency_reset_rate_btn")
                    ) {
                        Text(fin.resetToDefaultRate, color = neu.error)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (onConfirm(text)) onDismiss() else invalid = true
                },
                modifier = Modifier.testTag("currency_custom_rate_save")
            ) {
                Text(stringResource(android.R.string.ok), color = neu.accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel, color = neu.textSecondary)
            }
        }
    )
}
