package com.knownassurajit.app.launcher.voidlauncher.helper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetLayoutHelperTest {
    @Test
    fun resolveHeight_prefersTargetCells() {
        val height =
            WidgetLayoutHelper.resolveHeightDp(
                minHeightDp = 40,
                targetCellHeight = 2,
                minResizeHeightDp = 40,
            )
        assertEquals(2 * WidgetLayoutHelper.CELL_DP, height)
    }

    @Test
    fun resolveHeight_usesProviderMinWhenNoCells() {
        val height =
            WidgetLayoutHelper.resolveHeightDp(
                minHeightDp = 110,
                targetCellHeight = 0,
            )
        assertEquals(110, height)
    }

    @Test
    fun resolveHeight_doesNotForce240Default() {
        val height = WidgetLayoutHelper.resolveHeightDp(minHeightDp = 40, targetCellHeight = 1)
        assertTrue(height < 240)
        assertTrue(height >= WidgetLayoutHelper.MIN_HEIGHT_DP)
    }

    @Test
    fun defaultSpan_clampsWideWidgetToGrid() {
        val span =
            WidgetLayoutHelper.defaultSpan(
                minWidthDp = 630,
                minHeightDp = 79,
                targetCellWidth = 0,
                targetCellHeight = 0,
            )
        assertEquals(WidgetLayoutHelper.GRID_COLUMNS, span.columns)
        assertEquals(2, span.rows)
    }

    @Test
    fun defaultSpan_usesActualCellSize() {
        val span =
            WidgetLayoutHelper.defaultSpan(
                minWidthDp = 180,
                minHeightDp = 236,
                cellDp = 86,
            )
        assertEquals(3, span.columns)
        assertEquals(3, span.rows)
    }

    @Test
    fun defaultSpan_usesTargetCells() {
        val span =
            WidgetLayoutHelper.defaultSpan(
                minWidthDp = 40,
                minHeightDp = 40,
                targetCellWidth = 2,
                targetCellHeight = 1,
            )
        assertEquals(2, span.columns)
        assertEquals(1, span.rows)
    }

    @Test
    fun clampSpan_staysOnGrid() {
        val span = WidgetLayoutHelper.clampSpan(WidgetLayoutHelper.WidgetSpan(9, 0))
        assertEquals(4, span.columns)
        assertEquals(1, span.rows)
    }

    @Test
    fun bumpSpan_changesOneAxis() {
        val start = WidgetLayoutHelper.WidgetSpan(2, 1)
        val wider = WidgetLayoutHelper.bumpSpan(start, deltaColumns = 1, deltaRows = 0)
        val taller = WidgetLayoutHelper.bumpSpan(start, deltaColumns = 0, deltaRows = 1)
        assertEquals(3, wider.columns)
        assertEquals(1, wider.rows)
        assertEquals(2, taller.columns)
        assertEquals(2, taller.rows)
    }

    @Test
    fun snapSpan_snapsToNextCell() {
        val start = WidgetLayoutHelper.WidgetSpan(2, 1)
        val step = WidgetLayoutHelper.CELL_DP + WidgetLayoutHelper.GRID_SPACING_DP
        val wider =
            WidgetLayoutHelper.snapSpan(
                start = start,
                deltaXDp = step.toFloat(),
                deltaYDp = 0f,
                cellDp = WidgetLayoutHelper.CELL_DP,
            )
        val taller =
            WidgetLayoutHelper.snapSpan(
                start = start,
                deltaXDp = 0f,
                deltaYDp = step.toFloat(),
                cellDp = WidgetLayoutHelper.CELL_DP,
            )
        assertEquals(3, wider.columns)
        assertEquals(1, wider.rows)
        assertEquals(2, taller.columns)
        assertEquals(2, taller.rows)
    }

    @Test
    fun snapSpan_ignoresSubCellNudge() {
        val start = WidgetLayoutHelper.WidgetSpan(2, 1)
        val next =
            WidgetLayoutHelper.snapSpan(
                start = start,
                deltaXDp = 10f,
                deltaYDp = 10f,
                cellDp = WidgetLayoutHelper.CELL_DP,
            )
        assertEquals(2, next.columns)
        assertEquals(1, next.rows)
    }

    @Test
    fun parseAndEncodeSpan_roundTrip() {
        val encoded =
            WidgetLayoutHelper.encodeSpan(
                "com.app/.Widget",
                WidgetLayoutHelper.WidgetSpan(3, 2),
            )
        val parsed = WidgetLayoutHelper.parseSpan(encoded)
        assertEquals("com.app/.Widget", parsed?.first)
        assertEquals(3, parsed?.second?.columns)
        assertEquals(2, parsed?.second?.rows)
    }

    @Test
    fun previewCardWidth_keepsReadableAspect() {
        val wide = WidgetLayoutHelper.previewCardWidthDp(minWidthDp = 250, minHeightDp = 80)
        val tall = WidgetLayoutHelper.previewCardWidthDp(minWidthDp = 80, minHeightDp = 120)
        assertTrue(wide >= 96)
        assertTrue(tall >= 96)
        assertTrue(wide <= 220)
    }

    @Test
    fun cellDpFor_sharesTheWidthBetweenFourCellsAndThreeGaps() {
        // 411 dp wide, 20 dp padding on each side, 8 dp gaps: (411 - 40 - 24) / 4 = 86.75.
        assertEquals(86, WidgetLayoutHelper.cellDpFor(411, 20f))
        assertEquals(74, WidgetLayoutHelper.cellDpFor(360, 20f))
    }

    @Test
    fun cellDpFor_neverGoesUnderTheSmallestCell() {
        assertEquals(WidgetLayoutHelper.MIN_HEIGHT_DP, WidgetLayoutHelper.cellDpFor(120, 20f))
    }

    @Test
    fun maxColumnsForWidth_capsCompactPhonesAndUnlocksWideScreens() {
        // 360 dp wide with 20 dp gutters (320 dp usable): 7 cols @ 8 dp -> (320 - 48)/7 = 38.8 -> Wait 6 cols = (320 - 40)/6 = 46.6 dp, 7 cols = 38.8 >= 36!
        // With 16 dp spacing: (320 - 5*16)/6 = 40 dp >= 36, while 7 cols -> (320 - 96)/7 = 32 dp < 36.
        assertEquals(6, WidgetLayoutHelper.maxColumnsForWidth(360, 20f, spacingDp = 16))
        // Even with 0 dp gaps, extreme narrow screen never drops below 4 columns.
        assertEquals(WidgetLayoutHelper.MIN_GRID_COLUMNS, WidgetLayoutHelper.maxColumnsForWidth(200, 20f, spacingDp = 16))
        // Foldable / wide viewport unlocks full 8 columns.
        assertEquals(WidgetLayoutHelper.MAX_GRID_COLUMNS, WidgetLayoutHelper.maxColumnsForWidth(640, 20f, spacingDp = 16))
    }

    @Test
    fun gridConfig_coercesBoundsAndSupportsSquareAndCustomRowHeights() {
        val raw = WidgetLayoutHelper.GridConfig(columns = 12, rowHeightDp = 25, spacingDp = 40)
        val coerced = raw.coerce()
        assertEquals(WidgetLayoutHelper.MAX_GRID_COLUMNS, coerced.columns)
        assertEquals(WidgetLayoutHelper.MIN_ROW_HEIGHT_DP, coerced.rowHeightDp)
        assertEquals(WidgetLayoutHelper.MAX_GRID_SPACING_DP, coerced.spacingDp)

        val square = WidgetLayoutHelper.GridConfig(columns = 6, rowHeightDp = 0, spacingDp = 6)
        assertEquals(54, square.resolvedRowHeightDp(54))
    }

    @Test
    fun defaultSpan_respectsIndependentRowHeightAndGridColumns() {
        val tallRowSpan =
            WidgetLayoutHelper.defaultSpan(
                minWidthDp = 160,
                minHeightDp = 160,
                gridColumns = 6,
                cellDp = 50,
                cellHeightDp = 80,
            )
        assertEquals(WidgetLayoutHelper.WidgetSpan(columns = 4, rows = 2), tallRowSpan)

        val denseRowSpan =
            WidgetLayoutHelper.defaultSpan(
                minWidthDp = 160,
                minHeightDp = 160,
                gridColumns = 6,
                cellDp = 50,
                cellHeightDp = 40,
            )
        assertEquals(WidgetLayoutHelper.WidgetSpan(columns = 4, rows = 4), denseRowSpan)
    }

    @Test
    fun parseSpan_clampsAgainstCustomGridColumnsAndExpandedMaxRows() {
        val encoded = WidgetLayoutHelper.encodeSpan("com.app/.Wide", WidgetLayoutHelper.WidgetSpan(6, 10))
        val sixColParsed = WidgetLayoutHelper.parseSpan(encoded, gridColumns = 6)?.second
        val fourColParsed = WidgetLayoutHelper.parseSpan(encoded, gridColumns = 4)?.second
        assertEquals(WidgetLayoutHelper.WidgetSpan(6, 10), sixColParsed)
        assertEquals(WidgetLayoutHelper.WidgetSpan(4, 10), fourColParsed)
        assertEquals(12, WidgetLayoutHelper.MAX_ROWS)
    }
}
