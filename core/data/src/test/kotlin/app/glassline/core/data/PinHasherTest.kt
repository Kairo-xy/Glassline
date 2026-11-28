package app.glassline.core.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PinHasherTest {

    @Test
    fun hashesAndVerifiesPinsWithRandomSalts() {
        val hashA = PinHasher.hashPin("2468")
        val hashB = PinHasher.hashPin("2468")
        assertTrue(hashA != hashB)
        assertTrue(PinHasher.verifyPin("2468", hashA))
        assertTrue(PinHasher.verifyPin("2468", hashB))
        assertFalse(PinHasher.verifyPin("1357", hashA))
        assertFalse(PinHasher.verifyPin("2468", null))
    }
}
