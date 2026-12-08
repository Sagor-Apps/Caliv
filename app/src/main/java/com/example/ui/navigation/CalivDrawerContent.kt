package com.example.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import com.example.R
import com.example.ui.icons.CalivIcons
import com.example.ui.localization.AppStrings
import com.example.ui.localization.LocalAppStrings
import com.example.ui.neumorphic.NeuButton
import com.example.ui.neumorphic.NeuDrawerItem
import com.example.ui.neumorphic.NeuInsetField
import com.example.ui.neumorphic.neuRaised
import com.example.ui.theme.LocalNeuColors

private enum class DrawerCategoryId {
    CORE, FINANCE, DATE_TIME, MATH, UTILITIES, BANGLADESH, ISLAMIC
}

private data class DrawerNavItemSpec(
    val label: String,
    val icon: ImageVector,
    val route: CalivRoute,
    val selected: Boolean,
    val testTag: String,
    val keywords: String
)

private data class DrawerCategoryGroup(
    val id: DrawerCategoryId,
    val title: String,
    val items: List<DrawerNavItemSpec>
)

@Composable
internal fun CalivDrawerContent(
    currentDest: NavDestination?,
    onNavigate: (CalivRoute) -> Unit
) {
    val strings = LocalAppStrings.current
    val navStrings = strings.suite.nav
    val neu = LocalNeuColors.current

    var searchQuery by remember { mutableStateOf("") }
    var expandedCategories by remember { mutableStateOf(DrawerCategoryId.entries.toSet()) }

    val groups = buildDrawerGroups(strings, currentDest)
    val trimmedQuery = searchQuery.trim().lowercase()
    val filteredGroups = if (trimmedQuery.isEmpty()) {
        groups
    } else {
        groups.mapNotNull { group ->
            val matched = group.items.filter { item ->
                item.label.lowercase().contains(trimmedQuery) ||
                    item.keywords.contains(trimmedQuery) ||
                    group.title.lowercase().contains(trimmedQuery)
            }
            if (matched.isEmpty()) null else group.copy(items = matched)
        }
    }

    ModalDrawerSheet(
        drawerContainerColor = neu.base,
        drawerContentColor = neu.textPrimary,
        drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp),
        modifier = Modifier.width(304.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Pinned Brand Header (no subtitle below app name) + Search
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp, start = 4.dp, top = 2.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .neuRaised(cornerRadius = 15.dp, elevation = 5.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.caliv_app_icon),
                            contentDescription = strings.appName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(15.dp))
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = strings.appName,
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = neu.textPrimary
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(neu.accent.copy(alpha = 0.14f))
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "v1.0.2",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = neu.accent
                    )
                }
            }

            NeuInsetField(
                cornerRadius = 16.dp,
                depth = 4.dp,
                contentPadding = 10.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = navStrings.drawerSearchHint,
                        tint = neu.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = navStrings.drawerSearchHint,
                                style = MaterialTheme.typography.bodyMedium,
                                color = neu.textSecondary
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            cursorBrush = SolidColor(neu.accent),
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = neu.textPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("drawer_search_input")
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = CalivIcons.Clear,
                                contentDescription = navStrings.resetClear,
                                tint = neu.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Scrollable Calculator Categories
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (filteredGroups.isEmpty()) {
                    Text(
                        text = navStrings.noMatchingCalculators,
                        style = MaterialTheme.typography.bodyMedium,
                        color = neu.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp)
                    )
                } else {
                    filteredGroups.forEach { group ->
                        val isExpanded = trimmedQuery.isNotEmpty() || group.id in expandedCategories
                        DrawerCategoryHeader(
                            title = group.title,
                            expanded = isExpanded,
                            onToggle = {
                                if (trimmedQuery.isEmpty()) {
                                    expandedCategories = if (group.id in expandedCategories) {
                                        expandedCategories - group.id
                                    } else {
                                        expandedCategories + group.id
                                    }
                                }
                            }
                        )
                        AnimatedVisibility(
                            visible = isExpanded,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                group.items.forEach { item ->
                                    NeuDrawerItem(
                                        label = item.label,
                                        icon = item.icon,
                                        selected = item.selected,
                                        onClick = { onNavigate(item.route) },
                                        modifier = Modifier.testTag(item.testTag)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Sticky Bottom Footer: History & Settings side-by-side in one row
            HorizontalDivider(color = neu.divider)
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("drawer_footer_row"),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DrawerFooterActionButton(
                    label = strings.history,
                    icon = CalivIcons.History,
                    selected = currentDest?.hasRoute<CalivRoute.History>() == true,
                    onClick = { onNavigate(CalivRoute.History) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("drawer_history")
                )
                DrawerFooterActionButton(
                    label = strings.settings,
                    icon = Icons.Rounded.Settings,
                    selected = currentDest?.hasRoute<CalivRoute.Settings>() == true,
                    onClick = { onNavigate(CalivRoute.Settings) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("drawer_settings")
                )
            }
        }
    }
}

@Composable
private fun DrawerFooterActionButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    NeuButton(
        onClick = onClick,
        selected = selected,
        cornerRadius = 16.dp,
        elevation = 3.dp,
        contentDescription = label,
        modifier = modifier.height(48.dp)
    ) { color ->
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun buildDrawerGroups(
    strings: AppStrings,
    currentDest: NavDestination?
): List<DrawerCategoryGroup> {
    val navStrings = strings.suite.nav
    return listOf(
        DrawerCategoryGroup(
            id = DrawerCategoryId.CORE,
            title = navStrings.catCore,
            items = listOf(
                DrawerNavItemSpec(
                    label = strings.basic,
                    icon = CalivIcons.Calculate,
                    route = CalivRoute.Basic,
                    selected = currentDest?.hasRoute<CalivRoute.Basic>() == true,
                    testTag = "drawer_basic",
                    keywords = "basic arithmetic standard math"
                ),
                DrawerNavItemSpec(
                    label = strings.scientific,
                    icon = CalivIcons.Functions,
                    route = CalivRoute.Scientific,
                    selected = currentDest?.hasRoute<CalivRoute.Scientific>() == true,
                    testTag = "drawer_scientific",
                    keywords = "scientific sin cos tan log trig"
                )
            )
        ),
        DrawerCategoryGroup(
            id = DrawerCategoryId.FINANCE,
            title = navStrings.catFinance,
            items = listOf(
                DrawerNavItemSpec(
                    label = strings.finance,
                    icon = CalivIcons.AccountBalance,
                    route = CalivRoute.Finance,
                    selected = currentDest?.hasRoute<CalivRoute.Finance>() == true,
                    testTag = "drawer_finance",
                    keywords = "loan emi interest vat tax discount profit loss savings salary tip"
                ),
                DrawerNavItemSpec(
                    label = strings.currency,
                    icon = CalivIcons.CurrencyExchange,
                    route = CalivRoute.Currency,
                    selected = currentDest?.hasRoute<CalivRoute.Currency>() == true,
                    testTag = "drawer_currency",
                    keywords = "currency exchange usd bdt eur money fx"
                )
            )
        ),
        DrawerCategoryGroup(
            id = DrawerCategoryId.DATE_TIME,
            title = navStrings.catDateTime,
            items = listOf(
                DrawerNavItemSpec(
                    label = strings.age,
                    icon = CalivIcons.Cake,
                    route = CalivRoute.Age,
                    selected = currentDest?.hasRoute<CalivRoute.Age>() == true,
                    testTag = "drawer_age",
                    keywords = "age birthday difference dob"
                ),
                DrawerNavItemSpec(
                    label = navStrings.dateTitle,
                    icon = CalivIcons.DateRange,
                    route = CalivRoute.Date,
                    selected = currentDest?.hasRoute<CalivRoute.Date>() == true,
                    testTag = "drawer_date",
                    keywords = "date days months difference add subtract calendar"
                ),
                DrawerNavItemSpec(
                    label = strings.time,
                    icon = CalivIcons.Schedule,
                    route = CalivRoute.Time,
                    selected = currentDest?.hasRoute<CalivRoute.Time>() == true,
                    testTag = "drawer_time",
                    keywords = "time duration hours minutes seconds"
                )
            )
        ),
        DrawerCategoryGroup(
            id = DrawerCategoryId.MATH,
            title = navStrings.catMath,
            items = listOf(
                DrawerNavItemSpec(
                    label = strings.percentage,
                    icon = CalivIcons.Percent,
                    route = CalivRoute.Percentage,
                    selected = currentDest?.hasRoute<CalivRoute.Percentage>() == true,
                    testTag = "drawer_percentage",
                    keywords = "percentage percent increase decrease difference"
                ),
                DrawerNavItemSpec(
                    label = navStrings.fractionTitle,
                    icon = CalivIcons.PieChart,
                    route = CalivRoute.Fraction,
                    selected = currentDest?.hasRoute<CalivRoute.Fraction>() == true,
                    testTag = "drawer_fraction",
                    keywords = "fraction simplify numerator denominator mixed"
                ),
                DrawerNavItemSpec(
                    label = navStrings.ratioTitle,
                    icon = CalivIcons.CompareArrows,
                    route = CalivRoute.Ratio,
                    selected = currentDest?.hasRoute<CalivRoute.Ratio>() == true,
                    testTag = "drawer_ratio",
                    keywords = "ratio proportion split share"
                ),
                DrawerNavItemSpec(
                    label = navStrings.averageTitle,
                    icon = CalivIcons.Equalizer,
                    route = CalivRoute.Average,
                    selected = currentDest?.hasRoute<CalivRoute.Average>() == true,
                    testTag = "drawer_average",
                    keywords = "average mean median weighted statistics"
                ),
                DrawerNavItemSpec(
                    label = navStrings.speedTitle,
                    icon = CalivIcons.Speed,
                    route = CalivRoute.Speed,
                    selected = currentDest?.hasRoute<CalivRoute.Speed>() == true,
                    testTag = "drawer_speed",
                    keywords = "speed distance travel time velocity"
                ),
                DrawerNavItemSpec(
                    label = navStrings.geometryTitle,
                    icon = CalivIcons.Shapes,
                    route = CalivRoute.Geometry,
                    selected = currentDest?.hasRoute<CalivRoute.Geometry>() == true,
                    testTag = "drawer_geometry",
                    keywords = "geometry area perimeter volume surface rectangle circle triangle sphere cylinder cone"
                )
            )
        ),
        DrawerCategoryGroup(
            id = DrawerCategoryId.UTILITIES,
            title = navStrings.catUtilities,
            items = listOf(
                DrawerNavItemSpec(
                    label = strings.unit,
                    icon = CalivIcons.Straighten,
                    route = CalivRoute.Unit,
                    selected = currentDest?.hasRoute<CalivRoute.Unit>() == true,
                    testTag = "drawer_unit",
                    keywords = "unit converter length mass temperature volume area speed"
                ),
                DrawerNavItemSpec(
                    label = navStrings.dataStorageShortcut,
                    icon = CalivIcons.Storage,
                    route = CalivRoute.DataStorage,
                    selected = currentDest?.hasRoute<CalivRoute.DataStorage>() == true,
                    testTag = "drawer_data_storage",
                    keywords = "data storage bit byte kb mb gb tb pb"
                ),
                DrawerNavItemSpec(
                    label = strings.binary,
                    icon = CalivIcons.Code,
                    route = CalivRoute.Binary,
                    selected = currentDest?.hasRoute<CalivRoute.Binary>() == true,
                    testTag = "drawer_binary",
                    keywords = "binary octal decimal hex base programmer"
                ),
                DrawerNavItemSpec(
                    label = navStrings.fuelTitle,
                    icon = CalivIcons.LocalGasStation,
                    route = CalivRoute.Fuel,
                    selected = currentDest?.hasRoute<CalivRoute.Fuel>() == true,
                    testTag = "drawer_fuel",
                    keywords = "fuel mileage gas petrol cost trip"
                ),
                DrawerNavItemSpec(
                    label = navStrings.electricityTitle,
                    icon = CalivIcons.Bolt,
                    route = CalivRoute.Electricity,
                    selected = currentDest?.hasRoute<CalivRoute.Electricity>() == true,
                    testTag = "drawer_electricity",
                    keywords = "electricity power kwh watt bill meter"
                ),
                DrawerNavItemSpec(
                    label = strings.gpa,
                    icon = CalivIcons.School,
                    route = CalivRoute.Gpa,
                    selected = currentDest?.hasRoute<CalivRoute.Gpa>() == true,
                    testTag = "drawer_gpa",
                    keywords = "gpa cgpa grade ssc hsc university"
                ),
                DrawerNavItemSpec(
                    label = strings.bmi,
                    icon = CalivIcons.MonitorWeight,
                    route = CalivRoute.Bmi,
                    selected = currentDest?.hasRoute<CalivRoute.Bmi>() == true,
                    testTag = "drawer_bmi",
                    keywords = "bmi bmr body weight calories"
                )
            )
        ),
        DrawerCategoryGroup(
            id = DrawerCategoryId.BANGLADESH,
            title = navStrings.catBangladesh,
            items = listOf(
                DrawerNavItemSpec(
                    label = strings.mon,
                    icon = CalivIcons.Balance,
                    route = CalivRoute.Mon,
                    selected = currentDest?.hasRoute<CalivRoute.Mon>() == true,
                    testTag = "drawer_mon",
                    keywords = "mon kg ser chhatak weight bangladesh"
                ),
                DrawerNavItemSpec(
                    label = navStrings.landTitle,
                    icon = CalivIcons.Landscape,
                    route = CalivRoute.Land,
                    selected = currentDest?.hasRoute<CalivRoute.Land>() == true,
                    testTag = "drawer_land",
                    keywords = "land decimal shotok katha bigha acre sqft bangladesh"
                ),
                DrawerNavItemSpec(
                    label = navStrings.goldTitle,
                    icon = CalivIcons.Diamond,
                    route = CalivRoute.Gold,
                    selected = currentDest?.hasRoute<CalivRoute.Gold>() == true,
                    testTag = "drawer_gold",
                    keywords = "gold bhori ana roti point carat gram"
                ),
                DrawerNavItemSpec(
                    label = navStrings.bengaliCalendarTitle,
                    icon = CalivIcons.CalendarToday,
                    route = CalivRoute.BengaliCalendar,
                    selected = currentDest?.hasRoute<CalivRoute.BengaliCalendar>() == true,
                    testTag = "drawer_bengali_calendar",
                    keywords = "bengali bangla calendar date boishakh panjika"
                ),
                DrawerNavItemSpec(
                    label = navStrings.numberWordsTitle,
                    icon = CalivIcons.TextFields,
                    route = CalivRoute.NumberWords,
                    selected = currentDest?.hasRoute<CalivRoute.NumberWords>() == true,
                    testTag = "drawer_number_words",
                    keywords = "number words taka cheque lakh crore bangla spell"
                )
            )
        ),
        DrawerCategoryGroup(
            id = DrawerCategoryId.ISLAMIC,
            title = navStrings.catIslamic,
            items = listOf(
                DrawerNavItemSpec(
                    label = navStrings.zakatTitle,
                    icon = CalivIcons.AccountBalanceWallet,
                    route = CalivRoute.Zakat,
                    selected = currentDest?.hasRoute<CalivRoute.Zakat>() == true,
                    testTag = "drawer_zakat",
                    keywords = "zakat nisab fitrah fidyah ushr sadaqah islamic যাকাত ফিতরা উশর"
                ),
                DrawerNavItemSpec(
                    label = navStrings.inheritanceTitle,
                    icon = CalivIcons.AccountTree,
                    route = CalivRoute.Inheritance,
                    selected = currentDest?.hasRoute<CalivRoute.Inheritance>() == true,
                    testTag = "drawer_inheritance",
                    keywords = "inheritance faraid mirath heir son daughter spouse islamic ফারায়েজ উত্তরাধিকার"
                ),
                DrawerNavItemSpec(
                    label = navStrings.hijriCalendarTitle,
                    icon = CalivIcons.CrescentStar,
                    route = CalivRoute.HijriCalendar,
                    selected = currentDest?.hasRoute<CalivRoute.HijriCalendar>() == true,
                    testTag = "drawer_hijri",
                    keywords = "hijri islamic calendar ramadan eid ashura moon হিজরি ক্যালেন্ডার রমজান"
                ),
                DrawerNavItemSpec(
                    label = navStrings.prayerQiblaTitle,
                    icon = CalivIcons.Explore,
                    route = CalivRoute.PrayerQibla,
                    selected = currentDest?.hasRoute<CalivRoute.PrayerQibla>() == true,
                    testTag = "drawer_prayer",
                    keywords = "prayer salah namaz fajr maghrib qibla direction makkah নামাজ কিবলা"
                ),
                DrawerNavItemSpec(
                    label = navStrings.tasbihTitle,
                    icon = CalivIcons.TouchApp,
                    route = CalivRoute.Tasbih,
                    selected = currentDest?.hasRoute<CalivRoute.Tasbih>() == true,
                    testTag = "drawer_tasbih",
                    keywords = "tasbih dhikr subhanallah alhamdulillah allahu akbar counter তসবিহ জিকির"
                )
            )
        )
    )
}

@Composable
private fun DrawerCategoryHeader(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    val neu = LocalNeuColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onToggle)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = neu.accent
        )
        Icon(
            imageVector = if (expanded) CalivIcons.ExpandLess else CalivIcons.ExpandMore,
            contentDescription = title,
            tint = neu.textSecondary,
            modifier = Modifier.size(18.dp)
        )
    }
}
