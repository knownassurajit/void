package com.knownassurajit.app.launcher.voidlauncher.helper

import com.knownassurajit.app.launcher.voidlauncher.helper.WidgetLayoutHelper.WidgetSpan
import kotlin.math.roundToInt

/**
 * Cell placement for widgets on the Widgets grid: where each widget sits, whether a move or resize
 * fits, and where a dropped widget lands. Pure (no Android types) so every rule is JVM-testable.
 */
object WidgetGrid {
    data class Cell(
        val column: Int,
        val row: Int,
    )

    data class Placement(
        val key: String,
        val cell: Cell,
        val span: WidgetSpan,
    ) {
        val endColumn: Int get() = cell.column + span.columns
        val endRow: Int get() = cell.row + span.rows
    }

    fun overlaps(
        a: Placement,
        b: Placement,
    ): Boolean =
        a.cell.column < b.endColumn &&
            b.cell.column < a.endColumn &&
            a.cell.row < b.endRow &&
            b.cell.row < a.endRow

    /** [candidate] lies inside the columns and covers no other widget; its own old placement is ignored. */
    fun fits(
        others: List<Placement>,
        candidate: Placement,
        columns: Int = WidgetLayoutHelper.GRID_COLUMNS,
    ): Boolean =
        candidate.cell.column >= 0 &&
            candidate.cell.row >= 0 &&
            candidate.endColumn <= columns &&
            others.none { it.key != candidate.key && overlaps(it, candidate) }

    /** Rows the grid needs to show every placement. */
    fun rowCount(placements: List<Placement>): Int = placements.maxOfOrNull { it.endRow } ?: 0

    /** The first free cell in reading order (row by row, left to right) that takes [span]. */
    fun firstFreeCell(
        others: List<Placement>,
        key: String,
        span: WidgetSpan,
        columns: Int = WidgetLayoutHelper.GRID_COLUMNS,
    ): Cell {
        val fitted = WidgetLayoutHelper.clampSpan(span, columns)
        // Below every widget there is always room, so the scan ends there at the latest.
        for (row in 0..rowCount(others)) {
            for (column in 0..(columns - fitted.columns)) {
                if (fits(others, Placement(key, Cell(column, row), fitted), columns)) return Cell(column, row)
            }
        }
        return Cell(0, rowCount(others))
    }

    /** The free cell taking [span] closest to [preferred] (ties go to the earlier cell in reading order). */
    fun nearestFreeCell(
        others: List<Placement>,
        key: String,
        span: WidgetSpan,
        preferred: Cell,
        columns: Int = WidgetLayoutHelper.GRID_COLUMNS,
    ): Cell {
        val fitted = WidgetLayoutHelper.clampSpan(span, columns)
        var best: Cell? = null
        var bestDistance = Int.MAX_VALUE
        val lastRow = maxOf(rowCount(others), preferred.row)
        for (row in 0..lastRow) {
            for (column in 0..(columns - fitted.columns)) {
                if (!fits(others, Placement(key, Cell(column, row), fitted), columns)) continue
                val dr = row - preferred.row
                val dc = column - preferred.column
                val distance = dr * dr + dc * dc
                if (distance < bestDistance) {
                    best = Cell(column, row)
                    bestDistance = distance
                }
            }
        }
        return best ?: Cell(0, rowCount(others))
    }

    /**
     * Places every widget in [orderedKeys]. A stored cell is kept while it still fits; widgets without
     * one (new, or saved before cells existed) and those that now collide go to the first free cell, in
     * order, so an older order-only layout keeps its order.
     */
    fun resolve(
        orderedKeys: List<String>,
        stored: Map<String, Cell>,
        spans: Map<String, WidgetSpan>,
        columns: Int = WidgetLayoutHelper.GRID_COLUMNS,
    ): List<Placement> {
        val placed = mutableListOf<Placement>()
        val pending = mutableListOf<String>()
        orderedKeys.distinct().forEach { key ->
            val span = WidgetLayoutHelper.clampSpan(spans[key] ?: WidgetSpan(columns, 2), columns)
            val cell = stored[key]
            val placement = cell?.let { Placement(key, it, span) }
            if (placement != null && fits(placed, placement, columns)) placed += placement else pending += key
        }
        pending.forEach { key ->
            val span = WidgetLayoutHelper.clampSpan(spans[key] ?: WidgetSpan(columns, 2), columns)
            placed += Placement(key, firstFreeCell(placed, key, span, columns), span)
        }
        return placed
    }

    /**
     * The largest span up to [requested] that fits at [cell] without covering another widget, widest
     * first; `null` when not even one cell is free there.
     */
    fun fitSpan(
        others: List<Placement>,
        key: String,
        cell: Cell,
        requested: WidgetSpan,
        columns: Int = WidgetLayoutHelper.GRID_COLUMNS,
    ): WidgetSpan? {
        val wanted = WidgetLayoutHelper.clampSpan(requested, columns)
        for (width in wanted.columns downTo 1) {
            for (height in wanted.rows downTo 1) {
                val span = WidgetSpan(width, height)
                if (fits(others, Placement(key, cell, span), columns)) return span
            }
        }
        return null
    }

    /**
     * The cell [placement] reaches when it moves [columns] columns and [rows] rows, or `null` when that
     * cell is off the grid or covers another widget. It is one deliberate step (a screen reader's
     * "Move left"), not a drop: it never slides to a nearby free cell the way [nearestFreeCell] does.
     */
    fun moved(
        others: List<Placement>,
        placement: Placement,
        columns: Int,
        rows: Int,
        gridColumns: Int = WidgetLayoutHelper.GRID_COLUMNS,
    ): Cell? {
        val candidate = placement.copy(cell = Cell(placement.cell.column + columns, placement.cell.row + rows))
        return candidate.cell.takeIf { fits(others, candidate, gridColumns) }
    }

