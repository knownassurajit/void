package com.knownassurajit.app.launcher.voidlauncher.helper

import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.view.ViewGroup
import kotlin.math.roundToInt

/**
 * Maps AppWidgetProviderInfo size metadata to host dimensions and widget options.
 * Provider minWidth/minHeight are in dp. Do not force a large default height.
 */
object WidgetLayoutHelper {
    const val CELL_DP = 70
    const val GRID_COLUMNS = 4
    const val MIN_GRID_COLUMNS = 4
    const val MAX_GRID_COLUMNS = 8
    const val MIN_CELL_WIDTH_DP = 36
    const val GRID_SPACING_DP = 8
    const val MIN_GRID_SPACING_DP = 0
    const val MAX_GRID_SPACING_DP = 16
    const val MIN_HEIGHT_DP = 40
    const val MAX_HEIGHT_DP = 640
    const val MIN_ROW_HEIGHT_DP = 40
    const val MAX_ROW_HEIGHT_DP = 120
    const val MAX_ROWS = 12

    data class WidgetSpan(
        val columns: Int,
        val rows: Int,
    )

    @androidx.compose.runtime.Immutable
    data class GridConfig(
        val columns: Int = GRID_COLUMNS,
        val rowHeightDp: Int = 0,
        val spacingDp: Int = GRID_SPACING_DP,
    ) {
        fun coerce(): GridConfig =
            GridConfig(
                columns = columns.coerceIn(MIN_GRID_COLUMNS, MAX_GRID_COLUMNS),
                rowHeightDp = if (rowHeightDp <= 0) 0 else rowHeightDp.coerceIn(MIN_ROW_HEIGHT_DP, MAX_ROW_HEIGHT_DP),
                spacingDp = spacingDp.coerceIn(MIN_GRID_SPACING_DP, MAX_GRID_SPACING_DP),
            )

        fun coerceForWidth(
            screenWidthDp: Int,
            sidePaddingDp: Float,
        ): GridConfig {
            val clampedSpacing = spacingDp.coerceIn(MIN_GRID_SPACING_DP, MAX_GRID_SPACING_DP)
            val maxCols = maxColumnsForWidth(screenWidthDp, sidePaddingDp, clampedSpacing)
            return GridConfig(
                columns = columns.coerceIn(MIN_GRID_COLUMNS, maxCols),
                rowHeightDp = if (rowHeightDp <= 0) 0 else rowHeightDp.coerceIn(MIN_ROW_HEIGHT_DP, MAX_ROW_HEIGHT_DP),
                spacingDp = clampedSpacing,
            )
        }

        fun resolvedCellWidthDp(
            screenWidthDp: Int,
            sidePaddingDp: Float,
        ): Int =
            cellWidthDpFor(
                screenWidthDp = screenWidthDp,
                sidePaddingDp = sidePaddingDp,
                spacingDp = spacingDp.coerceIn(MIN_GRID_SPACING_DP, MAX_GRID_SPACING_DP),
                columns = columns.coerceIn(MIN_GRID_COLUMNS, MAX_GRID_COLUMNS),
            )

        fun resolvedRowHeightDp(cellWidthDp: Int): Int =
            if (rowHeightDp <= 0) cellWidthDp else rowHeightDp.coerceIn(MIN_ROW_HEIGHT_DP, MAX_ROW_HEIGHT_DP)
    }

    /**
     * Highest column count up to [MAX_GRID_COLUMNS] whose cells still stay at least [MIN_CELL_WIDTH_DP]
     * wide on [screenWidthDp] with [sidePaddingDp] and [spacingDp]. Always at least [MIN_GRID_COLUMNS].
     */
    fun maxColumnsForWidth(
        screenWidthDp: Int,
        sidePaddingDp: Float,
        spacingDp: Int = GRID_SPACING_DP,
    ): Int {
        val usable = screenWidthDp - sidePaddingDp * 2f
        val safeSpacing = spacingDp.coerceIn(MIN_GRID_SPACING_DP, MAX_GRID_SPACING_DP)
        for (cols in MAX_GRID_COLUMNS downTo MIN_GRID_COLUMNS) {
            val width = (usable - safeSpacing * (cols - 1)) / cols
            if (width >= MIN_CELL_WIDTH_DP) return cols
        }
        return MIN_GRID_COLUMNS
    }

