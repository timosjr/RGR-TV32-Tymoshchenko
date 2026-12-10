package com.example.pw1_tv_32_tymoshchenko

import com.example.pw1_tv_32_tymoshchenko.auth.PasswordHasher
import com.example.pw1_tv_32_tymoshchenko.auth.formatCompactUserName
import com.example.pw1_tv_32_tymoshchenko.model.MicrogridCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MicrogridLogicTest {

    private val calculator = MicrogridCalculator()

    @Test
    fun calculateEffectivePower_validInputs_returnsExpectedKw() {
        val effective = calculator.calculateEffectivePower(
            nominalPower = 1500,
            efficiency = 85
        )
        assertEquals(1275.0, effective, 0.01)
    }

    @Test
    fun calculateEnergyBalance_surplusAndDeficit_returnsSignedDelta() {
        val surplus = calculator.calculateEnergyBalance(
            effectivePower = 1200.0,
            estimatedLoad = 950.0
        )
        val deficit = calculator.calculateEnergyBalance(
            effectivePower = 600.0,
            estimatedLoad = 850.0
        )
        assertEquals(250.0, surplus, 0.01)
        assertEquals(-250.0, deficit, 0.01)
    }

    @Test
    fun passwordHasher_sha256_isDeterministicAnd64Chars() {
        val hash1 = PasswordHasher.sha256("Admin1234")
        val hash2 = PasswordHasher.sha256("Admin1234")
        val otherHash = PasswordHasher.sha256("User1234")

        assertEquals(64, hash1.length)
        assertEquals(hash1, hash2)
        assertNotEquals(hash1, otherHash)
    }

    @Test
    fun formatCompactUserName_longName_truncatesWithEllipsis() {
        val compact = formatCompactUserName("Dispatcher_Operator_Test", maxChars = 12)
        assertTrue(compact.endsWith("..."))
        assertTrue(compact.length <= 12)
    }
}