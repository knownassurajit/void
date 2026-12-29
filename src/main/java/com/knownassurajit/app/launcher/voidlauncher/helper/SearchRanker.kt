package com.knownassurajit.app.launcher.voidlauncher.helper

import java.util.Locale

/**
 * Shared relevance ranking for VOID Launcher search bars.
 *
 * Matches against primary keywords (such as app, widget, font, or section names) always outrank
 * matches against related keywords (such as package tokens, owning app names, or secondary setting
 * terms), which in turn outrank cross-field multi-token matches. Within the same source, exact
 * matches come before word matches, prefixes, substrings, and non-contiguous multi-token matches.
 *
 * Pure Kotlin (no Android types) so every ranking rule is JVM-testable.
 */
object SearchRanker {

    /** Which field produced the best match (lower value = higher priority). */
    enum class Source(val priority: Int) {
        PRIMARY(0),
        RELATED(1),
        CROSS_FIELD(2),
    }

    /** How strongly the query matched the text (lower value = higher priority). */
    enum class MatchKind(val priority: Int) {
        EXACT_FULL(0),
        EXACT_WORD_START(1),
        EXACT_WORD(2),
        PREFIX(3),
        WORD_PREFIX(4),
        SUBSTRING(5),
        MULTI_TOKEN_WORDS(6),
        MULTI_TOKEN_PREFIX(7),
        MULTI_TOKEN_SUBSTRING(8),
    }

    /**
     * Ordered relevance score returned by [rank]. Lower values sort first.
     * Ties prefer an earlier match [position] and shorter matched text [length].
     */
    data class MatchRank(
        val source: Source,
        val kind: MatchKind,
        val position: Int,
        val length: Int,
    ) : Comparable<MatchRank> {
        override fun compareTo(other: MatchRank): Int {
            val sourceCmp = source.priority.compareTo(other.source.priority)
            if (sourceCmp != 0) return sourceCmp
            val kindCmp = kind.priority.compareTo(other.kind.priority)
            if (kindCmp != 0) return kindCmp
            val posCmp = position.compareTo(other.position)
            if (posCmp != 0) return posCmp
            return length.compareTo(other.length)
        }
    }

    private val WHITESPACE = Regex("\\s+")
    private val PACKAGE_DELIMITERS = charArrayOf('.', '_', '-')
    private val PACKAGE_BOILERPLATE = setOf("com", "org", "net", "io", "co", "app", "apps", "android")

    /** Trims, collapses repeated whitespace, and lowercases [text] for deterministic matching. */
    fun normalize(text: String): String =
        text.trim().replace(WHITESPACE, " ").lowercase(Locale.ROOT)

    /** Extracts meaningful related keywords from an Android [packageName], skipping boilerplate segments. */
    fun packageKeywords(packageName: String): List<String> =
        packageName
            .split(*PACKAGE_DELIMITERS)
            .mapNotNull { raw ->
                val token = raw.trim().lowercase(Locale.ROOT)
                token.takeIf { it.isNotEmpty() && it !in PACKAGE_BOILERPLATE }
            }
            .distinct()

    /** Returns true when [query] is blank or matches [primary] or any entry in [related]. */
    fun matches(
        query: String,
        primary: String,
        related: List<String> = emptyList(),
    ): Boolean = query.isBlank() || rank(query, primary, related) != null

    /** Computes the highest-priority [MatchRank] for [query] against [primary] and [related], or null if unmatched. */
    fun rank(
        query: String,
        primary: String,
        related: List<String> = emptyList(),
    ): MatchRank? = rank(query, listOf(primary), related)

    /** Computes the highest-priority [MatchRank] for [query] against [primaries] and [related], or null if unmatched. */
    fun rank(
        query: String,
        primaries: List<String>,
        related: List<String> = emptyList(),
    ): MatchRank? {
        val needle = normalize(query)
        if (needle.isEmpty()) return null
        val tokens = needle.split(' ')

        val bestPrimary = bestIn(needle, tokens, primaries, Source.PRIMARY)
        if (bestPrimary != null) return bestPrimary

        val bestRelated = bestIn(needle, tokens, related, Source.RELATED)
        if (bestRelated != null) return bestRelated

        if (tokens.size > 1 && related.isNotEmpty()) {
            val combined = buildString {
                primaries.forEach { if (it.isNotBlank()) append(it).append(' ') }
                related.forEach { if (it.isNotBlank()) append(it).append(' ') }
            }
            val primaryLength = primaries.firstOrNull { it.isNotBlank() }?.let { normalize(it).length } ?: combined.length
            val crossMatch = matchMultiToken(tokens, normalize(combined))
            if (crossMatch != null) {
                return MatchRank(
                    source = Source.CROSS_FIELD,
                    kind = crossMatch.first,
                    position = crossMatch.second,
                    length = primaryLength,
                )
            }
        }
        return null
    }

