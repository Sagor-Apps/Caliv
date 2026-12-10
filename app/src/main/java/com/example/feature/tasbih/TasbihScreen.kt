package com.example.feature.tasbih

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.AppLanguage
import com.example.ui.components.CalivChipRow
import com.example.ui.components.CalivStatCard
import com.example.ui.components.CalivTopBar
import com.example.ui.feedback.LocalFeedbackController
import com.example.ui.icons.CalivIcons
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.LocalUseBanglaDigits
import com.example.ui.localization.localizeDigits
import com.example.ui.neumorphic.NeuCard
import com.example.ui.neumorphic.NeuIconButton
import com.example.ui.neumorphic.neuRaised
import com.example.ui.theme.LocalNeuColors

@Composable
fun TasbihScreen(
    onOpenDrawer: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: TasbihViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val isl = strings.suite.islamic
    val lang = strings.language
    val useBanglaDigits = LocalUseBanglaDigits.current
    val neu = LocalNeuColors.current
    val feedback = LocalFeedbackController.current

    val targets = listOf(33, 99, 100, 1000, 0)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val orbScale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = tween(100),
        label = "tasbih_orb_scale"
    )
    val progressRatio = if (state.target > 0) {
        state.count.toFloat() / state.target.toFloat()
    } else 0f
    val animProgress by animateFloatAsState(
        targetValue = progressRatio,
        animationSpec = tween(180),
        label = "tasbih_ring"
    )

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CalivTopBar(
            title = strings.suite.nav.tasbihTitle,
            onOpenDrawer = onOpenDrawer,
            actions = {
                NeuIconButton(
                    icon = CalivIcons.Remove,
                    contentDescription = isl.tasbihUndo,
                    onClick = { viewModel.decrement(); feedback?.tap() },
                    modifier = Modifier.testTag("tasbih_undo_btn")
                )
                NeuIconButton(
                    icon = Icons.Rounded.Refresh,
                    contentDescription = isl.tasbihReset,
                    onClick = { viewModel.resetCurrent(); feedback?.tap() },
                    modifier = Modifier.testTag("tasbih_reset_btn")
                )
                NeuIconButton(
                    icon = CalivIcons.BookmarkAdd,
                    contentDescription = strings.saveToHistory,
                    onClick = {
                        val saved = viewModel.saveSessionToHistory()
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
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CalivChipRow(
                items = DhikrPreset.entries,
                selected = state.selectedPreset,
                labelProvider = { p -> if (lang == AppLanguage.BN) p.titleBn else p.titleEn },
                onSelect = viewModel::selectPreset,
                tagPrefix = "tasbih_preset"
            )

            // Active Dhikr Arabic & translation banner
            NeuCard(cornerRadius = 22.dp, contentPadding = 16.dp, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = state.selectedPreset.arabic,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = neu.accent,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (lang == AppLanguage.BN) state.selectedPreset.titleBn else state.selectedPreset.titleEn,
                    style = MaterialTheme.typography.labelLarge,
                    color = neu.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Target selector
            CalivChipRow(
                items = targets,
                selected = state.target,
                labelProvider = { t -> if (t == 0) isl.tasbihUnlimited else t.toString().localizeDigits(useBanglaDigits) },
                onSelect = viewModel::selectTarget,
                tagPrefix = "tasbih_target"
            )

            // Tactile Circular Orb Tap Area
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .padding(vertical = 8.dp)
                    .size(216.dp)
                    .scale(orbScale)
                    .neuRaised(cornerRadius = 108.dp, elevation = 10.dp)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Button
                    ) {
                        val finishedRound = viewModel.increment()
                        if (finishedRound) feedback?.confirm() else feedback?.tap()
                    }
                    .testTag("tasbih_tap_orb")
            ) {
                val trackColor = neu.divider
                val activeColor = neu.accent
                Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                    drawArc(
                        color = trackColor,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                    )
                    if (animProgress > 0f) {
                        drawArc(
                            color = activeColor,
                            startAngle = -90f,
                            sweepAngle = 360f * animProgress,
                            useCenter = false,
                            style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = state.count.toString().localizeDigits(useBanglaDigits),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = neu.textPrimary,
                        modifier = Modifier.testTag("tasbih_count_text")
                    )
                    val targetStr = if (state.target == 0) "∞" else "/ ${state.target}"
                    Text(
                        text = targetStr.localizeDigits(useBanglaDigits),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = neu.accentSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = isl.tasbihTapToCount,
                        style = MaterialTheme.typography.labelSmall,
                        color = neu.textSecondary
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CalivStatCard(
                    label = isl.tasbihRoundsLabel,
                    value = state.rounds.toString(),
                    highlightAccent = true,
                    modifier = Modifier.weight(1f).testTag("tasbih_rounds_card")
                )
                CalivStatCard(
                    label = isl.tasbihTotalSessionLabel,
                    value = state.totalSessionCount.toString(),
                    modifier = Modifier.weight(1f).testTag("tasbih_total_card")
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
