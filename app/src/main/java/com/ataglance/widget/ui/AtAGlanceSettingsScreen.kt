package com.ataglance.widget.ui

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.FlashlightOn
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocationSearching
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.StepsRecord
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ataglance.widget.data.AppSettings
import com.ataglance.widget.data.BackgroundPalette
import com.ataglance.widget.data.BackgroundStyle
import com.ataglance.widget.data.CachedWeather
import com.ataglance.widget.data.CalendarRepository
import com.ataglance.widget.data.ConnectedDevicesRepository
import com.ataglance.widget.data.EventLeadTime
import com.ataglance.widget.data.Feature
import com.ataglance.widget.data.FitnessRepository
import com.ataglance.widget.data.FitnessSource
import com.ataglance.widget.data.FontChoice
import com.ataglance.widget.data.MAX_FONT_SIZE_PERCENT
import com.ataglance.widget.data.MAX_WIDGET_PADDING_DP
import com.ataglance.widget.data.MIN_FONT_SIZE_PERCENT
import com.ataglance.widget.data.MIN_WIDGET_PADDING_DP
import com.ataglance.widget.data.TemperatureUnit
import com.ataglance.widget.data.WeatherCodes
import com.ataglance.widget.data.WidgetMode
import com.ataglance.widget.data.WidgetTextFormat
import com.ataglance.widget.widget.AtAGlanceWidgetProvider
import com.ataglance.widget.widget.NotificationAccess
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AtAGlanceSettingsScreen(viewModel: SettingsViewModel) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val weather by viewModel.weather.collectAsStateWithLifecycle()
    val permissionVersion by viewModel.permissionVersion.collectAsStateWithLifecycle()
    val connections by viewModel.connections.collectAsStateWithLifecycle()
    var pendingConnect by remember { mutableStateOf<Feature?>(null) }
    var homeInput by remember { mutableStateOf(settings.homeLabel) }
    var workInput by remember { mutableStateOf(settings.workLabel) }
    LaunchedEffect(settings.homeLabel) { homeInput = settings.homeLabel }
    LaunchedEffect(settings.workLabel) { workInput = settings.workLabel }

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(3000L - (now % 3000L) + 50L)
        }
    }

    var opacityDraft by remember { mutableFloatStateOf(settings.backgroundOpacity.toFloat()) }
    LaunchedEffect(settings.backgroundOpacity) {
        opacityDraft = settings.backgroundOpacity.toFloat()
    }
    var fontSizeDraft by remember { mutableFloatStateOf(settings.fontSizePercent.toFloat()) }
    LaunchedEffect(settings.fontSizePercent) {
        fontSizeDraft = settings.fontSizePercent.toFloat()
    }
    var paddingDraft by remember { mutableFloatStateOf(settings.widgetPaddingDp.toFloat()) }
    LaunchedEffect(settings.widgetPaddingDp) {
        paddingDraft = settings.widgetPaddingDp.toFloat()
    }
    var cityInput by remember {
        mutableStateOf(if (settings.locationLabel == "Current location") "" else settings.locationLabel)
    }
    var showBedtimePicker by remember { mutableStateOf(false) }

    val hasCalendarPermission = remember(permissionVersion) { CalendarRepository.hasPermission(context) }

    fun toast(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    val calendarLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onPermissionChanged()
        toast(
            if (granted) "Calendar access granted"
            else "Calendar access is needed to show events"
        )
    }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onPermissionChanged()
        if (granted) {
            viewModel.useDeviceLocation { message -> toast(message) }
        } else {
            toast("Location permission denied. Enter a city instead.")
        }
    }

    val fitnessPermissions = remember { setOf(HealthPermission.getReadPermission(StepsRecord::class)) }
    val fitnessLauncher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        viewModel.onPermissionChanged()
        if (granted.containsAll(fitnessPermissions)) {
            viewModel.onFitnessConnected()
            toast("Fitness connected")
        } else {
            toast("Step permission is needed to show steps")
        }
    }

    val bluetoothLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onPermissionChanged()
        toast(
            if (granted) "Connected devices allowed"
            else "Bluetooth permission is needed for connected devices"
        )
    }

    val commuteLocationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onPermissionChanged()
        if (granted) {
            toast("Location allowed. Enter home and work addresses.")
        } else {
            toast("Location permission is needed for commute time")
        }
    }

    val openNotificationAccess: () -> Unit = {
        val opened = runCatching {
            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }.isSuccess
        if (!opened) toast("Open Settings > Notification access and turn on At a Glance")
    }

    val allowConnect: (Feature) -> Unit = { feature ->
        pendingConnect = null
        when (feature) {
            Feature.TIMER -> openNotificationAccess()
            Feature.FITNESS -> {
                if (connections.healthConnectAvailable) {
                    fitnessLauncher.launch(fitnessPermissions)
                } else {
                    val pkg = "com.google.android.apps.healthdata"
                    val opened = runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg")))
                    }.isSuccess || runCatching {
                        context.startActivity(
                            Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://play.google.com/store/apps/details?id=$pkg")
                            )
                        )
                    }.isSuccess
                    if (opened) toast("Install or update Health Connect, then connect again")
                    else toast("Health Connect is not installed on this phone")
                }
            }

            Feature.CONNECTED_DEVICES -> bluetoothLauncher.launch(ConnectedDevicesRepository.requiredPermission())
            Feature.FLASHLIGHT -> viewModel.connectFlashlight()
            Feature.HOME_WORK, Feature.COMMUTE -> {
                if (connections.locationPermission) {
                    toast("Location is on. Enter home and work addresses below.")
                } else {
                    commuteLocationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                }
            }

            else -> Unit
        }
    }

    val openAppSettings: () -> Unit = {
        runCatching {
            context.startActivity(
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:${context.packageName}")
                )
            )
        }
    }

    val useMyLocation: () -> Unit = {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.useDeviceLocation { message -> toast(message) }
        } else {
            locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }

    val addToHomeScreen: () -> Unit = {
        val manager = AppWidgetManager.getInstance(context)
        val provider = ComponentName(context, AtAGlanceWidgetProvider::class.java)
        val requested = manager.requestPinAppWidget(provider, null, null)
        if (requested) {
            toast("Approve At a Glance in the launcher prompt.")
        } else {
            toast("Touch and hold the home screen, choose Widgets, then pick At a Glance.")
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Header()
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    WallpaperPreviewCard(
                        settings = settings,
                        weather = weather,
                        size = DEFAULT_PREVIEW_SIZE,
                        now = now,
                        opacityOverride = if (settings.backgroundStyle == BackgroundStyle.ROUNDED) {
                            opacityDraft.roundToInt()
                        } else {
                            null
                        },
                        contextTick = now / 3000L,
                        fontSizeOverride = fontSizeDraft.roundToInt(),
                        paddingOverride = paddingDraft.roundToInt(),
                        fitnessSteps = connections.stepsToday,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = addToHomeScreen,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Text("Add to home screen", fontWeight = FontWeight.SemiBold)
                    }
                    Text(
                        text = "Resize it on the home screen from 2×1 to 5×2 by dragging its handles. " +
                            "The preview uses sample data for context rows. Connected features show live values when available.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                SectionTitle("Appearance", "Background, tint, and type.")
            }
            item {
                AppearanceCard(
                    settings = settings,
                    opacityDraft = opacityDraft,
                    onOpacityDraft = { opacityDraft = it },
                    onOpacityCommit = { viewModel.setBackgroundOpacity(opacityDraft.roundToInt()) },
                    onMode = viewModel::setWidgetMode,
                    onStyle = viewModel::setBackgroundStyle,
                    onPalette = viewModel::setBackgroundPalette,
                    onFont = viewModel::setFont,
                    fontSizeDraft = fontSizeDraft,
                    onFontSizeDraft = { fontSizeDraft = it },
                    onFontSizeCommit = { viewModel.setFontSizePercent(fontSizeDraft.roundToInt()) },
                    paddingDraft = paddingDraft,
                    onPaddingDraft = { paddingDraft = it },
                    onPaddingCommit = { viewModel.setWidgetPaddingDp(paddingDraft.roundToInt()) }
                )
            }

            item {
                SectionTitle("Calendar & weather", "Your next event and current conditions.")
            }
            item {
                FeatureCard {
                    FeatureRow(
                        feature = Feature.CALENDAR,
                        checked = settings.isOn(Feature.CALENDAR),
                        onCheckedChange = { viewModel.toggleFeature(Feature.CALENDAR, it) }
                    )
                    if (settings.isOn(Feature.CALENDAR)) {
                        CalendarAccessPanel(
                            granted = hasCalendarPermission,
                            onAllow = { calendarLauncher.launch(Manifest.permission.READ_CALENDAR) },
                            onOpenSettings = openAppSettings
                        )
                        CalendarOptionsPanel(
                            settings = settings,
                            onShowAllDay = viewModel::setCalendarShowAllDay,
                            onShowAllEvents = viewModel::setCalendarShowAllEvents,
                            onLeadTime = viewModel::setEventLeadTime
                        )
                    }
                    RowDivider()
                    FeatureRow(
                        feature = Feature.WEATHER,
                        checked = settings.isOn(Feature.WEATHER),
                        onCheckedChange = { viewModel.toggleFeature(Feature.WEATHER, it) }
                    )
                    if (settings.isOn(Feature.WEATHER)) {
                        WeatherPanel(
                            settings = settings,
                            weather = weather,
                            cityInput = cityInput,
                            onCityInput = { cityInput = it },
                            onSaveCity = { viewModel.saveCity(cityInput) { message -> toast(message) } },
                            onUseLocation = useMyLocation,
                            onUnit = viewModel::setWeatherUnit
                        )
                    }
                    RowDivider()
                    FeatureRow(
                        feature = Feature.ALERTS,
                        checked = settings.isOn(Feature.ALERTS),
                        onCheckedChange = { viewModel.toggleFeature(Feature.ALERTS, it) }
                    )
                }
            }

            item {
                SectionTitle("Your day", "Leave on time and wind down.")
            }
            item {
                FeatureCard {
                    FeatureRow(
                        feature = Feature.TIME_TO_LEAVE,
                        checked = settings.isOn(Feature.TIME_TO_LEAVE),
                        onCheckedChange = { viewModel.toggleFeature(Feature.TIME_TO_LEAVE, it) }
                    )
                    RowDivider()
                    FeatureRow(
                        feature = Feature.COMMUTE,
                        checked = settings.isOn(Feature.COMMUTE),
                        onCheckedChange = { enabled ->
                            viewModel.toggleFeature(Feature.COMMUTE, enabled)
                            if (enabled && !connections.locationPermission) pendingConnect = Feature.COMMUTE
                        }
                    )
                    if (settings.isOn(Feature.COMMUTE) || settings.isOn(Feature.TIME_TO_LEAVE)) {
                        CommuteBufferPanel(
                            minutes = settings.commuteBufferMinutes,
                            onCommit = viewModel::setCommuteBuffer
                        )
                    }
                    if (settings.isOn(Feature.COMMUTE) || settings.isOn(Feature.HOME_WORK)) {
                        HomeWorkPanel(
                            connections = connections,
                            homeInput = homeInput,
                            workInput = workInput,
                            onHomeInput = { homeInput = it },
                            onWorkInput = { workInput = it },
                            onSaveHome = { viewModel.savePlace("home", homeInput) { toast(it) } },
                            onSaveWork = { viewModel.savePlace("work", workInput) { toast(it) } },
                            onConnect = {
                                pendingConnect = if (settings.isOn(Feature.COMMUTE)) Feature.COMMUTE else Feature.HOME_WORK
                            }
                        )
                    }
                    RowDivider()
                    FeatureRow(
                        feature = Feature.BEDTIME,
                        checked = settings.isOn(Feature.BEDTIME),
                        onCheckedChange = { viewModel.toggleFeature(Feature.BEDTIME, it) }
                    )
                    if (settings.isOn(Feature.BEDTIME)) {
                        BedtimePanel(
                            minutes = settings.bedtimeMinutes,
                            onChange = { showBedtimePicker = true }
                        )
                    }
                    RowDivider()
                    FeatureRow(
                        feature = Feature.HOME_WORK,
                        checked = settings.isOn(Feature.HOME_WORK),
                        onCheckedChange = { enabled ->
                            viewModel.toggleFeature(Feature.HOME_WORK, enabled)
                            if (enabled && !connections.locationPermission) pendingConnect = Feature.HOME_WORK
                        }
                    )
                }
            }

            item {
                SectionTitle("Device & wellbeing", "Context from your phone and apps.")
            }
            item {
                FeatureCard {
                    FeatureRow(
                        feature = Feature.TIMER,
                        checked = settings.isOn(Feature.TIMER),
                        onCheckedChange = { enabled ->
                            viewModel.toggleFeature(Feature.TIMER, enabled)
                            if (enabled && !connections.notificationAccess) pendingConnect = Feature.TIMER
                        }
                    )
                    if (settings.isOn(Feature.TIMER)) {
                        TimerPanel(
                            granted = connections.notificationAccess,
                            timerText = connections.timerText,
                            onOpen = openNotificationAccess
                        )
                    }
                    RowDivider()
                    FeatureRow(
                        feature = Feature.FITNESS,
                        checked = settings.isOn(Feature.FITNESS),
                        onCheckedChange = { enabled ->
                            viewModel.toggleFeature(Feature.FITNESS, enabled)
                            if (enabled && !connections.fitnessPermission) pendingConnect = Feature.FITNESS
                        }
                    )
                    if (settings.isOn(Feature.FITNESS)) {
                        FitnessPanel(
                            source = settings.fitnessSource,
                            connections = connections,
                            onSource = viewModel::setFitnessSource,
                            onConnect = { pendingConnect = Feature.FITNESS },
                            onRefresh = { viewModel.refreshConnections(forceFitness = true) },
                            onDisconnect = viewModel::disconnectFitness
                        )
                    }
                    RowDivider()
                    FeatureRow(
                        feature = Feature.CONNECTED_DEVICES,
                        checked = settings.isOn(Feature.CONNECTED_DEVICES),
                        onCheckedChange = { enabled ->
                            viewModel.toggleFeature(Feature.CONNECTED_DEVICES, enabled)
                            if (enabled && !connections.bluetoothPermission) pendingConnect = Feature.CONNECTED_DEVICES
                        }
                    )
                    if (settings.isOn(Feature.CONNECTED_DEVICES)) {
                        ConnectedDevicesPanel(
                            connections = connections,
                            onConnect = { pendingConnect = Feature.CONNECTED_DEVICES },
                            onRefresh = { viewModel.refreshConnections() }
                        )
                    }
                    RowDivider()
                    FeatureRow(
                        feature = Feature.FLASHLIGHT,
                        checked = settings.isOn(Feature.FLASHLIGHT),
                        onCheckedChange = { enabled ->
                            viewModel.toggleFeature(Feature.FLASHLIGHT, enabled)
                            if (enabled && !connections.flashlightConnected) pendingConnect = Feature.FLASHLIGHT
                        }
                    )
                    if (settings.isOn(Feature.FLASHLIGHT)) {
                        FlashlightPanel(
                            connected = connections.flashlightConnected,
                            torchOn = connections.torchOn,
                            onConnect = { pendingConnect = Feature.FLASHLIGHT },
                            onDisconnect = viewModel::disconnectFlashlight
                        )
                    }
                }
            }

            item {
                SectionTitle("Privacy & location", "Choose what the widget shows.")
            }
            item {
                FeatureCard {
                    FeatureRow(
                        feature = Feature.SENSITIVE_CONTENT,
                        checked = settings.isOn(Feature.SENSITIVE_CONTENT),
                        onCheckedChange = { viewModel.toggleFeature(Feature.SENSITIVE_CONTENT, it) }
                    )
                    RowDivider()
                    FeatureRow(
                        feature = Feature.LOCATION_HISTORY,
                        checked = settings.isOn(Feature.LOCATION_HISTORY),
                        onCheckedChange = { viewModel.toggleFeature(Feature.LOCATION_HISTORY, it) }
                    )
                }
            }

            item {
                FooterCard()
            }
        }
    }

    if (showBedtimePicker) {
        BedtimeDialog(
            initialMinutes = settings.bedtimeMinutes,
            onDismiss = { showBedtimePicker = false },
            onSave = { minutes ->
                viewModel.setBedtimeMinutes(minutes)
                showBedtimePicker = false
            }
        )
    }

    pendingConnect?.let { feature ->
        ConnectPermissionDialog(
            feature = feature,
            source = settings.fitnessSource,
            healthConnectAvailable = connections.healthConnectAvailable,
            onDismiss = { pendingConnect = null },
            onAllow = { allowConnect(feature) }
        )
    }
}

