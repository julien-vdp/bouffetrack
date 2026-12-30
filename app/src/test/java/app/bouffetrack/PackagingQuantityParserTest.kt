package app.bouffetrack

import app.bouffetrack.domain.util.PackagingQuantityParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PackagingQuantityParserTest {

    @Test
    fun `parses single gram and liter packaging strings`() {
        assertEquals(350.0, PackagingQuantityParser.parseToGrams("350 g")!!, 0.01)
        assertEquals(330.0, PackagingQuantityParser.parseToGrams("33 cl")!!, 0.01)
        assertEquals(1500.0, PackagingQuantityParser.parseToGrams("1,5 L")!!, 0.01)
        assertEquals(1000.0, PackagingQuantityParser.parseToGrams("1 kg")!!, 0.01)
    }

    @Test
    fun `parses multipack packaging quantities`() {
        assertEquals(250.0, PackagingQuantityParser.parseToGrams("2 x 125 g")!!, 0.01)
        assertEquals(400.0, PackagingQuantityParser.parseToGrams("4x100g")!!, 0.01)
    }

    @Test
    fun `returns null on unparseable packaging string`() {
        assertNull(PackagingQuantityParser.parseToGrams("1 boîte"))
    }
}
