package com.ecdict.app.data.model

data class DictEntry(
    val id: Long,
    val word: String,
    val phonetic: String?,
    val definition: String?,
    val translation: String?,
    val pos: String?,
    val collins: Int,
    val oxford: Int,
    val tag: String?,
    val bnc: Int?,
    val frq: Int?,
    val exchange: String?,
    val detail: String?,
    val audio: String?
) {
    val isOxford3000: Boolean get() = oxford == 1

    val collinsStars: Int get() = collins.coerceIn(0, 5)

    val examTags: List<String>
        get() = tag?.split(" ")?.filter { it.isNotBlank() } ?: emptyList()

    val parsedDefinitions: List<String>
        get() = definition?.split("\n")?.filter { it.isNotBlank() } ?: emptyList()

    val parsedTranslations: List<String>
        get() = translation?.split("\n")?.filter { it.isNotBlank() } ?: emptyList()

    val parsedExchanges: List<WordExchange>
        get() = exchange?.split("/")?.mapNotNull { token ->
            val parts = token.split(":", limit = 2)
            if (parts.size == 2) WordExchange(parts[0], parts[1]) else null
        } ?: emptyList()

    val parsedPos: List<PosEntry>
        get() = pos?.split("/")?.mapNotNull { token ->
            val parts = token.split(":", limit = 2)
            if (parts.size == 2) {
                PosEntry(parts[0], parts[1].toIntOrNull() ?: 0)
            } else {
                PosEntry(token, 100)
            }
        } ?: emptyList()
}

data class WordExchange(
    val type: String,
    val form: String
) {
    val typeLabel: String
        get() = when (type) {
            "p" -> "过去式"
            "d" -> "过去分词"
            "i" -> "现在分词"
            "3" -> "第三人称单数"
            "r" -> "比较级"
            "t" -> "最高级"
            "s" -> "复数"
            "0" -> "原形"
            "1" -> "变体"
            else -> type
        }
}

data class ExampleSentence(
    val english: String,
    val chinese: String
)

data class PosEntry(
    val pos: String,
    val percentage: Int
) {
    val displayName: String
        get() = when (pos.lowercase()) {
            "n" -> "名词"
            "v" -> "动词"
            "adj", "a" -> "形容词"
            "adv", "ad" -> "副词"
            "prep", "pr" -> "介词"
            "pron", "pn" -> "代词"
            "conj", "c" -> "连词"
            "int", "i" -> "感叹词"
            "art" -> "冠词"
            "num" -> "数词"
            "det" -> "限定词"
            "aux" -> "助动词"
            else -> pos
        }
}