    fun defaultSpan(
        minWidthDp: Int,
        minHeightDp: Int,
        targetCellWidth: Int = 0,
        targetCellHeight: Int = 0,
        gridColumns: Int = GRID_COLUMNS,
        cellDp: Int = CELL_DP,
        cellHeightDp: Int = cellDp,
    ): WidgetSpan {
        val colCell = cellDp.coerceAtLeast(1).toFloat()
        val rowCell = cellHeightDp.coerceAtLeast(1).toFloat()
        val columns =
            when {
                targetCellWidth > 0 -> targetCellWidth
                minWidthDp > 0 -> kotlin.math.ceil(minWidthDp / colCell).toInt()
                else -> gridColumns
            }.coerceIn(1, gridColumns)
        val rows =
            when {
                targetCellHeight > 0 -> targetCellHeight
                minHeightDp > 0 -> kotlin.math.ceil(minHeightDp / rowCell).toInt()
                else -> 1
            }.coerceIn(1, MAX_ROWS)
        return WidgetSpan(columns = columns, rows = rows)
    }

    /**
     * The side of one square cell of the Widgets grid on a screen [screenWidthDp] wide: the width minus
     * the side padding, shared by [GRID_COLUMNS] cells and the gaps between them, never under
     * [MIN_HEIGHT_DP]. The screen and the pre-built widget views use the same number.
     */
    fun cellDpFor(
        screenWidthDp: Int,
        sidePaddingDp: Float,
        spacingDp: Int = GRID_SPACING_DP,
        columns: Int = GRID_COLUMNS,
    ): Int =
        ((screenWidthDp - sidePaddingDp * 2 - spacingDp * (columns - 1)) / columns)
            .toInt()
            .coerceAtLeast(MIN_HEIGHT_DP)

    /** Width of one cell on a customizable grid, allowing dense grids down to [MIN_CELL_WIDTH_DP]. */
    fun cellWidthDpFor(
        screenWidthDp: Int,
        sidePaddingDp: Float,
        spacingDp: Int = GRID_SPACING_DP,
        columns: Int = GRID_COLUMNS,
    ): Int =
        ((screenWidthDp - sidePaddingDp * 2 - spacingDp * (columns - 1)) / columns.coerceAtLeast(1))
            .toInt()
            .coerceAtLeast(MIN_CELL_WIDTH_DP)

    /** [defaultSpan] from a provider's metadata; the target cells only exist on Android 12 and later. */
    fun defaultSpanFor(
        info: android.appwidget.AppWidgetProviderInfo,
        cellDp: Int,
        cellHeightDp: Int = cellDp,
        gridColumns: Int = GRID_COLUMNS,
    ): WidgetSpan {
        val modern = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        return defaultSpan(
            minWidthDp = info.minWidth,
            minHeightDp = info.minHeight,
            targetCellWidth = if (modern) info.targetCellWidth else 0,
            targetCellHeight = if (modern) info.targetCellHeight else 0,
            gridColumns = gridColumns,
            cellDp = cellDp,
            cellHeightDp = cellHeightDp,
        )
    }

    fun clampSpan(
        span: WidgetSpan,
        gridColumns: Int = GRID_COLUMNS,
    ): WidgetSpan =
        WidgetSpan(
            columns = span.columns.coerceIn(1, gridColumns),
            rows = span.rows.coerceIn(1, MAX_ROWS),
        )

    fun heightForRows(
        rows: Int,
        cellDp: Int,
    ): Int = (rows.coerceIn(1, MAX_ROWS) * cellDp).coerceIn(MIN_HEIGHT_DP, MAX_HEIGHT_DP)

