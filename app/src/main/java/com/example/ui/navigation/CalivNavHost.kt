package com.example.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.domain.model.CalculatorType
import com.example.feature.age.AgeCalculatorScreen
import com.example.feature.average.AverageCalculatorScreen
import com.example.feature.basic.BasicCalculatorScreen
import com.example.feature.bengalicalendar.BengaliCalendarScreen
import com.example.feature.binary.BinaryCalculatorScreen
import com.example.feature.bmi.BmiCalculatorScreen
import com.example.feature.currency.CurrencyCalculatorScreen
import com.example.feature.date.DateCalculatorScreen
import com.example.feature.electricity.ElectricityCalculatorScreen
import com.example.feature.finance.FinanceCalculatorScreen
import com.example.feature.fraction.FractionCalculatorScreen
import com.example.feature.fuel.FuelCalculatorScreen
import com.example.feature.geometry.GeometryCalculatorScreen
import com.example.feature.gold.GoldCalculatorScreen
import com.example.feature.gpa.GpaCalculatorScreen
import com.example.feature.hijri.HijriCalendarScreen
import com.example.feature.history.HistoryScreen
import com.example.feature.inheritance.InheritanceCalculatorScreen
import com.example.feature.land.LandCalculatorScreen
import com.example.feature.mon.MonCalculatorScreen
import com.example.feature.numberwords.NumberWordsScreen
import com.example.feature.percentage.PercentageCalculatorScreen
import com.example.feature.prayer.PrayerQiblaScreen
import com.example.feature.ratio.RatioCalculatorScreen
import com.example.feature.scientific.ScientificCalculatorScreen
import com.example.feature.settings.SettingsScreen
import com.example.feature.speed.SpeedCalculatorScreen
import com.example.feature.tasbih.TasbihScreen
import com.example.feature.time.TimeCalculatorScreen
import com.example.feature.unit.UnitConverterScreen
import com.example.feature.zakat.ZakatCalculatorScreen
import com.example.ui.theme.LocalNeuColors
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

sealed interface CalivRoute {
    @Serializable data object Basic : CalivRoute
    @Serializable data object Scientific : CalivRoute
    @Serializable data object Age : CalivRoute
    @Serializable data object Date : CalivRoute
    @Serializable data object Mon : CalivRoute
    @Serializable data object Time : CalivRoute
    @Serializable data object Currency : CalivRoute
    @Serializable data object Binary : CalivRoute
    @Serializable data object Unit : CalivRoute
    @Serializable data object DataStorage : CalivRoute
    @Serializable data object Finance : CalivRoute
    @Serializable data object Percentage : CalivRoute
    @Serializable data object Fraction : CalivRoute
    @Serializable data object Ratio : CalivRoute
    @Serializable data object Average : CalivRoute
    @Serializable data object Speed : CalivRoute
    @Serializable data object Geometry : CalivRoute
    @Serializable data object Fuel : CalivRoute
    @Serializable data object Electricity : CalivRoute
    @Serializable data object Land : CalivRoute
    @Serializable data object Gold : CalivRoute
    @Serializable data object BengaliCalendar : CalivRoute
    @Serializable data object NumberWords : CalivRoute
    @Serializable data object Gpa : CalivRoute
    @Serializable data object Bmi : CalivRoute
    @Serializable data object Zakat : CalivRoute
    @Serializable data object Inheritance : CalivRoute
    @Serializable data object HijriCalendar : CalivRoute
    @Serializable data object PrayerQibla : CalivRoute
    @Serializable data object Tasbih : CalivRoute
    @Serializable data object History : CalivRoute
    @Serializable data object Settings : CalivRoute
}

