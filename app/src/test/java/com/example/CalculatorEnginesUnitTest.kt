package com.example

import com.example.domain.engine.AgeCalculatorEngine
import com.example.domain.engine.AgeEvaluation
import com.example.domain.engine.AngleUnit
import com.example.domain.engine.BasicCalcState
import com.example.domain.engine.BasicCalculatorEngine
import com.example.domain.engine.BasicErrorReason
import com.example.domain.engine.BasicOperator
import com.example.domain.engine.BinaryCalculatorEngine
import com.example.domain.engine.BinaryError
import com.example.domain.engine.BinaryEvalResult
import com.example.domain.engine.BinaryOperation
import com.example.domain.engine.BmiCalculatorEngine
import com.example.domain.engine.BmiCategory
import com.example.domain.engine.BmiHeightUnit
import com.example.domain.engine.BmiSex
import com.example.domain.engine.BmiWeightUnit
import com.example.domain.engine.CompoundFrequency
import com.example.domain.engine.CurrencyCalculatorEngine
import com.example.domain.engine.CurrencyCatalog
import com.example.domain.engine.GpaCalculatorEngine
import com.example.domain.engine.GpaCourseInput
import com.example.domain.engine.GpaScale
import com.example.domain.engine.HmsDuration
import com.example.domain.engine.MonCalculatorEngine
import com.example.domain.engine.MonConstants
import com.example.domain.engine.MonConversionMode
import com.example.domain.engine.MonPriceUnit
import com.example.domain.engine.NumberBase
import com.example.domain.engine.PercentageCalculatorEngine
import com.example.domain.engine.PercentageEvaluation
import com.example.domain.engine.PercentageMode
import com.example.domain.engine.ScientificError
import com.example.domain.engine.ScientificEvalResult
import com.example.domain.engine.ScientificExpressionEngine
import com.example.domain.engine.TimeCalculatorEngine
import com.example.domain.engine.FinanceCalculatorEngine
import com.example.domain.engine.TimeUnitOption
import com.example.domain.engine.UnitCategory
import com.example.domain.engine.UnitConverterEngine
import com.example.domain.engine.WordSize
import com.example.domain.util.DigitFormatter
import com.example.ui.icons.CalivIcons
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.math.BigInteger
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime

class CalculatorEnginesUnitTest {

    // --- Basic BigDecimal Engine ---

    @Test
    fun `basic exact floating point 0_1 plus 0_2 equals 0_3`() {
        val engine = BasicCalculatorEngine()
        var s = BasicCalcState()
        s = engine.inputDigit(s, '0', 6)
        s = engine.inputDecimal(s, 6)
        s = engine.inputDigit(s, '1', 6)
        s = engine.inputOperator(s, BasicOperator.ADD, 6)
        s = engine.inputDigit(s, '0', 6)
        s = engine.inputDecimal(s, 6)
        s = engine.inputDigit(s, '2', 6)
        val (done, saved) = engine.evaluateEquals(s, 6)
        assertTrue(saved)
        assertEquals("0.3", done.resultDisplay)
    }

    @Test
    fun `basic division by zero returns error without crashing`() {
        val engine = BasicCalculatorEngine()
        var s = BasicCalcState()
        s = engine.inputDigit(s, '8', 6)
        s = engine.inputOperator(s, BasicOperator.DIVIDE, 6)
        s = engine.inputDigit(s, '0', 6)
        val (done, saved) = engine.evaluateEquals(s, 6)
        assertEquals(false, saved)
        assertEquals(BasicErrorReason.DIVISION_BY_ZERO, done.error)
    }

