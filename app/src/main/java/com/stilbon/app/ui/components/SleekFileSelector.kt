package com.stilbon.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun SleekFileSelector(
    label: String,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accentColor = MaterialTheme.colorScheme.primary
    
    JapandiCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Elegant, minimalist line-art document/upload icon
            Canvas(modifier = Modifier.size(44.dp)) {
                val w = size.width
                val h = size.height
                val stroke = 1.6.dp.toPx()
                
                // Document shape
                drawRect(
                    color = accentColor,
                    topLeft = Offset(13.dp.toPx(), 6.dp.toPx()),
                    size = Size(18.dp.toPx(), 26.dp.toPx()),
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                
                // Minimal arrow pointing up inside document
                drawLine(
                    color = accentColor,
                    start = Offset(w / 2, h / 2 - 3.dp.toPx()),
                    end = Offset(w / 2, h / 2 + 5.dp.toPx()),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = accentColor,
                    start = Offset(w / 2 - 4.dp.toPx(), h / 2 + 1.dp.toPx()),
                    end = Offset(w / 2 + 4.dp.toPx(), h / 2 + 1.dp.toPx()),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
            }
            
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}
