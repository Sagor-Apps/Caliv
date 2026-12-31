package com.example.feature.inheritance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.engine.FaraidEvaluation
import com.example.domain.engine.FaraidHeirRole
import com.example.domain.engine.FaraidRuleStatus
import com.example.domain.engine.FaraidSpouse
import com.example.ui.components.CalivChipRow
import com.example.ui.components.CalivDecimalField
import com.example.ui.components.CalivHeroResultCard
import com.example.ui.components.CalivStepperCard
import com.example.ui.components.CalivTopBar
import com.example.ui.feedback.LocalFeedbackController
import com.example.ui.icons.CalivIcons
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.LocalUseBanglaDigits
import com.example.ui.localization.localizeDigits
import com.example.ui.neumorphic.NeuCard
import com.example.ui.neumorphic.NeuIconButton
import com.example.ui.neumorphic.NeuToggle
import com.example.ui.theme.LocalNeuColors

@Composable
fun InheritanceCalculatorScreen(
    onOpenDrawer: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: InheritanceCalculatorViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val isl = strings.suite.islamic
    val useBanglaDigits = LocalUseBanglaDigits.current
    val neu = LocalNeuColors.current
    val clipboard = LocalClipboardManager.current
    val feedback = LocalFeedbackController.current

    fun roleTitle(role: FaraidHeirRole): String = when (role) {
        FaraidHeirRole.HUSBAND -> isl.faraidHusband
        FaraidHeirRole.WIFE -> isl.faraidWife
        FaraidHeirRole.FATHER -> isl.faraidFather
        FaraidHeirRole.MOTHER -> isl.faraidMother
        FaraidHeirRole.SON -> isl.faraidSons
        FaraidHeirRole.DAUGHTER -> isl.faraidDaughters
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CalivTopBar(
            title = strings.suite.nav.inheritanceTitle,
            onOpenDrawer = onOpenDrawer,
            actions = {
                NeuIconButton(
                    icon = CalivIcons.Clear,
                    contentDescription = strings.suite.nav.resetClear,
                    onClick = { viewModel.clearAll(); feedback?.tap() }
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val eval = state.evaluation
            val valid = eval as? FaraidEvaluation.Valid
            val ruleBadge = valid?.let {
                when (it.ruleStatus) {
                    FaraidRuleStatus.NORMAL -> isl.faraidNormalBadge
                    FaraidRuleStatus.UMARIYYATAN -> isl.faraidUmariyyatanBadge
                    FaraidRuleStatus.AWL -> isl.faraidAwlBadge
                    FaraidRuleStatus.RADD -> isl.faraidRaddBadge
                }
            }
            val emptyOrErrPrompt = when (eval) {
                FaraidEvaluation.Empty -> isl.faraidEmptyEstatePrompt
                FaraidEvaluation.NoHeirsSelected -> isl.faraidSelectHeirsPrompt
                FaraidEvaluation.DeductionsExceedEstate -> isl.faraidDeductionsExceedError
                is FaraidEvaluation.Valid -> ""
            }
            CalivHeroResultCard(
                title = isl.faraidNetEstate,
                value = valid?.netEstateFormatted,
                subtitle = ruleBadge,
                emptyPrompt = emptyOrErrPrompt,
                isError = eval is FaraidEvaluation.DeductionsExceedEstate,
                onCopy = {
                    valid?.let { v ->
                        val summary = v.shares.joinToString("\n") {
                            "${roleTitle(it.role)} (${it.count}): ${it.groupAmountFormatted} (${it.groupFraction} • ${it.percentFormatted})"
                        }
                        clipboard.setText(AnnotatedString(summary.localizeDigits(useBanglaDigits)))
                        feedback?.confirm()
                        onShowMessage(strings.copiedToClipboard)
                    }
                },
                testTag = "faraid_result"
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CalivDecimalField(
                    label = isl.faraidGrossEstate,
                    value = state.grossEstateInput,
                    onValueChange = viewModel::setGrossEstate,
                    modifier = Modifier.weight(1f),
                    testTag = "faraid_gross_input"
                )
                CalivDecimalField(
                    label = isl.faraidDeductions,
                    value = state.deductionsInput,
                    onValueChange = viewModel::setDeductions,
                    modifier = Modifier.weight(1f)
                )
            }

            CalivChipRow(
                items = FaraidSpouse.entries,
                selected = state.spouse,
                labelProvider = { sp ->
                    when (sp) {
                        FaraidSpouse.NONE -> isl.faraidSpouseNone
                        FaraidSpouse.HUSBAND -> isl.faraidHusband
                        FaraidSpouse.WIFE -> isl.faraidWife
                    }
                },
                onSelect = viewModel::selectSpouse,
                tagPrefix = "faraid_spouse"
            )

            if (state.spouse == FaraidSpouse.WIFE) {
                CalivStepperCard(
                    label = isl.faraidWivesCount,
                    value = state.wivesCount,
                    onDecrement = { viewModel.stepWives(-1) },
                    onIncrement = { viewModel.stepWives(1) }
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NeuCard(cornerRadius = 18.dp, contentPadding = 12.dp, modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(isl.faraidFather, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = neu.textPrimary)
                        NeuToggle(
                            checked = state.hasFather,
                            onCheckedChange = viewModel::toggleFather,
                            contentDescription = isl.faraidFather,
                            modifier = Modifier.testTag("faraid_father_toggle")
                        )
                    }
                }
                NeuCard(cornerRadius = 18.dp, contentPadding = 12.dp, modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(isl.faraidMother, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = neu.textPrimary)
                        NeuToggle(
                            checked = state.hasMother,
                            onCheckedChange = viewModel::toggleMother,
                            contentDescription = isl.faraidMother,
                            modifier = Modifier.testTag("faraid_mother_toggle")
                        )
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CalivStepperCard(
                    label = isl.faraidSons,
                    value = state.sonsCount,
                    onDecrement = { viewModel.stepSons(-1) },
                    onIncrement = { viewModel.stepSons(1) },
                    modifier = Modifier.weight(1f).testTag("faraid_sons_stepper")
                )
                CalivStepperCard(
                    label = isl.faraidDaughters,
                    value = state.daughtersCount,
                    onDecrement = { viewModel.stepDaughters(-1) },
                    onIncrement = { viewModel.stepDaughters(1) },
                    modifier = Modifier.weight(1f).testTag("faraid_daughters_stepper")
                )
            }

            if (valid != null) {
                Text(
                    text = isl.faraidBreakdownTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = neu.textPrimary
                )
                valid.shares.forEach { share ->
                    NeuCard(
                        cornerRadius = 18.dp,
                        contentPadding = 14.dp,
                        modifier = Modifier.fillMaxWidth().testTag("faraid_share_${share.role.name}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                val title = if (share.count > 1) "${roleTitle(share.role)} (×${share.count})" else roleTitle(share.role)
                                Text(
                                    text = title.localizeDigits(useBanglaDigits),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = neu.textPrimary
                                )
                                Text(
                                    text = "${share.groupFraction} • ${share.percentFormatted}".localizeDigits(useBanglaDigits),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = neu.accentSecondary
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = share.groupAmountFormatted.localizeDigits(useBanglaDigits),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = neu.accent
                                )
                                if (share.count > 1) {
                                    Text(
                                        text = "${share.perHeirAmountFormatted} ${isl.faraidEachLabel}".localizeDigits(useBanglaDigits),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = neu.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
                if (valid.unallocatedAmountFormatted != null && valid.unallocatedFraction != null) {
                    NeuCard(cornerRadius = 18.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(isl.faraidRemainderTreasury, style = MaterialTheme.typography.bodySmall, color = neu.textSecondary, modifier = Modifier.weight(1f))
                            Text(
                                text = "${valid.unallocatedAmountFormatted} (${valid.unallocatedFraction})".localizeDigits(useBanglaDigits),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = neu.textPrimary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