    /**
     * Filters and sorts [items] by [MatchRank] ascending (exact keyword first, related keywords
     * afterwards), using [tieBreaker] when two items share the same rank. Blank queries return
     * [items] unchanged.
     */
    fun <T> filterAndSort(
        items: List<T>,
        query: String,
        primary: (T) -> String,
        related: (T) -> List<String> = { emptyList() },
        tieBreaker: Comparator<T>? = null,
    ): List<T> {
        if (query.isBlank()) return items
        val scored = items.mapNotNull { item ->
            val match = rank(query, primary(item), related(item)) ?: return@mapNotNull null
            ScoredItem(item, match)
        }
        val comparator = if (tieBreaker != null) {
            compareBy<ScoredItem<T>> { it.rank }.thenComparator { a, b -> tieBreaker.compare(a.item, b.item) }
        } else {
            compareBy { it.rank }
        }
        return scored.sortedWith(comparator).map { it.item }
    }

    private data class ScoredItem<T>(val item: T, val rank: MatchRank)

    private fun bestIn(
        needle: String,
        tokens: List<String>,
        candidates: List<String>,
        source: Source,
    ): MatchRank? {
        var best: MatchRank? = null
        for (raw in candidates) {
            val candidate = normalize(raw)
            if (candidate.isEmpty()) continue
            val candidateRank = matchCandidate(needle, tokens, candidate, source) ?: continue
            if (best == null || candidateRank < best) best = candidateRank
        }
        return best
    }

    private fun matchCandidate(
        needle: String,
        tokens: List<String>,
        candidate: String,
        source: Source,
    ): MatchRank? {
        if (candidate == needle) {
            return MatchRank(source, MatchKind.EXACT_FULL, position = 0, length = candidate.length)
        }

        var bestKind: MatchKind? = null
        var bestPos = Int.MAX_VALUE
        var searchFrom = 0
        while (searchFrom <= candidate.length - needle.length) {
            val index = candidate.indexOf(needle, startIndex = searchFrom)
            if (index < 0) break
            val end = index + needle.length
            val atStart = index == 0
            val wordStart = atStart || isBoundary(candidate[index - 1])
            val wordEnd = end == candidate.length || isBoundary(candidate[end])
            val kind = when {
                atStart && wordEnd -> MatchKind.EXACT_WORD_START
                wordStart && wordEnd -> MatchKind.EXACT_WORD
                atStart -> MatchKind.PREFIX
                wordStart -> MatchKind.WORD_PREFIX
                else -> MatchKind.SUBSTRING
            }
            if (bestKind == null || kind.priority < bestKind.priority) {
                bestKind = kind
                bestPos = index
                if (kind == MatchKind.EXACT_WORD_START) break
            }
            searchFrom = index + 1
        }
        if (bestKind != null) {
            return MatchRank(source, bestKind, position = bestPos, length = candidate.length)
        }

        if (tokens.size > 1) {
            val multi = matchMultiToken(tokens, candidate)
            if (multi != null) {
                return MatchRank(source, multi.first, position = multi.second, length = candidate.length)
            }
        }
        return null
    }

    private fun matchMultiToken(
        tokens: List<String>,
        candidate: String,
    ): Pair<MatchKind, Int>? {
        var worstLevel = 0 // 0 = exact word, 1 = word prefix, 2 = substring
        var firstPos = Int.MAX_VALUE
        for (token in tokens) {
            val match = bestTokenMatch(token, candidate) ?: return null
            if (match.first > worstLevel) worstLevel = match.first
            if (match.second < firstPos) firstPos = match.second
        }
        val kind = when (worstLevel) {
            0 -> MatchKind.MULTI_TOKEN_WORDS
            1 -> MatchKind.MULTI_TOKEN_PREFIX
            else -> MatchKind.MULTI_TOKEN_SUBSTRING
        }
        return kind to firstPos
    }

    /** Returns `(matchLevel, startIndex)` where `0` = whole word, `1` = word prefix, `2` = substring. */
    private fun bestTokenMatch(token: String, candidate: String): Pair<Int, Int>? {
        var bestLevel = Int.MAX_VALUE
        var bestPos = Int.MAX_VALUE
        var searchFrom = 0
        while (searchFrom <= candidate.length - token.length) {
            val index = candidate.indexOf(token, startIndex = searchFrom)
            if (index < 0) break
            val end = index + token.length
            val wordStart = index == 0 || isBoundary(candidate[index - 1])
            val wordEnd = end == candidate.length || isBoundary(candidate[end])
            val level = when {
                wordStart && wordEnd -> 0
                wordStart -> 1
                else -> 2
            }
            if (level < bestLevel) {
                bestLevel = level
                bestPos = index
                if (level == 0) break
            }
            searchFrom = index + 1
        }
        return if (bestLevel == Int.MAX_VALUE) null else bestLevel to bestPos
    }

    private fun isBoundary(ch: Char): Boolean = !ch.isLetterOrDigit()
}