    @Test
    fun `basic repeated equals and percent semantics`() {
        val engine = BasicCalculatorEngine()
        var s = BasicCalcState()
        // 100 + 10% = 110
        s = engine.inputDigit(s, '1', 6)
        s = engine.inputDigit(s, '0', 6)
        s = engine.inputDigit(s, '0', 6)
        s = engine.inputOperator(s, BasicOperator.ADD, 6)
        s = engine.inputDigit(s, '1', 6)
        s = engine.inputDigit(s, '0', 6)
        s = engine.applyPercent(s, 6)
        val (res1, _) = engine.evaluateEquals(s, 6)
        assertEquals("110", res1.resultDisplay)

        // Repeated "=" adds 10 again -> 120
        val (res2, _) = engine.evaluateEquals(res1, 6)
        assertEquals("120", res2.resultDisplay)

        // Applying "%" after "=" computes 1.2 and clears repeated-equals operator
        val afterPct = engine.applyPercent(res2, 6)
        assertEquals("1.2", afterPct.resultDisplay)
        val (afterPctEq, savedAfterPct) = engine.evaluateEquals(afterPct, 6)
        assertEquals("1.2", afterPctEq.resultDisplay)
        assertEquals(false, savedAfterPct)
    }

    @Test
    fun `basic memory add subtract recall and clear work accurately`() {
        val engine = BasicCalculatorEngine()
        var s = BasicCalcState()
        s = engine.inputDigit(s, '5', 6)
        s = engine.inputDigit(s, '0', 6)
        s = engine.memoryAdd(s, 6)
        assertTrue(s.hasMemory)

        s = engine.clearAll(keepMemory = s)
        assertTrue(s.hasMemory)
        s = engine.inputDigit(s, '1', 6)
        s = engine.inputDigit(s, '5', 6)
        s = engine.memorySubtract(s, 6)

        s = engine.clearAll(keepMemory = s)
        s = engine.memoryRecall(s, 6)
        assertEquals("35", s.resultDisplay)

        s = engine.memoryClear(s)
        assertEquals(false, s.hasMemory)
    }

    // --- Scientific Expression Parser ---

    @Test
    fun `scientific parser precedence and implicit multiplication`() {
        val engine = ScientificExpressionEngine()
        val r1 = engine.evaluate("2+3*4", AngleUnit.DEG) as ScientificEvalResult.Success
        assertEquals(14.0, r1.value, 1e-9)

        val r2 = engine.evaluate("2(3+4)", AngleUnit.DEG) as ScientificEvalResult.Success
        assertEquals(14.0, r2.value, 1e-9)

        val r3 = engine.evaluate("2π", AngleUnit.RAD) as ScientificEvalResult.Success
        assertEquals(2.0 * Math.PI, r3.value, 1e-9)

        val r4 = engine.evaluate("2^3^2", AngleUnit.DEG) as ScientificEvalResult.Success
        assertEquals(512.0, r4.value, 1e-9)

        val rAnsSq = engine.evaluate("Ans^2", AngleUnit.DEG, ans = 5.0) as ScientificEvalResult.Success
        assertEquals(25.0, rAnsSq.value, 1e-9)

        val rSci = engine.evaluate("2.5E-3*4", AngleUnit.DEG) as ScientificEvalResult.Success
        assertEquals(0.01, rSci.value, 1e-9)
    }

    @Test
    fun `scientific trig angle units and domain errors`() {
        val engine = ScientificExpressionEngine()
        val sinDeg = engine.evaluate("sin(30)", AngleUnit.DEG) as ScientificEvalResult.Success
        assertEquals(0.5, sinDeg.value, 1e-9)

        val sinRad = engine.evaluate("sin(30)", AngleUnit.RAD) as ScientificEvalResult.Success
        assertEquals(kotlin.math.sin(30.0), sinRad.value, 1e-9)

        val sinGrad = engine.evaluate("sin(100)", AngleUnit.GRAD) as ScientificEvalResult.Success
        assertEquals(1.0, sinGrad.value, 1e-9)

        val tan90 = engine.evaluate("tan(90)", AngleUnit.DEG)
        assertTrue(tan90 is ScientificEvalResult.Error)
        assertEquals(ScientificError.DOMAIN_ERROR, (tan90 as ScientificEvalResult.Error).messageKey)

        val fact5 = engine.evaluate("5!", AngleUnit.DEG) as ScientificEvalResult.Success
        assertEquals(120.0, fact5.value, 1e-9)

        val sqrtNeg = engine.evaluate("sqrt(-9)", AngleUnit.DEG)
        assertTrue(sqrtNeg is ScientificEvalResult.Error)
    }

