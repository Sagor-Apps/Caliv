package com.example.feature.geometry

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
import com.example.domain.engine.GeometryDimension
import com.example.domain.engine.GeometryMetricKey
import com.example.domain.engine.GeometryResult
import com.example.domain.engine.GeometryShape
import com.example.ui.components.CalivChipRow
import com.example.ui.components.CalivDecimalField
import com.example.ui.components.CalivHeroResultCard
import com.example.ui.components.CalivStatCard
import com.example.ui.components.CalivTopBar
import com.example.ui.feedback.LocalFeedbackController
import com.example.ui.icons.CalivIcons
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.LocalUseBanglaDigits
import com.example.ui.localization.localizeDigits
import com.example.ui.neumorphic.NeuButton
import com.example.ui.neumorphic.NeuIconButton
import com.example.ui.theme.LocalNeuColors

@Composable
fun GeometryCalculatorScreen(
    onOpenDrawer: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: GeometryCalculatorViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val math = strings.suite.math
    val useBanglaDigits = LocalUseBanglaDigits.current
    val clipboard = LocalClipboardManager.current
    val feedback = LocalFeedbackController.current
    val neu = LocalNeuColors.current

    val copyValue: (String) -> Unit = { value ->
        clipboard.setText(AnnotatedString(value.localizeDigits(useBanglaDigits)))
        feedback?.confirm()
        onShowMessage(strings.copiedToClipboard)
    }

    val shapeLabel: (GeometryShape) -> String = { shape ->
        when (shape) {
            GeometryShape.RECTANGLE -> math.geomRect
            GeometryShape.CIRCLE -> math.geomCircle
            GeometryShape.TRIANGLE_BH -> math.geomTriangleBh
            GeometryShape.TRIANGLE_3S -> math.geomTriangle3S
            GeometryShape.TRAPEZOID -> math.geomTrapezoid
            GeometryShape.CUBE -> math.geomCube
            GeometryShape.CUBOID -> math.geomCuboid
            GeometryShape.CYLINDER -> math.geomCylinder
            GeometryShape.SPHERE -> math.geomSphere
            GeometryShape.CONE -> math.geomCone
        }
    }

    val metricLabel: (GeometryMetricKey) -> String = { key ->
        when (key) {
            GeometryMetricKey.AREA -> math.geomAreaLabel
            GeometryMetricKey.PERIMETER -> math.geomPerimeterLabel
            GeometryMetricKey.CIRCUMFERENCE -> math.geomCircumferenceLabel
            GeometryMetricKey.DIAGONAL -> math.geomDiagonalLabel
            GeometryMetricKey.DIAMETER -> math.geomDiameterLabel
            GeometryMetricKey.VOLUME -> math.geomVolumeLabel
            GeometryMetricKey.SURFACE_AREA -> math.geomSurfaceAreaLabel
            GeometryMetricKey.CURVED_AREA -> math.geomCurvedAreaLabel
            GeometryMetricKey.SLANT_HEIGHT -> math.geomSlantHeightLabel
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CalivTopBar(
            title = strings.suite.nav.geometryTitle,
            onOpenDrawer = onOpenDrawer,
            actions = {
                NeuIconButton(
                    icon = CalivIcons.DeleteSweep,
                    contentDescription = strings.suite.nav.resetClear,
                    onClick = {
                        viewModel.clearInputs()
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
                    onClick = { viewModel.selectDimension(GeometryDimension.SHAPE_2D) },
                    selected = state.dimension == GeometryDimension.SHAPE_2D,
                    cornerRadius = 16.dp,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("geom_tab_2d")
                ) { color ->
                    Text(math.geomTab2D, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = color)
                }
                NeuButton(
                    onClick = { viewModel.selectDimension(GeometryDimension.SOLID_3D) },
                    selected = state.dimension == GeometryDimension.SOLID_3D,
                    cornerRadius = 16.dp,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("geom_tab_3d")
                ) { color ->
                    Text(math.geomTab3D, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = color)
                }
            }

            val shapesInDim = GeometryShape.entries.filter { it.dimension == state.dimension }
            CalivChipRow(
                items = shapesInDim,
                selected = state.shape,
                labelProvider = shapeLabel,
                onSelect = viewModel::selectShape,
                tagPrefix = "geom_shape"
            )

            // Dynamic parameter inputs
            val (labelA, labelB, labelC) = when (state.shape) {
                GeometryShape.RECTANGLE -> Triple(math.geomLengthLabel, math.geomWidthLabel, null)
                GeometryShape.CIRCLE -> Triple(math.geomRadiusLabel, null, null)
                GeometryShape.TRIANGLE_BH -> Triple(math.geomBaseLabel, math.geomHeightLabel, null)
                GeometryShape.TRIANGLE_3S -> Triple(math.geomSideALabel, math.geomSideBLabel, math.geomSideCLabel)
                GeometryShape.TRAPEZOID -> Triple(math.geomTopBaseLabel, math.geomBottomBaseLabel, math.geomHeightLabel)
                GeometryShape.CUBE -> Triple(math.geomSideLabel, null, null)
                GeometryShape.CUBOID -> Triple(math.geomLengthLabel, math.geomWidthLabel, math.geomHeightLabel)
                GeometryShape.CYLINDER -> Triple(math.geomRadiusLabel, math.geomHeightLabel, null)
                GeometryShape.SPHERE -> Triple(math.geomRadiusLabel, null, null)
                GeometryShape.CONE -> Triple(math.geomRadiusLabel, math.geomHeightLabel, null)
            }

            CalivDecimalField(
                label = labelA,
                value = state.inputA,
                onValueChange = viewModel::setInputA,
                showClearWhenFilled = true,
                testTag = "geom_input_a"
            )
            if (labelB != null) {
                CalivDecimalField(
                    label = labelB,
                    value = state.inputB,
                    onValueChange = viewModel::setInputB,
                    showClearWhenFilled = true,
                    testTag = "geom_input_b"
                )
            }
            if (labelC != null) {
                CalivDecimalField(
                    label = labelC,
                    value = state.inputC,
                    onValueChange = viewModel::setInputC,
                    showClearWhenFilled = true,
                    testTag = "geom_input_c"
                )
            }

            val valid = state.result as? GeometryResult.Valid
            val isInvalidTriangle = state.result is GeometryResult.InvalidTriangle
            val heroTitle = valid?.let { metricLabel(it.primary.key) }
                ?: if (state.dimension == GeometryDimension.SHAPE_2D) math.geomAreaLabel else math.geomVolumeLabel

            CalivHeroResultCard(
                title = heroTitle,
                value = valid?.primary?.valueFormatted,
                emptyPrompt = if (isInvalidTriangle) math.geomInvalidTriangle else strings.financeEmptyPrompt,
                isError = isInvalidTriangle,
                onCopy = { valid?.primary?.valueFormatted?.let(copyValue) },
                testTag = "geom_result"
            )

            if (valid != null && valid.secondary.isNotEmpty()) {
                valid.secondary.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEachIndexed { idx, m ->
                            CalivStatCard(
                                label = metricLabel(m.key),
                                value = m.valueFormatted,
                                highlightAccent = idx == 0,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
