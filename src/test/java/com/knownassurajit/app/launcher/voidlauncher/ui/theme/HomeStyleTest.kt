package com.knownassurajit.app.launcher.voidlauncher.ui.theme

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.knownassurajit.app.launcher.voidlauncher.data.font.FontCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeStyleTest {
    @Test
    fun opacity_isClampedAndRecoversFromCorruptValues() {
        assertEquals(HomeStyle.MIN_OPACITY, HomeStyle.coerceOpacity(0f), 0f)
        assertEquals(HomeStyle.MAX_OPACITY, HomeStyle.coerceOpacity(3f), 0f)
        assertEquals(HomeStyle.MAX_OPACITY, HomeStyle.coerceOpacity(Float.NaN), 0f)
        assertEquals(0.5f, HomeStyle.coerceOpacity(0.5f), 0f)
    }

    @Test
    fun sidePadding_isClampedAndRecoversFromCorruptValues() {
        assertEquals(HomeStyle.MIN_SIDE_PADDING_DP, HomeStyle.coerceSidePadding(-4f), 0f)
        assertEquals(HomeStyle.MAX_SIDE_PADDING_DP, HomeStyle.coerceSidePadding(400f), 0f)
        assertEquals(HomeStyle.DEFAULT_SIDE_PADDING_DP, HomeStyle.coerceSidePadding(Float.NaN), 0f)
    }

    @Test
    fun weights_outsideTheBundledSetFallBackToTheDefault() {
        assertEquals(500, HomeStyle.coerceWeight(500, HomeStyle.DEFAULT_APP_WEIGHT))
        assertEquals(HomeStyle.DEFAULT_CLOCK_WEIGHT, HomeStyle.coerceWeight(300, HomeStyle.DEFAULT_CLOCK_WEIGHT))
    }

    @Test
    fun appSpacing_matchesTheFormulaHomeUsedBefore() {
        // Before the shared style Home computed: base = clamp(h * 0.75 / (n + 3), 4, 32) * setting / 24.
        assertEquals(16f * 32f / 24f, HomeStyle.appSpacingDp(screenHeightDp = 800, displayedCount = 5, appSpacingSetting = 16f), 0.001f)
        assertEquals(0f, HomeStyle.appSpacingDp(800, 5, 0f), 0f)
        assertEquals(32f * 2f, HomeStyle.appSpacingDp(4000, 1, 48f), 0.001f)
    }

    @Test
    fun colors_unknownKeysFallBackToDefault() {
        assertEquals(HomeTextColor.Tertiary, HomeTextColor.fromKey("tertiary"))
        assertEquals(HomeTextColor.Default, HomeTextColor.fromKey("#FF00FF"))
        assertEquals(HomeTextColor.Default, HomeTextColor.fromKey(null))
    }

    @Test
    fun hex_acceptsShortLongAndAlphaFormsWithOrWithoutHash() {
        assertEquals(0xFFFFFFFF.toInt(), HomeColors.parseHex("#fff"))
        assertEquals(0xFF336699.toInt(), HomeColors.parseHex("336699"))
        assertEquals(0x80336699.toInt(), HomeColors.parseHex("#80336699"))
        assertEquals(null, HomeColors.parseHex("#12345"))
        assertEquals(null, HomeColors.parseHex("#GGGGGG"))
        assertEquals(null, HomeColors.parseHex(""))
        assertEquals(null, HomeColors.parseHex(null))
    }

    @Test
    fun hex_formatsOpaqueColorsWithoutAlpha() {
        assertEquals("#336699", HomeColors.toHex(0xFF336699.toInt()))
        assertEquals("#80336699", HomeColors.toHex(0x80336699.toInt()))
    }

    @Test
    fun hsv_roundTripsPrimaryAndGrayColors() {
        listOf(0xFFFF0000, 0xFF00FF00, 0xFF0000FF, 0xFF808080, 0xFFFFFFFF, 0xFF000000, 0xFF336699).forEach { raw ->
            val argb = raw.toInt()
            val hsv = HomeColors.argbToHsv(argb)
            assertEquals(HomeColors.toHex(argb), HomeColors.toHex(HomeColors.hsvToArgb(hsv[0], hsv[1], hsv[2])))
        }
    }

    @Test
    fun homeColor_storesRolesByKeyAndCustomColorsAsHex() {
        assertEquals(HomeColor.Role(HomeTextColor.Primary), HomeColor.parse("primary"))
        assertEquals(HomeColor.Custom(0xFF90CAF9.toInt()), HomeColor.parse("#90CAF9"))
        assertEquals("#90CAF9", HomeColor.parse("#90caf9").key)
        assertEquals(HomeColor.Default, HomeColor.parse("not-a-color"))
    }

    @Test
    fun batteryStyle_usesBodySmallSizeNormalWeightBatteryTrackingAndTabularFigures() {
        val typography = getTypography(FontCatalog.default, FontFamily.SansSerif)
        val style = HomeStyle.batteryStyle(typography)
        assertEquals(FontWeight.Normal, style.fontWeight)
        assertEquals(typography.bodySmall.fontSize, style.fontSize)
        assertEquals(HomeStyle.BATTERY_LETTER_SPACING_SP.sp, style.letterSpacing)
        assertEquals(TABULAR_FIGURES_FEATURE, style.fontFeatureSettings)
    }

    @Test
    fun homeStyles_useCentralizedLetterSpacingConstants() {
        val typography = getTypography(FontCatalog.default, FontFamily.SansSerif)
        assertEquals(HomeStyle.CLOCK_LETTER_SPACING_SP.sp, HomeStyle.clockStyle(typography, 1f, false, 700).letterSpacing)
        assertEquals(HomeStyle.DATE_LETTER_SPACING_SP.sp, HomeStyle.dateStyle(typography, 1f).letterSpacing)
        assertEquals(HomeStyle.SCREEN_TIME_LETTER_SPACING_SP.sp, HomeStyle.screenTimeStyle(typography, 1f).letterSpacing)
        assertEquals(HomeStyle.APP_LABEL_LETTER_SPACING_SP.sp, HomeStyle.appLabelStyle(typography, 1f, 400).letterSpacing)
        assertEquals(-1.5f, HomeStyle.CLOCK_LETTER_SPACING_SP, 0f)
        assertEquals(2f, HomeStyle.DATE_LETTER_SPACING_SP, 0f)
        assertEquals(1.5f, HomeStyle.SCREEN_TIME_LETTER_SPACING_SP, 0f)
        assertEquals(-0.5f, HomeStyle.APP_LABEL_LETTER_SPACING_SP, 0f)
        assertEquals(0.5f, HomeStyle.BATTERY_LETTER_SPACING_SP, 0f)
        assertEquals(2f, HomeStyle.SUBTITLE_LETTER_SPACING_SP, 0f)
    }

    @Test
    fun dimensAndAlphas_areValidAndSheetScrimComplementsCoveredByPanel() {
        assertEquals(1f, VoidAlpha.sheetScrim + VoidAlpha.coveredByPanel, 0.0001f)

        val alphas =
            listOf(
                VoidAlpha.disabled,
                VoidAlpha.muted,
                VoidAlpha.divider,
                VoidAlpha.sheetScrim,
                VoidAlpha.coveredByPanel,
                VoidAlpha.homeDate,
                VoidAlpha.homeScreenTime,
                VoidAlpha.homeBattery,
                VoidAlpha.homeDivider,
                VoidAlpha.homeDragged,
                VoidAlpha.homeDimmed,
                VoidAlpha.dragHandle,
                VoidAlpha.pillWash,
                VoidAlpha.dropCellFill,
                VoidAlpha.widgetSelectedDim,
                VoidAlpha.widgetLifted,
                VoidAlpha.ghost,
            )
        alphas.forEach { alpha ->
            assertTrue("Alpha $alpha out of (0, 1]", alpha > 0f && alpha <= 1f)
        }

        val dimens =
            listOf(
                VoidDimens.segmentGap,
                VoidDimens.hairlineDividerThickness,
                VoidDimens.hairlineBorderWidth,
                VoidDimens.dragHandleWidth,
                VoidDimens.dragHandleHeight,
                VoidDimens.widgetOutlineWidth,
                VoidDimens.swatchSize,
                VoidDimens.swatchSelectedBorderWidth,
                VoidDimens.hueBarHeight,
                VoidDimens.colorThumbRadius,
                VoidDimens.colorThumbOuterRadius,
                VoidDimens.hueThumbInset,
                VoidDimens.homeVerticalPadding,
                VoidDimens.screenTimeTopPadding,
                VoidDimens.widgetPreviewCardHeight,
                VoidDimens.widgetAutoScrollEdge,
                VoidDimens.widgetHeaderFlingVelocity,
                VoidDimens.widgetEditBarReserve,
                VoidDimens.revealPullZoneHeight,
                VoidDimens.revealHandleWidth,
            )
        dimens.forEach { dimen ->
            assertTrue("Dimen $dimen must be positive", dimen > 0.dp)
        }
    }
}
