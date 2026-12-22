package org.racedaydreams.coach

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RunManagementTextTest {
    @Test
    fun theRoundedDistanceTheFormShowsIsNotACorrection() {
        assertFalse(RunManagementText.distanceEdited("3.13", 3128.4, 1000.0))
        assertFalse(RunManagementText.distanceEdited(" 3,13 ", 3128.4, 1000.0))
        assertFalse(RunManagementText.distanceEdited("1.94", 3128.4, 1609.344))
        assertTrue(RunManagementText.distanceEdited("4.00", 3128.4, 1000.0))
        assertTrue(RunManagementText.distanceEdited("3.13", null, 1000.0))
    }
}
