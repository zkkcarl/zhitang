@file:OptIn(ExperimentalMaterial3Api::class)

package com.zkcarl.zhitang.ui.stats

import androidx.compose.material3.LinearWavyProgressIndicator
import com.zkcarl.zhitang.ui.components.IconButtonTooltip
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ButtonDefaults
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.graphics.toArgb
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.DateRangePickerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.withStyle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zkcarl.zhitang.ui.components.AdaptiveTrailingRow
import com.zkcarl.zhitang.ui.components.TabScreenDefaults
import com.zkcarl.zhitang.ui.components.TabScreenHeader
import com.zkcarl.zhitang.R
import com.zkcarl.zhitang.ui.components.CompactSheetDragHandle
import com.zkcarl.zhitang.ui.components.StableModalBottomSheet
import com.zkcarl.zhitang.ui.util.ConnectedButtonGroup
import com.zkcarl.zhitang.ui.GlucosePoint
import com.zkcarl.zhitang.ui.util.GlucoseFormatter
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.zkcarl.zhitang.ui.theme.AppRadii
import com.zkcarl.zhitang.ui.theme.AppSpace
import com.zkcarl.zhitang.ui.theme.AppTokens
import com.zkcarl.zhitang.ui.theme.labelLargeExpressive
import com.zkcarl.zhitang.ui.symbols.Symbols

// Band colours live in StatsVisualizations.kt so every stats surface reads the same
// palette from one place.
private const val PrefKeyReportPdfStyle = "stats_report_pdf_style"

/** Below this a calendar grid is just a row of squares — the daily view already covers it. */


internal enum class TirBand {
    VERY_LOW,
    LOW,
    IN_RANGE,
    HIGH,
    VERY_HIGH
}

