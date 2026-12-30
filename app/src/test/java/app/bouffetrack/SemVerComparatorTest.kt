package app.bouffetrack

import app.bouffetrack.domain.util.SemVerComparator
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SemVerComparatorTest {

    @Test
    fun `detects newer semantic versions properly`() {
        assertTrue(SemVerComparator.isNewer("v0.2.0", "0.1.0"))
        assertTrue(SemVerComparator.isNewer("v1.0.0", "0.9.9"))
        assertTrue(SemVerComparator.isNewer("0.1.1", "0.1.0-debug"))
        assertFalse(SemVerComparator.isNewer("v0.1.0", "0.1.0"))
        assertFalse(SemVerComparator.isNewer("v0.1.0", "0.2.0"))
    }
}
