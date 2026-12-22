package com.gridline.app.ui

import com.gridline.app.ui.game.formatElapsed
import kotlin.test.Test
import kotlin.test.assertEquals

class TimeFormatterTest {
    @Test
    fun formatElapsed_handlesMinutesHoursAndNegative() {
        assertEquals("00:00", formatElapsed(0))
        assertEquals("06:34", formatElapsed(394))
        assertEquals("59:59", formatElapsed(3599))
        assertEquals("1:00:00", formatElapsed(3600))
        assertEquals("1:02:08", formatElapsed(3728))
        assertEquals("00:00", formatElapsed(-1))
        assertEquals("00:00", formatElapsed(-3600))
    }
}
