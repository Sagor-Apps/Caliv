package com.example.feature.numberwords

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.engine.NumberSystemStandard
import com.example.ui.components.CalivDecimalField
import com.example.ui.components.CalivStatCard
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

@Composable
fun NumberWordsScreen(
    onOpenDrawer: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: NumberWordsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val util = strings.suite.util
    val useBanglaDigits = LocalUseBanglaDigits.current
    val clipboard = LocalClipboardManager.current
    val feedback = LocalFeedbackController.current
    val neu = LocalNeuColors.current

    val copyText: (String) -> Unit = { text ->
        clipboard.setText(AnnotatedString(text))
        feedback?.confirm()
        onShowMessage(strings.copiedToClipboard)
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CalivTopBar(
            title = strings.suite.nav.numberWordsTitle,
            onOpenDrawer = onOpenDrawer,
            actions = {
                NeuIconButton(
                    icon = CalivIcons.DeleteSweep,
                    contentDescription = strings.suite.nav.resetClear,
                    onClick = {
                        viewModel.clear()
                        feedback?.tap()
                    },
                    tint = neu.textSecondary
                )
                NeuIconButton(
                    icon = CalivIcons.BookmarkAdd,
                    contentDescription = strings.saveToHistory,
                    onClick = {
                        val saved = viewModel.saveSnapshotToHistory()
                        onShowMessage(if (saved) strings.savedToHistory else strings.nothingToSave)
                    }
                )
            }
        )

        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NeuButton(
                    onClick = { viewModel.selectStandard(NumberSystemStandard.SOUTH_ASIAN) },
                    selected = state.standard == NumberSystemStandard.SOUTH_ASIAN,
                    cornerRadius = 16.dp,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("nw_std_bd")
                ) { color ->
                    Text(util.nwSystemBd, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = color)
                }
                NeuButton(
                    onClick = { viewModel.selectStandard(NumberSystemStandard.INTERNATIONAL) },
                    selected = state.standard == NumberSystemStandard.INTERNATIONAL,
                    cornerRadius = 16.dp,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("nw_std_intl")
                ) { color ->
                    Text(util.nwSystemIntl, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = color)
                }
            }

            CalivDecimalField(
                label = util.nwInputNumberLabel,
                value = state.inputText,
                onValueChange = viewModel::setInput,
                showClearWhenFilled = true,
                testTag = "nw_input"
            )

            NeuCard(cornerRadius = 18.dp, contentPadding = 12.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = util.nwCurrencyModeLabel,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = neu.textPrimary,
                        modifier = Modifier.weight(1f).padding(end = 10.dp)
                    )
                    NeuToggle(
                        checked = state.currencyMode,
                        onCheckedChange = viewModel::setCurrencyMode,
                        contentDescription = util.nwCurrencyModeLabel,
                        modifier = Modifier.testTag("nw_currency_toggle")
                    )
                }
            }

            val res = state.result
            if (res == null) {
                NeuInsetField(cornerRadius = 22.dp, contentPadding = 18.dp, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = util.nwEmptyPrompt,
                        style = MaterialTheme.typography.bodyMedium,
                        color = neu.textSecondary
                    )
                }
            } else {
                WordsOutputCard(
                    title = util.nwEnglishWordsLabel,
                    words = res.englishWords,
                    accentTitle = true,
                    onCopy = { copyText(res.englishWords) },
                    testTag = "nw_english_result"
                )
                WordsOutputCard(
                    title = util.nwBanglaWordsLabel,
                    words = res.banglaWords,
                    accentTitle = false,
                    onCopy = { copyText(res.banglaWords) },
                    testTag = "nw_bangla_result"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CalivStatCard(
                        label = util.nwGroupingBdLabel,
                        value = res.southAsianGrouped.localizeDigits(useBanglaDigits),
                        highlightAccent = true,
                        modifier = Modifier.weight(1f)
                    )
                    CalivStatCard(
                        label = util.nwGroupingIntlLabel,
                        value = res.internationalGrouped.localizeDigits(useBanglaDigits),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun WordsOutputCard(
    title: String,
    words: String,
    accentTitle: Boolean,
    onCopy: () -> Unit,
    testTag: String
) {
    val neu = LocalNeuColors.current
    NeuCard(cornerRadius = 22.dp, contentPadding = 16.dp, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (accentTitle) neu.accent else neu.accentSecondary
            )
            IconButton(onClick = onCopy, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = CalivIcons.ContentCopy,
                    contentDescription = stringResource(R.string.cd_copy_result),
                    tint = neu.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Text(
            text = words,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
            color = neu.textPrimary,
            modifier = Modifier.testTag(testTag)
        )
    }
}
