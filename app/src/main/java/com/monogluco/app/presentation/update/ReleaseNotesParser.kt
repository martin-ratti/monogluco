package com.monogluco.app.presentation.update

enum class ChangeCategory(val label: String) {
    FEATURE("Nuevo"),
    IMPROVEMENT("Mejora"),
    FIX("Corrección"),
    SECURITY("Seguridad")
}

data class ReleaseChangeItem(
    val category: ChangeCategory,
    val text: String
)

object ReleaseNotesParser {

    private const val MAX_ITEMS = 8

    private val HTML_COMMENT_REGEX = Regex("<!--.*?-->")
    private val LEADING_BULLET_REGEX = Regex("""^(?:[-*•+]|\d+[.)])\s+""")
    private val TRAILING_PR_META_REGEX = Regex("""\s+by\s+@\S+\s+in\s+https?://\S+.*$""", RegexOption.IGNORE_CASE)
    private val TRAILING_IN_URL_REGEX = Regex("""\s+in\s+https?://\S+.*$""", RegexOption.IGNORE_CASE)
    private val TRAILING_PR_NUMBER_REGEX = Regex("""\s*\(#\d+\)\s*$""")
    private val URL_REGEX = Regex("""https?://\S+""")
    private val MARKDOWN_FORMAT_REGEX = Regex("""(\*\*|__|`)""")
    private val CONVENTIONAL_PREFIX_REGEX = Regex(
        """^(feat|fix|security|sec|perf|style|refactor|chore|docs|ci|test|build)(?:\([^)]+\))?!?:\s*""",
        RegexOption.IGNORE_CASE
    )
    private val EXPLICIT_SPANISH_PREFIX_REGEX = Regex(
        """^(nuevo|nueva|novedad|mejora|mejoras|corrección|correccion|fix|seguridad):\s*""",
        RegexOption.IGNORE_CASE
    )
    private val MULTI_SPACE_REGEX = Regex("""\s{2,}""")

    private val FALLBACK_ITEM = ReleaseChangeItem(
        category = ChangeCategory.IMPROVEMENT,
        text = "Mejoras generales de estabilidad, diseño y rendimiento."
    )

    fun parse(rawNotes: String): List<ReleaseChangeItem> {
        if (rawNotes.isBlank()) return listOf(FALLBACK_ITEM)

        val seen = HashSet<String>()
        val items = mutableListOf<ReleaseChangeItem>()

        rawNotes.lineSequence()
            .map { it.trim() }
            .forEach { rawLine ->
                if (items.size >= MAX_ITEMS) return@forEach
                if (rawLine.isEmpty()) return@forEach
                if (rawLine.startsWith("#")) return@forEach
                if (rawLine.startsWith("<!--") && rawLine.endsWith("-->")) return@forEach
                if (rawLine.contains("full changelog", ignoreCase = true)) return@forEach
                if (rawLine.contains("new contributors", ignoreCase = true)) return@forEach

                var line = rawLine
                    .replace(HTML_COMMENT_REGEX, "")
                    .trim()
                line = line.replace(LEADING_BULLET_REGEX, "").trim()
                line = line.replace(TRAILING_PR_META_REGEX, "").trim()
                line = line.replace(TRAILING_IN_URL_REGEX, "").trim()
                line = line.replace(TRAILING_PR_NUMBER_REGEX, "").trim()
                line = line.replace(URL_REGEX, "").trim()
                line = line.replace(MARKDOWN_FORMAT_REGEX, "").trim()
                line = line.replace(MULTI_SPACE_REGEX, " ").trim()
                line = line.trimEnd(':', '-', '—', '·', ',').trim()

                if (line.length < 4) return@forEach

                val (detectedCategory, cleanedText) = extractCategoryAndText(line)
                val finalSentence = cleanedText
                    .replace(MULTI_SPACE_REGEX, " ")
                    .trim()
                    .replaceFirstChar { ch ->
                        if (ch.isLowerCase()) ch.titlecase() else ch.toString()
                    }

                if (finalSentence.length < 4) return@forEach
                val dedupeKey = finalSentence.lowercase()
                if (seen.add(dedupeKey)) {
                    items.add(ReleaseChangeItem(category = detectedCategory, text = finalSentence))
                }
            }

        return items.ifEmpty { listOf(FALLBACK_ITEM) }
    }

    private fun extractCategoryAndText(line: String): Pair<ChangeCategory, String> {
        val convMatch = CONVENTIONAL_PREFIX_REGEX.find(line)
        if (convMatch != null) {
            val type = convMatch.groupValues[1].lowercase()
            val stripped = line.removeRange(convMatch.range).trim()
            val category = when (type) {
                "feat" -> ChangeCategory.FEATURE
                "fix" -> ChangeCategory.FIX
                "security", "sec" -> ChangeCategory.SECURITY
                else -> ChangeCategory.IMPROVEMENT
            }
            return category to stripped
        }

        val esMatch = EXPLICIT_SPANISH_PREFIX_REGEX.find(line)
        if (esMatch != null) {
            val label = esMatch.groupValues[1].lowercase()
            val stripped = line.removeRange(esMatch.range).trim()
            val category = when {
                label.startsWith("nuev") || label == "novedad" -> ChangeCategory.FEATURE
                label.startsWith("correc") || label == "fix" -> ChangeCategory.FIX
                label == "seguridad" -> ChangeCategory.SECURITY
                else -> ChangeCategory.IMPROVEMENT
            }
            return category to stripped
        }

        val lower = line.lowercase()
        val inferred = when {
            lower.contains("seguridad") || lower.contains("security") || lower.contains("cifrad") ->
                ChangeCategory.SECURITY
            lower.contains("correg") || lower.contains("arregl") || lower.contains("solucion") ->
                ChangeCategory.FIX
            lower.startsWith("agreg") || lower.startsWith("nuev") || lower.contains("incorpor") ->
                ChangeCategory.FEATURE
            else -> ChangeCategory.IMPROVEMENT
        }
        return inferred to line
    }
}
