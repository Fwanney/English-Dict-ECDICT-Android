package com.ecdict.app.ui.component

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ecdict.app.data.model.ExamTag

@Composable
fun ExamTagBadge(tag: ExamTag, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(4.dp),
        color = tag.color.copy(alpha = 0.15f)
    ) {
        Text(
            text = tag.displayName,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            color = tag.color,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