@Composable
fun CalivRootApp() {
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val neu = LocalNeuColors.current

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination

    val navigateTo: (CalivRoute) -> Unit = { route ->
        scope.launch { drawerState.close() }
        if (route == CalivRoute.Basic) {
            navController.popBackStack<CalivRoute.Basic>(inclusive = false)
        } else {
            navController.navigate(route) {
                popUpTo<CalivRoute.Basic> {
                    saveState = false
                }
                launchSingleTop = true
                restoreState = false
            }
        }
    }

    val openDrawer: () -> Unit = {
        scope.launch { drawerState.open() }
    }

    val showMessage: (String) -> Unit = { msg ->
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        scrimColor = neu.darkShadow.copy(alpha = 0.48f),
        drawerContent = {
            CalivDrawerContent(
                currentDest = currentDest,
                onNavigate = navigateTo
            )
        }
    ) {
        Scaffold(
            containerColor = neu.base,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(neu.base)
                    .padding(innerPadding)
            ) {
                NavHost(
                    navController = navController,
                    startDestination = CalivRoute.Basic,
                    enterTransition = {
                        fadeIn(tween(220)) + slideIntoContainer(
                            AnimatedContentTransitionScope.SlideDirection.Start,
                            tween(220),
                            initialOffset = { it / 12 }
                        )
                    },
                    exitTransition = { fadeOut(tween(180)) },
                    popEnterTransition = { fadeIn(tween(200)) },
                    popExitTransition = {
                        fadeOut(tween(180)) + slideOutOfContainer(
                            AnimatedContentTransitionScope.SlideDirection.End,
                            tween(200),
                            targetOffset = { it / 12 }
                        )
                    }
                ) {
                    composable<CalivRoute.Basic> {
                        BasicCalculatorScreen(openDrawer, showMessage)
                    }
                    composable<CalivRoute.Scientific> {
                        ScientificCalculatorScreen(openDrawer, showMessage)
                    }
                    composable<CalivRoute.Age> {
                        AgeCalculatorScreen(openDrawer, showMessage)
                    }
                    composable<CalivRoute.Date> {
                        DateCalculatorScreen(openDrawer, showMessage)
                    }
                    composable<CalivRoute.Mon> {
                        MonCalculatorScreen(openDrawer, showMessage)
                    }
                    composable<CalivRoute.Time> {
                        TimeCalculatorScreen(openDrawer, showMessage)
                    }
                    composable<CalivRoute.Currency> {
                        CurrencyCalculatorScreen(openDrawer, showMessage)
                    }
                    composable<CalivRoute.Binary> {
                        BinaryCalculatorScreen(openDrawer, showMessage)
                    }
                    composable<CalivRoute.Unit> {
                        UnitConverterScreen(openDrawer, showMessage)
                    }
                    composable<CalivRoute.DataStorage> {
                        UnitConverterScreen(
                            onOpenDrawer = openDrawer,
                            onShowMessage = showMessage,
                            initialCategory = "DATA"
                        )
                    }
                    composable<CalivRoute.Finance> {
                        FinanceCalculatorScreen(openDrawer, showMessage)
                    }
                    composable<CalivRoute.Percentage> {
                        PercentageCalculatorScreen(openDrawer, showMessage)
                    }
                    composable<CalivRoute.Fraction> {
                        FractionCalculatorScreen(openDrawer, showMessage)
                    }
                    composable<CalivRoute.Ratio> {
                        RatioCalculatorScreen(openDrawer, showMessage)
                    }
                    composable<CalivRoute.Average> {
                        AverageCalculatorScreen(openDrawer, showMessage)
                    }
                    composable<CalivRoute.Speed> {
                        SpeedCalculatorScreen(openDrawer, showMessage)
                    }
                    composable<CalivRoute.Geometry> {
                        GeometryCalculatorScreen(openDrawer, showMessage)
                    }
                    composable<CalivRoute.Fuel> {
                        FuelCalculatorScreen(openDrawer, showMessage)
                    }
                    composable<CalivRoute.Electricity> {
                        ElectricityCalculatorScreen(openDrawer, showMessage)
                    }
                    composable<CalivRoute.Land> {
                        LandCalculatorScreen(openDrawer, showMessage)
                    }
                    composable<CalivRoute.Gold> {
                        GoldCalculatorScreen(openDrawer, showMessage)
                    }
                    composable<CalivRoute.BengaliCalendar> {
                        BengaliCalendarScreen(openDrawer, showMessage)
                    }
                    composable<CalivRoute.NumberWords> {
                        NumberWordsScreen(openDrawer, showMessage)
                    }
                    composable<CalivRoute.Gpa> {
                        GpaCalculatorScreen(openDrawer, showMessage)
                    }
                    composable<CalivRoute.Bmi> {
                        BmiCalculatorScreen(openDrawer, showMessage)
                    }
                    composable<CalivRoute.Zakat> {
                        ZakatCalculatorScreen(openDrawer, showMessage)
                    }
                    composable<CalivRoute.Inheritance> {
                        InheritanceCalculatorScreen(openDrawer, showMessage)
                    }
                    composable<CalivRoute.HijriCalendar> {
                        HijriCalendarScreen(openDrawer, showMessage)
                    }
                    composable<CalivRoute.PrayerQibla> {
                        PrayerQiblaScreen(openDrawer, showMessage)
                    }
                    composable<CalivRoute.Tasbih> {
                        TasbihScreen(openDrawer, showMessage)
                    }
                    composable<CalivRoute.History> {
                        HistoryScreen(
                            onOpenDrawer = openDrawer,
                            onReuseCalculator = { type ->
                                val target = when (type) {
                                    CalculatorType.BASIC -> CalivRoute.Basic
                                    CalculatorType.SCIENTIFIC -> CalivRoute.Scientific
                                    CalculatorType.AGE -> CalivRoute.Age
                                    CalculatorType.DATE -> CalivRoute.Date
                                    CalculatorType.MON -> CalivRoute.Mon
                                    CalculatorType.TIME -> CalivRoute.Time
                                    CalculatorType.CURRENCY -> CalivRoute.Currency
                                    CalculatorType.BINARY -> CalivRoute.Binary
                                    CalculatorType.UNIT -> CalivRoute.Unit
                                    CalculatorType.FINANCE -> CalivRoute.Finance
                                    CalculatorType.PERCENTAGE -> CalivRoute.Percentage
                                    CalculatorType.FRACTION -> CalivRoute.Fraction
                                    CalculatorType.RATIO -> CalivRoute.Ratio
                                    CalculatorType.AVERAGE -> CalivRoute.Average
                                    CalculatorType.SPEED -> CalivRoute.Speed
                                    CalculatorType.GEOMETRY -> CalivRoute.Geometry
                                    CalculatorType.FUEL -> CalivRoute.Fuel
                                    CalculatorType.ELECTRICITY -> CalivRoute.Electricity
                                    CalculatorType.LAND -> CalivRoute.Land
                                    CalculatorType.GOLD -> CalivRoute.Gold
                                    CalculatorType.BENGALI_CALENDAR -> CalivRoute.BengaliCalendar
                                    CalculatorType.NUMBER_WORDS -> CalivRoute.NumberWords
                                    CalculatorType.GPA -> CalivRoute.Gpa
                                    CalculatorType.BMI -> CalivRoute.Bmi
                                    CalculatorType.ZAKAT -> CalivRoute.Zakat
                                    CalculatorType.INHERITANCE -> CalivRoute.Inheritance
                                    CalculatorType.HIJRI_CALENDAR -> CalivRoute.HijriCalendar
                                    CalculatorType.PRAYER_QIBLA -> CalivRoute.PrayerQibla
                                    CalculatorType.TASBIH -> CalivRoute.Tasbih
                                }
                                navigateTo(target)
                            },
                            onShowMessage = showMessage
                        )
                    }
                    composable<CalivRoute.Settings> {
                        SettingsScreen(openDrawer, showMessage)
                    }
                }
            }
        }
    }
}