    @Test
    fun `basic chaining preserves full precision and handles negative parens and bangla history`() {
        val engine = BasicCalculatorEngine()
        // 1 ÷ 3 = then × 3 = should round cleanly to 1 using full-precision token
        var s = BasicCalcState()
        s = engine.inputDigit(s, '1', 6)
        s = engine.inputOperator(s, BasicOperator.DIVIDE, 6)
        s = engine.inputDigit(s, '3', 6)
        val (third, _) = engine.evaluateEquals(s, 6)
        assertEquals("0.333333", third.resultDisplay)

        val chained = engine.inputOperator(third, BasicOperator.MULTIPLY, 6)
        val chained3 = engine.inputDigit(chained, '3', 6)
        val (one, _) = engine.evaluateEquals(chained3, 6)
        assertEquals("1", one.resultDisplay)

        // -5 + (-5): index 0 shouldn't get parens, duplicate value at index 2 should
        var neg = BasicCalcState()
        neg = engine.inputDigit(neg, '5', 6)
        neg = engine.toggleSign(neg, 6)
        neg = engine.inputOperator(neg, BasicOperator.ADD, 6)
        neg = engine.inputDigit(neg, '5', 6)
        neg = engine.toggleSign(neg, 6)
        assertEquals("-5 + (-5)", neg.expressionDisplay)

        // Load Bangla formatted result from history cleanly
        val loaded = engine.loadFromHistory("১২ + ৩", "১৫.৫", 4)
        assertEquals("15.5", loaded.resultDisplay)
        assertTrue(loaded.isResultShown)
    }

    @Test
    fun `scientific engine evaluates bangla digits cleanly`() {
        val engine = ScientificExpressionEngine()
        val res = engine.evaluate("১২+৩*২", AngleUnit.DEG) as ScientificEvalResult.Success
        assertEquals(18.0, res.value, 1e-9)
    }

    // --- Age Calculator ---

    @Test
    fun `age calculator leap year milestone and future date edge cases`() {
        val engine = AgeCalculatorEngine()
        val leapBirth = LocalDate.of(2000, 2, 29)
        val asOf = LocalDate.of(2025, 3, 1)
        val valid = engine.calculate(leapBirth, asOf) as AgeEvaluation.Valid
        assertEquals(25, valid.result.years)
        assertEquals(DayOfWeek.TUESDAY, valid.result.birthDayOfWeek)
        assertEquals(LocalDate.of(2026, 2, 28), valid.result.nextBirthdayDate)
        assertEquals(leapBirth.plusDays(10_000L), valid.result.milestone10kDate)

        val futureErr = engine.calculate(LocalDate.of(2030, 1, 1), LocalDate.of(2025, 1, 1))
        assertTrue(futureErr is AgeEvaluation.FutureBirthDateError)
    }

    // --- Mon Calculator ---

    @Test
    fun `mon conversion 40kg standard custom value pricing and breakdown`() {
        val engine = MonCalculatorEngine()
        assertEquals(BigDecimal("40"), MonConstants.KG_PER_MON)

        val res = engine.convert("40", MonConversionMode.KG_TO_MON, 6)
        assertNotNull(res)
        assertEquals("1", res!!.primaryFormatted)
        assertEquals(1L, res.breakdown.mon)
        assertEquals(0, res.breakdown.ser)
        assertEquals(BigDecimal.ZERO, res.breakdown.chhatak)

        val backDefault = engine.convert("2.5", MonConversionMode.MON_TO_KG, 4)
        assertNotNull(backDefault)
        assertEquals("100", backDefault!!.primaryFormatted)

        // Custom traditional Mon = 37.3242 kg
        val backCustom = engine.convert(
            rawInput = "2.5",
            mode = MonConversionMode.MON_TO_KG,
            precision = 4,
            kgPerMonRaw = "37.3242"
        )
        assertNotNull(backCustom)
        assertEquals("93.3105", backCustom!!.primaryFormatted)

        // Pricing: per kg and per Mon
        val pricedPerKg = engine.convert(
            rawInput = "40",
            mode = MonConversionMode.KG_TO_MON,
            precision = 2,
            kgPerMonRaw = "40",
            priceRaw = "30",
            priceUnit = MonPriceUnit.PER_KG
        )
        assertNotNull(pricedPerKg)
        assertEquals("1,200", pricedPerKg!!.totalPriceFormatted)
        assertEquals("1,200", pricedPerKg.pricePerMonFormatted)
        assertEquals("30", pricedPerKg.pricePerKgFormatted)

        val pricedPerMon = engine.convert(
            rawInput = "2",
            mode = MonConversionMode.MON_TO_KG,
            precision = 2,
            kgPerMonRaw = "40",
            priceRaw = "1200",
            priceUnit = MonPriceUnit.PER_MON
        )
        assertNotNull(pricedPerMon)
        assertEquals("2,400", pricedPerMon!!.totalPriceFormatted)
        assertEquals("30", pricedPerMon.pricePerKgFormatted)
    }

