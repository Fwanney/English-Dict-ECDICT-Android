package com.ecdict.app.data.model

import androidx.compose.ui.graphics.Color

enum class ExamTag(val key: String, val displayName: String, val color: Color) {
    ZHONGKAO("zk", "中考", Color(0xFFE91E63)),
    GAOKAO("gk", "高考", Color(0xFF9C27B0)),
    CET4("cet4", "CET-4", Color(0xFF2196F3)),
    CET6("cet6", "CET-6", Color(0xFF3F51B5)),
    IELTS("ielts", "IELTS", Color(0xFF4CAF50)),
    TOEFL("toefl", "TOEFL", Color(0xFFFF9800)),
    GRE("gre", "GRE", Color(0xFFF44336)),
    KAOYAN("kaoyan", "考研", Color(0xFF795548));

    companion object {
        private val tagMap = entries.associateBy { it.key }

        fun fromKey(key: String): ExamTag? = tagMap[key]
    }
}
