package app.glassline.core.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class UnitConverterTest {

    @Test
    fun convertsLengthAndMassAndData() {
        val miles = UnitConverter.convert("10 km to mi")
        assertNotNull(miles)
        assertEquals("Length", miles!!.categoryLabel)
        assertEquals("6.2137 mi", miles.formattedOutput)

        val gb = UnitConverter.convert("2048 MB in GB")
        assertNotNull(gb)
        assertEquals("2 GB", gb!!.formattedOutput)
    }

    @Test
    fun convertsTemperature() {
        val c = UnitConverter.convert("77 f to c")
        assertNotNull(c)
        assertEquals("Temperature", c!!.categoryLabel)
        assertEquals("25 °C", c.formattedOutput)
    }

    @Test
    fun rejectsIncompatibleCategories() {
        assertNull(UnitConverter.convert("10 km to kg"))
    }
}
