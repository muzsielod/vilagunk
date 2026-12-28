package hu.muzsielod.vilagunk

import org.junit.Assert.assertEquals
import org.junit.Test

class ZoomStageTest {
    @Test
    fun advancesOnlyAfterCrossingTheUpperHysteresisThreshold() {
        assertEquals(0, stageIndexAfterZoom(0, 2.03f, 7))
        assertEquals(1, stageIndexAfterZoom(0, 2.04f, 7))
    }

    @Test
    fun doesNotReverseUntilCrossingTheLowerHysteresisThreshold() {
        assertEquals(1, stageIndexAfterZoom(1, 1.97f, 7))
        assertEquals(0, stageIndexAfterZoom(1, 1.95f, 7))
    }

    @Test
    fun canAdvanceAcrossSeveralLayersInOneGesture() {
        assertEquals(5, stageIndexAfterZoom(0, 40f, 7))
    }

    @Test
    fun neverExceedsTheSubjectSpecificLastStage() {
        assertEquals(5, stageIndexAfterZoom(5, 2048f, 5))
    }

    @Test
    fun negativeStageLimitIsTreatedAsZero() {
        assertEquals(0, stageIndexAfterZoom(4, 16f, -1))
    }
}
