package net.Mirik9724.EVAdvancements.logic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ConditionsTest {

    @Test
    fun `пустота считается только ниже границы мира или по урону VOID`() {
        assertTrue(Conditions.isVoidFall(-70.0, -64, false))
        assertTrue(Conditions.isVoidFall(0.0, -64, true))
        assertFalse(Conditions.isVoidFall(-60.0, -64, false))
        assertFalse(Conditions.isVoidFall(64.0, -64, false))
    }

    @Test
    fun `координаты 10K считаются по выбранной оси`() {
        assertTrue(Conditions.isFarCoordinate(10000.0, 0.0, 10000.0, CoordinateAxis.ANY))
        assertTrue(Conditions.isFarCoordinate(0.0, -12000.0, 10000.0, CoordinateAxis.ANY))
        assertFalse(Conditions.isFarCoordinate(9999.0, 9999.0, 10000.0, CoordinateAxis.ANY))
        assertFalse(Conditions.isFarCoordinate(0.0, 12000.0, 10000.0, CoordinateAxis.X))
        assertTrue(Conditions.isFarCoordinate(0.0, 12000.0, 10000.0, CoordinateAxis.Z))
    }

    @Test
    fun `город это 1300 на 1400 плюс минус 100`() {
        assertTrue(Conditions.isInCity(1300.0, 1400.0, 1300.0, 1400.0, 100.0))
        assertTrue(Conditions.isInCity(1200.0, 1500.0, 1300.0, 1400.0, 100.0))
        assertFalse(Conditions.isInCity(1199.0, 1400.0, 1300.0, 1400.0, 100.0))
        assertFalse(Conditions.isInCity(1300.0, 1501.0, 1300.0, 1400.0, 100.0))
    }

    @Test
    fun `наигранное время переводится из тиков в часы`() {
        assertEquals(0L, Conditions.playtimeHours(0L))
        assertEquals(0L, Conditions.playtimeHours(71_999L))
        assertEquals(1L, Conditions.playtimeHours(72_000L))
        assertEquals(168L, Conditions.playtimeHours(72_000L * 168L))
        assertEquals(1000L, Conditions.playtimeHours(72_000L * 1000L))
    }

    @Test
    fun `Еблан считает только зачарованные золотые яблоки`() {
        assertTrue(Conditions.isEnchantedGoldenApple("ENCHANTED_GOLDEN_APPLE"))
        assertFalse(Conditions.isEnchantedGoldenApple("GOLDEN_APPLE"))
        assertFalse(Conditions.isEnchantedGoldenApple("APPLE"))
    }

    @Test
    fun `котёл считается под ногами а не над головой`() {
        assertEquals(listOf("AIR", "CAULDRON"), Conditions.kettleBlocksAtDeath("AIR", "CAULDRON"))
        assertEquals(listOf("CAULDRON", "STONE"), Conditions.kettleBlocksAtDeath("CAULDRON", "STONE"))
    }

    @Test
    fun `смерть в котле засчитывается только от лавы или огня`() {
        val materials = setOf("CAULDRON")
        assertTrue(Conditions.isKettleDeath("LAVA", listOf("CAULDRON"), materials))
        assertTrue(Conditions.isKettleDeath("FIRE", listOf("AIR", "CAULDRON"), materials))
        assertFalse(Conditions.isKettleDeath("FALL", listOf("CAULDRON"), materials))
        assertFalse(Conditions.isKettleDeath("LAVA", listOf("STONE"), materials))
    }

    @Test
    fun `розовая овца стрижется только ножницами`() {
        assertTrue(Conditions.isPinkSheep("PINK", "SHEARS"))
        assertFalse(Conditions.isPinkSheep("WHITE", "SHEARS"))
        assertFalse(Conditions.isPinkSheep("PINK", "STONE"))
        assertFalse(Conditions.isPinkSheep(null, "SHEARS"))
    }
}