    /**
     * The sizes one step away from [placement]'s, each `null` when that step is not possible: the
     * provider does not resize that way ([resizesHorizontally], [resizesVertically]), the size would
     * leave the grid or go under one cell, or it would cover another widget. A widget keeps its
     * top-left cell, so growing takes the cells to its right and below it.
     */
    fun resizeSteps(
        others: List<Placement>,
        placement: Placement,
        resizesHorizontally: Boolean,
        resizesVertically: Boolean,
        columns: Int = WidgetLayoutHelper.GRID_COLUMNS,
    ): ResizeSteps {
        fun step(
            deltaColumns: Int,
            deltaRows: Int,
        ): WidgetSpan? {
            val span = WidgetSpan(placement.span.columns + deltaColumns, placement.span.rows + deltaRows)
            if (span.columns !in 1..columns || span.rows !in 1..WidgetLayoutHelper.MAX_ROWS) return null
            return span.takeIf { fits(others, placement.copy(span = it), columns) }
        }
        return ResizeSteps(
            wider = if (resizesHorizontally) step(1, 0) else null,
            narrower = if (resizesHorizontally) step(-1, 0) else null,
            taller = if (resizesVertically) step(0, 1) else null,
            shorter = if (resizesVertically) step(0, -1) else null,
        )
    }

    /** The next size each way; see [resizeSteps]. */
    data class ResizeSteps(
        val wider: WidgetSpan?,
        val narrower: WidgetSpan?,
        val taller: WidgetSpan?,
        val shorter: WidgetSpan?,
    )

    /** The cell whose top-left corner is nearest to a top-left at ([xDp], [yDp]), keeping [span] inside the columns. */
    fun cellAt(
        xDp: Float,
        yDp: Float,
        stepDp: Float,
        span: WidgetSpan,
        columns: Int = WidgetLayoutHelper.GRID_COLUMNS,
    ): Cell = cellAt(xDp, yDp, stepDp, stepDp, span, columns)

    /** Non-square variant: independent horizontal ([stepXDp]) and vertical ([stepYDp]) cell pitch. */
    fun cellAt(
        xDp: Float,
        yDp: Float,
        stepXDp: Float,
        stepYDp: Float,
        span: WidgetSpan,
        columns: Int = WidgetLayoutHelper.GRID_COLUMNS,
    ): Cell {
        val stepX = stepXDp.coerceAtLeast(1f)
        val stepY = stepYDp.coerceAtLeast(1f)
        val clampedSpanCols = span.columns.coerceIn(1, columns.coerceAtLeast(1))
        val column = (xDp / stepX).roundToInt().coerceIn(0, (columns - clampedSpanCols).coerceAtLeast(0))
        val row = (yDp / stepY).roundToInt().coerceAtLeast(0)
        return Cell(column, row)
    }

    /**
     * Proportionally scales [baseline] placements from [baselineColumns] to [targetColumns] so widgets
     * keep their visual widths and positions across grid density changes without cumulative rounding
     * drift. Collisions fall back via [fitSpan] and [nearestFreeCell].
     */
    fun rescalePlacements(
        baseline: List<Placement>,
        baselineColumns: Int,
        targetColumns: Int,
    ): List<Placement> {
        val fromCols = baselineColumns.coerceAtLeast(1)
        val toCols = targetColumns.coerceIn(WidgetLayoutHelper.MIN_GRID_COLUMNS, WidgetLayoutHelper.MAX_GRID_COLUMNS)
        if (fromCols == toCols) return baseline
        val ratio = toCols.toFloat() / fromCols.toFloat()
        val placed = mutableListOf<Placement>()
        baseline.forEach { item ->
            val scaledCols = (item.span.columns * ratio).roundToInt().coerceIn(1, toCols)
            val scaledSpan = WidgetLayoutHelper.clampSpan(item.span.copy(columns = scaledCols), toCols)
            val scaledCol = (item.cell.column * ratio).roundToInt().coerceIn(0, (toCols - scaledSpan.columns).coerceAtLeast(0))
            val preferredCell = Cell(scaledCol, item.cell.row.coerceAtLeast(0))
            val direct = Placement(item.key, preferredCell, scaledSpan)
            if (fits(placed, direct, toCols)) {
                placed += direct
            } else {
                val fittedSpan = fitSpan(placed, item.key, preferredCell, scaledSpan, toCols)
                if (fittedSpan != null) {
                    placed += Placement(item.key, preferredCell, fittedSpan)
                } else {
                    val free = nearestFreeCell(placed, item.key, scaledSpan, preferredCell, toCols)
                    placed += Placement(item.key, free, scaledSpan)
                }
            }
        }
        return placed
    }

    /** Size of [units] cells with the gaps between them. */
    fun extentDp(
        units: Int,
        cellDp: Int,
        spacingDp: Int = WidgetLayoutHelper.GRID_SPACING_DP,
    ): Int = units.coerceAtLeast(1) * cellDp + (units.coerceAtLeast(1) - 1) * spacingDp

    fun encodeCell(
        key: String,
        cell: Cell,
    ): String = "$key|${cell.column}|${cell.row}"

    fun parseCell(entry: String): Pair<String, Cell>? {
        val rowSep = entry.lastIndexOf('|')
        if (rowSep <= 0) return null
        val row = entry.substring(rowSep + 1).toIntOrNull() ?: return null
        val rest = entry.substring(0, rowSep)
        val colSep = rest.lastIndexOf('|')
        if (colSep <= 0) return null
        val column = rest.substring(colSep + 1).toIntOrNull() ?: return null
        val key = rest.substring(0, colSep)
        if (key.isBlank() || column < 0 || row < 0) return null
        return key to Cell(column, row)
    }
}
