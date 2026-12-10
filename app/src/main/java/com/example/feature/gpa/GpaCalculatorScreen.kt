package com.example.feature.gpa

import android.content.res.Configuration
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.engine.GpaCourseInput
import com.example.domain.engine.GpaScale
import com.example.domain.engine.GradePreset
import com.example.ui.components.AutoShrinkNumberText
import com.example.ui.components.CalivTopBar
import com.example.ui.feedback.LocalFeedbackController
import com.example.ui.icons.CalivIcons
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.LocalUseBanglaDigits
import com.example.ui.localization.localizeDigits
import com.example.ui.neumorphic.NeuButton
import com.example.ui.neumorphic.NeuButtonVariant
import com.example.ui.neumorphic.NeuCard
import com.example.ui.neumorphic.NeuIconButton
import com.example.ui.neumorphic.NeuInsetField
import com.example.ui.neumorphic.NeuToggle
import com.example.ui.theme.LocalNeuColors

@Composable
fun GpaCalculatorScreen(
    onOpenDrawer: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: GpaCalculatorViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val useBanglaDigits = LocalUseBanglaDigits.current
    val clipboard = LocalClipboardManager.current
    val feedback = LocalFeedbackController.current
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    val onCopy: (String) -> Unit = { value ->
        clipboard.setText(AnnotatedString(value.localizeDigits(useBanglaDigits)))
        feedback?.confirm()
        onShowMessage(strings.copiedToClipboard)
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CalivTopBar(
            title = strings.gpa,
            onOpenDrawer = onOpenDrawer,
            actions = {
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
                .widthIn(max = if (isLandscape) 940.dp else 640.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Scale selector: 4.0 vs 5.0
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NeuButton(
                    onClick = { viewModel.selectScale(GpaScale.SCALE_4) },
                    selected = state.scale == GpaScale.SCALE_4,
                    cornerRadius = 16.dp,
                    elevation = 4.dp,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("gpa_scale_4")
                ) { color ->
                    Text(
                        text = strings.gpaScaleUniv,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = color,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    )
                }
                NeuButton(
                    onClick = { viewModel.selectScale(GpaScale.SCALE_5) },
                    selected = state.scale == GpaScale.SCALE_5,
                    cornerRadius = 16.dp,
                    elevation = 4.dp,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("gpa_scale_5")
                ) { color ->
                    Text(
                        text = strings.gpaScaleBoard,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = color,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    )
                }
            }

            if (isLandscape) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    GpaResultAndCumulativeColumn(
                        state = state,
                        viewModel = viewModel,
                        onCopy = onCopy,
                        modifier = Modifier.weight(0.45f)
                    )
                    GpaCourseListColumn(
                        state = state,
                        viewModel = viewModel,
                        modifier = Modifier.weight(0.55f)
                    )
                }
            } else {
                GpaResultAndCumulativeColumn(
                    state = state,
                    viewModel = viewModel,
                    onCopy = onCopy,
                    modifier = Modifier.fillMaxWidth()
                )
                GpaCourseListColumn(
                    state = state,
                    viewModel = viewModel,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }
}

@Composable
private fun GpaResultAndCumulativeColumn(
    state: GpaUiState,
    viewModel: GpaCalculatorViewModel,
    onCopy: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val useBanglaDigits = LocalUseBanglaDigits.current
    val neu = LocalNeuColors.current
    val res = state.result

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero GPA / CGPA Card
        NeuInsetField(
            cornerRadius = 24.dp,
            depth = 5.dp,
            contentPadding = 18.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (res?.cumulativeCgpaFormatted != null) {
                            strings.gpaCumulativeScore
                        } else {
                            strings.gpaTermScore
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = neu.textSecondary
                    )
                    if (res != null) {
                        val copyTarget = res.cumulativeCgpaFormatted ?: res.termGpaFormatted
                        IconButton(
                            onClick = { onCopy(copyTarget) },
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
                }

                if (res == null) {
                    Text(
                        text = strings.gpaEmptyPrompt,
                        style = MaterialTheme.typography.bodyLarge,
                        color = neu.textSecondary.copy(alpha = 0.78f),
                        modifier = Modifier.testTag("gpa_result_text")
                    )
                } else {
                    val mainScore = res.cumulativeCgpaFormatted ?: res.termGpaFormatted
                    val maxStr = if (state.scale == GpaScale.SCALE_4) "4.00" else "5.00"
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AutoShrinkNumberText(
                            text = mainScore.localizeDigits(useBanglaDigits),
                            style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (res.exceedsScale) neu.error else neu.accent,
                            maxFontSize = 42.sp,
                            minFontSize = 24.sp,
                            modifier = Modifier.testTag("gpa_result_text")
                        )
                        Text(
                            text = "/ $maxStr".localizeDigits(useBanglaDigits),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = neu.textSecondary,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }
                    if (res.cumulativeCgpaFormatted != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${strings.gpaTermScore}: ${res.termGpaFormatted}".localizeDigits(useBanglaDigits),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = neu.accentSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(strings.gpaTotalCredits, style = MaterialTheme.typography.labelSmall, color = neu.textSecondary)
                            Text(
                                text = res.totalAllCreditsFormatted.localizeDigits(useBanglaDigits),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                                color = neu.textPrimary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(strings.gpaTotalPoints, style = MaterialTheme.typography.labelSmall, color = neu.textSecondary)
                            Text(
                                text = res.totalQualityPointsFormatted.localizeDigits(useBanglaDigits),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                                color = neu.textPrimary
                            )
                        }
                    }
                }
            }
        }

        // Optional Previous CGPA Card
        NeuCard(cornerRadius = 20.dp, contentPadding = 14.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.gpaCumulativeSection,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = neu.textPrimary
                )
                NeuToggle(
                    checked = state.includeCumulative,
                    onCheckedChange = { viewModel.toggleCumulative() },
                    contentDescription = strings.gpaCumulativeSection,
                    modifier = Modifier.testTag("gpa_cumulative_toggle")
                )
            }
            if (state.includeCumulative) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GpaSmallField(
                        label = strings.gpaPrevCgpa,
                        value = state.prevCgpaText,
                        placeholder = "0.00",
                        onValueChange = viewModel::updatePrevCgpa,
                        modifier = Modifier.weight(1f),
                        testTag = "gpa_prev_cgpa"
                    )
                    GpaSmallField(
                        label = strings.gpaPrevCredits,
                        value = state.prevCreditsText,
                        placeholder = "0",
                        onValueChange = viewModel::updatePrevCredits,
                        modifier = Modifier.weight(1f),
                        testTag = "gpa_prev_credits"
                    )
                }
            }
        }
    }
}

