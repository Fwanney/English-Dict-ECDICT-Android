package com.ecdict.app.ui.component

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun FrequencyRank(label: String, rank: Int?, modifier: Modifier = Modifier) {
    if (rank == null || rank == 0) return

    val rankColor = when {
        rank <= 3000 -> Color(0xFF2E7D32)
        rank <= 10000 -> Color(0xFF1565C0)
        else -> Color(0xFF757575)
    }

    val rankText = when {
        rank >= 1_000_000 -> "${"%,d".format(rank / 1_000_000)}M+"
        rank >= 1_000 -> "${"%,d".format(rank / 1_000)}K+"
        else -> "%,d".format(rank)
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = "#$rankText",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = rankColor
        )
    }
}
