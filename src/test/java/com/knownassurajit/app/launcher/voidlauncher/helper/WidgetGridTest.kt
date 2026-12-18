package com.knownassurajit.app.launcher.voidlauncher.helper

import com.knownassurajit.app.launcher.voidlauncher.helper.WidgetGrid.Cell
import com.knownassurajit.app.launcher.voidlauncher.helper.WidgetGrid.Placement
import com.knownassurajit.app.launcher.voidlauncher.helper.WidgetLayoutHelper.WidgetSpan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetGridTest {
    private fun place(
        key: String,
        column: Int,
        row: Int,
        columns: Int,
        rows: Int,
    ) = Placement(key, Cell(column, row), WidgetSpan(columns, rows))

    @Test
    fun overlaps_onlyWhenCellsAreShared() {
        val a = place("a", 0, 0, 2, 2)
        assertTrue(WidgetGrid.overlaps(a, place("b", 1, 1, 2, 2)))
        assertFalse(WidgetGrid.overlaps(a, place("b", 2, 0, 2, 2)))
        assertFalse(WidgetGrid.overlaps(a, place("b", 0, 2, 4, 1)))
    }

    @Test
    fun fits_rejectsOverlapAndOverflowButIgnoresItsOwnOldPlacement() {
        val others = listOf(place("a", 0, 0, 2, 2))
        assertFalse(WidgetGrid.fits(others, place("b", 1, 0, 2, 1)))
        assertFalse(WidgetGrid.fits(others, place("b", 3, 0, 2, 1)))
        assertTrue(WidgetGrid.fits(others, place("b", 2, 0, 2, 1)))
        assertTrue(WidgetGrid.fits(others, place("a", 1, 1, 2, 2)))
    }

    @Test
    fun firstFreeCell_scansInReadingOrder() {
        val others = listOf(place("a", 0, 0, 2, 1), place("b", 2, 0, 2, 1))
        assertEquals(Cell(0, 1), WidgetGrid.firstFreeCell(others, "c", WidgetSpan(1, 1)))
        assertEquals(Cell(2, 1), WidgetGrid.firstFreeCell(others + place("d", 0, 1, 2, 1), "c", WidgetSpan(2, 1)))
    }

    @Test
    fun nearestFreeCell_keepsAFreeTargetAndSlidesOffAnOccupiedOne() {
        val others = listOf(place("a", 0, 0, 2, 2))
        assertEquals(Cell(2, 3), WidgetGrid.nearestFreeCell(others, "b", WidgetSpan(2, 1), Cell(2, 3)))
        // Dropped on top of "a": the closest free spot, not the end of the grid.
        assertEquals(Cell(2, 0), WidgetGrid.nearestFreeCell(others, "b", WidgetSpan(2, 1), Cell(1, 0)))
    }

    @Test
    fun resolve_keepsStoredCellsAndPlacesLegacyWidgetsInOrder() {
        val spans = mapOf("a" to WidgetSpan(4, 2), "b" to WidgetSpan(2, 1), "c" to WidgetSpan(2, 1))
        // "b" and "c" were saved before cells existed: they follow "a" in their saved order.
        val placements = WidgetGrid.resolve(listOf("a", "b", "c"), mapOf("a" to Cell(0, 0)), spans)
        assertEquals(Cell(0, 0), placements.first { it.key == "a" }.cell)
        assertEquals(Cell(0, 2), placements.first { it.key == "b" }.cell)
        assertEquals(Cell(2, 2), placements.first { it.key == "c" }.cell)
    }

    @Test
    fun resolve_movesACollidingWidgetInsteadOfStackingIt() {
        val spans = mapOf("a" to WidgetSpan(2, 2), "b" to WidgetSpan(2, 2))
        val placements = WidgetGrid.resolve(listOf("a", "b"), mapOf("a" to Cell(0, 0), "b" to Cell(1, 1)), spans)
        val a = placements.first { it.key == "a" }
        val b = placements.first { it.key == "b" }
        assertFalse(WidgetGrid.overlaps(a, b))
        assertEquals(Cell(2, 0), b.cell)
    }

    @Test
    fun fitSpan_shrinksToTheLargestFreeSpanOrRefuses() {
        val others = listOf(place("a", 2, 0, 2, 1))
        assertEquals(WidgetSpan(2, 3), WidgetGrid.fitSpan(others, "b", Cell(0, 0), WidgetSpan(4, 3)))
        assertNull(WidgetGrid.fitSpan(others, "b", Cell(2, 0), WidgetSpan(1, 1)))
    }

    @Test
    fun cellAt_snapsToTheNearestCellAndKeepsTheSpanInsideTheColumns() {
        assertEquals(Cell(1, 2), WidgetGrid.cellAt(xDp = 95f, yDp = 150f, stepDp = 78f, span = WidgetSpan(1, 1)))
        assertEquals(Cell(2, 0), WidgetGrid.cellAt(xDp = 400f, yDp = -40f, stepDp = 78f, span = WidgetSpan(2, 1)))
    }

    @Test
    fun extentDp_addsTheGapsBetweenCells() {
        assertEquals(70, WidgetGrid.extentDp(1, 70, 8))
        assertEquals(226, WidgetGrid.extentDp(3, 70, 8))
    }

    @Test
    fun cells_roundTripThroughTheirEncodingAndRejectGarbage() {
        val key = "com.example/.ClockWidget"
        assertEquals(key to Cell(3, 7), WidgetGrid.parseCell(WidgetGrid.encodeCell(key, Cell(3, 7))))
        assertNull(WidgetGrid.parseCell("com.example/.W|x|1"))
        assertNull(WidgetGrid.parseCell("|1|2"))
        assertNull(WidgetGrid.parseCell("com.example/.W|-1|2"))
    }

    @Test
    fun moved_takesOneStepWhenTheCellIsFree() {
        val mover = place("a", 1, 1, 2, 1)
        val others = listOf(place("b", 0, 3, 4, 1))
        assertEquals(Cell(0, 1), WidgetGrid.moved(others, mover, columns = -1, rows = 0))
        assertEquals(Cell(2, 1), WidgetGrid.moved(others, mover, columns = 1, rows = 0))
        assertEquals(Cell(1, 0), WidgetGrid.moved(others, mover, columns = 0, rows = -1))
        assertEquals(Cell(1, 2), WidgetGrid.moved(others, mover, columns = 0, rows = 1))
    }

    @Test
    fun moved_refusesToLeaveTheGridOrCoverAnotherWidget() {
        val mover = place("a", 0, 0, 2, 1)
        assertNull(WidgetGrid.moved(emptyList(), mover, columns = -1, rows = 0))
        assertNull(WidgetGrid.moved(emptyList(), mover, columns = 0, rows = -1))
        // Two columns wide in a four column grid: it can go to column 2 and no further.
        assertEquals(Cell(2, 0), WidgetGrid.moved(emptyList(), place("a", 1, 0, 2, 1), columns = 1, rows = 0))
        assertNull(WidgetGrid.moved(emptyList(), place("a", 2, 0, 2, 1), columns = 1, rows = 0))
        assertNull(WidgetGrid.moved(listOf(place("b", 2, 0, 2, 1)), mover, columns = 1, rows = 0))
    }

    @Test
    fun moved_downIsAlwaysPossibleBelowTheLastWidget() {
        val mover = place("a", 0, 5, 4, 2)
        assertEquals(Cell(0, 6), WidgetGrid.moved(emptyList(), mover, columns = 0, rows = 1))
    }

    @Test
    fun resizeSteps_offerOneCellEachWayThatFits() {
        val widget = place("a", 0, 0, 2, 2)
        val steps = WidgetGrid.resizeSteps(emptyList(), widget, resizesHorizontally = true, resizesVertically = true)
        assertEquals(WidgetSpan(3, 2), steps.wider)
        assertEquals(WidgetSpan(1, 2), steps.narrower)
        assertEquals(WidgetSpan(2, 3), steps.taller)
        assertEquals(WidgetSpan(2, 1), steps.shorter)
    }

    @Test
    fun resizeSteps_neverCoverANeighbourLeaveTheGridOrGoUnderOneCell() {
        val widget = place("a", 2, 0, 1, 1)
        // A neighbour to the right, nothing below.
        val others = listOf(place("b", 3, 0, 1, 1))
        val steps = WidgetGrid.resizeSteps(others, widget, resizesHorizontally = true, resizesVertically = true)
        assertNull(steps.wider)
        assertNull(steps.narrower)
        assertNull(steps.shorter)
        assertEquals(WidgetSpan(1, 2), steps.taller)
        // Already as wide as the grid allows from column 0.
        val full = WidgetGrid.resizeSteps(emptyList(), place("c", 0, 0, 4, 1), true, true)
        assertNull(full.wider)
        assertEquals(WidgetSpan(3, 1), full.narrower)
    }

    @Test
    fun resizeSteps_followTheDirectionsTheProviderAllows() {
        val widget = place("a", 0, 0, 2, 2)
        val horizontal = WidgetGrid.resizeSteps(emptyList(), widget, resizesHorizontally = true, resizesVertically = false)
        assertEquals(WidgetSpan(3, 2), horizontal.wider)
        assertNull(horizontal.taller)
        assertNull(horizontal.shorter)
        val none = WidgetGrid.resizeSteps(emptyList(), widget, resizesHorizontally = false, resizesVertically = false)
        assertEquals(WidgetGrid.ResizeSteps(null, null, null, null), none)
    }

    @Test
    fun resizeSteps_stopAtTheTallestSpan() {
        val tall = place("a", 0, 0, 1, WidgetLayoutHelper.MAX_ROWS)
        assertNull(WidgetGrid.resizeSteps(emptyList(), tall, true, true).taller)
    }

    @Test
    fun cellAt_respectsIndependentHorizontalAndVerticalPitch() {
        val cell =
            WidgetGrid.cellAt(
                xDp = 180f,
                yDp = 135f,
                stepXDp = 60f,
                stepYDp = 45f,
                span = WidgetSpan(2, 1),
                columns = 6,
            )
        assertEquals(Cell(3, 3), cell)
    }

    @Test
    fun rescalePlacements_roundTripAgainstBaselineReturnsIdenticalLayout() {
        val baseline =
            listOf(
                place("a", 0, 0, 2, 2),
                place("b", 2, 0, 2, 1),
                place("c", 1, 2, 3, 1),
            )
        val dense8 = WidgetGrid.rescalePlacements(baseline, baselineColumns = 4, targetColumns = 8)
        assertEquals(WidgetSpan(4, 2), dense8.first { it.key == "a" }.span)
        assertEquals(Cell(4, 0), dense8.first { it.key == "b" }.cell)

        // Round-trip from the session snapshot back to 4 columns must never accumulate rounding drift.
        val roundTripped = WidgetGrid.rescalePlacements(baseline, baselineColumns = 4, targetColumns = 4)
        assertEquals(baseline, roundTripped)
    }

    @Test
    fun rescalePlacements_preventsOverlapWhenShrinkingDenseGrid() {
        val dense8 =
            listOf(
                place("w1", 0, 0, 3, 1),
                place("w2", 3, 0, 2, 1),
                place("w3", 5, 0, 3, 1),
            )
        val narrow4 = WidgetGrid.rescalePlacements(dense8, baselineColumns = 8, targetColumns = 4)
        assertEquals(3, narrow4.size)
        for (i in narrow4.indices) {
            val a = narrow4[i]
            assertTrue("overflows 4 cols: $a", a.endColumn <= 4 && a.cell.column >= 0 && a.cell.row >= 0)
            for (j in i + 1 until narrow4.size) {
                assertFalse("widgets overlap: $a vs ${narrow4[j]}", WidgetGrid.overlaps(a, narrow4[j]))
            }
        }
    }
}