    // --- Time Calculator ---

    @Test
    fun `time hms add subtract difference and unit conversion`() {
        val engine = TimeCalculatorEngine()
        val sum = engine.addOrSubtractHms(HmsDuration(2, 45, 30), HmsDuration(1, 30, 45), isAdd = true)
        assertEquals(4L, sum.hours)
        assertEquals(16L, sum.minutes)
        assertEquals(15L, sum.seconds)

        val diff = engine.differenceBetween(
            LocalDateTime.of(2025, 5, 1, 10, 0, 0),
            LocalDateTime.of(2025, 5, 2, 13, 25, 10)
        )
        assertEquals(1L, diff.days)
        assertEquals(3L, diff.hours)
        assertEquals(25L, diff.minutes)
        assertEquals(10L, diff.seconds)

        val conv = engine.convertUnit("7200", TimeUnitOption.SECONDS, TimeUnitOption.HOURS, 4)
        assertEquals("2", conv)
    }

    // --- Binary / Programmer Calculator ---

    @Test
    fun `binary base conversions signed twos complement and bitwise ops`() {
        val engine = BinaryCalculatorEngine()
        val parsed = engine.parseInput("FF", NumberBase.HEX, WordSize.BIT_8, signed = true)
            as BinaryEvalResult.Success
        assertEquals("-1", parsed.representations.dec)
        assertEquals("1111 1111", parsed.representations.bin)
        assertEquals("377", parsed.representations.oct)

        val overflow = engine.parseInput("100", NumberBase.HEX, WordSize.BIT_8, signed = true)
        assertTrue(overflow is BinaryEvalResult.Failure)
        assertEquals(BinaryError.OVERFLOW, (overflow as BinaryEvalResult.Failure).error)

        val xor = engine.evaluateBinaryOp(
            BigInteger.valueOf(0b1010),
            BigInteger.valueOf(0b1100),
            BinaryOperation.XOR,
            WordSize.BIT_8,
            signed = false
        ) as BinaryEvalResult.Success
        assertEquals("6", xor.representations.dec)
    }

    // --- Currency & DigitFormatter ---

    @Test
    fun `currency precision and bangla digits formatting`() {
        val engine = CurrencyCalculatorEngine()
        val res = engine.convert("1", "USD", "BDT", CurrencyCatalog.baselineUsdRates)
        assertNotNull(res)
        assertEquals("119.50", res!!.formattedConverted)

        assertEquals("১২৩.৪৫", DigitFormatter.toBanglaDigits("123.45"))
        assertEquals("123.45", DigitFormatter.fromBanglaDigits("১২৩.৪৫"))
    }

    // --- Unit Converter Engine ---

    @Test
    fun `unit converter length temperature bangla land and mass`() {
        val engine = UnitConverterEngine()
        val meter = engine.findUnit("m")!!
        val km = engine.findUnit("km")!!
        assertEquals("2.5", engine.convert("2500", meter, km, 6))

        // Traditional Bengali land: 1 Bigha = 20 Katha
        val bigha = engine.findUnit("bigha")!!
        val katha = engine.findUnit("katha")!!
        assertEquals("20", engine.convert("1", bigha, katha, 4))

        // Traditional mass: 1 Mon = 40 Ser
        val mon = engine.findUnit("mon")!!
        val ser = engine.findUnit("ser")!!
        assertEquals("40", engine.convert("1", mon, ser, 4))

        // Negative temperature: -40 C == -40 F
        val c = engine.findUnit("c")!!
        val f = engine.findUnit("f")!!
        assertEquals("-40", engine.convert("-40", c, f, 4))

        val lengthItems = engine.convertAll("1", meter, 4)
        assertEquals(engine.unitsFor(UnitCategory.LENGTH).size - 1, lengthItems.size)
    }