@Composable
private fun Header() {
    Column(modifier = Modifier.padding(top = 8.dp)) {
        Text(
            text = "HOME SCREEN WIDGET",
            style = MaterialTheme.typography.labelMedium,
            letterSpacing = 1.4.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "At a Glance",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Your day, weather, and next event in one calm look.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SectionTitle(title: String, subtitle: String? = null) {
    Column(modifier = Modifier.padding(top = 6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

@Composable
private fun StyledFilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        shape = RoundedCornerShape(12.dp),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    )
}

@Composable
private fun AppearanceCard(
    settings: AppSettings,
    opacityDraft: Float,
    onOpacityDraft: (Float) -> Unit,
    onOpacityCommit: () -> Unit,
    onMode: (WidgetMode) -> Unit,
    onStyle: (BackgroundStyle) -> Unit,
    onPalette: (BackgroundPalette) -> Unit,
    onFont: (FontChoice) -> Unit,
    fontSizeDraft: Float,
    onFontSizeDraft: (Float) -> Unit,
    onFontSizeCommit: () -> Unit,
    paddingDraft: Float,
    onPaddingDraft: (Float) -> Unit,
    onPaddingCommit: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column {
                Text(
                    text = "Mode",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WidgetMode.entries.forEach { mode ->
                        StyledFilterChip(
                            label = mode.label,
                            selected = settings.widgetMode == mode,
                            onClick = { onMode(mode) }
                        )
                    }
                }
                Text(
                    text = when (settings.widgetMode) {
                        WidgetMode.FULL -> "Date, time, weather, and the next event."
                        WidgetMode.MINIMAL -> "Date and weather only, on two short lines. " +
                            "No clock, event, or context row."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            Column {
                Text(
                    text = "Background",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BackgroundStyle.entries.forEach { style ->
                        StyledFilterChip(
                            label = if (style == BackgroundStyle.NONE) "None" else "Rounded",
                            selected = settings.backgroundStyle == style,
                            onClick = { onStyle(style) }
                        )
                    }
                }
            }

            if (settings.backgroundStyle == BackgroundStyle.ROUNDED) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Opacity",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${opacityDraft.roundToInt()}%",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = opacityDraft,
                        onValueChange = onOpacityDraft,
                        onValueChangeFinished = onOpacityCommit,
                        valueRange = 0f..100f,
                        steps = 19
                    )
                }
                Column {
                    Text(
                        text = "Tint",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BackgroundPalette.entries.forEach { palette ->
                            PaletteSwatch(
                                palette = palette,
                                selected = settings.backgroundPalette == palette,
                                onClick = { onPalette(palette) }
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            Column {
                Text(
                    text = "Font",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FontChoice.entries.forEach { font ->
                        FontChip(
                            font = font,
                            selected = settings.font == font,
                            onClick = { onFont(font) }
                        )
                    }
                }
                Text(
                    text = "Segoe UI is bundled as Selawik, Microsoft's open metric-compatible font.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Text size",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${fontSizeDraft.roundToInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = fontSizeDraft,
                    onValueChange = onFontSizeDraft,
                    onValueChangeFinished = onFontSizeCommit,
                    valueRange = MIN_FONT_SIZE_PERCENT.toFloat()..MAX_FONT_SIZE_PERCENT.toFloat(),
                    steps = 11
                )
                Text(
                    text = "Changes text and icon size in the preview and on the home-screen widget. " +
                        "It still grows or shrinks when you resize the widget.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Widget padding",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (paddingDraft.roundToInt() == 0) "0 dp · full width" else "${paddingDraft.roundToInt()} dp",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = paddingDraft,
                    onValueChange = onPaddingDraft,
                    onValueChangeFinished = onPaddingCommit,
                    valueRange = MIN_WIDGET_PADDING_DP.toFloat()..MAX_WIDGET_PADDING_DP.toFloat(),
                    steps = 11
                )
                Text(
                    text = "Space inside the left and right widget edges. Lower it to use more of the " +
                        "screen width. At 0 dp the content reaches both edges.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PaletteSwatch(palette: BackgroundPalette, selected: Boolean, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(62.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                    shape = CircleShape
                )
                .padding(4.dp)
                .clip(CircleShape)
                .background(palette.toComposeColor()),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Selected",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = palette.label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1
        )
    }
}

@Composable
private fun FontChip(font: FontChoice, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Surface(
        shape = shape,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            }
        ),
        modifier = Modifier
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = 78.dp)
                .padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Aa",
                style = TextStyle(
                    fontFamily = fontFamilyFor(font),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 21.sp,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = font.label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun FeatureCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            content = content
        )
    }
}

@Composable
private fun RowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 50.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    )
}

@Composable
private fun PreviewBadge() {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
        Text(
            text = "Preview",
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            fontSize = 10.sp
        )
    }
}

@Composable
private fun FeatureRow(feature: Feature, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(
                    if (checked) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = iconFor(feature),
                contentDescription = null,
                tint = if (checked) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = feature.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (feature.previewOnly) {
                    Spacer(Modifier.width(6.dp))
                    PreviewBadge()
                }
            }
            Spacer(Modifier.height(1.dp))
            Text(
                text = feature.description + if (feature.previewOnly) " Preview only in this build." else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 16.sp
            )
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = null)
    }
}

private fun iconFor(feature: Feature): ImageVector = when (feature) {
    Feature.TIMER -> Icons.Outlined.Timer
    Feature.BEDTIME -> Icons.Outlined.Bedtime
    Feature.FITNESS -> Icons.Outlined.FitnessCenter
    Feature.CONNECTED_DEVICES -> Icons.Outlined.Headphones
    Feature.FLASHLIGHT -> Icons.Outlined.FlashlightOn
    Feature.LOCATION_HISTORY -> Icons.Outlined.LocationSearching
    Feature.HOME_WORK -> Icons.Outlined.Home
    Feature.SENSITIVE_CONTENT -> Icons.Outlined.Lock
    Feature.CALENDAR -> Icons.Outlined.CalendarMonth
    Feature.COMMUTE -> Icons.Outlined.DirectionsCar
    Feature.TIME_TO_LEAVE -> Icons.Outlined.AccessTime
    Feature.WEATHER -> Icons.Outlined.WbSunny
    Feature.ALERTS -> Icons.Outlined.Warning
}

@Composable
private fun SubPanel(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 6.dp, end = 2.dp, bottom = 10.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content
        )
    }
}

