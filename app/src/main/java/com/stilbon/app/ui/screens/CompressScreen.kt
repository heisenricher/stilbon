package com.stilbon.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.work.WorkInfo
import androidx.compose.ui.graphics.Color
import android.provider.OpenableColumns
import com.stilbon.app.data.worker.CompressPdfWorker
import com.stilbon.app.ui.components.JapandiCard
import com.stilbon.app.ui.components.JapandiProgressCard
import com.stilbon.app.ui.viewmodel.CompressViewModel
import com.stilbon.app.ui.viewmodel.CompressViewModel.CompressMode
import com.stilbon.app.ui.viewmodel.CompressViewModel.SizeUnit
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompressScreen(
    onBack: () -> Unit,
    viewModel: CompressViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val inputUri by viewModel.inputUri.collectAsState()
    val fileName by viewModel.fileName.collectAsState()
    val isPasswordRequired by viewModel.isPasswordRequired.collectAsState()
    val password by viewModel.password.collectAsState()
    val mode by viewModel.mode.collectAsState()
    val qualityValue by viewModel.qualityValue.collectAsState()
    val targetSizeText by viewModel.targetSizeText.collectAsState()
    val targetSizeUnit by viewModel.targetSizeUnit.collectAsState()
    val workInfo by viewModel.workInfo.collectAsState()

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            viewModel.setInputUri(uri)
        }
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Compress PDF", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            if (inputUri == null) {
                // Initial Select file layout
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Choose a PDF from your device",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { filePickerLauncher.launch(arrayOf("application/pdf")) },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Select PDF File", modifier = Modifier.padding(vertical = 6.dp, horizontal = 12.dp))
                    }
                }
            } else {
                // File selected details
                JapandiCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Selected PDF",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = fileName ?: "Unknown File",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        
                        // Query real original size if available
                        val originalSize = inputUri?.let { queryFileSize(context, it) } ?: 0L
                        if (originalSize > 0) {
                            Text(
                                text = "Original Size: ${formatBytes(originalSize)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }

                // Password requirement
                AnimatedVisibility(visible = isPasswordRequired) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("This PDF is password protected", style = MaterialTheme.typography.titleSmall)
                        OutlinedTextField(
                            value = password,
                            onValueChange = { viewModel.setPassword(it) },
                            placeholder = { Text("Enter password") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline
                            )
                        )
                    }
                }

                if (workInfo == null) {
                    // Config settings (Mode Selector + Slider / Text Input)
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text(
                            text = "Compression Mode",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        // Mode selectors
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(24.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(
                                    selected = mode == CompressMode.QUALITY,
                                    onClick = { viewModel.setMode(CompressMode.QUALITY) },
                                    colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary)
                                )
                                Text("Quality Compression", modifier = Modifier.padding(start = 4.dp))
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(
                                    selected = mode == CompressMode.TARGET_SIZE,
                                    onClick = { viewModel.setMode(CompressMode.TARGET_SIZE) },
                                    colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary)
                                )
                                Text("Target File Size", modifier = Modifier.padding(start = 4.dp))
                            }
                        }

                        Divider(color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(vertical = 8.dp))

                        if (mode == CompressMode.QUALITY) {
                            // Quality slider
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Compression Quality", style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        text = "${qualityValue.toInt()}%",
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Slider(
                                    value = qualityValue,
                                    onValueChange = { viewModel.setQuality(it) },
                                    valueRange = 1f..100f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary,
                                        inactiveTrackColor = MaterialTheme.colorScheme.outline
                                    )
                                )
                                Text(
                                    text = "Lower percentage means smaller file size but lower image clarity.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        } else {
                            // Target size input
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Enter Desired File Size", style = MaterialTheme.typography.bodyLarge)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = targetSizeText,
                                        onValueChange = { viewModel.setTargetSizeText(it) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                                        )
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf(SizeUnit.MB, SizeUnit.KB).forEach { unit ->
                                            OutlinedButton(
                                                onClick = { viewModel.setTargetSizeUnit(unit) },
                                                colors = ButtonDefaults.outlinedButtonColors(
                                                    containerColor = if (targetSizeUnit == unit) {
                                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                                                    } else Color.Transparent
                                                ),
                                                border = BorderStroke(
                                                    width = 1.dp,
                                                    color = if (targetSizeUnit == unit) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else MaterialTheme.colorScheme.outline
                                                )
                                            ) {
                                                Text(unit.name, color = if (targetSizeUnit == unit) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.reset() },
                                modifier = Modifier.weight(1f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Text("Cancel", color = MaterialTheme.colorScheme.onBackground)
                            }
                            Button(
                                onClick = { viewModel.startCompression() },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Compress PDF")
                            }
                        }
                    }
                } else {
                    // Execution State (Progress or Result)
                    val state = workInfo?.state
                    val progressStage = workInfo?.progress?.getString(CompressPdfWorker.KEY_STAGE) ?: "Preparing PDF"
                    val progressPercent = workInfo?.progress?.getFloat(CompressPdfWorker.KEY_PERCENT, 0.0f) ?: 0.0f

                    when (state) {
                        WorkInfo.State.RUNNING, WorkInfo.State.ENQUEUED -> {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                JapandiProgressCard(stage = progressStage, progress = progressPercent)
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = { viewModel.cancelWork() },
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Text("Cancel Operation", color = MaterialTheme.colorScheme.onBackground)
                                }
                            }
                        }
                        WorkInfo.State.SUCCEEDED -> {
                            val outputUri = workInfo?.outputData?.getString(CompressPdfWorker.KEY_OUTPUT_URI) ?: ""
                            val origSize = workInfo?.outputData?.getLong(CompressPdfWorker.KEY_ORIGINAL_SIZE, 0L) ?: 0L
                            val compSize = workInfo?.outputData?.getLong(CompressPdfWorker.KEY_COMPRESSED_SIZE, 0L) ?: 0L
                            
                            val ratio = if (origSize > 0) {
                                (1.0f - (compSize.toFloat() / origSize.toFloat())) * 100
                            } else {
                                0.0f
                            }

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                JapandiCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                        horizontalAlignment = Alignment.Start
                                    ) {
                                        Text(
                                            text = "Compression Complete!",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Divider(color = MaterialTheme.colorScheme.outline)
                                        Text("Original Size: ${formatBytes(origSize)}")
                                        Text("Compressed Size: ${formatBytes(compSize)}")
                                        Text(
                                            text = String.format(Locale.getDefault(), "Reduction: %.1f%% smaller", ratio),
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Button(
                                        onClick = { viewModel.openFile(outputUri) },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                    ) {
                                        Text("Open File")
                                    }
                                    OutlinedButton(
                                        onClick = { viewModel.shareFile(outputUri) },
                                        modifier = Modifier.weight(1f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                    ) {
                                        Text("Share File", color = MaterialTheme.colorScheme.onBackground)
                                    }
                                }

                                OutlinedButton(
                                    onClick = { viewModel.openFolder() },
                                    modifier = Modifier.fillMaxWidth(),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Text("Open folder", color = MaterialTheme.colorScheme.onBackground)
                                }

                                Divider(color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(vertical = 8.dp))

                                Button(
                                    onClick = { viewModel.reset() },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                                ) {
                                    Text("Compress Another PDF")
                                }
                            }
                        }
                        WorkInfo.State.FAILED -> {
                            val errorMsg = workInfo?.outputData?.getString(CompressPdfWorker.KEY_ERROR) ?: "An unknown error occurred"
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                JapandiCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("Operation Failed", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                                        Text(errorMsg, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                                Button(
                                    onClick = { viewModel.reset() },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                ) {
                                    Text("Try Again")
                                }
                            }
                        }
                        else -> {
                            // Cancelled/others
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("Operation was cancelled.")
                                Button(
                                    onClick = { viewModel.reset() },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                ) {
                                    Text("Go Back")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// File Size helper queries in SAF
private fun queryFileSize(context: android.content.Context, uri: Uri): Long {
    var size = 0L
    try {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (sizeIndex != -1 && cursor.moveToFirst()) {
                size = cursor.getLong(sizeIndex)
            }
        }
    } catch (e: Exception) {
        e.printStackTrace()
    }
    return size
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt().coerceIn(0, units.size - 1)
    return String.format(Locale.US, "%.2f %s", bytes / Math.pow(1024.0, digitGroups.toDouble()), units[digitGroups])
}