    // --- Finance Engine ---

    @Test
    fun `finance discount tip split and loan emi accuracy`() {
        val engine = FinanceCalculatorEngine()
        val disc = engine.calculateDiscount("1000", "20", "10", 2)
        assertEquals("200", disc.discountSaved)
        assertEquals("80", disc.taxAmount)
        assertEquals("880", disc.finalPrice)

        val tip = engine.calculateTipSplit("1000", "15", 4, 2)
        assertEquals("150", tip.totalTip)
        assertEquals("1,150", tip.grandTotal)
        assertEquals("287.5", tip.perPerson)

        val zeroRateEmi = engine.calculateLoanEmi("12000", "0", 12, 2)
        assertEquals("1,000", zeroRateEmi.monthlyEmi)
        assertEquals("0", zeroRateEmi.totalInterest)
        assertEquals(1f, zeroRateEmi.principalRatio, 1e-4f)

        val emi = engine.calculateLoanEmi("100000", "12", 12, 2)
        assertEquals("8,884.88", emi.monthlyEmi)
        assertTrue(emi.principalRatio in 0.8f..0.98f)

        val compound = engine.calculateCompoundInterest("10000", "10", 2, CompoundFrequency.YEARLY, 2)
        assertEquals("12,100", compound.maturityAmount)
        assertEquals("2,100", compound.totalInterest)
        assertEquals("10,000", compound.totalPrincipal)
    }

    // --- BMI Engine ---

    @Test
    fun `bmi calculation categories ideal weight bmr and imperial units`() {
        val engine = BmiCalculatorEngine()
        val normal = engine.calculate("70", BmiWeightUnit.KG, "175", "5", "9", BmiHeightUnit.CM)
        assertNotNull(normal)
        assertEquals("22.9", normal!!.bmiFormatted)
        assertEquals("67.4", normal.idealWeightFormatted)
        assertEquals(BmiCategory.NORMAL, normal.category)
        assertTrue(normal.isHealthy)

        val bmrMale = engine.calculateBmr(normal.weightKg, normal.heightCm, "25", BmiSex.MALE)
        assertNotNull(bmrMale)
        assertEquals(1674, bmrMale!!.bmrCalories)
        assertNull(engine.calculateBmr(normal.weightKg, normal.heightCm, "", BmiSex.FEMALE))

        val under = engine.calculate("45", BmiWeightUnit.KG, "170", "5", "7", BmiHeightUnit.CM)
        assertEquals(BmiCategory.UNDERWEIGHT, under!!.category)
        assertTrue(under.deltaKg > 0.0)

        val over = engine.calculate("82", BmiWeightUnit.KG, "170", "5", "7", BmiHeightUnit.CM)
        assertEquals(BmiCategory.OVERWEIGHT, over!!.category)
        assertTrue(over.deltaKg < 0.0)

        val obese = engine.calculate("220", BmiWeightUnit.LB, "170", "5", "8", BmiHeightUnit.FT_IN)
        assertNotNull(obese)
        assertEquals(BmiCategory.OBESE, obese!!.category)
    }

    // --- Percentage Engine ---

    @Test
    fun `percentage calculator all modes and divide by zero`() {
        val engine = PercentageCalculatorEngine()

        val pctOf = engine.evaluate(PercentageMode.PERCENT_OF, "15", "200", 2) as PercentageEvaluation.Valid
        assertEquals("30", pctOf.result.primaryFormatted)
        assertEquals("230", pctOf.result.addedFormatted)
        assertEquals("170", pctOf.result.subtractedFormatted)

        val whatPct = engine.evaluate(PercentageMode.WHAT_PERCENT, "50", "200", 2) as PercentageEvaluation.Valid
        assertEquals("25", whatPct.result.primaryFormatted)

        val change = engine.evaluate(PercentageMode.PERCENT_CHANGE, "100", "125", 2) as PercentageEvaluation.Valid
        assertEquals("+25", change.result.primaryFormatted)

        val whole = engine.evaluate(PercentageMode.FIND_WHOLE, "30", "15", 2) as PercentageEvaluation.Valid
        assertEquals("200", whole.result.primaryFormatted)

        assertTrue(engine.evaluate(PercentageMode.WHAT_PERCENT, "50", "0", 2) is PercentageEvaluation.DivideByZeroError)
        assertTrue(engine.evaluate(PercentageMode.PERCENT_CHANGE, "0", "50", 2) is PercentageEvaluation.DivideByZeroError)
        assertTrue(engine.evaluate(PercentageMode.FIND_WHOLE, "50", "0", 2) is PercentageEvaluation.DivideByZeroError)
    }