@Composable
private fun CalendarAccessPanel(
    granted: Boolean,
    onAllow: () -> Unit,
    onOpenSettings: () -> Unit
) {
    SubPanel {
        if (granted) {
            Text(
                text = "Calendar access granted. Today's events will appear on the widget.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Text(
                text = "Calendar access is needed to show your events.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onOpenSettings) { Text("App settings") }
                TextButton(onClick = onAllow) { Text("Allow") }
            }
        }
    }
}

@Composable
private fun CalendarOptionsPanel(
    settings: AppSettings,
    onShowAllDay: (Boolean) -> Unit,
    onShowAllEvents: (Boolean) -> Unit,
    onLeadTime: (EventLeadTime) -> Unit
) {
    SubPanel {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(
                    value = settings.calendarShowAllDay,
                    role = Role.Switch,
                    onValueChange = onShowAllDay
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Show all-day events",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "All-day events show first, then timed events.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(8.dp))
            Switch(checked = settings.calendarShowAllDay, onCheckedChange = null)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(
                    value = settings.calendarShowAllEvents,
                    role = Role.Switch,
                    onValueChange = onShowAllEvents
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Show all events",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (settings.calendarShowAllEvents) {
                        "Every event from today shows on the widget."
                    } else {
                        "Only the first event shows. Other events are hidden."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(8.dp))
            Switch(checked = settings.calendarShowAllEvents, onCheckedChange = null)
        }
        Text(
            text = "When timed events show",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            EventLeadTime.entries.forEach { leadTime ->
                StyledFilterChip(
                    label = leadTime.label,
                    selected = settings.eventLeadTime == leadTime,
                    onClick = { onLeadTime(leadTime) }
                )
            }
        }
        Text(
            text = if (settings.eventLeadTime == EventLeadTime.STATIC) {
                "Static shows today's timed events all day."
            } else {
                "A timed event shows ${settings.eventLeadTime.label} it starts."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun WeatherPanel(
    settings: AppSettings,
    weather: CachedWeather,
    cityInput: String,
    onCityInput: (String) -> Unit,
    onSaveCity: () -> Unit,
    onUseLocation: () -> Unit,
    onUnit: (TemperatureUnit) -> Unit
) {
    val focusManager = LocalFocusManager.current
    val condition = WeatherCodes.condition(weather.weatherCode, weather.isDay)
    val status = if (weather.temperature != null) {
        "${weather.temperature}° · ${condition.label} · Updated ${WidgetTextFormat.relativeTime(weather.updatedAt)}"
    } else {
        "No weather data yet. Update the city or connect to the internet."
    }

    SubPanel {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Weather location",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TemperatureUnit.entries.forEach { unit ->
                    StyledFilterChip(
                        label = unit.symbol,
                        selected = settings.weatherUnit == unit,
                        onClick = { onUnit(unit) }
                    )
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = cityInput,
                onValueChange = onCityInput,
                modifier = Modifier.weight(1f),
                placeholder = { Text("City") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                textStyle = MaterialTheme.typography.bodyMedium,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        focusManager.clearFocus()
                        onSaveCity()
                    }
                )
            )
            Spacer(Modifier.width(8.dp))
            FilledTonalButton(
                onClick = {
                    focusManager.clearFocus()
                    onSaveCity()
                },
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 14.dp)
            ) {
                Text("Update")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Using: ${settings.locationLabel}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            TextButton(
                onClick = onUseLocation,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
            ) {
                Text("Use my location")
            }
        }

        Text(
            text = status,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (!weather.alert.isNullOrBlank() && settings.isOn(Feature.ALERTS)) {
            Text(
                text = "Active alert: ${weather.alert}",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun CommuteBufferPanel(minutes: Int, onCommit: (Int) -> Unit) {
    var draft by remember { mutableFloatStateOf(minutes.toFloat()) }
    LaunchedEffect(minutes) {
        draft = minutes.toFloat()
    }
    SubPanel {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Commute buffer",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${draft.roundToInt()} min",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = draft,
            onValueChange = { draft = it },
            onValueChangeFinished = { onCommit(draft.roundToInt()) },
            valueRange = 5f..60f,
            steps = 10
        )
        Text(
            text = "Time to leave subtracts this buffer from your next event.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun BedtimePanel(minutes: Int, onChange: () -> Unit) {
    SubPanel {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Bedtime reminder",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Shows in the evening on 2-row widgets.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = onChange) {
                Text(
                    text = WidgetTextFormat.formatBedtime(minutes),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BedtimeDialog(
    initialMinutes: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit
) {
    val timeState = rememberTimePickerState(
        initialHour = initialMinutes / 60,
        initialMinute = initialMinutes % 60,
        is24Hour = false
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Bedtime") },
        text = {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                TimeInput(state = timeState)
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(timeState.hour * 60 + timeState.minute) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun FooterCard() {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Good to know",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            FooterNote(
                title = "Sizing",
                text = "On the home screen, touch and hold the widget and drag its handles. It adapts from 2×1 to 5×2."
            )
            FooterNote(
                title = "Live in this build",
                text = "Clock, calendar, weather, US weather alerts, bedtime, leave-by estimate, step count, timer and stopwatch, connected audio device, flashlight, and commute time."
            )
            FooterNote(
                title = "Connections",
                text = "Timer & stopwatch needs notification access. Fitness reads steps from Health Connect (Google Health Connect, Samsung Health, or Strava via Health Connect). Connected devices needs the Nearby devices permission. Home and work and commute need location and saved addresses. Flashlight reads the system flashlight setting."
            )
            FooterNote(
                title = "Lock screen",
                text = "Android does not let third-party apps draw home-screen widgets on the lock screen. The sensitive content option masks calendar titles on the widget."
            )
            FooterNote(
                title = "Data",
                text = "Weather and addresses by Open-Meteo.com. US alerts by weather.gov. Route time by the OSRM demo server. Steps by Health Connect."
            )
        }
    }
}

@Composable
private fun TimerPanel(granted: Boolean, timerText: String?, onOpen: () -> Unit) {
    SubPanel {
        if (granted) {
            Text(
                text = "Notification access is on. Timers and stopwatches from your Clock app show on the widget.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!timerText.isNullOrBlank()) {
                Text(
                    text = "Now: $timerText",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onOpen) { Text("Notification access") }
            }
        } else {
            Text(
                text = "Not connected. Allow notification access to read timers from Google Clock, Samsung Clock, and other clock apps.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Button(
                    onClick = onOpen,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) { Text("Open notification access") }
            }
        }
    }
}

@Composable
private fun FitnessPanel(
    source: FitnessSource,
    connections: ConnectionsUiState,
    onSource: (FitnessSource) -> Unit,
    onConnect: () -> Unit,
    onRefresh: () -> Unit,
    onDisconnect: () -> Unit
) {
    SubPanel {
        Text(
            text = "Step source",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FitnessSource.entries.forEach { option ->
                StyledFilterChip(
                    label = option.label,
                    selected = source == option,
                    onClick = { onSource(option) }
                )
            }
        }
        Text(
            text = fitnessSourceHelp(source),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (connections.fitnessPermission) {
            val steps = connections.stepsToday?.let { FitnessRepository.stepsLabel(it) } ?: "No steps read yet"
            Text(
                text = "Connected · $steps",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Updated ${WidgetTextFormat.relativeTime(connections.fitnessUpdatedAt)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onRefresh) { Text("Refresh") }
                TextButton(onClick = onDisconnect) { Text("Disconnect") }
            }
        } else {
            Text(
                text = "Not connected. Connect to show today's steps on the widget.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!connections.healthConnectAvailable) {
                Text(
                    text = "Health Connect is not installed or needs an update on this phone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Button(
                    onClick = onConnect,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) { Text("Connect") }
            }
        }
    }
}

@Composable
private fun ConnectedDevicesPanel(
    connections: ConnectionsUiState,
    onConnect: () -> Unit,
    onRefresh: () -> Unit
) {
    SubPanel {
        if (connections.bluetoothPermission) {
            Text(
                text = connections.deviceText?.let { "Connected · $it" }
                    ?: "Bluetooth is allowed. When earbuds or headphones connect, the widget shows a brief alert.",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onRefresh) { Text("Refresh") }
            }
        } else {
            Text(
                text = "Not connected. Allow Bluetooth access to get a brief alert when earbuds or headphones connect.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Button(
                    onClick = onConnect,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) { Text("Connect") }
            }
        }
    }
}

@Composable
private fun FlashlightPanel(
    connected: Boolean,
    torchOn: Boolean,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit
) {
    SubPanel {
        if (connected) {
            Text(
                text = if (torchOn) {
                    "Connected · Flashlight is on"
                } else {
                    "Connected. The widget shows a row when the flashlight is on."
                },
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDisconnect) { Text("Disconnect") }
            }
        } else {
            Text(
                text = "Not connected. Allow At a Glance to check when the flashlight is on.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Button(
                    onClick = onConnect,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) { Text("Connect") }
            }
        }
    }
}

@Composable
private fun HomeWorkPanel(
    connections: ConnectionsUiState,
    homeInput: String,
    workInput: String,
    onHomeInput: (String) -> Unit,
    onWorkInput: (String) -> Unit,
    onSaveHome: () -> Unit,
    onSaveWork: () -> Unit,
    onConnect: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    SubPanel {
        Text(
            text = "Home and work",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "Route time uses your current location and the public OSRM route service. " +
                "It goes to work before noon and to home from noon.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = homeInput,
            onValueChange = onHomeInput,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Home address") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            textStyle = MaterialTheme.typography.bodyMedium,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
        )
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Using: ${connections.homeLabel.ifBlank { "not set" }}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            TextButton(onClick = onSaveHome, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
                Text("Save home")
            }
        }
        OutlinedTextField(
            value = workInput,
            onValueChange = onWorkInput,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Work address") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            textStyle = MaterialTheme.typography.bodyMedium,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
        )
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Using: ${connections.workLabel.ifBlank { "not set" }}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            TextButton(onClick = onSaveWork, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
                Text("Save work")
            }
        }
        val minutes = connections.commuteMinutes
        Text(
            text = if (minutes != null) {
                "Current route: $minutes min by car"
            } else {
                "No route yet. Save both addresses and allow location."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            if (connections.locationPermission) {
                TextButton(onClick = onConnect) { Text("Location is on") }
            } else {
                Button(
                    onClick = onConnect,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) { Text("Connect location") }
            }
        }
    }
}

@Composable
private fun ConnectPermissionDialog(
    feature: Feature,
    source: FitnessSource,
    healthConnectAvailable: Boolean,
    onDismiss: () -> Unit,
    onAllow: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Connect ${feature.title}?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(connectExplanation(feature, source, healthConnectAvailable))
                Text("At a Glance asks for your permission first. You can turn it off at any time.")
            }
        },
        confirmButton = { TextButton(onClick = onAllow) { Text("Allow") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

private fun fitnessSourceHelp(source: FitnessSource): String = when (source) {
    FitnessSource.HEALTH_CONNECT ->
        "Google Health Connect stores steps from your phone and watch. At a Glance reads today's steps from it."

    FitnessSource.SAMSUNG_HEALTH ->
        "Samsung Health shares steps with Health Connect since version 6.22.5. Turn on the Samsung Health sync in Health Connect, then allow step access here."

    FitnessSource.STRAVA ->
        "Strava does not share daily steps in its public API. At a Glance reads today's steps from Health Connect, so any steps a sync app copies from Strava are counted."
}

private fun connectExplanation(
    feature: Feature,
    source: FitnessSource,
    healthConnectAvailable: Boolean
): String = when (feature) {
    Feature.TIMER ->
        "At a Glance will read running timers and stopwatches from your Clock app notifications. " +
            "Android opens the notification access screen, where you turn on At a Glance."

    Feature.FITNESS -> buildString {
        append(fitnessSourceHelp(source))
        append("\n\nAt a Glance asks Health Connect for your step count. It reads steps only, for today.")
        if (!healthConnectAvailable) {
            append("\n\nHealth Connect is not installed or needs an update on this phone. Allow opens the Play Store.")
        }
    }

    Feature.CONNECTED_DEVICES ->
        "At a Glance will read the name of a Bluetooth audio device, such as earbuds or headphones, when it connects. " +
            "The widget shows a brief alert for about two minutes, then dismisses it. " +
            "Android asks for the Nearby devices permission next."

    Feature.FLASHLIGHT ->
        "At a Glance will check the system flashlight setting so it can show a row when your flashlight is on."

    Feature.HOME_WORK, Feature.COMMUTE ->
        "At a Glance will use your current location to get a drive time to your work address (before noon) " +
            "or home address (after noon). Android asks for location permission next. You enter both addresses in the panel."

    else -> feature.description
}

@Composable
private fun FooterNote(title: String, text: String) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            lineHeight = 17.sp
        )
    }
}
