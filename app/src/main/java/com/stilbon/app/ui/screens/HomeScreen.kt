package com.stilbon.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stilbon.app.ui.components.JapandiCard

@Composable
fun HomeScreen(
    onNavigateToCompress: () -> Unit,
    onNavigateToImageToPdf: () -> Unit,
    onNavigateToPdfToImage: () -> Unit,
    onNavigateToMerge: () -> Unit,
    onNavigateToSplit: () -> Unit
) {
    val scrollState = rememberScrollState()
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 24.dp, vertical = 40.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // App Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp)
        ) {
            Text(
                text = "Stilbon",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Offline PDF utilities",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.secondary
            )
        }

        // Action Cards
        HomeScreenCard(
            title = "Compress PDF",
            description = "Reduce file size while preserving high visual quality",
            icon = { CompressIcon(color = MaterialTheme.colorScheme.primary) },
            onClick = onNavigateToCompress
        )

        HomeScreenCard(
            title = "Image to PDF",
            description = "Convert multiple images to PDF preserving their dimensions",
            icon = { ImageToPdfIcon(color = MaterialTheme.colorScheme.primary) },
            onClick = onNavigateToImageToPdf
        )

        HomeScreenCard(
            title = "PDF to Image",
            description = "Extract pages into high resolution PNG, JPEG, or WEBP",
            icon = { PdfToImageIcon(color = MaterialTheme.colorScheme.primary) },
            onClick = onNavigateToPdfToImage
        )

        HomeScreenCard(
            title = "Merge PDF",
            description = "Combine multiple PDF files in custom order",
            icon = { MergeIcon(color = MaterialTheme.colorScheme.primary) },
            onClick = onNavigateToMerge
        )

        HomeScreenCard(
            title = "Split PDF",
            description = "Extract custom page ranges into separate PDF files",
            icon = { SplitIcon(color = MaterialTheme.colorScheme.primary) },
            onClick = onNavigateToSplit
        )
        
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun HomeScreenCard(
    title: String,
    description: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    JapandiCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            icon()
            Spacer(modifier = Modifier.width(20.dp))
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    lineHeight = 20.sp
                )
            }
        }
    }
}

// Custom Premium Canvas-based Icons for Japandi Look
@Composable
fun CompressIcon(color: Color) {
    Canvas(modifier = Modifier.size(48.dp)) {
        val w = size.width
        val h = size.height
        val margin = 8.dp.toPx()
        val stroke = 2.5.dp.toPx()

        // Outer square
        drawRect(
            color = color,
            topLeft = Offset(margin, margin),
            size = Size(w - 2 * margin, h - 2 * margin),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )

        // Compression arrows
        // Top pointing down
        drawLine(
            color = color,
            start = Offset(w / 2, margin + 4.dp.toPx()),
            end = Offset(w / 2, h / 2 - 2.dp.toPx()),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(w / 2 - 4.dp.toPx(), h / 2 - 6.dp.toPx()),
            end = Offset(w / 2, h / 2 - 2.dp.toPx()),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(w / 2 + 4.dp.toPx(), h / 2 - 6.dp.toPx()),
            end = Offset(w / 2, h / 2 - 2.dp.toPx()),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )

        // Bottom pointing up
        drawLine(
            color = color,
            start = Offset(w / 2, h - margin - 4.dp.toPx()),
            end = Offset(w / 2, h / 2 + 2.dp.toPx()),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(w / 2 - 4.dp.toPx(), h / 2 + 6.dp.toPx()),
            end = Offset(w / 2, h / 2 + 2.dp.toPx()),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(w / 2 + 4.dp.toPx(), h / 2 + 6.dp.toPx()),
            end = Offset(w / 2, h / 2 + 2.dp.toPx()),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun ImageToPdfIcon(color: Color) {
    Canvas(modifier = Modifier.size(48.dp)) {
        val w = size.width
        val h = size.height
        val stroke = 2.5.dp.toPx()

        // Background Document Shape
        drawRect(
            color = color.copy(alpha = 0.3f),
            topLeft = Offset(14.dp.toPx(), 6.dp.toPx()),
            size = Size(24.dp.toPx(), 32.dp.toPx()),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )

        // Foreground Image Shape (Offset to left)
        drawRect(
            color = color,
            topLeft = Offset(8.dp.toPx(), 14.dp.toPx()),
            size = Size(22.dp.toPx(), 22.dp.toPx()),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        
        // Mountain in the image
        drawLine(
            color = color,
            start = Offset(8.dp.toPx(), 30.dp.toPx()),
            end = Offset(18.dp.toPx(), 20.dp.toPx()),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(15.dp.toPx(), 30.dp.toPx()),
            end = Offset(24.dp.toPx(), 24.dp.toPx()),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun PdfToImageIcon(color: Color) {
    Canvas(modifier = Modifier.size(48.dp)) {
        val w = size.width
        val h = size.height
        val stroke = 2.5.dp.toPx()

        // Background Image Shape
        drawRect(
            color = color.copy(alpha = 0.3f),
            topLeft = Offset(18.dp.toPx(), 14.dp.toPx()),
            size = Size(22.dp.toPx(), 22.dp.toPx()),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )

        // Foreground Document Shape (Offset to left)
        drawRect(
            color = color,
            topLeft = Offset(8.dp.toPx(), 6.dp.toPx()),
            size = Size(24.dp.toPx(), 32.dp.toPx()),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        
        // Lines on document
        drawLine(
            color = color,
            start = Offset(14.dp.toPx(), 14.dp.toPx()),
            end = Offset(26.dp.toPx(), 14.dp.toPx()),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(14.dp.toPx(), 22.dp.toPx()),
            end = Offset(22.dp.toPx(), 22.dp.toPx()),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun MergeIcon(color: Color) {
    Canvas(modifier = Modifier.size(48.dp)) {
        val w = size.width
        val h = size.height
        val stroke = 2.5.dp.toPx()

        // Left Document
        drawRect(
            color = color,
            topLeft = Offset(6.dp.toPx(), 10.dp.toPx()),
            size = Size(16.dp.toPx(), 24.dp.toPx()),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )

        // Right Document
        drawRect(
            color = color,
            topLeft = Offset(26.dp.toPx(), 14.dp.toPx()),
            size = Size(16.dp.toPx(), 24.dp.toPx()),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        
        // Merge arrows meeting in the middle
        drawLine(
            color = color,
            start = Offset(10.dp.toPx(), 6.dp.toPx()),
            end = Offset(38.dp.toPx(), 6.dp.toPx()),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun SplitIcon(color: Color) {
    Canvas(modifier = Modifier.size(48.dp)) {
        val w = size.width
        val h = size.height
        val stroke = 2.5.dp.toPx()

        // Large base PDF shape
        drawRect(
            color = color,
            topLeft = Offset(14.dp.toPx(), 6.dp.toPx()),
            size = Size(20.dp.toPx(), 28.dp.toPx()),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )

        // Split scissor cut line
        drawLine(
            color = color,
            start = Offset(6.dp.toPx(), 24.dp.toPx()),
            end = Offset(42.dp.toPx(), 24.dp.toPx()),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}