    // --- GPA Engine ---

    @Test
    fun `gpa calculator 4_0 scale 5_0 scale and cumulative cgpa`() {
        val engine = GpaCalculatorEngine()
        assertNull(engine.calculate(listOf(GpaCourseInput(1)), GpaScale.SCALE_4))

        val univ = engine.calculate(
            courses = listOf(
                GpaCourseInput(1, "CSE101", "3", "4.0"),
                GpaCourseInput(2, "MAT101", "3", "3.5")
            ),
            scale = GpaScale.SCALE_4,
            includeCumulative = true,
            rawPrevCgpa = "3.60",
            rawPrevCredits = "6"
        )
        assertNotNull(univ)
        assertEquals("3.75", univ!!.termGpaFormatted)
        assertEquals("3.68", univ.cumulativeCgpaFormatted)

        val board = engine.calculate(
            courses = listOf(
                GpaCourseInput(1, "Bangla", "1", "5.0"),
                GpaCourseInput(2, "English", "1", "4.0")
            ),
            scale = GpaScale.SCALE_5
        )
        assertNotNull(board)
        assertEquals("4.50", board!!.termGpaFormatted)
    }

    // --- Lightweight Icon Vector Integrity ---

    @Test
    fun `all custom CalivIcons build cleanly without SVG path errors`() {
        val icons = listOf(
            CalivIcons.Backspace,
            CalivIcons.BookmarkAdd,
            CalivIcons.ContentCopy,
            CalivIcons.CloudOff,
            CalivIcons.SwapVert,
            CalivIcons.SwapHoriz,
            CalivIcons.StarOutline,
            CalivIcons.Remove,
            CalivIcons.DeleteForever,
            CalivIcons.DeleteSweep,
            CalivIcons.History,
            CalivIcons.Calculate,
            CalivIcons.Functions,
            CalivIcons.Cake,
            CalivIcons.Balance,
            CalivIcons.Schedule,
            CalivIcons.CurrencyExchange,
            CalivIcons.Code,
            CalivIcons.Event,
            CalivIcons.CalendarToday,
            CalivIcons.Straighten,
            CalivIcons.Percent,
            CalivIcons.Today,
            CalivIcons.MonitorWeight,
            CalivIcons.Tune,
            CalivIcons.School,
            CalivIcons.Clear,
            CalivIcons.Edit,
            CalivIcons.ChevronLeft,
            CalivIcons.ChevronRight,
            CalivIcons.AccountBalance,
            CalivIcons.DateRange,
            CalivIcons.Speed,
            CalivIcons.LocalGasStation,
            CalivIcons.Bolt,
            CalivIcons.Landscape,
            CalivIcons.Diamond,
            CalivIcons.Equalizer,
            CalivIcons.PieChart,
            CalivIcons.CompareArrows,
            CalivIcons.Storage,
            CalivIcons.ExpandMore,
            CalivIcons.ExpandLess,
            CalivIcons.Shapes,
            CalivIcons.TextFields,
            CalivIcons.Check,
            CalivIcons.Palette,
            CalivIcons.LightMode,
            CalivIcons.DarkMode,
            CalivIcons.CrescentStar,
            CalivIcons.Explore,
            CalivIcons.AccountBalanceWallet,
            CalivIcons.AccountTree,
            CalivIcons.TouchApp
        )
        assertEquals(54, icons.size)
        icons.forEach { assertNotNull(it) }
    }
}
