package com.example

import com.example.domain.engine.AsrMadhhab
import com.example.domain.engine.FaraidEvaluation
import com.example.domain.engine.FaraidHeirRole
import com.example.domain.engine.FaraidRuleStatus
import com.example.domain.engine.FaraidSpouse
import com.example.domain.engine.FitrahMeasure
import com.example.domain.engine.HijriCalendarEngine
import com.example.domain.engine.InheritanceCalculatorEngine
import com.example.domain.engine.NisabRateUnit
import com.example.domain.engine.NisabStandard
import com.example.domain.engine.PrayerCalcMethod
import com.example.domain.engine.PrayerQiblaEngine
import com.example.domain.engine.UshrMethod
import com.example.domain.engine.ZakatCalculatorEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class IslamicEnginesUnitTest {

    @Test
    fun `zakat wealth silver gold nisab fitrah and ushr accuracy`() {
        val engine = ZakatCalculatorEngine()

        // Empty -> null
        assertNull(
            engine.calculateWealth(
                "", "", "", "", "", "",
                NisabStandard.SILVER, NisabRateUnit.PER_BHORI, "", 2
            )
        )

        // Silver Nisab: 52.5 bhori @ 2000 = 105,000; wealth 200,000 - 50,000 debt = 150,000 -> Zakat = 3,750
        val eligible = engine.calculateWealth(
            rawCash = "200000",
            rawGold = "",
            rawSilver = "",
            rawBusiness = "",
            rawInvestments = "",
            rawDebts = "50000",
            nisabStandard = NisabStandard.SILVER,
            nisabRateUnit = NisabRateUnit.PER_BHORI,
            rawNisabRateOrCustom = "2000",
            precision = 2
        )
        assertNotNull(eligible)
        assertEquals("150,000", eligible!!.netWealthFormatted)
        assertEquals("105,000", eligible.nisabThresholdFormatted)
        assertEquals("3,750", eligible.zakatPayableFormatted)
        assertEquals(true, eligible.isEligible)

        // Below Nisab -> Zakat = 0
        val below = engine.calculateWealth(
            rawCash = "80000",
            rawGold = "",
            rawSilver = "",
            rawBusiness = "",
            rawInvestments = "",
            rawDebts = "",
            nisabStandard = NisabStandard.SILVER,
            nisabRateUnit = NisabRateUnit.PER_BHORI,
            rawNisabRateOrCustom = "2000",
            precision = 2
        )
        assertEquals(false, below!!.isEligible)
        assertEquals("0", below.zakatPayableFormatted)

        // Fitrah Half Saa (1.65 kg) * 4 members * 70 BDT/kg = 462
        val fitrah = engine.calculateFitrahOrFidyah(4, FitrahMeasure.HALF_SAA, "70", 2)
        assertNotNull(fitrah)
        assertEquals("6.6", fitrah!!.totalFoodKgFormatted)
        assertEquals("462", fitrah.totalAmountFormatted)

        // Ushr Rain-fed (10% of 100 Mon = 10 Mon, at 1200 = 12,000)
        val ushr = engine.calculateUshr("100", UshrMethod.RAIN_FED, "1200", 2)
        assertNotNull(ushr)
        assertEquals("10", ushr!!.dueQuantityFormatted)
        assertEquals("12,000", ushr.dueValueFormatted)
    }

    @Test
    fun `inheritance faraid normal awl radd and umariyyatan cases`() {
        val engine = InheritanceCalculatorEngine()

        // Umariyyatan: Husband + Mother + Father on 120,000 -> 60k, 20k, 40k
        val umar = engine.calculate(
            rawGrossEstate = "120000",
            rawDeductions = "",
            spouse = FaraidSpouse.HUSBAND,
            wivesCount = 1,
            hasFather = true,
            hasMother = true,
            sonsCount = 0,
            daughtersCount = 0,
            precision = 2
        ) as FaraidEvaluation.Valid
        assertEquals(FaraidRuleStatus.UMARIYYATAN, umar.ruleStatus)
        val byRoleUmar = umar.shares.associateBy { it.role }
        assertEquals("1/2", byRoleUmar.getValue(FaraidHeirRole.HUSBAND).groupFraction)
        assertEquals("1/6", byRoleUmar.getValue(FaraidHeirRole.MOTHER).groupFraction)
        assertEquals("1/3", byRoleUmar.getValue(FaraidHeirRole.FATHER).groupFraction)

        // Awl: Husband(1/4) + Father(1/6) + Mother(1/6) + 2 Daughters(2/3) = 15/12 -> scaled /15
        val awl = engine.calculate(
            rawGrossEstate = "150000",
            rawDeductions = "",
            spouse = FaraidSpouse.HUSBAND,
            wivesCount = 1,
            hasFather = true,
            hasMother = true,
            sonsCount = 0,
            daughtersCount = 2,
            precision = 2
        ) as FaraidEvaluation.Valid
        assertEquals(FaraidRuleStatus.AWL, awl.ruleStatus)
        val byRoleAwl = awl.shares.associateBy { it.role }
        assertEquals("30,000", byRoleAwl.getValue(FaraidHeirRole.HUSBAND).groupAmountFormatted)
        assertEquals("80,000", byRoleAwl.getValue(FaraidHeirRole.DAUGHTER).groupAmountFormatted)

        // Non-spouse Radd: Wife(1/8) + 1 Daughter(7/8) on 80,000 -> Wife 10,000, Daughter 70,000
        val radd = engine.calculate(
            rawGrossEstate = "80000",
            rawDeductions = "",
            spouse = FaraidSpouse.WIFE,
            wivesCount = 1,
            hasFather = false,
            hasMother = false,
            sonsCount = 0,
            daughtersCount = 1,
            precision = 2
        ) as FaraidEvaluation.Valid
        assertEquals(FaraidRuleStatus.RADD, radd.ruleStatus)
        val byRoleRadd = radd.shares.associateBy { it.role }
        assertEquals("10,000", byRoleRadd.getValue(FaraidHeirRole.WIFE).groupAmountFormatted)
        assertEquals("70,000", byRoleRadd.getValue(FaraidHeirRole.DAUGHTER).groupAmountFormatted)

        // Deductions >= Gross -> error
        val err = engine.calculate("10000", "12000", FaraidSpouse.HUSBAND, 1, false, false, 0, 0)
        assertTrue(err is FaraidEvaluation.DeductionsExceedEstate)
    }

    @Test
    fun `hijri calendar round trip conversions and occasions`() {
        val engine = HijriCalendarEngine()
        val dates = listOf(
            LocalDate.of(2025, 3, 1),
            LocalDate.of(2024, 2, 29),
            LocalDate.of(2026, 6, 17),
            LocalDate.of(2000, 1, 1)
        )
        for (g in dates) {
            val h = engine.gregorianToHijri(g, adjustmentDays = 0)
            val back = engine.hijriToGregorian(h.year, h.month, h.day, adjustmentDays = 0)
            assertEquals("Roundtrip failed for $g -> $h", g, back)

            val hShift = engine.gregorianToHijri(g, adjustmentDays = 1)
            val backShift = engine.hijriToGregorian(hShift.year, hShift.month, hShift.day, adjustmentDays = 1)
            assertEquals("Shifted roundtrip failed for $g", g, backShift)
        }
        val events = engine.occasionsForHijriYear(1447)
        assertEquals(10, events.size)
        assertTrue(events.any { it.id == "eid_fitr" && it.hijriMonth == 10 && it.hijriDay == 1 })
    }

    @Test
    fun `prayer times dhaka qibla bearing and hanafi vs standard asr`() {
        val engine = PrayerQiblaEngine()
        val date = LocalDate.of(2026, 3, 15)
        val hanafi = engine.calculate(date, 23.8103, 90.4125, 6.0, PrayerCalcMethod.KARACHI, AsrMadhhab.HANAFI)
        val shafii = engine.calculate(date, 23.8103, 90.4125, 6.0, PrayerCalcMethod.KARACHI, AsrMadhhab.STANDARD)
        assertNotNull(hanafi)
        assertNotNull(shafii)

        assertTrue(hanafi!!.qiblaDegrees in 275.0..280.0)
        assertEquals("W", hanafi.qiblaCardinal)
        assertTrue(hanafi.distanceToKaabaKm in 5100..5250)
        // Hanafi Asr shadow (2x) is always later than Standard Asr shadow (1x)
        assertFalse(hanafi.asr == shafii!!.asr)
        assertNull(engine.calculate(date, 95.0, 90.0, 6.0, PrayerCalcMethod.KARACHI, AsrMadhhab.HANAFI))
    }

    @Test
    fun `prayer times stay valid across vernal equinox and zakat inheritance accept commas`() {
        val prayerEngine = PrayerQiblaEngine()
        for (day in 19..22) {
            val res = prayerEngine.calculate(
                LocalDate.of(2026, 3, day),
                23.8103,
                90.4125,
                6.0,
                PrayerCalcMethod.KARACHI,
                AsrMadhhab.HANAFI
            )
            assertNotNull("Expected valid prayer times on March $day", res)
            assertTrue("Dhuhr should contain PM or AM", res!!.dhuhr.contains("PM") || res.dhuhr.contains("AM"))
            assertTrue("Fajr should contain AM", res.fajr.contains("AM"))
        }

        val zakatEngine = ZakatCalculatorEngine()
        val zakatWithCommas = zakatEngine.calculateWealth(
            rawCash = "2,00,000",
            rawGold = "",
            rawSilver = "",
            rawBusiness = "",
            rawInvestments = "",
            rawDebts = "50,000",
            nisabStandard = NisabStandard.SILVER,
            nisabRateUnit = NisabRateUnit.PER_BHORI,
            rawNisabRateOrCustom = "2,000",
            precision = 2
        )
        assertNotNull(zakatWithCommas)
        assertEquals("3,750", zakatWithCommas!!.zakatPayableFormatted)

        val inheritEngine = InheritanceCalculatorEngine()
        val inheritWithCommas = inheritEngine.calculate(
            rawGrossEstate = "1,20,000",
            rawDeductions = "0",
            spouse = FaraidSpouse.HUSBAND,
            wivesCount = 1,
            hasFather = true,
            hasMother = true,
            sonsCount = 0,
            daughtersCount = 0,
            precision = 2
        )
        assertTrue(inheritWithCommas is FaraidEvaluation.Valid)
    }
}