    fun bumpSpan(
        span: WidgetSpan,
        deltaColumns: Int,
        deltaRows: Int,
        gridColumns: Int = GRID_COLUMNS,
    ): WidgetSpan =
        clampSpan(
            WidgetSpan(span.columns + deltaColumns, span.rows + deltaRows),
            gridColumns,
        )

    fun snapSpan(
        start: WidgetSpan,
        deltaXDp: Float,
        deltaYDp: Float,
        cellDp: Int,
        spacingDp: Int = GRID_SPACING_DP,
        gridColumns: Int = GRID_COLUMNS,
        cellHeightDp: Int = cellDp,
    ): WidgetSpan {
        val stepX = (cellDp + spacingDp).coerceAtLeast(1).toFloat()
        val stepY = (cellHeightDp + spacingDp).coerceAtLeast(1).toFloat()
        val columns = start.columns + kotlin.math.round(deltaXDp / stepX).toInt()
        val rows = start.rows + kotlin.math.round(deltaYDp / stepY).toInt()
        return clampSpan(WidgetSpan(columns, rows), gridColumns)
    }

    fun encodeSpan(
        key: String,
        span: WidgetSpan,
    ): String = "$key|${span.columns}|${span.rows}"

    fun parseSpan(
        entry: String,
        gridColumns: Int = GRID_COLUMNS,
    ): Pair<String, WidgetSpan>? {
        val rowSep = entry.lastIndexOf('|')
        if (rowSep <= 0) return null
        val rows = entry.substring(rowSep + 1).toIntOrNull() ?: return null
        val rest = entry.substring(0, rowSep)
        val colSep = rest.lastIndexOf('|')
        if (colSep <= 0) return null
        val columns = rest.substring(colSep + 1).toIntOrNull() ?: return null
        val key = rest.substring(0, colSep)
        if (key.isBlank()) return null
        return key to clampSpan(WidgetSpan(columns, rows), gridColumns)
    }

    fun resolveHeightDp(
        minHeightDp: Int,
        targetCellHeight: Int = 0,
        minResizeHeightDp: Int = 0,
    ): Int {
        val fromCells = if (targetCellHeight > 0) targetCellHeight * CELL_DP else 0
        val preferred =
            when {
                fromCells > 0 -> fromCells
                minHeightDp > 0 -> minHeightDp
                minResizeHeightDp > 0 -> minResizeHeightDp
                else -> CELL_DP * 2
            }
        return preferred.coerceIn(MIN_HEIGHT_DP, MAX_HEIGHT_DP)
    }

    fun previewCardWidthDp(
        minWidthDp: Int,
        minHeightDp: Int,
        previewHeightDp: Int = 96,
    ): Int {
        val aspect = minWidthDp.toFloat() / minHeightDp.coerceAtLeast(1).toFloat()
        val clamped = aspect.coerceIn(0.75f, 2.4f)
        return (previewHeightDp * clamped).toInt().coerceIn(96, 220)
    }

    fun optionsBundle(
        widthDp: Int,
        heightDp: Int,
    ): Bundle =
        Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, widthDp)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, widthDp)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, heightDp)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, heightDp)
        }

    fun applyHostSize(
        hostView: AppWidgetHostView,
        appWidgetId: Int,
        widthDp: Int,
        heightDp: Int,
    ) {
        val density = hostView.resources.displayMetrics.density
        val heightPx = (heightDp * density).roundToInt()
        hostView.setPadding(0, 0, 0, 0)
        hostView.layoutParams =
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                heightPx,
            )
        val options = optionsBundle(widthDp.coerceAtLeast(1), heightDp.coerceAtLeast(1))
        AppWidgetManager
            .getInstance(hostView.context)
            .updateAppWidgetOptions(appWidgetId, options)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            hostView.updateAppWidgetSize(
                options,
                listOf(SizeF(widthDp.toFloat(), heightDp.toFloat())),
            )
        } else {
            @Suppress("DEPRECATION")
            hostView.updateAppWidgetSize(options, widthDp, heightDp, widthDp, heightDp)
        }
        hostView.requestLayout()
    }
}
