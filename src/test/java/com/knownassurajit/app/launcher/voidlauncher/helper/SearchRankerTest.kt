package com.knownassurajit.app.launcher.voidlauncher.helper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchRankerTest {

    private data class Candidate(
        val label: String,
        val pkg: String = "",
    )

    @Test
    fun exactMatch_outranksWordPrefixSubstringAndRelatedKeywords() {
        val items = listOf(
            Candidate("Inbox", "com.example.webmail"),
            Candidate("Daily Client", "com.example.mail"),
            Candidate("Gmail", "com.google.android.gm"),
            Candidate("Email", "com.android.email"),
            Candidate("Fast Mailbox", "com.example.fast"),
            Candidate("Mailbox", "com.example.box"),
            Candidate("Proton Mail", "ch.protonmail.android"),
            Candidate("Mail Lite", "com.example.lite"),
            Candidate("Mail", "com.example.core"),
        )

        val ranked = SearchRanker.filterAndSort(
            items = items,
            query = "mail",
            primary = { it.label },
            related = { SearchRanker.packageKeywords(it.pkg) },
            tieBreaker = compareBy(String.CASE_INSENSITIVE_ORDER) { it.label },
        )

        assertEquals(
            listOf(
                "Mail",
                "Mail Lite",
                "Proton Mail",
                "Mailbox",
                "Fast Mailbox",
                "Email",
                "Gmail",
                "Daily Client",
                "Inbox",
            ),
            ranked.map { it.label },
        )
    }

    @Test
    fun primarySubstring_outranksRelatedExactMatch() {
        val primarySub = SearchRanker.rank(query = "mail", primary = "Gmail", related = emptyList())!!
        val relatedExact = SearchRanker.rank(query = "mail", primary = "Daily", related = listOf("mail"))!!
        assertTrue(primarySub < relatedExact)
    }

    @Test
    fun relatedKeywords_rankExactBeforePrefixBeforeSubstring() {
        val items = listOf(
            Candidate("Alpha", "com.example.webmail"),
            Candidate("Beta", "com.example.mailbox"),
            Candidate("Gamma", "com.example.mail"),
        )
        val ranked = SearchRanker.filterAndSort(
            items = items,
            query = "mail",
            primary = { it.label },
            related = { SearchRanker.packageKeywords(it.pkg) },
        )
        assertEquals(listOf("Gamma", "Beta", "Alpha"), ranked.map { it.label })
    }

    @Test
    fun multipleOccurrences_picksStrongestMatchInSameCandidate() {
        val rank = SearchRanker.rank(query = "mail", primary = "Mailbox Mail")!!
        assertEquals(SearchRanker.Source.PRIMARY, rank.source)
        assertEquals(SearchRanker.MatchKind.EXACT_WORD, rank.kind)
        assertEquals(8, rank.position)
    }

    @Test
    fun multiTokenQuery_ranksExactThenPrefixThenWordsThenPrefixTokensThenSubstringThenCrossField() {
        val items = listOf(
            Candidate("Search", "com.android.chrome"),
            Candidate("Cal", "com.google.android.apps.work"),
            Candidate("Google Vertical", "com.example.v"),
            Candidate("Calendar Google", "com.example.cg"),
            Candidate("Cal Google", "com.example.rev"),
            Candidate("Google Calendar", "com.google.cal"),
            Candidate("Google Cal", "com.example.gc"),
            Candidate("My Google Cal Notes", "com.example.notes"),
        )

        val ranked = SearchRanker.filterAndSort(
            items = items,
            query = "google cal",
            primary = { it.label },
            related = { SearchRanker.packageKeywords(it.pkg) },
        )

        assertEquals(
            listOf(
                "Google Cal", // PRIMARY EXACT_FULL
                "My Google Cal Notes", // PRIMARY EXACT_WORD
                "Google Calendar", // PRIMARY PREFIX
                "Cal Google", // PRIMARY MULTI_TOKEN_WORDS
                "Calendar Google", // PRIMARY MULTI_TOKEN_PREFIX
                "Google Vertical", // PRIMARY MULTI_TOKEN_SUBSTRING ("verti[cal]")
                "Cal", // CROSS_FIELD (primary "Cal" + related "google")
            ),
            ranked.map { it.label },
        )
    }

    @Test
    fun crossFieldMultiTokenQuery_matchesAfterPrimaryAndRelated() {
        val primaryExact = SearchRanker.rank(
            query = "chrome search",
            primary = "Chrome Search",
            related = listOf("Browser"),
        )!!
        val crossField = SearchRanker.rank(
            query = "chrome search",
            primary = "Search",
            related = listOf("Chrome"),
        )!!
        assertEquals(SearchRanker.Source.PRIMARY, primaryExact.source)
        assertEquals(SearchRanker.Source.CROSS_FIELD, crossField.source)
        assertTrue(primaryExact < crossField)
    }

    @Test
    fun packageKeywords_stripsBoilerplateAndDeduplicates() {
        assertEquals(
            listOf("google", "maps"),
            SearchRanker.packageKeywords("com.google.android.apps.maps"),
        )
        assertEquals(
            listOf("chrome"),
            SearchRanker.packageKeywords("com.android.chrome"),
        )
        assertTrue(SearchRanker.packageKeywords("com.android.app").isEmpty())
    }

    @Test
    fun blankQuery_preservesOriginalOrderUnchanged() {
        val items = listOf(Candidate("Zeta"), Candidate("Alpha"), Candidate("Middle"))
        val ranked = SearchRanker.filterAndSort(items = items, query = "   ", primary = { it.label })
        assertEquals(items, ranked)
    }

    @Test
    fun queryNormalization_handlesMixedCaseAndRepeatedSpaces() {
        val rank = SearchRanker.rank(query = "  PRIVATE   Space ", primary = "Private Space")!!
        assertEquals(SearchRanker.Source.PRIMARY, rank.source)
        assertEquals(SearchRanker.MatchKind.EXACT_FULL, rank.kind)
    }

    @Test
    fun unmatchedQuery_returnsNullAndFiltersOut() {
        assertNull(SearchRanker.rank(query = "zzzz", primary = "Camera", related = listOf("photo")))
        assertTrue(
            SearchRanker.filterAndSort(
                items = listOf(Candidate("Camera", "com.android.camera")),
                query = "zzzz",
                primary = { it.label },
                related = { SearchRanker.packageKeywords(it.pkg) },
            ).isEmpty()
        )
    }

    @Test
    fun boilerplatePackageToken_doesNotPolluteResults() {
        val result = SearchRanker.filterAndSort(
            items = listOf(
                Candidate("Compass", "com.example.compass"),
                Candidate("Notes", "com.example.notes"),
            ),
            query = "com",
            primary = { it.label },
            related = { SearchRanker.packageKeywords(it.pkg) },
        )
        assertEquals(listOf("Compass"), result.map { it.label })
    }
}
