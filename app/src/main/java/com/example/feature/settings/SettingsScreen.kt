package com.example.feature.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.model.AccentColorOption
import com.example.domain.model.AppLanguage
import com.example.domain.model.ThemeMode
import com.example.ui.components.CalivTopBar
import com.example.ui.icons.CalivIcons
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.LocalUseBanglaDigits
import com.example.ui.localization.localizeDigits
import com.example.ui.neumorphic.NeuButton
import com.example.ui.neumorphic.NeuCard
import com.example.ui.neumorphic.NeuIconButton
import com.example.ui.neumorphic.NeuToggle
import com.example.ui.neumorphic.neuRaised
import com.example.ui.theme.LocalNeuColors
import com.example.ui.theme.accentPaletteSpec

@Composable
fun SettingsScreen(
    onOpenDrawer: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val useBanglaDigits = LocalUseBanglaDigits.current
    val neu = LocalNeuColors.current

    var showClearDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CalivTopBar(
            title = strings.settings,
            onOpenDrawer = onOpenDrawer
        )

        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SectionLabel(strings.appearanceSection)

            // Theme selector (Light first as default)
            NeuCard(cornerRadius = 22.dp, contentPadding = 16.dp) {
                Text(
                    text = strings.themeModeLabel,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = neu.textPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        Triple(ThemeMode.LIGHT, strings.themeLight, CalivIcons.LightMode),
                        Triple(ThemeMode.DARK, strings.themeDark, CalivIcons.DarkMode),
                        Triple(ThemeMode.SYSTEM, strings.themeSystem, CalivIcons.Tune)
                    ).forEach { (mode, label, icon) ->
                        NeuButton(
                            onClick = { viewModel.setThemeMode(mode) },
                            selected = settings.themeMode == mode,
                            cornerRadius = 14.dp,
                            elevation = 3.dp,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("setting_theme_${mode.name}")
                        ) { color ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(horizontal = 6.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = color,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = color,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Accent Color Selector
            NeuCard(cornerRadius = 22.dp, contentPadding = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = CalivIcons.Palette,
                            contentDescription = null,
                            tint = neu.accent,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = strings.suite.util.accentColorLabel,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = neu.textPrimary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(neu.accent.copy(alpha = 0.14f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = accentOptionLabel(settings.accentColor),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = neu.accent
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))

                val options = AccentColorOption.entries
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    options.chunked(3).forEach { rowOptions ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowOptions.forEach { option ->
                                val spec = accentPaletteSpec(option)
                                val swatchColor = if (neu.isDark) spec.darkPrimary else spec.lightPrimary
                                val isSelected = settings.accentColor == option
                                NeuButton(
                                    onClick = { viewModel.setAccentColor(option) },
                                    selected = isSelected,
                                    cornerRadius = 14.dp,
                                    elevation = 3.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("setting_accent_${option.name}")
                                ) { textColor ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(horizontal = 8.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(swatchColor)
                                                .then(
                                                    if (isSelected) {
                                                        Modifier.border(1.5.dp, Color.White, CircleShape)
                                                    } else {
                                                        Modifier
                                                    }
                                                )
                                        ) {
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = CalivIcons.Check,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = accentOptionLabel(option),
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                            ),
                                            color = if (isSelected) neu.accent else textColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Language selector + Bangla digits
            NeuCard(cornerRadius = 22.dp, contentPadding = 16.dp) {
                Text(
                    text = strings.languageLabel,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = neu.textPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NeuButton(
                        onClick = { viewModel.setLanguage(AppLanguage.EN) },
                        selected = settings.language == AppLanguage.EN,
                        cornerRadius = 14.dp,
                        elevation = 3.dp,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("setting_lang_en")
                    ) { color ->
                        Text("English", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = color)
                    }
                    NeuButton(
                        onClick = { viewModel.setLanguage(AppLanguage.BN) },
                        selected = settings.language == AppLanguage.BN,
                        cornerRadius = 14.dp,
                        elevation = 3.dp,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("setting_lang_bn")
                    ) { color ->
                        Text("বাংলা", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = color)
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                ToggleRow(
                    title = strings.banglaDigitsLabel,
                    subtitle = strings.banglaDigitsDesc,
                    checked = settings.useBanglaDigits,
                    onCheckedChange = viewModel::setUseBanglaDigits,
                    testTag = "setting_bangla_digits"
                )
            }

            SectionLabel(strings.feedbackSection)
            NeuCard(cornerRadius = 22.dp, contentPadding = 16.dp) {
                ToggleRow(
                    title = strings.hapticsLabel,
                    subtitle = null,
                    checked = settings.hapticsEnabled,
                    onCheckedChange = viewModel::setHapticsEnabled,
                    testTag = "setting_haptics"
                )
                Spacer(modifier = Modifier.height(12.dp))
                ToggleRow(
                    title = strings.soundLabel,
                    subtitle = null,
                    checked = settings.soundEnabled,
                    onCheckedChange = viewModel::setSoundEnabled,
                    testTag = "setting_sound"
                )
            }

            SectionLabel(strings.calculationSection)
            NeuCard(cornerRadius = 22.dp, contentPadding = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = strings.decimalPrecisionLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = neu.textPrimary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        NeuIconButton(
                            icon = CalivIcons.Remove,
                            contentDescription = "Decrease precision",
                            onClick = { viewModel.setDecimalPrecision(settings.decimalPrecision - 1) },
                            size = 48.dp
                        )
                        Text(
                            text = settings.decimalPrecision.toString().localizeDigits(useBanglaDigits),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = neu.accent
                        )
                        NeuIconButton(
                            icon = Icons.Rounded.Add,
                            contentDescription = "Increase precision",
                            onClick = { viewModel.setDecimalPrecision(settings.decimalPrecision + 1) },
                            size = 48.dp
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                ToggleRow(
                    title = strings.saveHistoryLabel,
                    subtitle = null,
                    checked = settings.historyEnabled,
                    onCheckedChange = viewModel::setHistoryEnabled,
                    testTag = "setting_history_enabled"
                )
            }

            SectionLabel(strings.dataSection)
            NeuCard(
                onClick = { showClearDialog = true },
                cornerRadius = 22.dp,
                contentPadding = 16.dp
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = CalivIcons.DeleteForever,
                        contentDescription = null,
                        tint = neu.error,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.clearAllDataLabel,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = neu.error
                        )
                        Text(
                            text = strings.clearAllDataDesc,
                            style = MaterialTheme.typography.bodyMedium,
                            color = neu.textSecondary
                        )
                    }
                }
            }

            SectionLabel(strings.aboutSection)
            NeuCard(cornerRadius = 22.dp, contentPadding = 16.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .neuRaised(cornerRadius = 14.dp, elevation = 4.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.caliv_app_icon),
                            contentDescription = strings.appName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(14.dp))
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = strings.aboutTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = neu.textPrimary
                        )
                        Text(
                            text = strings.versionLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = neu.accent
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = strings.aboutDescription,
                    style = MaterialTheme.typography.bodyMedium,
                    color = neu.textSecondary
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = neu.base,
            title = { Text(strings.clearDataConfirmTitle, color = neu.textPrimary) },
            text = { Text(strings.clearDataConfirmBody, color = neu.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.clearAllData()
                    showClearDialog = false
                    onShowMessage(strings.dataClearedToast)
                }) {
                    Text(strings.confirm, color = neu.error)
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

@Composable
private fun accentOptionLabel(option: AccentColorOption): String {
    val util = LocalAppStrings.current.suite.util
    return when (option) {
        AccentColorOption.CORAL -> util.accentCoral
        AccentColorOption.BLUE -> util.accentBlue
        AccentColorOption.EMERALD -> util.accentEmerald
        AccentColorOption.INDIGO -> util.accentIndigo
        AccentColorOption.ROSE -> util.accentRose
        AccentColorOption.AMBER -> util.accentAmber
    }
}

@Composable
private fun SectionLabel(title: String) {
    val neu = LocalNeuColors.current
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
        color = neu.accentSecondary,
        modifier = Modifier.padding(start = 4.dp, top = 4.dp)
    )
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val neu = LocalNeuColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = neu.textPrimary
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = neu.textSecondary
                )
            }
        }
        NeuToggle(
            checked = checked,
            onCheckedChange = onCheckedChange,
            contentDescription = title,
            modifier = Modifier.testTag(testTag)
        )
    }
}
