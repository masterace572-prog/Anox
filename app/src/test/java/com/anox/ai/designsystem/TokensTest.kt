package com.anox.ai.designsystem

import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anox.ai.core.designsystem.tokens.AnoxBorder
import com.anox.ai.core.designsystem.tokens.AnoxButtonSpec
import com.anox.ai.core.designsystem.tokens.AnoxIconSize
import com.anox.ai.core.designsystem.tokens.AnoxMotion
import com.anox.ai.core.designsystem.tokens.AnoxShape
import com.anox.ai.core.designsystem.tokens.AnoxSpacing
import com.anox.ai.core.designsystem.tokens.AnoxTypeScale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guards DESIGN_SYSTEM.md §4/§7 token values against drift — the doc is
 * the contract, these assertions keep code and doc honest.
 */
class TokensTest {

    @Test
    fun `spacing follows the 4dp grid`() {
        val steps = listOf(
            AnoxSpacing.xxxs, AnoxSpacing.xxs, AnoxSpacing.xs,
            AnoxSpacing.sm, AnoxSpacing.md, AnoxSpacing.lg,
            AnoxSpacing.xl, AnoxSpacing.xxl, AnoxSpacing.xxxl,
        )
        // Full steps land on the 4dp grid; xxxs is the documented half-step.
        steps.forEach { dp ->
            assertEquals("token $dp must be a whole 2dp step", 0f, dp.value % 2f, 0.01f)
        }
        listOf(
            AnoxSpacing.xs, AnoxSpacing.sm, AnoxSpacing.md, AnoxSpacing.lg,
            AnoxSpacing.xl, AnoxSpacing.xxl, AnoxSpacing.xxxl,
        ).forEach { dp ->
            assertEquals("token $dp must land on the 4dp grid", 0f, dp.value % 4f, 0.01f)
        }
        assertEquals(16.dp, AnoxSpacing.screenGutter)
        assertEquals(20.dp, AnoxSpacing.messageGutter)
    }

    @Test
    fun `shape tokens match the spec`() {
        assertEquals(8.dp, AnoxShape.radiusXs)
        assertEquals(12.dp, AnoxShape.radiusSm)
        assertEquals(16.dp, AnoxShape.radiusMd)
        assertEquals(20.dp, AnoxShape.radiusLg)
        assertEquals(24.dp, AnoxShape.radiusXl)
        assertEquals(999.dp, AnoxShape.radiusFull)
        assertEquals(18.dp, AnoxShape.userBubble)
        assertEquals(24.dp, AnoxShape.composer)
    }

    @Test
    fun `borders stay thin and icons use the token set`() {
        assertEquals(1.dp, AnoxBorder.thin)
        assertEquals(16.dp, AnoxIconSize.sm)
        assertEquals(20.dp, AnoxIconSize.md)
        assertEquals(24.dp, AnoxIconSize.lg)
        assertEquals(48.dp, AnoxIconSize.touchTarget)
    }

    @Test
    fun `button spec matches the M1.2 sizing requirements`() {
        // Min height 44-48dp, horizontal content padding 20-24dp.
        assertTrue(AnoxButtonSpec.minHeight.value in 44f..48f)
        assertTrue(AnoxButtonSpec.contentPaddingH.value in 20f..24f)
        // Loading spinner is icon-sized so swapping text for the
        // indicator never changes the button width.
        assertTrue(AnoxButtonSpec.loadingSize.value in 16f..20f)
        assertTrue(AnoxButtonSpec.iconGap.value in 4f..12f)
    }

    @Test
    fun `floating controls use a 40dp disc inside a 48dp target`() {
        assertEquals(48.dp, AnoxIconSize.touchTarget)
        assertEquals(40.dp, AnoxIconSize.floatingControl)
        assertEquals(20.dp, AnoxIconSize.floatingControlIcon)
    }

    @Test
    fun `motion durations match the DESIGN_SYSTEM table`() {
        assertEquals(100, AnoxMotion.buttonPress)
        assertEquals(180, AnoxMotion.iconTransition)
        assertEquals(180, AnoxMotion.attachmentAppear)
        assertEquals(200, AnoxMotion.themeChange)
        assertEquals(220, AnoxMotion.conversationChange)
        assertEquals(240, AnoxMotion.bottomSheet)
        assertEquals(250, AnoxMotion.errorAppearance)
        assertEquals(260, AnoxMotion.drawer)
    }

    @Test
    fun `type scale matches the PRD sizes`() {
        assertEquals(26.sp, AnoxTypeScale.emptyHeading)
        assertEquals(22.sp, AnoxTypeScale.screenHeading)
        assertEquals(17.sp, AnoxTypeScale.headerTitle)
        assertEquals(16.sp, AnoxTypeScale.composerInput)
        assertEquals(16.sp, AnoxTypeScale.aiBody)
        assertEquals(15.sp, AnoxTypeScale.userMessage)
        assertEquals(15.sp, AnoxTypeScale.settingsTitle)
        assertEquals(13.sp, AnoxTypeScale.bodySecondary)
        assertEquals(12.sp, AnoxTypeScale.label)
        assertEquals(13.sp, AnoxTypeScale.code)
    }

    @Test
    fun `reduced motion and haptics default to enabled`() {
        // MotionSettings is the composition-local host for both flags.
        val defaults = com.anox.ai.core.designsystem.animation.MotionSettings()
        assertTrue(defaults.animationsEnabled)
        assertTrue(defaults.hapticsEnabled)
    }
}
