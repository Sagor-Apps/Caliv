package com.example

import android.content.Context
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CalivUiFlowRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `app name matches Caliv`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Caliv", context.getString(R.string.app_name))
    }

    @Test
    fun `basic calculator flow computes exact sum`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("key_0").performClick()
        composeRule.onNodeWithTag("key_dot").performClick()
        composeRule.onNodeWithTag("key_1").performClick()
        composeRule.onNodeWithTag("key_add").performClick()
        composeRule.onNodeWithTag("key_0").performClick()
        composeRule.onNodeWithTag("key_dot").performClick()
        composeRule.onNodeWithTag("key_2").performClick()
        composeRule.onNodeWithTag("key_equals").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("basic_result_text").assertTextContains("0.3")
    }

    @Test
    fun `drawer navigation switches to Mon and Settings`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawer_menu_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawer_mon").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mon_input_text").assertExists()

        composeRule.onNodeWithTag("drawer_menu_button").performClick()
        composeRule.waitForIdle()
        // Settings & History sit side-by-side at the bottom of the drawer
        composeRule.onNodeWithTag("drawer_footer_row").assertExists()
        val historyRect = composeRule.onNodeWithTag("drawer_history").fetchSemanticsNode().boundsInRoot
        val settingsRect = composeRule.onNodeWithTag("drawer_settings").fetchSemanticsNode().boundsInRoot
        assertEquals(historyRect.top, settingsRect.top, 2f)
        org.junit.Assert.assertTrue(historyRect.right <= settingsRect.left)
        composeRule.onNodeWithTag("drawer_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("setting_accent_BLUE").performScrollTo().performClick()
        composeRule.onNodeWithTag("setting_theme_DARK").performScrollTo().performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun `basic memory add recall clear flow works`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("key_2").performClick()
        composeRule.onNodeWithTag("key_5").performClick()
        composeRule.onNodeWithTag("key_m_plus").performClick()
        composeRule.onNodeWithTag("key_ac").performClick()
        composeRule.onNodeWithTag("key_mr").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("basic_result_text").assertTextContains("25")
        composeRule.onNodeWithTag("key_mc").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun `geometry and number words screens render and compute`() {
        composeRule.waitForIdle()

        // Geometry
        composeRule.onNodeWithTag("drawer_menu_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawer_geometry").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("geom_input_a").performTextInput("3")
        composeRule.onNodeWithTag("geom_input_b").performTextInput("4")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("geom_result").assertTextContains("12")

        // Number Words
        composeRule.onNodeWithTag("drawer_menu_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawer_number_words").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nw_input").performTextInput("150000")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nw_english_result").assertTextContains("Lakh", substring = true)

        // Bengali Calendar
        composeRule.onNodeWithTag("drawer_menu_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawer_bengali_calendar").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bn_result_card").assertExists()
    }

    @Test
    fun `only basic retains calculation and mon keyboard input computes without keypad`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("key_4").performClick()
        composeRule.onNodeWithTag("key_add").performClick()
        composeRule.onNodeWithTag("key_5").performClick()
        composeRule.onNodeWithTag("key_equals").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("basic_result_text").assertTextContains("9")

        composeRule.onNodeWithTag("drawer_menu_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawer_mon").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mon_input_text").assertExists()
        composeRule.onNodeWithTag("mon_result_text").assertTextContains("--")

        composeRule.onNodeWithTag("mon_input_text").performTextInput("80")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mon_result_text").assertTextContains("2")

        composeRule.onNodeWithTag("drawer_menu_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawer_basic").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("basic_result_text").assertTextContains("9")
    }

    @Test
    fun `percentage gpa age difference picker and finance tabs work end to end`() {
        composeRule.waitForIdle()

        // Percentage (+ % Diff chip)
        composeRule.onNodeWithTag("drawer_menu_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawer_percentage").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pct_input_a").performTextInput("15")
        composeRule.onNodeWithTag("pct_input_b").performTextInput("200")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pct_result_text").assertTextContains("30")
        composeRule.onNodeWithTag("pct_mode_PERCENT_DIFF").performScrollTo().performClick()
        composeRule.waitForIdle()

        // GPA
        composeRule.onNodeWithTag("drawer_menu_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawer_gpa").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gpa_scale_5").assertExists()
        composeRule.onNodeWithTag("gpa_result_text").assertExists()

        // Finance Interest & VAT/Tax
        composeRule.onNodeWithTag("drawer_menu_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawer_finance").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("fin_tab_compound").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("fin_compound_principal_input").performTextInput("10000")
        composeRule.onNodeWithTag("fin_compound_rate_input").performTextInput("10")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("fin_compound_result").assertExists()

        // Custom Neumorphic Date Picker & Age Difference tab
        composeRule.onNodeWithTag("drawer_menu_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawer_age").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("age_dob_picker").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("caliv_date_picker_dialog").assertExists()
        composeRule.onNodeWithTag("date_picker_confirm").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("age_tab_diff").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("age_person1_picker").assertExists()
    }

    @Test
    fun `new math utilities and bangladesh calculators render and compute`() {
        composeRule.waitForIdle()

        // Fraction
        composeRule.onNodeWithTag("drawer_menu_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawer_fraction").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("frac_left_num").performTextInput("1")
        composeRule.onNodeWithTag("frac_left_den").performTextInput("2")
        composeRule.onNodeWithTag("frac_right_num").performTextInput("1")
        composeRule.onNodeWithTag("frac_right_den").performTextInput("4")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("frac_result").assertTextContains("3/4")

        // Ratio
        composeRule.onNodeWithTag("drawer_menu_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawer_ratio").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ratio_term_0").performTextInput("12")
        composeRule.onNodeWithTag("ratio_term_1").performTextInput("18")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ratio_result").assertTextContains("2 : 3")

        // Average
        composeRule.onNodeWithTag("drawer_menu_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawer_average").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("avg_list_input").performTextInput("10, 20, 30")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("avg_result").assertTextContains("20")

        // Land
        composeRule.onNodeWithTag("drawer_menu_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawer_land").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("land_area_input").performTextInput("1")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("land_result").assertExists()

        // Gold
        composeRule.onNodeWithTag("drawer_menu_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawer_gold").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gold_bhori_input").performTextInput("2")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gold_result").assertExists()

        // Bengali Calendar
        composeRule.onNodeWithTag("drawer_menu_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawer_bengali_calendar").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bn_result_card").assertExists()
    }

    @Test
    fun `islamic calculators zakat inheritance hijri prayer and tasbih render and work`() {
        composeRule.waitForIdle()

        // Zakat
        composeRule.onNodeWithTag("drawer_menu_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawer_zakat").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("zakat_cash_input").performTextInput("100000")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("zakat_wealth_result").assertTextContains("2,500")

        // Inheritance
        composeRule.onNodeWithTag("drawer_menu_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawer_inheritance").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("faraid_gross_input").performTextInput("100000")
        composeRule.onNodeWithTag("faraid_spouse_HUSBAND").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("faraid_result").assertTextContains("100,000")

        // Hijri Calendar
        composeRule.onNodeWithTag("drawer_menu_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawer_hijri").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hijri_result_card").assertExists()

        // Prayer & Qibla
        composeRule.onNodeWithTag("drawer_menu_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawer_prayer").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("qibla_compass_card").assertExists()

        // Tasbih Counter
        composeRule.onNodeWithTag("drawer_menu_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawer_tasbih").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tasbih_tap_orb").performScrollTo().performClick()
        composeRule.onNodeWithTag("tasbih_tap_orb").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tasbih_count_text", useUnmergedTree = true).assertTextContains("2")
    }
}