@Composable
private fun GpaCourseListColumn(
    state: GpaUiState,
    viewModel: GpaCalculatorViewModel,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        state.courses.forEachIndexed { index, course ->
            CourseRowCard(
                index = index + 1,
                course = course,
                presets = state.presets,
                onNameChange = { viewModel.updateCourseName(course.id, it) },
                onCreditsChange = { viewModel.updateCourseCredits(course.id, it) },
                onGradePointChange = { viewModel.updateCourseGradePoint(course.id, it) },
                onRemove = { viewModel.removeCourse(course.id) }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            NeuButton(
                onClick = viewModel::addCourse,
                variant = NeuButtonVariant.ACCENT,
                cornerRadius = 16.dp,
                elevation = 4.dp,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("gpa_add_course")
            ) { color ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.gpaAddCourse,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = color
                    )
                }
            }
            NeuButton(
                onClick = viewModel::resetAll,
                variant = NeuButtonVariant.SECONDARY,
                cornerRadius = 16.dp,
                elevation = 4.dp,
                modifier = Modifier.height(50.dp)
            ) { color ->
                Text(
                    text = strings.gpaClearAll,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = color,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }
    }
}

@Composable
private fun CourseRowCard(
    index: Int,
    course: GpaCourseInput,
    presets: List<GradePreset>,
    onNameChange: (String) -> Unit,
    onCreditsChange: (String) -> Unit,
    onGradePointChange: (String) -> Unit,
    onRemove: () -> Unit
) {
    val strings = LocalAppStrings.current
    val useBanglaDigits = LocalUseBanglaDigits.current
    val neu = LocalNeuColors.current

    NeuCard(cornerRadius = 20.dp, contentPadding = 12.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            BasicTextField(
                value = course.name,
                onValueChange = onNameChange,
                singleLine = true,
                cursorBrush = SolidColor(neu.accent),
                textStyle = MaterialTheme.typography.titleSmall.copy(
                    color = neu.textPrimary,
                    fontWeight = FontWeight.Bold
                ),
                decorationBox = { inner ->
                    if (course.name.isEmpty()) {
                        Text(
                            text = "${strings.gpaCourseLabel} $index".localizeDigits(useBanglaDigits),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = neu.textSecondary
                        )
                    }
                    inner()
                },
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = CalivIcons.Clear,
                    contentDescription = strings.delete,
                    tint = neu.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GpaSmallField(
                label = strings.gpaCreditLabel,
                value = course.credits,
                placeholder = "3",
                onValueChange = onCreditsChange,
                modifier = Modifier.weight(1f),
                testTag = "gpa_course_credit_$index"
            )
            GpaSmallField(
                label = strings.gpaGradeLabel,
                value = course.gradePoint,
                placeholder = "4.00",
                onValueChange = onGradePointChange,
                modifier = Modifier.weight(1f),
                testTag = "gpa_course_point_$index"
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Quick-tap letter grade chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            presets.forEach { preset ->
                val isSelected = course.gradePoint == preset.point
                NeuButton(
                    onClick = { onGradePointChange(preset.point) },
                    selected = isSelected,
                    cornerRadius = 10.dp,
                    elevation = 2.dp,
                    modifier = Modifier.height(38.dp)
                ) { color ->
                    Text(
                        text = preset.letter,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = color,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun GpaSmallField(
    label: String,
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val useBanglaDigits = LocalUseBanglaDigits.current
    val neu = LocalNeuColors.current

    NeuInsetField(
        cornerRadius = 14.dp,
        depth = 3.dp,
        contentPadding = 10.dp,
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = neu.textSecondary)
            Spacer(modifier = Modifier.height(2.dp))
            Box(modifier = Modifier.fillMaxWidth()) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder.localizeDigits(useBanglaDigits),
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = neu.textSecondary.copy(alpha = 0.45f),
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    cursorBrush = SolidColor(neu.accent),
                    textStyle = MaterialTheme.typography.titleMedium.copy(
                        color = neu.textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
                )
            }
        }
    }
}
