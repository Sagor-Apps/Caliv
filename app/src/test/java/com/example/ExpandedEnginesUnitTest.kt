package com.example

import com.example.domain.engine.AgeCalculatorEngine
import com.example.domain.engine.AverageCalculatorEngine
import com.example.domain.engine.AverageEval
import com.example.domain.engine.BengaliCalendarEngine
import com.example.domain.engine.CompoundFrequency
import com.example.domain.engine.CurrencyCalculatorEngine
import com.example.domain.engine.CurrencyCatalog
import com.example.domain.engine.DateCalculatorEngine
import com.example.domain.engine.DistanceUnitOption
import com.example.domain.engine.ElectricityCalculatorEngine
import com.example.domain.engine.ElectricityEvaluation
import com.example.domain.engine.FinanceExtendedEngine
import com.example.domain.engine.FractionCalculatorEngine
import com.example.domain.engine.FractionEvaluation
import com.example.domain.engine.FractionOp
import com.example.domain.engine.FractionTermInput
import com.example.domain.engine.FuelCalculatorEngine
import com.example.domain.engine.FuelDistanceUnit
import com.example.domain.engine.FuelEfficiencyUnit
import com.example.domain.engine.FuelVolumeUnit
import com.example.domain.engine.GeometryCalculatorEngine
import com.example.domain.engine.GeometryMetricKey
import com.example.domain.engine.GeometryResult
import com.example.domain.engine.GeometryShape
import com.example.domain.engine.GoldCalculatorEngine
import com.example.domain.engine.GoldInputMode
import com.example.domain.engine.GoldPriceUnit
import com.example.domain.engine.GoldPurity
import com.example.domain.engine.InterestType
import com.example.domain.engine.LandCalculatorEngine
import com.example.domain.engine.LandUnit
import com.example.domain.engine.NumberSystemStandard
import com.example.domain.engine.NumberWordsEngine
import com.example.domain.engine.OlderPerson
import com.example.domain.engine.PercentageCalculatorEngine
import com.example.domain.engine.PercentageEvaluation
import com.example.domain.engine.PercentageMode
import com.example.domain.engine.PowerUnit
import com.example.domain.engine.RatioCalculatorEngine
import com.example.domain.engine.RatioEval
import com.example.domain.engine.SalaryBasis
import com.example.domain.engine.SpeedCalculatorEngine
import com.example.domain.engine.SpeedSolveTarget
import com.example.domain.engine.SpeedUnitOption
import com.example.domain.engine.UnitConverterEngine
import com.example.domain.engine.WeightedEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ExpandedEnginesUnitTest {

    @Test
    fun `finance extended simple compound vat profit loss savings and salary`() {
        val engine = FinanceExtendedEngine()

        val simple = engine.calculateInterest("10000", "10", 2, 0, InterestType.SIMPLE, CompoundFrequency.YEARLY, 2)!!
        assertEquals("12,000", simple.maturityAmount)
        assertEquals("2,000", simple.totalInterest)

        val comp = engine.calculateInterest("10000", "10", 2, 0, InterestType.COMPOUND, CompoundFrequency.YEARLY, 2)!!
        assertEquals("12,100", comp.maturityAmount)

        val vatExcl = engine.calculateVatTax("1000", "15", isInclusive = false, 2)!!
        assertEquals("150", vatExcl.taxAmount)
        assertEquals("1,150", vatExcl.grossAmount)

        val vatIncl = engine.calculateVatTax("1150", "15", isInclusive = true, 2)!!
        assertEquals("1,000", vatIncl.baseAmount)
        assertEquals("150", vatIncl.taxAmount)

        val profit = engine.calculateProfitLoss("800", "1000", 2)!!
        assertTrue(profit.isProfit)
        assertEquals("200", profit.profitOrLossAmount)
        assertEquals("25", profit.profitOrLossPct)
        assertEquals("20", profit.marginPct)

        val loss = engine.calculateProfitLoss("1000", "750", 2)!!
        assertFalse(loss.isProfit)
        assertEquals("250", loss.profitOrLossAmount)

        val savingsZero = engine.calculateSavings("1000", "500", "0", 1, 0, 2)!!
        assertEquals("7,000", savingsZero.futureValue)
        assertEquals("7,000", savingsZero.totalDeposited)

        val salary = engine.calculateSalary(
            rawAmount = "52000",
            basis = SalaryBasis.MONTHLY,
            rawDaysPerWeek = "5",
            rawHoursPerDay = "8",
            rawOvertimeHours = "10",
            rawOvertimeMultiplier = "1.5",
            precision = 2
        )!!
        assertEquals("624,000", salary.yearly)
        assertEquals("12,000", salary.weekly)
        assertEquals("2,400", salary.daily)
        assertEquals("300", salary.hourly)
        assertEquals("4,500", salary.overtimePay)
        assertEquals("56,500", salary.totalWithOvertime)
    }

    @Test
    fun `date difference and add subtract calculations`() {
        val engine = DateCalculatorEngine()
        val diff = engine.calculateDifference(LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 15))
        assertEquals(14L, diff.totalDays)
        assertEquals(2L, diff.totalWeeks)
        assertEquals(10L, diff.weekdaysCount)
        assertEquals(4L, diff.weekendDaysCount)

        val added = engine.addOrSubtract(LocalDate.of(2025, 3, 1), years = 1, months = 2, weeks = 1, days = 3, isAdd = true)
        assertEquals(LocalDate.of(2026, 5, 11), added.resultDate)
    }

    @Test
    fun `bengali calendar bangla academy revised conversion and leap year`() {
        val engine = BengaliCalendarEngine()
        val boishakh1 = engine.toBengaliDate(LocalDate.of(2024, 4, 14))
        assertEquals(1431, boishakh1.year)
        assertEquals(1, boishakh1.monthIndex)
        assertEquals(1, boishakh1.day)

        val leapFeb = LocalDate.of(2024, 2, 29)
        val bnLeap = engine.toBengaliDate(leapFeb)
        assertTrue(bnLeap.isLeapYear)
        assertEquals(30, engine.daysInMonth(bnLeap.year, 11))

        val roundTrip = engine.toGregorianDate(boishakh1.year, boishakh1.monthIndex, boishakh1.day)
        assertEquals(LocalDate.of(2024, 4, 14), roundTrip)
    }

    @Test
    fun `fraction mixed arithmetic and divide by zero`() {
        val engine = FractionCalculatorEngine()
        val add = engine.evaluate(
            FractionTermInput("", "1", "2"),
            FractionOp.ADD,
            FractionTermInput("1", "1", "4")
        ) as FractionEvaluation.Valid
        assertEquals("7/4", add.result.improperFormatted)
        assertEquals("1 3/4", add.result.mixedFormatted)
        assertEquals("1.75", add.result.decimalFormatted)

        val divZero = engine.evaluate(
            FractionTermInput("", "1", "2"),
            FractionOp.DIVIDE,
            FractionTermInput("", "0", "3")
        )
        assertTrue(divZero is FractionEvaluation.DivideByZeroError)
    }

    @Test
    fun `ratio simplify proportion and split`() {
        val engine = RatioCalculatorEngine()
        val sim = (engine.simplify(listOf("12", "18", "24")) as RatioEval.Valid).data
        assertEquals("2 : 3 : 4", sim.simplifiedDisplay)

        val prop = (engine.solveProportion("2", "5", "6", "") as RatioEval.Valid).data
        assertEquals(3, prop.missingIndex)
        assertEquals("15", prop.solvedFormatted)

        val split = (engine.splitTotal("1000", listOf("1", "3"), 2) as RatioEval.Valid).data
        assertEquals(listOf("250", "750"), split.amounts)
    }

    @Test
    fun `average arithmetic median and weighted`() {
        val engine = AverageCalculatorEngine()
        val arith = engine.calculateArithmetic("10, 20, 30, 40")!!
        assertEquals("25", arith.meanFormatted)
        assertEquals("25", arith.medianFormatted)
        assertEquals("100", arith.sumFormatted)
        assertEquals("30", arith.rangeFormatted)

        val weighted = (engine.calculateWeighted(
            listOf(
                WeightedEntry(1, "80", "2"),
                WeightedEntry(2, "95", "3")
            )
        ) as AverageEval.Valid).data
        assertEquals("89", weighted.weightedAverageFormatted)
        assertEquals("5", weighted.totalWeightFormatted)
    }

    @Test
    fun `speed distance time solver`() {
        val engine = SpeedCalculatorEngine()
        val speedRes = engine.calculate(
            target = SpeedSolveTarget.SPEED,
            rawSpeed = "",
            speedUnit = SpeedUnitOption.KMH,
            rawDistance = "120",
            distanceUnit = DistanceUnitOption.KM,
            rawHours = "2",
            rawMinutes = "",
            rawSeconds = ""
        )!!
        assertEquals("60", speedRes.primaryFormatted)
        assertEquals("02:00:00", speedRes.hmsFormatted)

        val timeRes = engine.calculate(
            target = SpeedSolveTarget.TIME,
            rawSpeed = "50",
            speedUnit = SpeedUnitOption.KMH,
            rawDistance = "75",
            distanceUnit = DistanceUnitOption.KM,
            rawHours = "",
            rawMinutes = "",
            rawSeconds = ""
        )!!
        assertEquals("01:30:00", timeRes.hmsFormatted)
    }

    @Test
    fun `fuel trip cost and mileage calculation`() {
        val engine = FuelCalculatorEngine()
        val trip = engine.calculateTripCost(
            rawDistance = "200",
            distanceUnit = FuelDistanceUnit.KM,
            rawEfficiency = "20",
            efficiencyUnit = FuelEfficiencyUnit.KM_PER_LITER,
            rawPricePerUnit = "125",
            pricePerVolumeUnit = FuelVolumeUnit.LITERS
        )!!
        assertEquals("10", trip.fuelNeededLitersFormatted)
        assertEquals("1,250", trip.totalCostFormatted)

        val mileage = engine.calculateMileage(
            rawDistance = "300",
            distanceUnit = FuelDistanceUnit.KM,
            rawFuelUsed = "15",
            fuelUnit = FuelVolumeUnit.LITERS,
            rawPricePerUnit = "120"
        )!!
        assertEquals("20", mileage.kmPerLiterFormatted)
        assertEquals("5", mileage.litersPer100KmFormatted)
        assertEquals("1,800", mileage.totalCostFormatted)
    }

    @Test
    fun `electricity appliance and meter bill estimation`() {
        val engine = ElectricityCalculatorEngine()
        val app = engine.calculateAppliance(
            rawPower = "1000",
            powerUnit = PowerUnit.WATTS,
            rawQuantity = "2",
            rawHoursPerDay = "5",
            rawDays = "30",
            rawRatePerKwh = "8",
            rawFixedCharge = "100",
            rawVatPct = "5"
        )!!
        assertEquals("300", app.totalUnitsKwhFormatted)
        assertEquals("2,400", app.energyCostFormatted)
        assertEquals("2,625", app.totalBillFormatted)

        val badMeter = engine.calculateMeterBill(
            useMeterReadings = true,
            rawPrevReading = "500",
            rawCurrReading = "400",
            rawDirectUnits = "",
            rawRatePerKwh = "8",
            rawFixedCharge = "",
            rawVatPct = ""
        )
        assertTrue(badMeter is ElectricityEvaluation.InvalidMeterRangeError)
    }

    @Test
    fun `land and gold bangladesh converters`() {
        val landEngine = LandCalculatorEngine()
        val land = landEngine.calculate(
            rawArea = "1",
            inputUnit = LandUnit.BIGHA,
            rawSqFtPerKatha = "720",
            rawKathaPerBigha = "20",
            rawPricePerUnit = "500000",
            priceUnit = LandUnit.KATHA
        )!!
        assertEquals("14,400", land.sqFtFormatted)
        assertEquals("20", land.kathaFormatted)
        assertEquals("10,000,000", land.totalValueFormatted)

        val goldEngine = GoldCalculatorEngine()
        val gold = goldEngine.calculate(
            inputMode = GoldInputMode.TRADITIONAL,
            rawBhori = "1",
            rawAna = "8",
            rawRoti = "",
            rawPoint = "",
            rawGrams = "",
            purity = GoldPurity.K22,
            rawPricePerUnit = "120000",
            priceUnit = GoldPriceUnit.PER_BHORI,
            rawMakingChargePerBhori = "4000",
            rawVatPct = "5"
        )!!
        assertEquals("1.5", gold.totalBhoriFormatted)
        assertEquals("180,000", gold.baseGoldValueFormatted)
        assertEquals("6,000", gold.makingChargeFormatted)
        assertEquals("195,300", gold.totalEstimatedValueFormatted)
    }

    @Test
    fun `age difference percentage difference custom currency rate and data storage units`() {
        val ageEngine = AgeCalculatorEngine()
        val ageDiff = ageEngine.calculateAgeDifference(
            LocalDate.of(1998, 5, 10),
            LocalDate.of(2001, 5, 10)
        )
        assertEquals(3, ageDiff.years)
        assertEquals(OlderPerson.FIRST, ageDiff.olderPerson)

        val pctEngine = PercentageCalculatorEngine()
        val pctDiff = pctEngine.evaluate(PercentageMode.PERCENT_DIFF, "100", "150", 2) as PercentageEvaluation.Valid
        assertEquals("40", pctDiff.result.primaryFormatted)

        val fxEngine = CurrencyCalculatorEngine()
        val custom = fxEngine.convert(
            rawAmount = "10",
            fromCode = "USD",
            toCode = "BDT",
            usdRates = CurrencyCatalog.baselineUsdRates,
            customPairRates = mapOf("USD>BDT" to 125.0)
        )!!
        assertTrue(custom.isCustomRate)
        assertEquals("1,250.00", custom.formattedConverted)

        val unitEngine = UnitConverterEngine()
        val byteUnit = unitEngine.findUnit("byte")!!
        val nibbleUnit = unitEngine.findUnit("nibble")!!
        assertNotNull(unitEngine.findUnit("pb"))
        assertEquals("2", unitEngine.convert("1", byteUnit, nibbleUnit, 4))
    }

    @Test
    fun `geometry 2d and 3d formulas and triangle validation`() {
        val engine = GeometryCalculatorEngine()

        val rect = engine.calculate(GeometryShape.RECTANGLE, 3.0, 4.0, null, 2) as GeometryResult.Valid
        assertEquals("12", rect.primary.valueFormatted)
        assertEquals("14", rect.secondary.first { it.key == GeometryMetricKey.PERIMETER }.valueFormatted)
        assertEquals("5", rect.secondary.first { it.key == GeometryMetricKey.DIAGONAL }.valueFormatted)

        val invalidTri = engine.calculate(GeometryShape.TRIANGLE_3S, 1.0, 2.0, 10.0, 2)
        assertTrue(invalidTri is GeometryResult.InvalidTriangle)

        val cube = engine.calculate(GeometryShape.CUBE, 3.0, null, null, 2) as GeometryResult.Valid
        assertEquals("27", cube.primary.valueFormatted)
        assertEquals("54", cube.secondary.first { it.key == GeometryMetricKey.SURFACE_AREA }.valueFormatted)
    }

    @Test
    fun `number to words south asian taka and international scale`() {
        val engine = NumberWordsEngine()

        val bdCurrency = engine.convert("125000.5", NumberSystemStandard.SOUTH_ASIAN, currencyMode = true)!!
        assertEquals("1,25,000.5", bdCurrency.southAsianGrouped)
        assertEquals("125,000.5", bdCurrency.internationalGrouped)
        assertEquals("One Lakh Twenty-Five Thousand Taka and Fifty Poisha Only", bdCurrency.englishWords)
        assertTrue(bdCurrency.banglaWords.contains("লক্ষ"))
        assertTrue(bdCurrency.banglaWords.contains("টাকা"))
        assertTrue(bdCurrency.banglaWords.contains("পয়সা"))

        val intlPlain = engine.convert("1000000", NumberSystemStandard.INTERNATIONAL, currencyMode = false)!!
        assertEquals("One Million", intlPlain.englishWords)
        assertEquals("এক মিলিয়ন", intlPlain.banglaWords)
    }

    @Test
    fun `extreme inputs across finance gold speed and date engines never crash or overflow`() {
        val finExt = FinanceExtendedEngine()
        // Overflowing compound interest returns null cleanly rather than throwing NumberFormatException
        val extremeInterest = finExt.calculateInterest(
            rawPrincipal = "100000",
            rawAnnualRatePct = "99999",
            years = 100,
            extraMonths = 0,
            interestType = InterestType.COMPOUND,
            frequency = CompoundFrequency.MONTHLY,
            precision = 2
        )
        assertTrue(extremeInterest == null || extremeInterest.maturityAmount.isNotEmpty())

        val extremeSavings = finExt.calculateSavings(
            rawInitialDeposit = "1000",
            rawMonthlyContribution = "500",
            rawAnnualRatePct = "99999",
            years = 50,
            extraMonths = 0,
            precision = 2
        )
        assertTrue(extremeSavings == null || extremeSavings.futureValue.isNotEmpty())

        val goldEngine = GoldCalculatorEngine()
        val hugeGold = goldEngine.calculate(
            inputMode = GoldInputMode.TRADITIONAL,
            rawBhori = "99999999999999",
            rawAna = "0",
            rawRoti = "0",
            rawPoint = "0",
            rawGrams = "",
            purity = GoldPurity.K22,
            rawPricePerUnit = "100000",
            priceUnit = GoldPriceUnit.PER_BHORI
        )
        assertNotNull(hugeGold)
        assertTrue(hugeGold!!.breakdown.bhori > 0L)

        val speedEngine = SpeedCalculatorEngine()
        val hugeTime = speedEngine.calculate(
            target = SpeedSolveTarget.TIME,
            rawSpeed = "0.000001",
            speedUnit = SpeedUnitOption.KMH,
            rawDistance = "999999999999",
            distanceUnit = DistanceUnitOption.KM,
            rawHours = "",
            rawMinutes = "",
            rawSeconds = ""
        )
        assertNotNull(hugeTime)

        val dateEngine = DateCalculatorEngine()
        val maxClamped = dateEngine.addOrSubtract(LocalDate.of(9999, 1, 1), years = 5000, months = 0, weeks = 0, days = 0, isAdd = true)
        assertNotNull(maxClamped.resultDate)
    }
}