@Composable
fun StatsScreen(
    modifier: Modifier = Modifier,
    viewModel: StatsViewModel = rememberStatsViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isSwitchingRange by viewModel.isSwitchingRange.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val reportPrefs = remember(context) {
        context.getSharedPreferences("com.zkcarl.zhitang_preferences", android.content.Context.MODE_PRIVATE)
    }
    var showShareSheet by rememberSaveable { mutableStateOf(false) }
    var workerUrl by rememberSaveable {
        mutableStateOf(reportPrefs.getString("stats_report_worker_url", "") ?: "")
    }
    var reportDaysInput by rememberSaveable { mutableStateOf("") }
    var pendingReportDays by rememberSaveable { mutableIntStateOf(90) }
    val quickReportRanges = remember { listOf(14, 30, 90, 180, 365) }
    var showPatientInfo by rememberSaveable {
        mutableStateOf(reportPrefs.getBoolean("stats_report_show_patient_info", false))
    }
    var patientNameInput by rememberSaveable {
        mutableStateOf(reportPrefs.getString("stats_report_patient_name", "") ?: "")
    }
    var patientIdInput by rememberSaveable {
        mutableStateOf(reportPrefs.getString("stats_report_patient_id", "") ?: "")
    }
    var patientDobInput by rememberSaveable {
        mutableStateOf(reportPrefs.getString("stats_report_patient_dob", "") ?: "")
    }
    var patientClinicianInput by rememberSaveable {
        mutableStateOf(reportPrefs.getString("stats_report_patient_clinician", "") ?: "")
    }
    var reportStylePref by rememberSaveable {
        mutableStateOf(
            reportPrefs.getString(PrefKeyReportPdfStyle, StatsReportExporter.PdfVisualStyle.CURRENT.prefValue)
                ?: StatsReportExporter.PdfVisualStyle.CURRENT.prefValue
        )
    }
    var pendingReportStylePref by rememberSaveable { mutableStateOf(reportStylePref) }
    val selectedReportStyle = StatsReportExporter.PdfVisualStyle.fromPref(reportStylePref)
    val view = LocalView.current
    LaunchedEffect(context) { StatsLayoutStore.ensureLoaded(context) }
    val layout by StatsLayoutStore.state.collectAsStateWithLifecycle()
    val editingLayout by StatsArrangeMode.editing.collectAsStateWithLifecycle()
    // Every ordinary way out of a mode, not just the button: system back, and simply
    // leaving the screen.
    BackHandler(enabled = editingLayout) { StatsArrangeMode.close() }
    DisposableEffect(Unit) { onDispose { StatsArrangeMode.close() } }
    val listState = rememberLazyListState()
    val visibleCards = layout.visibleCards.filter { card -> cardHasContent(card, uiState) }
    val cardDrag = rememberStatsCardDragState(
        listState = listState,
        order = layout.cardOrder,
        onReordered = StatsLayoutStore::setCardOrder
    )
    var selectedTirBand by remember(uiState.summary.tir) { mutableStateOf<TirBand?>(null) }
    // Independent of the 1d/3d chip: changing the summary range must not close or
    // rebind the day the user is looking at.
    var openedDay by remember { mutableStateOf<DayBreakdown?>(null) }
    var pendingPatientInfo by remember { mutableStateOf<StatsReportExporter.PatientInfo?>(null) }
    var exportedReportUri by remember { mutableStateOf<Uri?>(null) }

    var isPublishing by remember { mutableStateOf(false) }
    var showDateRangePicker by rememberSaveable { mutableStateOf(false) }
    val clearSelectionInteraction = remember { MutableInteractionSource() }

    fun buildPatientInfo(): StatsReportExporter.PatientInfo? {
        val info = StatsReportExporter.PatientInfo(
            name = patientNameInput.trim(),
            identifier = patientIdInput.trim(),
            dateOfBirth = patientDobInput.trim(),
            clinician = patientClinicianInput.trim()
        )
        return info.takeIf { it.hasContent() }
    }

    fun persistReportPrefs() {
        reportPrefs.edit()
            .putString("stats_report_worker_url", workerUrl.trim())
            .putBoolean("stats_report_show_patient_info", showPatientInfo)
            .putString("stats_report_patient_name", patientNameInput.trim())
            .putString("stats_report_patient_id", patientIdInput.trim())
            .putString("stats_report_patient_dob", patientDobInput.trim())
            .putString("stats_report_patient_clinician", patientClinicianInput.trim())
            .putString(PrefKeyReportPdfStyle, reportStylePref)
            .apply()
    }

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            val reportState = viewModel.buildReportUiState(pendingReportDays)
            val result = StatsReportExporter.exportComprehensivePdf(
                context = context,
                uri = uri,
                uiState = reportState,
                reportDays = pendingReportDays,
                patientInfo = pendingPatientInfo,
                reportStyle = StatsReportExporter.PdfVisualStyle.fromPref(pendingReportStylePref)
            )
            result.onSuccess {
                exportedReportUri = uri
            }.onFailure { throwable ->
                Toast.makeText(
                    context,
                    context.getString(
                        R.string.export_failed_with_error,
                        throwable.message ?: context.getString(R.string.unknown_error)
                    ),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    LaunchedEffect(exportedReportUri) {
        val shownUri = exportedReportUri ?: return@LaunchedEffect
        delay(12_000L)
        if (exportedReportUri == shownUri) exportedReportUri = null
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .clickable(
                indication = null,
                interactionSource = clearSelectionInteraction
            ) {
                selectedTirBand = null
            }
    ) {
        val showLoadingPlaceholder = uiState.isLoading && uiState.summary.readingCount == 0

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = TabScreenDefaults.contentPadding()
        ) {
            item(key = "header") {
                HeaderBlock(onShareClick = {
                    reportDaysInput = uiState.selectedRange?.days
                        ?.takeIf { it > 0 }
                        ?.toString()
                        ?: uiState.activeRange?.daySpan
                        ?.takeIf { it > 0 }
                        ?.toString()
                        ?: "90"
                    showShareSheet = true
                })
            }

            item(key = "range") {
                StatsRangeSelectorControl(
                    selectedRange = uiState.selectedRange,
                    activeRange = uiState.activeRange,
                    isLoading = uiState.isLoading || isSwitchingRange,
                    hasData = uiState.summary.readingCount > 0,
                    readingCount = uiState.summary.readingCount,
                    coveragePercent = uiState.summary.coverage.percent
                        .takeIf { uiState.summary.readingCount > 0 },
                    onRangeSelected = viewModel::setTimeRange,
                    onCustomRangeClick = { showDateRangePicker = true }
                )
            }

            if (showLoadingPlaceholder) {
                item {
                    Spacer(modifier = Modifier.height(AppSpace.section))
                    LoadingCard()
                }
            } else if (!uiState.hasSensor) {
                item {
                    Spacer(modifier = Modifier.height(AppSpace.section))
                    com.zkcarl.zhitang.ui.components.PaperEmptyState(
                        title = stringResource(R.string.start_tracking),
                        subtitle = stringResource(R.string.no_active_sensor_selected),
                        icon = Symbols.Sensors,
                    )
                }
            } else if (uiState.summary.readingCount == 0) {
                item {
                    Spacer(modifier = Modifier.height(AppSpace.section))
                    com.zkcarl.zhitang.ui.components.PaperEmptyState(
                        title = stringResource(R.string.start_tracking),
                        subtitle = stringResource(R.string.stats_no_readings_in_range),
                        icon = Symbols.AnalyticsFilled,
                    )
                }
            } else {
                item {
                    AnimatedVisibility(
                        visible = uiState.isLoading,
                        enter = fadeIn(tween(180)) + expandVertically(),
                        exit = fadeOut(tween(180)) + shrinkVertically()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(AppSpace.row)) {
                            Spacer(modifier = Modifier.height(AppSpace.row))
                            RangeLoadingCard()
                        }
                    }
                }

                // Sections render in the user's own order. Long press lifts a card and
                // drags it inline; the Arrange button opens the list editor instead.
                itemsIndexed(
                    items = visibleCards,
                    key = { _, card -> card.name }
                ) { index, card ->
                    val isDragging = cardDrag.dragging == card
                    val lift by animateFloatAsState(
                        targetValue = if (isDragging) 1f else 0f,
                        label = "cardLift"
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (isDragging) Modifier else Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null))
                            .zIndex(if (isDragging) 1f else 0f)
                            .graphicsLayer {
                                translationY = if (isDragging) cardDrag.offset else 0f
                                scaleX = 1f + 0.02f * lift
                                scaleY = 1f + 0.02f * lift
                                shadowElevation = 12.dp.toPx() * lift
                                alpha = 1f - 0.06f * lift
                            }
                            .draggableStatsCard(
                                card = card,
                                state = cardDrag,
                                onLift = { view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS) },
                                onTick = { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                            )
                    ) {
                        Spacer(
                            // H4: first card hugs the range control; later cards get a full grid step.
                            modifier = Modifier.height(if (index == 0) AppSpace.tile else AppSpace.section)
                        )
                        StatsCardContent(
                            card = card,
                            uiState = uiState,
                            layout = layout,
                            selectedTirBand = selectedTirBand,
                            onBandSelected = { selectedTirBand = it },
                            openedDayDate = openedDay?.date,
                            onDaySelected = { openedDay = it }
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(AppSpace.section))
                    StatsEditLayoutButton(onClick = { StatsArrangeMode.open() })
                }
            }
        }

        if (editingLayout) {
            ArrangeSheet(
                layout = layout,
                summary = uiState.summary,
                targets = uiState.targets,
                unit = uiState.unit,
                onDismiss = { StatsArrangeMode.close() }
            )
        }

        openedDay?.let { day ->
            DayDetailSheet(
                day = day,
                readings = uiState.calendarReadings,
                episodes = uiState.summary.episodes,
                targets = uiState.targets,
                unit = uiState.unit,
                onDismiss = { openedDay = null }
            )
        }

        if (showShareSheet) {
            val parsedReportDays = reportDaysInput.toIntOrNull()?.coerceIn(1, 365)
            StableModalBottomSheet(
                onDismissRequest = { showShareSheet = false },
                dragHandle = { CompactSheetDragHandle() }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = AppSpace.gutter, vertical = AppSpace.tile),
                    verticalArrangement = Arrangement.spacedBy(AppSpace.row)
                ) {
                    Text(
                        text = stringResource(R.string.export_history_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = stringResource(R.string.statistics_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(R.string.quick_range),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    ConnectedButtonGroup(
                        options = quickReportRanges,
                        selectedOption = parsedReportDays?.takeIf { it in quickReportRanges },
                        onOptionSelected = { quickDays ->
                            reportDaysInput = quickDays.toString()
                        },
                        labelText = { days -> "${days}D" },
                        label = { days ->
                            Text(
                                text = "${days}D",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                softWrap = false
                            )
                        },
                        itemHeight = 36.dp,
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedContentColor = MaterialTheme.colorScheme.onPrimary,
                        unselectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = reportDaysInput,
                        onValueChange = { value ->
                            reportDaysInput = value.filter { it.isDigit() }.take(3)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.days_to_export)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    Text(
                        text = stringResource(R.string.report_style_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    PdfVisualStylePicker(
                        selectedStyle = selectedReportStyle,
                        onStyleSelected = { style -> reportStylePref = style.prefValue },
                        modifier = Modifier.fillMaxWidth()
                    )
                    androidx.compose.material3.FilledTonalButton(
                        onClick = { showPatientInfo = !showPatientInfo },
                        modifier = Modifier.fillMaxWidth(),
                        shapes = ButtonDefaults.shapes(),
                        contentPadding = ButtonDefaults.ContentPadding
                    ) {
                        Text(
                            text = if (showPatientInfo) {
                                stringResource(R.string.hide_patient_info)
                            } else {
                                stringResource(R.string.add_patient_info)
                            }
                        )
                    }
                    AnimatedVisibility(visible = showPatientInfo) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(AppSpace.tile)
                        ) {
                            Text(
                                text = stringResource(R.string.patient_info_optional),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = patientNameInput,
                                onValueChange = { patientNameInput = it },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text(stringResource(R.string.patient_name_label)) },
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = patientIdInput,
                                onValueChange = { patientIdInput = it },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text(stringResource(R.string.patient_id_label)) },
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = patientDobInput,
                                onValueChange = { patientDobInput = it },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text(stringResource(R.string.patient_dob_label)) },
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = patientClinicianInput,
                                onValueChange = { patientClinicianInput = it },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text(stringResource(R.string.patient_clinician_label)) },
                                singleLine = true
                            )
                        }
                    }

                    androidx.compose.material3.FilledTonalButton(
                        onClick = {
                            val reportDays = parsedReportDays ?: return@FilledTonalButton
                            pendingReportDays = reportDays
                            pendingPatientInfo = buildPatientInfo()
                            pendingReportStylePref = reportStylePref
                            persistReportPrefs()
                            showShareSheet = false
                            val reportDate = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
                            pdfLauncher.launch("cgm_report_$reportDate.pdf")
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = parsedReportDays != null,
                        shapes = ButtonDefaults.shapes(),
                        contentPadding = ButtonDefaults.ContentPadding
                    ) {
                        Text(text = stringResource(R.string.export_readable_report))
                    }

                    androidx.compose.material3.OutlinedButton(
                        onClick = {
                            persistReportPrefs()
                            showShareSheet = false
                            coroutineScope.launch {
                                val journal = withContext(Dispatchers.IO) {
                                    val start = uiState.activeRange?.startMillis ?: 0L
                                    val end = uiState.activeRange?.endMillis ?: Long.MAX_VALUE
                                    com.zkcarl.zhitang.data.journal.JournalRepository()
                                        .getEntriesBetweenSnapshot(start, end)
                                }
                                val rangeLabel = uiState.selectedRange?.let { range ->
                                    context.getString(range.labelResId)
                                } ?: context.getString(R.string.statistics_title)
                                runCatching {
                                    StatsClinicLongImage.share(
                                        context = context,
                                        readings = uiState.readings,
                                        meals = journal,
                                        targets = uiState.targets,
                                        unit = uiState.unit,
                                        rangeLabel = rangeLabel
                                    )
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = uiState.readings.isNotEmpty(),
                        shapes = ButtonDefaults.shapes(),
                        contentPadding = ButtonDefaults.ContentPadding
                    ) {
                        Text(text = stringResource(R.string.stats_share_long_image))
                    }

                    OutlinedTextField(
                        value = workerUrl,
                        onValueChange = { workerUrl = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.urls)) },
                        singleLine = true
                    )

                    androidx.compose.material3.Button(
                        onClick = {
                            val reportDays = parsedReportDays ?: return@Button
                            if (workerUrl.isBlank() || isPublishing) return@Button
                            coroutineScope.launch {
                                isPublishing = true
                                val patientInfo = buildPatientInfo()
                                val reportState = viewModel.buildReportUiState(reportDays)
                                val publishResult = StatsReportExporter.publishInteractiveReport(
                                    workerBaseUrl = workerUrl,
                                    uiState = reportState,
                                    reportDays = reportDays,
                                    patientInfo = patientInfo
                                )
                                isPublishing = false
                                publishResult
                                    .onSuccess { viewUrl ->
                                        persistReportPrefs()
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, viewUrl)
                                        }
                                        context.startActivity(Intent.createChooser(shareIntent, context.getString(R.string.open)))
                                        Toast.makeText(context, context.getString(R.string.success), Toast.LENGTH_SHORT).show()
                                        showShareSheet = false
                                    }
                                    .onFailure { throwable ->
                                        Toast.makeText(
                                            context,
                                            context.getString(
                                                R.string.export_failed_with_error,
                                                throwable.message ?: context.getString(R.string.unknown_error)
                                            ),
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isPublishing && workerUrl.isNotBlank() && parsedReportDays != null,
                        shapes = ButtonDefaults.shapes(),
                        contentPadding = ButtonDefaults.ContentPadding
                    ) {
                        Text(text = if (isPublishing) stringResource(R.string.loading_data) else stringResource(R.string.export))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }

        if (showDateRangePicker) {
            StatsDateRangeSheet(
                availableRange = uiState.availableRange,
                activeRange = uiState.activeRange,
                onDismiss = { showDateRangePicker = false },
                onApply = { start, end ->
                    viewModel.setCustomRange(start, end)
                    showDateRangePicker = false
                }
            )
        }

        AnimatedVisibility(
            visible = exportedReportUri != null,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            enter = fadeIn(tween(180)) + slideInVertically(tween(220)) { it / 2 },
            exit = fadeOut(tween(140)) + slideOutVertically(tween(180)) { it / 2 }
        ) {
            ReportExportConfirmation(
                onOpen = {
                    exportedReportUri?.let { openPdfReport(context, it) }
                    exportedReportUri = null
                },
                onShare = {
                    exportedReportUri?.let { sharePdfReport(context, it) }
                    exportedReportUri = null
                }
            )
        }
    }
}

/**
 * Sections with nothing to show are skipped rather than rendered empty — a sensor
 * without a thermistor should not leave a temperature placeholder in the list.
 */
private fun cardHasContent(card: StatsCard, uiState: StatsUiState): Boolean = when (card) {
    StatsCard.TEMPERATURE -> uiState.temperaturePoints.isNotEmpty()
    // Episodes stays even at zero: "none in this window" is the answer someone opened
    // the card to get, and a section that comes and goes is worse than a quiet one.
    // Calendar has its own window; do not require the 1d/3d summary to be ready.
    StatsCard.DAY_BY_DAY -> uiState.calendarRange != null
    StatsCard.INSIGHTS -> uiState.summary.insights.isNotEmpty()
    StatsCard.METRICS -> true
    StatsCard.MEAL_REVIEW -> true
    StatsCard.OVERLAY_DAYS -> uiState.calendarDays.size >= 2 || uiState.summary.dailyStats.size >= 2
    else -> true
}

@Composable
private fun StatsCardContent(
    card: StatsCard,
    uiState: StatsUiState,
    layout: StatsLayoutState,
    selectedTirBand: TirBand?,
    onBandSelected: (TirBand?) -> Unit,
    openedDayDate: java.time.LocalDate?,
    onDaySelected: (DayBreakdown) -> Unit
) {
    when (card) {
        StatsCard.OVERVIEW -> GlycemicOverviewCard(
            summary = uiState.summary,
            targets = uiState.targets,
            unit = uiState.unit,
            selectedRange = uiState.selectedRange,
            selectedBand = selectedTirBand,
            onBandSelected = onBandSelected,
            ring = layout.overviewRing
        )

        StatsCard.METRICS -> MetricsSection(
            metrics = layout.visibleMetrics,
            wideMetrics = layout.wideMetrics,
            fullOrder = layout.metricOrder,
            summary = uiState.summary,
            targets = uiState.targets,
            unit = uiState.unit
        )

        StatsCard.EPISODES -> EpisodesCard(
            lows = uiState.summary.lowEpisodes,
            highs = uiState.summary.highEpisodes,
            episodes = uiState.summary.episodes,
            unit = uiState.unit
        )

        StatsCard.PATTERNS -> PatternsCard(
            agpByHour = uiState.summary.agpByHour,
            hourlyStats = uiState.summary.hourlyStats,
            dailyStats = uiState.summary.dailyStats,
            dayParts = uiState.summary.dayParts,
            weekdays = uiState.summary.weekdays,
            targets = uiState.targets,
            unit = uiState.unit,
            activeRange = uiState.activeRange
        )

        StatsCard.DAY_BY_DAY -> DayByDayCard(
            days = uiState.calendarDays,
            activeRange = uiState.calendarRange,
            highlightedDate = openedDayDate,
            onDaySelected = onDaySelected
        )

        StatsCard.RISK_INDEX -> RiskIndexCard(
            gri = uiState.summary.gri,
            risk = uiState.summary.risk,
            comparison = uiState.summary.comparison
        )

        StatsCard.TEMPERATURE -> TemperatureOverviewCard(
            temperaturePoints = uiState.temperaturePoints
        )

        StatsCard.INSIGHTS -> InsightsCard(insights = uiState.summary.insights)

        StatsCard.MEAL_REVIEW -> PostMealReviewCard(
            readings = uiState.readings,
            unit = uiState.unit,
            activeRange = uiState.activeRange,
        )

        StatsCard.WEEK_COMPARE -> WeekCompareCard(
            readings = uiState.calendarReadings.ifEmpty { uiState.readings },
            targets = uiState.targets,
            unit = uiState.unit
        )

        StatsCard.MEAL_PERIOD -> MealPeriodCard(
            readings = uiState.readings,
            targets = uiState.targets,
            unit = uiState.unit
        )

        StatsCard.MEAL_SLOTS -> MealSlotCard(
            readings = uiState.readings,
            unit = uiState.unit,
            activeRange = uiState.activeRange
        )

        StatsCard.OVERLAY_DAYS -> OverlayDaysCard(
            readings = uiState.calendarReadings.ifEmpty { uiState.readings },
            targets = uiState.targets,
            unit = uiState.unit
        )

        StatsCard.FASTING_INSULIN -> FastingInsulinCard(
            readings = uiState.readings,
            targets = uiState.targets,
            unit = uiState.unit,
            activeRange = uiState.activeRange
        )
    }
}

/**
 * Arrange's title bar, fixed above the list.
 *
 * A mode needs a frame that stays put. This one carries the name of the mode, what the
 * gestures do, and the way out — and none of it scrolls away underneath twenty-eight rows
 * of things to drag.
 */
@Composable
private fun ArrangeSheet(
    layout: StatsLayoutState,
    summary: StatsSummary,
    targets: StatsTargets,
    unit: GlucoseUnit,
    onDismiss: () -> Unit
) {
    // Built exactly like Show on Dashboard: default sheet state, no height of its own, the
    // header outside the scrolling part and everything else inside it.
    //
    // The previous version pinned the height and then animated it larger off a nested
    // scroll connection. Both halves of that fought the sheet's own gesture handling — the
    // connection saw scrolls the sheet needed in order to decide between scrolling and
    // dismissing, and the animating height moved its drag anchors underneath it — so it
    // dismissed on an ordinary scroll, and on any scroll begun before the open animation
    // had settled.
    StableModalBottomSheet(
        onDismissRequest = onDismiss,
        dragHandle = { CompactSheetDragHandle() }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Fixed: the title says which mode you are in and the button leaves it, so
            // neither belongs in the part that scrolls away.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = AppSpace.section, end = AppSpace.gutter, bottom = AppSpace.row),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.stats_arrange_title),
                        style = MaterialTheme.typography.headlineSmallEmphasized
                    )
                    Text(
                        text = stringResource(R.string.stats_arrange_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(AppSpace.row))
                Button(onClick = onDismiss, shapes = ButtonDefaults.shapes(), contentPadding = ButtonDefaults.ContentPadding) {
                    Icon(
                        imageVector = Symbols.CheckFilled,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.libre_setup_done))
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = AppSpace.gutter)
                    .padding(bottom = 28.dp)
            ) {
                StatsLayoutEditor(
                    layout = layout,
                    summary = summary,
                    targets = targets,
                    unit = unit,
                    onDone = onDismiss
                )
            }
        }
    }
}

@Composable
private fun MetricsSection(
    metrics: List<StatsMetric>,
    wideMetrics: Set<StatsMetric>,
    fullOrder: List<StatsMetric>,
    summary: StatsSummary,
    targets: StatsTargets,
    unit: GlucoseUnit
) {
    var showAll by rememberSaveable { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(emptySet<StatsMetric>()) }
    // One drag state for both grids so a tile can be dragged across the fold, and one
    // expansion set so the two halves agree about which tiles are open.
    val dragState = rememberMetricDragState(
        order = fullOrder,
        onReordered = StatsLayoutStore::setMetricOrder
    )
    val rows = remember(metrics, wideMetrics) { packMetricRows(metrics, wideMetrics) }
    val headMetrics = rows.take(StatsMetric.DEFAULT_VISIBLE_ROWS)
        .flatMap { listOfNotNull(it.first, it.second) }
    val tailMetrics = rows.drop(StatsMetric.DEFAULT_VISIBLE_ROWS)
        .flatMap { listOfNotNull(it.first, it.second) }

    val toggleExpanded: (StatsMetric) -> Unit = { metric ->
        // A long press that turned into a drag must not also open the tile.
        if (dragState.dragging == null) {
            expanded = if (metric in expanded) expanded - metric else expanded + metric
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
    ) {
        // The grid keeps its own even spacing; the disclosure below is deliberately not
        // part of it.
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (metrics.isEmpty()) {
                SectionEmptyLine(text = stringResource(R.string.stats_metrics_all_hidden))
            } else {
                MetricsGrid(
                    metrics = headMetrics,
                    wideMetrics = wideMetrics,
                    summary = summary,
                    targets = targets,
                    unit = unit,
                    expanded = expanded,
                    onToggleExpanded = toggleExpanded,
                    dragState = dragState
                )
            }

            if (tailMetrics.isNotEmpty()) {
                AnimatedVisibility(
                    visible = showAll,
                    enter = fadeIn(tween(180)) + expandVertically(tween(240)),
                    exit = fadeOut(tween(140)) + shrinkVertically(tween(200))
                ) {
                    MetricsGrid(
                        metrics = tailMetrics,
                        wideMetrics = wideMetrics,
                        summary = summary,
                        targets = targets,
                        unit = unit,
                        expanded = expanded,
                        onToggleExpanded = toggleExpanded,
                        dragState = dragState
                    )
                }
            }
        }

        // Back to the label and chevron this shipped with. Four attempts at replacing it
        // with a bare glyph produced, in order: a disc with dead space round it, a strip
        // that read as "scroll down", a full-bleed bar that ran into the tiles, and a
        // chevron adrift in the gap between two cards. The label is what says this belongs
        // to the metrics; the padding is tighter than before so it takes less room doing
        // it.
        if (tailMetrics.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(AppRadii.control))
                    .clickable { showAll = !showAll }
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (showAll) {
                        stringResource(R.string.stats_fewer_metrics)
                    } else {
                        stringResource(R.string.stats_more_metrics)
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Icon(
                    imageVector = if (showAll) Symbols.ExpandLessFilled else Symbols.ExpandMoreFilled,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun ReportExportConfirmation(
    onOpen: () -> Unit,
    onShare: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(AppRadii.card),
        color = MaterialTheme.colorScheme.inverseSurface,
        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(start = AppSpace.gutter, top = AppSpace.tile, end = AppSpace.row, bottom = AppSpace.tile),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpace.row)
        ) {
            Icon(
                imageVector = Symbols.CheckCircleFilled,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.inversePrimary,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = stringResource(R.string.export_successful),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Surface(
                    onClick = onOpen,
                    shape = RoundedCornerShape(topStartPercent = 50, bottomStartPercent = 50),
                    color = MaterialTheme.colorScheme.inversePrimary,
                    contentColor = MaterialTheme.colorScheme.primary
                ) {
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .padding(horizontal = AppSpace.gutter),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.open),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
                Surface(
                    onClick = onShare,
                    shape = RoundedCornerShape(topEndPercent = 50, bottomEndPercent = 50),
                    color = MaterialTheme.colorScheme.inversePrimary,
                    contentColor = MaterialTheme.colorScheme.primary
                ) {
                    Box(
                        modifier = Modifier.size(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Symbols.ShareFilled,
                            contentDescription = stringResource(R.string.share),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun openPdfReport(context: Context, uri: Uri) {
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "application/pdf")
        clipData = ClipData.newUri(context.contentResolver, "CGM report", uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching { context.startActivity(intent) }
        .onFailure {
            Toast.makeText(context, context.getString(R.string.wentwrong), Toast.LENGTH_SHORT).show()
        }
}

private fun sharePdfReport(context: Context, uri: Uri) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        clipData = ClipData.newUri(context.contentResolver, "CGM report", uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, context.getString(R.string.share)))
    }.onFailure {
        Toast.makeText(context, context.getString(R.string.wentwrong), Toast.LENGTH_SHORT).show()

    }
}


/** A style's printed colours, read from the exporter so the preview can't drift from the PDF. */
private data class PdfStylePreviewPalette(
    val paper: Color,
    val stripe: Color,
    val accent: Color,
    val text: Color
)

private fun resolvePdfStylePreviewPalette(
    style: StatsReportExporter.PdfVisualStyle
): PdfStylePreviewPalette = StatsReportExporter.swatch(style).let {
    PdfStylePreviewPalette(
        paper = Color(it.paper),
        stripe = Color(it.primary),
        accent = Color(it.secondary),
        text = Color(it.text)
    )
}

@Composable
private fun PdfVisualStylePicker(
    selectedStyle: StatsReportExporter.PdfVisualStyle,
    onStyleSelected: (StatsReportExporter.PdfVisualStyle) -> Unit,
    modifier: Modifier = Modifier
) {
    val styles = remember { StatsReportExporter.PdfVisualStyle.entries.toList() }
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(AppSpace.tile)
    ) {
        styles.forEach { style ->
            val selected = style == selectedStyle
            val palette = resolvePdfStylePreviewPalette(style)
            Surface(
                onClick = { onStyleSelected(style) },
                shape = RoundedCornerShape(AppRadii.card),
                color = if (selected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                },
                contentColor = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(min = 146.dp)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(AppSpace.tile)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(RoundedCornerShape(AppRadii.control))
                            .background(palette.paper)
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .fillMaxHeight()
                                .width(8.dp)
                                .background(palette.stripe)
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(width = 56.dp, height = 14.dp)
                                .background(palette.accent.copy(alpha = 0.75f))
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(start = 16.dp)
                                .size(width = 78.dp, height = 5.dp)
                                .clip(CircleShape)
                                .background(palette.text.copy(alpha = 0.7f))
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 16.dp, bottom = 8.dp)
                                .size(width = 52.dp, height = 4.dp)
                                .clip(CircleShape)
                                .background(palette.text.copy(alpha = 0.45f))
                        )
                    }
                    Text(
                        text = stringResource(style.labelResId),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
@Composable
private fun HeaderBlock(
    onShareClick: () -> Unit
) {
    TabScreenHeader(title = stringResource(R.string.statistics_title)) {
        IconButtonTooltip(stringResource(R.string.export)) {
            IconButton(onClick = onShareClick, shapes = IconButtonDefaults.shapes()) {
                Icon(
                    imageVector = Symbols.ShareFilled,
                    contentDescription = stringResource(R.string.export),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun LoadingCard() {
    val animatedAlpha by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "loadingAlpha"
    )

    val shape = statsCardShape()
    Card(
        modifier = Modifier.statsModuleGlass(shape),
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = statsModuleContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Symbols.AnalyticsFilled,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = animatedAlpha),
                modifier = Modifier.size(28.dp)
            )
            Text(
                text = stringResource(R.string.loading_data),
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}

@Composable
private fun RangeLoadingCard() {
    val shape = statsCardShape()
    Card(
        modifier = Modifier.statsModuleGlass(shape),
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = statsModuleContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppSpace.gutter, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(AppSpace.tile)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(AppSpace.tile),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Symbols.DateRangeFilled,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.loading_data),
                    style = MaterialTheme.typography.labelLarge
                )
            }
            LinearWavyProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
            )
        }
    }
}

@Composable
private fun EmptyStateCard(title: String, subtitle: String) {
    val shape = statsCardShape()
    Card(
        modifier = Modifier.statsModuleGlass(shape),
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = statsModuleContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(AppSpace.tile),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Symbols.InfoFilled,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
internal fun PatternsHeader(subtitle: String, primary: String, secondary: String) {
    AdaptiveTrailingRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp),
        trailingContent = {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = primary,
                    style = MaterialTheme.typography.titleMediumEmphasized.copy(
                        fontFeatureSettings = "tnum, lnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.End,
                    maxLines = 2
                )
                Text(
                    text = secondary,
                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum, lnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    textAlign = TextAlign.End,
                    maxLines = 2
                )
            }
        }
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = stringResource(R.string.stats_patterns),
                style = MaterialTheme.typography.headlineSmallEmphasized
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.9f)
            )
        }
    }
}

/**
 * Key metric tile with left accent strip — matches GVI/PSG ScoreTile design language.
 * Used for Average and A1c in the GlycemicOverviewCard.
 */
@Composable
private fun PatternsCard(
    agpByHour: List<AgpHourBin>,
    hourlyStats: List<HourlyGlucoseStats>,
    dailyStats: List<DailyStats>,
    dayParts: List<DayPartStats>,
    weekdays: List<WeekdayStats>,
    targets: StatsTargets,
    unit: GlucoseUnit,
    activeRange: StatsDateRange?
) {
    val availableBins = agpByHour.count { it.sampleCount > 0 }
    val availableTabs = remember(agpByHour, dailyStats, dayParts, weekdays) {
        buildList {
            if (hourlyStats.any { it.sampleCount > 0 }) add(PatternTab.TIME_OF_DAY)
            if (availableBins > 0) add(PatternTab.AGP)
            if (dailyStats.size > 1) add(PatternTab.DAILY)
            // Weekday only pays off once more than one week is in view.
            if (weekdays.count { it.readingCount > 0 } >= 3) add(PatternTab.WEEKDAY)
        }.ifEmpty { listOf(PatternTab.AGP) }
    }
    var selectedTab by remember(availableTabs) { mutableStateOf(availableTabs.first()) }
    var selectedAgpHour by remember(agpByHour) {
        mutableStateOf(agpByHour.firstOrNull { it.sampleCount > 0 }?.hour ?: 0)
    }
    var selectedDailyIndex by remember(dailyStats) {
        mutableIntStateOf(dailyStats.lastIndex.coerceAtLeast(0))
    }
    val allValuesLabel = stringResource(R.string.allvalues)
    val windowLabel = remember(activeRange, allValuesLabel) {
        formatStatsDateRange(activeRange) ?: allValuesLabel
    }
    val contextLabel = if (selectedTab == PatternTab.AGP && availableBins < 24) {
        "$windowLabel · ${stringResource(R.string.stats_coverage, availableBins)}"
    } else {
        windowLabel
    }
    val selectedAgpBin = agpByHour.getOrNull(selectedAgpHour.coerceIn(0, 23))
    val selectedDaily = dailyStats.getOrNull(selectedDailyIndex.coerceIn(0, dailyStats.lastIndex.coerceAtLeast(0)))
    val dayFormatter = remember { DateTimeFormatter.ofPattern("MMM d") }
    val selectedHourly = hourlyStats.getOrNull(selectedAgpHour.coerceIn(0, 23))
    val bestWeekday = weekdays.filter { it.readingCount > 0 }.maxByOrNull { it.tir.inRangePercent }
    val headerPrimary = when (selectedTab) {
        PatternTab.AGP -> {
            val hour = selectedAgpHour.coerceIn(0, 23)
            selectedAgpBin?.medianMgDl?.let { median ->
                String.format(
                    Locale.getDefault(),
                    "%02d:00 · %s %s",
                    hour,
                    stringResource(R.string.median),
                    formatMgDl(median, unit)
                )
            } ?: String.format(Locale.getDefault(), "%02d:00 · %s", hour, stringResource(R.string.stats_agp_no_sample))
        }

        PatternTab.DAILY -> selectedDaily?.let { day ->
            "${day.date.format(dayFormatter)} · ${formatMgDl(day.averageMgDl, unit)} ~"
        } ?: windowLabel

        PatternTab.TIME_OF_DAY -> selectedHourly?.takeIf { it.sampleCount > 0 }?.let { hourly ->
            String.format(
                Locale.getDefault(),
                "%02d:00 · %s",
                hourly.hour,
                formatMgDl(hourly.averageMgDl, unit)
            )
        } ?: String.format(
            Locale.getDefault(),
            "%02d:00 · %s",
            selectedAgpHour.coerceIn(0, 23),
            stringResource(R.string.stats_agp_no_sample)
        )

        PatternTab.WEEKDAY -> bestWeekday?.let { weekday ->
            stringResource(
                R.string.stats_best_stretch,
                weekday.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, Locale.getDefault())
            )
        } ?: windowLabel
    }
    val headerSecondary = when (selectedTab) {
        PatternTab.AGP -> {
            val iqrLow = selectedAgpBin?.p25MgDl
            val iqrHigh = selectedAgpBin?.p75MgDl
            if (iqrLow != null && iqrHigh != null) {
                "IQR ${formatMgDl(iqrLow, unit)}–${formatMgDl(iqrHigh, unit)}"
            } else {
                contextLabel
            }
        }

        PatternTab.DAILY -> selectedDaily?.let { day ->
            String.format(Locale.getDefault(), "%.0f%% TIR", day.inRangePercent)
        } ?: contextLabel

        PatternTab.TIME_OF_DAY -> selectedHourly?.takeIf { it.sampleCount > 0 }?.let { hourly ->
            String.format(
                Locale.getDefault(),
                "%.0f%% TIR · %.0f%% %s",
                hourly.tir.inRangePercent,
                hourly.tir.belowRangePercent,
                stringResource(R.string.low_range)
            )
        } ?: contextLabel

        PatternTab.WEEKDAY -> bestWeekday?.let { weekday ->
            String.format(Locale.getDefault(), "%.0f%% TIR", weekday.tir.inRangePercent)
        } ?: contextLabel
    }

    val shape = statsCardShape()
    Card(
        modifier = Modifier.statsModuleGlass(shape),
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = statsModuleContainerColor(MaterialTheme.colorScheme.surfaceContainerLow)
        )
    ) {
        val chartHeight = 352.dp
        Column(
            modifier = Modifier
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PatternsHeader(
                subtitle = when (selectedTab) {
                    PatternTab.AGP -> stringResource(R.string.hourly_patterns)
                    PatternTab.DAILY -> stringResource(R.string.daily_trends)
                    PatternTab.TIME_OF_DAY -> stringResource(R.string.stats_time_of_day_subtitle)
                    PatternTab.WEEKDAY -> stringResource(R.string.stats_weekday_subtitle)
                },
                primary = headerPrimary,
                secondary = headerSecondary
            )

            if (availableTabs.size > 1) {
                val tabLabels = mapOf(
                    PatternTab.AGP to "AGP",
                    PatternTab.DAILY to stringResource(R.string.stats_tab_days),
                    PatternTab.TIME_OF_DAY to stringResource(R.string.stats_tab_hours),
                    PatternTab.WEEKDAY to stringResource(R.string.stats_tab_weekdays)
                )
                ConnectedButtonGroup(
                    options = availableTabs,
                    selectedOption = selectedTab,
                    onOptionSelected = { selectedTab = it },
                    labelText = { tab -> tabLabels[tab].orEmpty() },
                    label = { tab ->
                        Text(
                            text = tabLabels[tab].orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            softWrap = false
                        )
                    },
                    itemHeight = 38.dp,
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedContentColor = MaterialTheme.colorScheme.onPrimary,
                    unselectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = AppSpace.gutter)
                )
            }

            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    (fadeIn(animationSpec = tween(220)) + slideInVertically { it / 8 })
                        .togetherWith(fadeOut(animationSpec = tween(170)) + slideOutVertically { -it / 8 })
                },
                label = "patternsSwitch"
            ) { tab ->
                when (tab) {
                    PatternTab.AGP -> {
                        AgpChart(
                            agpByHour = agpByHour,
                            targets = targets,
                            unit = unit,
                            selectedHour = selectedAgpHour,
                            onSelectedHourChange = { selectedAgpHour = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(chartHeight)
                        )
                    }

                    PatternTab.DAILY -> {
                        DailyTrendSparkline(
                            dailyStats = dailyStats,
                            targets = targets,
                            unit = unit,
                            selectedIndex = selectedDailyIndex.coerceIn(0, dailyStats.lastIndex.coerceAtLeast(0)),
                            onSelectedIndexChange = { selectedDailyIndex = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(chartHeight)
                        )
                    }

                    PatternTab.TIME_OF_DAY -> {
                        // The ribbon is the hour-by-hour read; the six-hour rows below
                        // are the same day condensed to something you can say out loud.
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            HourlyExposureRibbon(
                                hourlyStats = hourlyStats,
                                selectedHour = selectedAgpHour,
                                onSelectedHourChange = { selectedAgpHour = it },
                                contentDescription = stringResource(R.string.stats_hourly_exposure),
                                modifier = Modifier.padding(horizontal = AppSpace.gutter)
                            )
                            DayPartPatterns(
                                dayParts = dayParts,
                                unit = unit,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    PatternTab.WEEKDAY -> {
                        WeekdayPatterns(
                            weekdays = weekdays,
                            unit = unit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

private enum class PatternTab {
    AGP,
    DAILY,
    TIME_OF_DAY,
    WEEKDAY
}

@Composable
private fun AgpChart(
    agpByHour: List<AgpHourBin>,
    targets: StatsTargets,
    unit: GlucoseUnit,
    selectedHour: Int,
    onSelectedHourChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val values = remember(agpByHour) {
        agpByHour.flatMap { bin ->
            listOfNotNull(bin.p10MgDl, bin.p25MgDl, bin.medianMgDl, bin.p75MgDl, bin.p90MgDl)
        }
    }
    var chartSize by remember { mutableStateOf(IntSize.Zero) }

    if (values.isEmpty()) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(R.string.stats_no_agp_data),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val lowAnchor = targets.lowMgDl
    val highAnchor = targets.highMgDl
    val targetSpan = (highAnchor - lowAnchor).coerceAtLeast(40f)
    val yPadding = (targetSpan * 0.2f).coerceIn(12f, 40f)
    val minY = minOf(values.minOrNull() ?: lowAnchor, lowAnchor - yPadding)
    val maxY = maxOf(values.maxOrNull() ?: highAnchor, highAnchor + yPadding).coerceAtLeast(minY + 10f)

    val chartContext = LocalContext.current
    val trafficLineColors = remember(chartContext) {
        chartContext.getSharedPreferences("com.zkcarl.zhitang_preferences", android.content.Context.MODE_PRIVATE)
            .getBoolean("glucose_app_chart_range_colors_enabled", false)
    }
    val isDarkTheme = com.zkcarl.zhitang.ui.isAppInDarkTheme()
    val targetBandColor = TirInRangeColor.copy(alpha = 0.16f)
    val iqrBandColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)
    val p10P90Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
    val medianColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.94f)
    val gridLineColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
    val selectorColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
    val tickHours = listOf(0, 6, 12, 18, 23)
    val axisLabelValues = remember(targets, minY, maxY) {
        listOf(
            maxY,
            targets.highMgDl,
            targets.lowMgDl,
            minY
        )
            .map { it.coerceIn(minY, maxY) }
            .distinct()
            .sortedDescending()
            .fold(mutableListOf<Float>()) { acc, value ->
                if (acc.isEmpty() || abs(acc.last() - value) >= 6f) {
                    acc.add(value)
                }
                acc
            }
    }
    val density = LocalDensity.current
    val leftAxisInset = 0.dp
    val rightPlotPadding = 0.dp
    val verticalChartPadding = 6.dp
    val leftAxisInsetPx = with(density) { leftAxisInset.toPx() }
    val rightPlotPaddingPx = with(density) { rightPlotPadding.toPx() }

    val selectHourFromX = { x: Float ->
        if (chartSize.width <= 0) 0
        else {
            val chartWidth = chartSize.width.toFloat().coerceAtLeast(1f)
            val localX = x.coerceIn(0f, chartWidth)
            ((localX / chartWidth) * 23f).roundToInt().coerceIn(0, 23)
        }
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(AppSpace.tile)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .onSizeChanged { chartSize = it }
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(agpByHour, chartSize) {
                        detectTapGestures { offset ->
                            onSelectedHourChange(selectHourFromX(offset.x))
                        }
                    }
                    .pointerInput(agpByHour, chartSize) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset -> onSelectedHourChange(selectHourFromX(offset.x)) },
                            onHorizontalDrag = { change, _ ->
                                onSelectedHourChange(selectHourFromX(change.position.x))
                                change.consume()
                            }
                        )
                    }
            ) {
                val horizontalPadding = leftAxisInsetPx
                val verticalPadding = with(density) { verticalChartPadding.toPx() }
                val chartWidth = size.width.coerceAtLeast(1f)
                val chartHeight = size.height - verticalPadding * 2f

                fun xForHour(hour: Int): Float = horizontalPadding + (hour / 23f) * chartWidth
                fun yFor(valueMg: Float): Float {
                    val ratio = ((valueMg - minY) / (maxY - minY)).coerceIn(0f, 1f)
                    return verticalPadding + chartHeight - ratio * chartHeight
                }

                val targetTop = yFor(targets.highMgDl)
                val targetBottom = yFor(targets.lowMgDl)
                drawRoundRect(
                    color = targetBandColor,
                    topLeft = Offset(horizontalPadding, targetTop),
                    size = Size(chartWidth, targetBottom - targetTop),
                    cornerRadius = CornerRadius(8.dp.toPx())
                )

                listOf(targets.lowMgDl, targets.highMgDl).forEach { guideValue ->
                    val y = yFor(guideValue)
                    drawLine(
                        color = gridLineColor.copy(alpha = 0.42f),
                        start = Offset(horizontalPadding, y),
                        end = Offset(horizontalPadding + chartWidth, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

            val p10Path = Path()
            var p10Started = false
            val p90Path = Path()
            var p90Started = false
            val medianPath = Path()
            var medianStarted = false
            var prevMedianPoint: Offset? = null
            var prevMedianValue = 0f
            val medianSegments = mutableListOf<Triple<Offset, Offset, Float>>()

            val upperIqr = mutableListOf<Offset>()
            val lowerIqr = mutableListOf<Offset>()

            agpByHour.forEach { bin ->
                val x = xForHour(bin.hour)

                val p10 = bin.p10MgDl
                if (p10 != null) {
                    val y = yFor(p10)
                    if (!p10Started) {
                        p10Path.moveTo(x, y)
                        p10Started = true
                    } else {
                        p10Path.lineTo(x, y)
                    }
                } else {
                    p10Started = false
                }

                val p90 = bin.p90MgDl
                if (p90 != null) {
                    val y = yFor(p90)
                    if (!p90Started) {
                        p90Path.moveTo(x, y)
                        p90Started = true
                    } else {
                        p90Path.lineTo(x, y)
                    }
                } else {
                    p90Started = false
                }

                val median = bin.medianMgDl
                if (median != null) {
                    val y = yFor(median)
                    if (!medianStarted) {
                        medianPath.moveTo(x, y)
                        medianStarted = true
                    } else {
                        medianPath.lineTo(x, y)
                    }
                    val point = Offset(x, y)
                    prevMedianPoint?.let { previous ->
                        medianSegments += Triple(previous, point, (median + prevMedianValue) / 2f)
                    }
                    prevMedianPoint = point
                    prevMedianValue = median
                } else {
                    medianStarted = false
                    prevMedianPoint = null
                }

                bin.p75MgDl?.let { upperIqr += Offset(x, yFor(it)) }
                bin.p25MgDl?.let { lowerIqr += Offset(x, yFor(it)) }
            }

            if (upperIqr.size >= 2 && lowerIqr.size >= 2) {
                val iqrPath = Path()
                iqrPath.moveTo(upperIqr.first().x, upperIqr.first().y)
                upperIqr.drop(1).forEach { iqrPath.lineTo(it.x, it.y) }
                lowerIqr.asReversed().forEach { iqrPath.lineTo(it.x, it.y) }
                iqrPath.close()
                drawPath(iqrPath, color = iqrBandColor, style = Fill)
            }

            drawPath(
                path = p10Path,
                color = p10P90Color,
                style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
            )
            drawPath(
                path = p90Path,
                color = p10P90Color,
                style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
            )
            if (trafficLineColors) {
                val medianFallbackArgb = medianColor.toArgb()
                medianSegments.forEach { (segmentStart, segmentEnd, valueMg) ->
                    drawLine(
                        color = Color(
                            com.zkcarl.zhitang.GlucoseRangeColors.trafficColorForValue(
                                valueMg,
                                targets.lowMgDl,
                                targets.highMgDl,
                                targets.veryLowMgDl,
                                targets.veryHighMgDl,
                                isDarkTheme,
                                false,
                                medianFallbackArgb
                            )
                        ),
                        start = segmentStart,
                        end = segmentEnd,
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            } else {
                drawPath(
                    path = medianPath,
                    color = medianColor,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            tickHours.forEach { hour ->
                val x = xForHour(hour)
                drawLine(
                    color = gridLineColor,
                    start = Offset(x, verticalPadding),
                    end = Offset(x, verticalPadding + chartHeight),
                    strokeWidth = 1.dp.toPx()
                )
            }

            val selectedX = xForHour(selectedHour.coerceIn(0, 23))
            drawLine(
                color = selectorColor,
                start = Offset(selectedX, verticalPadding),
                end = Offset(selectedX, verticalPadding + chartHeight),
                strokeWidth = 1.5.dp.toPx()
            )
            agpByHour.getOrNull(selectedHour.coerceIn(0, 23))?.medianMgDl?.let { median ->
                drawCircle(
                    color = medianColor,
                    radius = 4.dp.toPx(),
                    center = Offset(selectedX, yFor(median))
                )
            }
            }

            if (chartSize.height > 0) {
                val verticalPaddingPx = with(density) { verticalChartPadding.toPx() }
                val chartHeightPx = (chartSize.height.toFloat() - (verticalPaddingPx * 2f)).coerceAtLeast(1f)

                fun yOffsetFor(valueMg: Float): Float {
                    val ratio = ((valueMg - minY) / (maxY - minY)).coerceIn(0f, 1f)
                    return verticalPaddingPx + chartHeightPx - ratio * chartHeightPx
                }

                axisLabelValues.forEach { value ->
                    val yPx = yOffsetFor(value)
                    Text(
                        text = formatMgDl(value, unit),
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum, lnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .offset(x = 4.dp, y = with(density) { yPx.toDp() - 8.dp })
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            tickHours.forEach { hour ->
                Text(
                    text = String.format(Locale.getDefault(), "%02d:00", hour),
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum, lnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LegendDot(
                color = targetBandColor,
                label = "${stringResource(R.string.in_range)} ${formatMgDl(targets.lowMgDl, unit)}–${formatMgDl(targets.highMgDl, unit)}"
            )
            LegendDot(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f), label = stringResource(R.string.report_p10_p90))
            LegendDot(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f), label = stringResource(R.string.report_iqr_short))
            LegendDot(color = MaterialTheme.colorScheme.primary, label = stringResource(R.string.median))
            LegendDot(color = selectorColor, label = stringResource(R.string.stats_selected))
        }

    }
}

@Composable
private fun DailyTrendSparkline(
    dailyStats: List<DailyStats>,
    targets: StatsTargets,
    unit: GlucoseUnit,
    selectedIndex: Int,
    onSelectedIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (dailyStats.isEmpty()) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(R.string.stats_no_daily_data),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    var chartSize by remember { mutableStateOf(IntSize.Zero) }
    val safeSelectedIndex = selectedIndex.coerceIn(0, dailyStats.lastIndex)
    val values = remember(dailyStats) { dailyStats.map { it.averageMgDl } }
    val normalizedXPositions = remember(dailyStats) {
        val first = dailyStats.firstOrNull()?.date?.toEpochDay()?.toFloat() ?: 0f
        val last = dailyStats.lastOrNull()?.date?.toEpochDay()?.toFloat() ?: first
        val span = (last - first).coerceAtLeast(1f)
        dailyStats.map { ((it.date.toEpochDay().toFloat() - first) / span).coerceIn(0f, 1f) }
    }
    val lowAnchor = targets.lowMgDl
    val highAnchor = targets.highMgDl
    val targetSpan = (highAnchor - lowAnchor).coerceAtLeast(40f)
    val yPadding = (targetSpan * 0.2f).coerceIn(12f, 40f)
    val minY = minOf(values.minOrNull() ?: lowAnchor, lowAnchor - yPadding)
    val maxY = maxOf(values.maxOrNull() ?: highAnchor, highAnchor + yPadding).coerceAtLeast(minY + 10f)
    val areaBrush = Brush.verticalGradient(
        listOf(
            MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
            MaterialTheme.colorScheme.primary.copy(alpha = 0.04f)
        )
    )
    val lineColor = MaterialTheme.colorScheme.primary
    val selectorColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
    val gridLineColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
    val density = LocalDensity.current
    val verticalChartPadding = 6.dp
    val axisLabelValues = remember(targets, minY, maxY) {
        listOf(
            maxY,
            targets.highMgDl,
            targets.lowMgDl,
            minY
        )
            .map { it.coerceIn(minY, maxY) }
            .distinct()
            .sortedDescending()
            .fold(mutableListOf<Float>()) { acc, value ->
                if (acc.isEmpty() || abs(acc.last() - value) >= 6f) {
                    acc.add(value)
                }
                acc
            }
    }
    val tickIndexes = remember(dailyStats) {
        if (dailyStats.size <= 1) listOf(0)
        else listOf(0, dailyStats.lastIndex / 2, dailyStats.lastIndex).distinct()
    }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("MMM d") }

    val indexFromX = { x: Float ->
        if (chartSize.width <= 0 || dailyStats.size <= 1) 0
        else {
            val chartWidth = chartSize.width.toFloat().coerceAtLeast(1f)
            val ratio = (x / chartWidth).coerceIn(0f, 1f)
            normalizedXPositions.indices.minByOrNull { index ->
                abs(normalizedXPositions[index] - ratio)
            } ?: 0
        }
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(AppSpace.tile)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .onSizeChanged { chartSize = it }
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(dailyStats, chartSize) {
                        detectTapGestures { offset ->
                            onSelectedIndexChange(indexFromX(offset.x))
                        }
                    }
                    .pointerInput(dailyStats, chartSize) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset -> onSelectedIndexChange(indexFromX(offset.x)) },
                            onHorizontalDrag = { change, _ ->
                                onSelectedIndexChange(indexFromX(change.position.x))
                                change.consume()
                            }
                        )
                    }
            ) {
                val horizontalPadding = 0f
                val verticalPadding = with(density) { verticalChartPadding.toPx() }
                val width = size.width.coerceAtLeast(1f)
                val height = size.height - verticalPadding * 2f

                fun xForIndex(index: Int): Float = horizontalPadding + (normalizedXPositions.getOrElse(index) { 0f } * width)
                fun yFor(value: Float): Float {
                    val ratio = ((value - minY) / (maxY - minY)).coerceIn(0f, 1f)
                    return verticalPadding + height - ratio * height
                }

                listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { ratio ->
                    val x = horizontalPadding + width * ratio
                    drawLine(
                        color = gridLineColor,
                        start = Offset(x, verticalPadding),
                        end = Offset(x, verticalPadding + height),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                val targetTop = yFor(targets.highMgDl)
                val targetBottom = yFor(targets.lowMgDl)
                drawRoundRect(
                    color = TirInRangeColor.copy(alpha = 0.14f),
                    topLeft = Offset(horizontalPadding, targetTop),
                    size = Size(width, targetBottom - targetTop),
                    cornerRadius = CornerRadius(8.dp.toPx())
                )

                listOf(targets.lowMgDl, targets.highMgDl).forEach { guideValue ->
                    val y = yFor(guideValue)
                    drawLine(
                        color = gridLineColor.copy(alpha = 0.4f),
                        start = Offset(horizontalPadding, y),
                        end = Offset(horizontalPadding + width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                val linePath = Path()
                val areaPath = Path()

                dailyStats.forEachIndexed { index, day ->
                    val x = xForIndex(index)
                    val y = yFor(day.averageMgDl)

                    if (index == 0) {
                        linePath.moveTo(x, y)
                        areaPath.moveTo(x, y)
                    } else {
                        linePath.lineTo(x, y)
                        areaPath.lineTo(x, y)
                    }
                }

                areaPath.lineTo(horizontalPadding + width, verticalPadding + height)
                areaPath.lineTo(horizontalPadding, verticalPadding + height)
                areaPath.close()

                drawPath(path = areaPath, brush = areaBrush)
                drawPath(
                    path = linePath,
                    color = lineColor,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                )

                dailyStats.forEachIndexed { index, day ->
                    val x = xForIndex(index)
                    val y = yFor(day.averageMgDl)
                    // Same scale as the day-by-day grid, so one day is one colour
                    // whichever view you look at it in.
                    val tone = tirHeatColor(day.inRangePercent)
                    drawCircle(
                        color = tone,
                        radius = if (index == safeSelectedIndex) 4.8.dp.toPx() else 3.dp.toPx(),
                        center = Offset(x, y)
                    )
                }

                val selectedX = xForIndex(safeSelectedIndex)
                drawLine(
                    color = selectorColor,
                    start = Offset(selectedX, verticalPadding),
                    end = Offset(selectedX, verticalPadding + height),
                    strokeWidth = 1.5.dp.toPx()
                )
            }

            if (chartSize.height > 0) {
                val verticalPaddingPx = with(density) { verticalChartPadding.toPx() }
                val chartHeightPx = (chartSize.height.toFloat() - (verticalPaddingPx * 2f)).coerceAtLeast(1f)

                fun yOffsetFor(valueMg: Float): Float {
                    val ratio = ((valueMg - minY) / (maxY - minY)).coerceIn(0f, 1f)
                    return verticalPaddingPx + chartHeightPx - ratio * chartHeightPx
                }

                axisLabelValues.forEach { value ->
                    val yPx = yOffsetFor(value)
                    Text(
                        text = formatMgDl(value, unit),
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum, lnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .offset(x = 4.dp, y = with(density) { yPx.toDp() - 8.dp })
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            tickIndexes.forEach { index ->
                Text(
                    text = dailyStats[index].date.format(dateFormatter),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppSpace.gutter),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LegendDot(color = tirHeatColor(85f), label = "≥${formatLocalePercent(70f)}")
            LegendDot(color = tirHeatColor(60f), label = "${formatLocalePercent(50f)}–${formatLocalePercent(69f)}")
            LegendDot(color = tirHeatColor(30f), label = "<${formatLocalePercent(50f)}")
        }

        Spacer(modifier = Modifier.height(2.dp))
    }
}

@Composable
private fun TemperatureOverviewCard(temperaturePoints: List<TemperaturePoint>) {
    val min = temperaturePoints.minOf { it.temperatureCelsius }
    val max = temperaturePoints.maxOf { it.temperatureCelsius }
    val avg = temperaturePoints.map { it.temperatureCelsius }.average().toFloat()
    val sampledPoints = remember(temperaturePoints) {
        downsampleTemperaturePoints(temperaturePoints, maxPoints = 240)
    }
    var selectedIndex by remember(sampledPoints) {
        mutableStateOf<Int?>(null)
    }
    val resolvedIndex = (selectedIndex ?: sampledPoints.lastIndex).coerceIn(0, sampledPoints.lastIndex)
    val selected = sampledPoints.getOrNull(resolvedIndex) ?: sampledPoints.last()
    val selectedTone by animateColorAsState(
        targetValue = if (selectedIndex == null) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
        label = "tempSelectedTone"
    )
    val timeLabel = remember(selected.timestamp) {
        val formatter = DateTimeFormatter.ofPattern("MMM d, HH:mm")
        Instant.ofEpochMilli(selected.timestamp).atZone(ZoneId.systemDefault()).format(formatter)
    }

    val shape = statsCardShape()
    Card(
        modifier = Modifier.statsModuleGlass(shape),
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = statsModuleContainerColor(MaterialTheme.colorScheme.surfaceContainer)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(AppSpace.tile)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.stats_temperature_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = if (selectedIndex == null) {
                            stringResource(R.string.stats_current_reading)
                        } else {
                            stringResource(R.string.stats_selected_reading)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "${String.format(Locale.getDefault(), "%.1f", selected.temperatureCelsius)} °C",
                    style = MaterialTheme.typography.headlineMediumEmphasized.copy(
                        fontFeatureSettings = "tnum, lnum"
                    ),
                    color = selectedTone
                )
            }

            TemperatureSparkline(
                points = sampledPoints,
                selectedIndex = resolvedIndex,
                onSelectedIndexChange = { selectedIndex = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(166.dp)
            )

            Text(
                text = stringResource(
                    R.string.stats_temperature_vs_avg,
                    timeLabel,
                    String.format(Locale.getDefault(), "%.1f", selected.temperatureCelsius - avg)
                ),
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum, lnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = AppSpace.gutter)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AppSpace.gutter),
                horizontalArrangement = Arrangement.spacedBy(AppSpace.tile)
            ) {
                TemperatureStat(
                    label = stringResource(R.string.min),
                    value = "${String.format(Locale.getDefault(), "%.1f", min)} °C",
                    modifier = Modifier.weight(1f)
                )
                TemperatureStat(
                    label = stringResource(R.string.avg),
                    value = "${String.format(Locale.getDefault(), "%.1f", avg)} °C",
                    modifier = Modifier.weight(1f)
                )
                TemperatureStat(
                    label = stringResource(R.string.max),
                    value = "${String.format(Locale.getDefault(), "%.1f", max)} °C",
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun TemperatureSparkline(
    points: List<TemperaturePoint>,
    selectedIndex: Int,
    onSelectedIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return

    val minT = points.minOf { it.temperatureCelsius }
    val maxT = points.maxOf { it.temperatureCelsius }
    val range = (maxT - minT).coerceAtLeast(0.1f)
    var chartSize by remember { mutableStateOf(IntSize.Zero) }
    val maxVisibleSpan = remember(points) { points.lastIndex.toFloat().coerceAtLeast(1f) }
    val minVisibleSpan = remember(points, maxVisibleSpan) {
        if (points.size <= 16) {
            maxVisibleSpan
        } else {
            maxOf(maxVisibleSpan * 0.18f, 12f)
        }
    }
    var viewportStart by remember(points) { mutableFloatStateOf(0f) }
    var visibleSpan by remember(points, maxVisibleSpan) { mutableFloatStateOf(maxVisibleSpan) }
    val lineColor = MaterialTheme.colorScheme.tertiary
    val selectorColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f)

    val clampedViewportStart = { start: Float, span: Float ->
        start.coerceIn(0f, (maxVisibleSpan - span).coerceAtLeast(0f))
    }
    val indexFromX = { x: Float ->
        if (chartSize.width <= 0 || points.size <= 1) {
            0
        } else {
            val widthPx = chartSize.width.toFloat().coerceAtLeast(1f)
            val ratio = (x / widthPx).coerceIn(0f, 1f)
            (viewportStart + (ratio * visibleSpan)).roundToInt().coerceIn(0, points.lastIndex)
        }
    }

    Canvas(
        modifier = modifier
            .onSizeChanged { chartSize = it }
            .pointerInput(points, chartSize, viewportStart, visibleSpan) {
                awaitEachGesture {
                    val firstDown = awaitFirstDown(requireUnconsumed = false)
                    onSelectedIndexChange(indexFromX(firstDown.position.x))

                    while (true) {
                        val event = awaitPointerEvent()
                        val pressedPointers = event.changes.filter { it.pressed }
                        if (pressedPointers.isEmpty()) break

                        if (pressedPointers.size > 1) {
                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()
                            val centroid = event.calculateCentroid(useCurrent = true)
                            val widthPx = chartSize.width.toFloat().coerceAtLeast(1f)
                            val previousSpan = visibleSpan
                            val updatedSpan = (previousSpan / zoomChange).coerceIn(minVisibleSpan, maxVisibleSpan)
                            val focusRatio = (centroid.x / widthPx).coerceIn(0f, 1f)
                            val focusIndex = viewportStart + (previousSpan * focusRatio)
                            val startAfterZoom = focusIndex - (updatedSpan * focusRatio)
                            val startAfterPan = startAfterZoom - ((panChange.x / widthPx) * updatedSpan)
                            visibleSpan = updatedSpan
                            viewportStart = clampedViewportStart(startAfterPan, updatedSpan)

                            event.changes.forEach { change ->
                                if (change.position != change.previousPosition) {
                                    change.consume()
                                }
                            }
                        } else {
                            val change = pressedPointers.first()
                            if (change.position != change.previousPosition) {
                                onSelectedIndexChange(indexFromX(change.position.x))
                                change.consume()
                            }
                        }
                    }
                }
            }
    ) {
        val horizontalPadding = 0.dp.toPx()
        val verticalPadding = 8.dp.toPx()
        val width = size.width - horizontalPadding * 2f
        val height = size.height - verticalPadding * 2f
        val startIndex = viewportStart.toInt().coerceIn(0, points.lastIndex)
        val endIndex = (viewportStart + visibleSpan).toInt()
            .coerceAtLeast(startIndex + 1)
            .coerceAtMost(points.lastIndex)

        fun xForIndex(index: Int): Float {
            if (visibleSpan <= 0f) return horizontalPadding
            val ratio = ((index - viewportStart) / visibleSpan).coerceIn(0f, 1f)
            return horizontalPadding + (ratio * width)
        }

        val path = Path()
        val areaPath = Path()

        (startIndex..endIndex).forEach { index ->
            val point = points[index]
            val ratio = ((point.temperatureCelsius - minT) / range).coerceIn(0f, 1f)
            val x = xForIndex(index)
            val y = verticalPadding + height - ratio * height
            if (index == startIndex) path.moveTo(x, y) else path.lineTo(x, y)
            if (index == startIndex) areaPath.moveTo(x, y) else areaPath.lineTo(x, y)
        }

        areaPath.lineTo(xForIndex(endIndex), verticalPadding + height)
        areaPath.lineTo(horizontalPadding, verticalPadding + height)
        areaPath.close()

        drawPath(
            path = areaPath,
            brush = Brush.verticalGradient(
                listOf(
                    lineColor.copy(alpha = 0.22f),
                    lineColor.copy(alpha = 0.04f)
                )
            )
        )
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
        )

        val safeIndex = selectedIndex.coerceIn(0, points.lastIndex)
        val selectedPoint = points[safeIndex]
        if (safeIndex in startIndex..endIndex) {
            val ratio = ((selectedPoint.temperatureCelsius - minT) / range).coerceIn(0f, 1f)
            val selectedX = xForIndex(safeIndex)
            val selectedY = verticalPadding + height - ratio * height

            drawLine(
                color = selectorColor,
                start = Offset(selectedX, verticalPadding),
                end = Offset(selectedX, verticalPadding + height),
                strokeWidth = 1.2.dp.toPx()
            )
            drawCircle(
                color = lineColor,
                radius = 4.dp.toPx(),
                center = Offset(selectedX, selectedY)
            )
        }
    }
}

@Composable
private fun TemperatureStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum, lnum"),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun PostMealReviewCard(
    readings: List<GlucosePoint>,
    unit: GlucoseUnit,
    activeRange: StatsDateRange?,
) {
    val repository = remember { com.zkcarl.zhitang.data.journal.JournalRepository() }
    val entries by repository.observeEntries().collectAsStateWithLifecycle(initialValue = emptyList())
    val isMmol = unit == GlucoseUnit.MMOL
    val meals = remember(entries, activeRange, readings, isMmol) {
        val start = activeRange?.startMillis ?: Long.MIN_VALUE
        val end = activeRange?.endMillis ?: Long.MAX_VALUE
        val nowMs = System.currentTimeMillis()
        entries
            .asSequence()
            .filter { it.type == com.zkcarl.zhitang.data.journal.JournalEntryType.CARBS }
            .filter { it.timestamp in start..end }
            .sortedByDescending { it.timestamp }
            .take(8)
            .map { entry ->
                val review = com.zkcarl.zhitang.data.journal.MealHorizonReview.fromHistory(
                    mealAtMs = entry.timestamp,
                    history = readings,
                    isMmol = isMmol,
                    nowMs = nowMs,
                    // Stats readings are already mg/dL (see StatsViewModel.toMgDl).
                    historyInDisplayUnit = false,
                    carbsGrams = entry.amount,
                )
                val end = entry.timestamp + 4L * 60L * 60L * 1000L
                val spark = readings
                    .asSequence()
                    .filter { it.timestamp in entry.timestamp..end }
                    .mapNotNull { p ->
                        val v = p.value
                        if (v.isFinite() && v > 0f) p.timestamp to v else null
                    }
                    .toList()
                Triple(entry, review, spark)
            }
            .toList()
    }
    val timeFmt = remember {
        java.text.SimpleDateFormat("M/d HH:mm", java.util.Locale.getDefault())
    }
    var sheetMealAt by rememberSaveable { mutableStateOf<Long?>(null) }
    val sheetMeal = meals.firstOrNull { it.first.timestamp == sheetMealAt }

    val shape = statsCardShape()
    Card(
        modifier = Modifier.statsModuleGlass(shape),
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = statsModuleContainerColor(MaterialTheme.colorScheme.surfaceContainerLow)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = stringResource(R.string.stats_card_meal_review),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "列表是索引，点开看分析",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
            )
            if (meals.isEmpty()) {
                Text(
                    text = stringResource(R.string.stats_card_meal_review_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                meals.forEachIndexed { index, (entry, review, _) ->
                    PostMealReviewRow(
                        title = timeFmt.format(java.util.Date(entry.timestamp)),
                        carbsLabel = entry.amount?.let { "${"%.0f".format(it)} g" },
                        review = review,
                        selected = sheetMealAt == entry.timestamp,
                        onOpen = { sheetMealAt = entry.timestamp },
                    )
                    if (index < meals.lastIndex) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.18f)
                        )
                    }
                }
            }
        }
    }

    if (sheetMeal != null) {
        val (entry, review, spark) = sheetMeal
        StableModalBottomSheet(
            onDismissRequest = { sheetMealAt = null },
            dragHandle = { CompactSheetDragHandle() },
            contentKey = entry.timestamp,
            adaptiveHeight = true,
        ) {
            PostMealReviewSheetContent(
                title = timeFmt.format(java.util.Date(entry.timestamp)),
                carbsLabel = entry.amount?.let { "${"%.0f".format(it)} g" },
                review = review,
                sparkPoints = spark,
                mealAtMs = entry.timestamp,
                isMmol = isMmol,
            )
        }
    }
}

private data class MealResponseTag(val label: String, val color: Color)

@Composable
private fun mealResponseTag(
    review: com.zkcarl.zhitang.data.journal.MealHorizonReview?,
): MealResponseTag {
    // Semantic AppTokens — AA on paper; never ad-hoc hex (HIG color.md / accessibility.md).
    val dark = com.zkcarl.zhitang.ui.isAppInDarkTheme()
    val muted = if (dark) AppTokens.textTertiaryDark else AppTokens.textTertiaryLight
    if (review == null) {
        return MealResponseTag("观察中", muted)
    }
    val rise = (review.peakMgdl ?: review.startMgdl) - review.startMgdl
    val peakMin = review.peakMinutes
    return when {
        review.lateRise -> MealResponseTag("延迟后升", if (dark) AppTokens.highDark else AppTokens.high)
        peakMin != null && peakMin <= 75 && rise >= 45f ->
            MealResponseTag("快速抬升", if (dark) AppTokens.warnDark else AppTokens.warn)
        review.snapshots.all { it.complete } ->
            MealResponseTag("平稳响应", if (dark) AppTokens.targetDark else AppTokens.target)
        else -> MealResponseTag("观察中", muted)
    }
}

@Composable
private fun PostMealReviewRow(
    title: String,
    carbsLabel: String?,
    review: com.zkcarl.zhitang.data.journal.MealHorizonReview?,
    selected: Boolean,
    onOpen: () -> Unit,
) {
    val tag = mealResponseTag(review)
    val lateRise = review?.lateRise == true
    val peakHint = when {
        review == null -> null
        review.peakMinutes != null -> "峰值约 ${review.peakMinutes}′"
        review.peakMgdl != null -> "有峰值"
        else -> null
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AppRadii.control))
            .clickable(onClick = onOpen)
            .background(
                if (selected) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f)
                else Color.Transparent
            )
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(AppSpace.tile),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(2.dp)
                .height(28.dp)
                .clip(RoundedCornerShape(1.dp))
                .background(if (lateRise) tag.color.copy(alpha = 0.85f) else Color.Transparent),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title + (carbsLabel?.let { " · $it" } ?: ""),
                style = MaterialTheme.typography.titleSmall,
            )
            peakHint?.let { peak ->
                Text(
                    text = peak,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(AppRadii.control),
            color = tag.color.copy(alpha = 0.10f),
            shadowElevation = 0.dp,
            tonalElevation = 0.dp,
        ) {
            Text(
                text = tag.label,
                style = MaterialTheme.typography.labelMedium,
                color = tag.color,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun PostMealReviewSheetContent(
    title: String,
    carbsLabel: String?,
    review: com.zkcarl.zhitang.data.journal.MealHorizonReview?,
    sparkPoints: List<Pair<Long, Float>>,
    mealAtMs: Long,
    isMmol: Boolean,
) {
    fun fmt(mgdl: Float?): String {
        val v = mgdl ?: return "—"
        return GlucoseFormatter.formatFromMgDl(v, isMmol)
    }
    val tag = mealResponseTag(review)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppSpace.gutter, vertical = 8.dp)
            .navigationBarsPadding()
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = title + (carbsLabel?.let { " · $it" } ?: ""),
            style = MaterialTheme.typography.titleLarge,
        )
        Surface(
            shape = RoundedCornerShape(AppRadii.control),
            color = tag.color.copy(alpha = 0.10f),
            shadowElevation = 0.dp,
            tonalElevation = 0.dp,
        ) {
            Text(
                text = tag.label,
                style = MaterialTheme.typography.labelLarge,
                color = tag.color,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            )
        }
        if (review == null) {
            Text(
                text = stringResource(R.string.meal_review_waiting),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Text(
                text = "起点 ${fmt(review.startMgdl)}" +
                    (review.peakMgdl?.let { " · 峰值 ${fmt(it)}" } ?: "") +
                    (review.peakMinutes?.let { " · ${it}′" } ?: "") +
                    (review.tirPercent?.let { " · 餐后 TIR ${it.toInt()}%" } ?: ""),
                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum, lnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (sparkPoints.size >= 2) {
                Text(
                    text = "实测 · 餐后 4 小时",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                )
                MealReviewSparkline(
                    points = sparkPoints,
                    mealAtMs = mealAtMs,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(96.dp),
                )
            }
            Text(
                text = review.snapshots.joinToString("   ") { snap ->
                    val value = when {
                        !snap.complete && snap.glucoseMgdl == null -> "…"
                        else -> fmt(snap.glucoseMgdl)
                    }
                    "${snap.hours}h $value"
                },
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum, lnum"),
                color = MaterialTheme.colorScheme.onSurface,
            )
            review.iobResidualHint?.let { hint ->
                Text(
                    text = hint,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Quiet 4h post-meal measured trace for the analysis panel expand. */
@Composable
private fun MealReviewSparkline(
    points: List<Pair<Long, Float>>,
    mealAtMs: Long,
    modifier: Modifier = Modifier,
) {
    val line = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f)
    val band = com.zkcarl.zhitang.ui.theme.AppTokens.target.copy(alpha = 0.10f)
    val grid = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    Canvas(modifier = modifier) {
        val start = mealAtMs.toFloat()
        val end = (mealAtMs + 4L * 60L * 60L * 1000L).toFloat()
        val span = (end - start).coerceAtLeast(1f)
        val ys = points.map { it.second }
        val yMin = minOf(70f, ys.minOrNull() ?: 70f) - 10f
        val yMax = maxOf(180f, ys.maxOrNull() ?: 180f) + 10f
        val ySpan = (yMax - yMin).coerceAtLeast(1f)
        fun xOf(t: Long) = ((t - start) / span) * size.width
        fun yOf(v: Float) = size.height - ((v - yMin) / ySpan) * size.height
        // Target wash 70–180 mg/dL
        val top = yOf(180f).coerceIn(0f, size.height)
        val bot = yOf(70f).coerceIn(0f, size.height)
        drawRect(
            color = band,
            topLeft = Offset(0f, top),
            size = Size(size.width, (bot - top).coerceAtLeast(0f)),
        )
        listOf(1, 2, 3).forEach { h ->
            val x = xOf(mealAtMs + h * 60L * 60L * 1000L)
            drawLine(grid, Offset(x, 0f), Offset(x, size.height), 1f)
        }
        val path = Path()
        points.forEachIndexed { i, (t, v) ->
            val x = xOf(t)
            val y = yOf(v)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, line, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
    }
}

@Composable
private fun InsightsCard(insights: List<StatsInsight>) {
    AnimatedVisibility(
        visible = insights.isNotEmpty(),
        enter = fadeIn(animationSpec = tween(250)) + slideInVertically(initialOffsetY = { it / 4 }),
        exit = fadeOut(animationSpec = tween(180)) + slideOutVertically(targetOffsetY = { it / 5 })
    ) {
        val shape = statsCardShape()
        Card(
            modifier = Modifier.statsModuleGlass(shape),
            shape = shape,
            colors = CardDefaults.cardColors(
                containerColor = statsModuleContainerColor(MaterialTheme.colorScheme.surfaceContainerLow)
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.insights),
                    style = MaterialTheme.typography.headlineSmallEmphasized
                )

                Spacer(modifier = Modifier.height(4.dp))

                insights.forEachIndexed { index, insight ->
                    InsightRow(insight = insight)
                    if (index < insights.lastIndex) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f),
                            modifier = Modifier.padding(start = 52.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InsightRow(insight: StatsInsight) {
    val (contentColor, icon) = when (insight.severity) {
        InsightSeverity.POSITIVE -> TirInRangeColor to Symbols.ShieldFilled
        InsightSeverity.ATTENTION -> TirHighColor to Symbols.WarningAmberFilled
        InsightSeverity.CAUTION -> TirVeryHighColor to Symbols.Error
    }
    val bgColor = contentColor.copy(alpha = 0.16f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Surface(
            shape = CircleShape,
            color = bgColor,
            modifier = Modifier.size(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = insight.title,
                style = MaterialTheme.typography.titleMedium,
                color = contentColor
            )
            Text(
                text = insight.message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun downsampleTemperaturePoints(
    points: List<TemperaturePoint>,
    maxPoints: Int
): List<TemperaturePoint> {
    if (points.size <= maxPoints || maxPoints < 8) return points

    val bucketSize = points.size.toFloat() / maxPoints.toFloat()
    val reduced = ArrayList<TemperaturePoint>(maxPoints + 2)
    var cursor = 0f

    while (cursor < points.size) {
        val start = cursor.toInt().coerceIn(0, points.lastIndex)
        val endExclusive = (cursor + bucketSize).toInt().coerceIn(start + 1, points.size)
        val bucket = points.subList(start, endExclusive)
        val low = bucket.minByOrNull { it.temperatureCelsius } ?: bucket.first()
        val high = bucket.maxByOrNull { it.temperatureCelsius } ?: bucket.last()
        if (low.timestamp <= high.timestamp) {
            reduced += low
            if (high !== low) reduced += high
        } else {
            reduced += high
            if (high !== low) reduced += low
        }
        cursor += bucketSize
    }

    return reduced.distinctBy { it.timestamp }.sortedBy { it.timestamp }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppSpace.tile)
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

internal fun formatMgDl(valueMgDl: Float, unit: GlucoseUnit): String {
    return GlucoseFormatter.formatFromMgDl(
        valueMgDl = valueMgDl,
        isMmol = unit == GlucoseUnit.MMOL
    )
}
