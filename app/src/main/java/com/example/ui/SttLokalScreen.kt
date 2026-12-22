package com.example.ui

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.stt.StatusTone
import com.example.stt.SttUiState
import com.example.stt.SttViewModel
import com.example.ui.components.AudioWaveform
import com.example.ui.components.EngineStatusStrip
import com.example.ui.components.GuideBottomSheet
import com.example.ui.components.LanguageModelCard
import com.example.ui.components.SessionLogCard
import com.example.ui.components.TranscriptStageCard
import com.example.ui.theme.LocalStudioExtraColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SttLokalScreen(
    viewModel: SttViewModel,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var showGuideSheet by rememberSaveable { mutableStateOf(false) }

    val copiedMessage = stringResource(R.string.status_copied)

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            viewModel.startListening()
        } else {
            viewModel.onPermissionDenied()
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshAvailability()
    }

    val requestStartListening: () -> Unit = {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.startListening()
        } else {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val copyTranscript: () -> Unit = {
        val text = uiState.finalText
        if (text.isNotBlank()) {
            val clipboard = context.getSystemService(ClipboardManager::class.java)
            clipboard?.setPrimaryClip(ClipData.newPlainText("STT Lokal", text))
            coroutineScope.launch {
                snackbarHostState.showSnackbar(
                    message = copiedMessage,
                    duration = SnackbarDuration.Short,
                )
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = stringResource(R.string.app_subtitle),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showGuideSheet = true },
                        modifier = Modifier.testTag("open_guide_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.HelpOutline,
                            contentDescription = stringResource(R.string.cd_help_guide),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = 4.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                EngineStatusStrip(
                    availability = uiState.engineAvailability,
                    sdkInt = uiState.sdkInt,
                )

                RecorderControlDeck(
                    uiState = uiState,
                    onStartClick = requestStartListening,
                    onStopClick = viewModel::stopListening,
                    onCancelClick = viewModel::cancelListening,
                )

                TranscriptStageCard(
                    uiState = uiState,
                    onCopy = copyTranscript,
                    onClear = viewModel::clearTranscript,
                )

                LanguageModelCard(
                    uiState = uiState,
                    onLanguageChange = viewModel::updateLanguageCode,
                    onQuickSelect = viewModel::selectQuickLanguage,
                    onDownloadModel = viewModel::downloadOfflineModel,
                    onCheckSupport = viewModel::checkLanguageSupport,
                )

                AnimatedVisibility(
                    visible = uiState.history.isNotEmpty(),
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    SessionLogCard(
                        entries = uiState.history,
                        onClearHistory = viewModel::clearHistory,
                    )
                }
            }
        }
    }

    if (showGuideSheet) {
        GuideBottomSheet(onDismiss = { showGuideSheet = false })
    }
}

@Composable
private fun RecorderControlDeck(
    uiState: SttUiState,
    onStartClick: () -> Unit,
    onStopClick: () -> Unit,
    onCancelClick: () -> Unit,
) {
    val extraColors = LocalStudioExtraColors.current
    val statusColor by animateColorAsState(
        targetValue = when (uiState.statusTone) {
            StatusTone.ACTIVE -> MaterialTheme.colorScheme.primary
            StatusTone.SUCCESS -> MaterialTheme.colorScheme.secondary
            StatusTone.CAUTION -> extraColors.caution
            StatusTone.ERROR -> MaterialTheme.colorScheme.error
            StatusTone.NEUTRAL -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        label = "status_color",
    )

    val buttonScale by animateFloatAsState(
        targetValue = if (uiState.isListeningOrStarting) 1.02f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "mic_btn_scale",
    )

    val glowStart = MaterialTheme.colorScheme.primary.copy(
        alpha = if (uiState.isListeningOrStarting) 0.14f else 0.04f,
    )
    val surfaceLow = MaterialTheme.colorScheme.surfaceContainerLow

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("recorder_deck"),
        shape = MaterialTheme.shapes.large,
        color = surfaceLow,
        border = BorderStroke(
            width = if (uiState.isListeningOrStarting) 1.5.dp else 1.dp,
            color = if (uiState.isListeningOrStarting) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        colors = listOf(glowStart, Color.Transparent),
                    ),
                )
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Live status line
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(statusColor),
                )
                Text(
                    text = uiState.statusMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = statusColor,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("status_message_text"),
                )
            }

            // Live RMS waveform driven directly by SpeechRecognizer.onRmsChanged
            AudioWaveform(
                levels = uiState.rmsLevels,
                isActive = uiState.isListeningOrStarting,
                isProcessing = uiState.isProcessing,
            )

            // Primary tactile action buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!uiState.isActiveSession) {
                    Button(
                        onClick = onStartClick,
                        enabled = uiState.canUseOnDevice,
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .scale(buttonScale)
                            .testTag("start_speaking_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Mic,
                            contentDescription = stringResource(R.string.cd_start_speaking),
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.btn_start_speaking),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                } else {
                    Button(
                        onClick = onStopClick,
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.onSurface,
                            contentColor = MaterialTheme.colorScheme.surface,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .scale(buttonScale)
                            .testTag("stop_listening_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Stop,
                            contentDescription = stringResource(R.string.cd_stop_listening),
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.btn_stop),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                    OutlinedButton(
                        onClick = onCancelClick,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("cancel_listening_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.btn_cancel),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            if (uiState.permissionDenied) {
                Text(
                    text = stringResource(R.string.label_permission_rationale),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}
