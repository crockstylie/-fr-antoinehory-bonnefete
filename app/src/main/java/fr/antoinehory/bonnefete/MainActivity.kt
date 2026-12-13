package fr.antoinehory.bonnefete

import android.Manifest
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import dagger.hilt.android.AndroidEntryPoint
import fr.antoinehory.bonnefete.ui.MainViewModel
import fr.antoinehory.bonnefete.ui.components.WidgetCustomizationSection
import fr.antoinehory.bonnefete.ui.screens.HomeScreen
import fr.antoinehory.bonnefete.ui.screens.InfoScreen
import fr.antoinehory.bonnefete.ui.screens.SaintsListScreen
import fr.antoinehory.bonnefete.ui.theme.BonneFeteTheme
import java.util.Locale

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BonneFeteTheme {
                RequestPermissions()

                val navController = rememberNavController()
                NavHost(navController = navController, startDestination = "home") {
                    composable("home") {
                        HomeScreen(
                            onNavigateToSettings = { navController.navigate("settings") },
                            onNavigateToList = { navController.navigate("list") },
                            onNavigateToInfo = { navController.navigate("info") }
                        )
                    }
                    composable("settings") {
                        MainScreen(onNavigateBack = { navController.popBackStack() })
                    }
                    composable("list") {
                        SaintsListScreen(onNavigateBack = { navController.popBackStack() })
                    }
                    composable("info") {
                        InfoScreen(onNavigateBack = { navController.popBackStack() })
                    }
                }
            }
        }
    }
}

@Composable
fun RequestPermissions() {
    val context = LocalContext.current
    val permissionsToRequest = mutableListOf<String>()

    if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
        permissionsToRequest.add(Manifest.permission.READ_CONTACTS)
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            permissionsToRequest.add(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        // Handle results if necessary
    }

    LaunchedEffect(Unit) {
        if (permissionsToRequest.isNotEmpty()) {
            launcher.launch(permissionsToRequest.toTypedArray())
        }
    }
}

@Composable
fun MainScreen(
    onNavigateBack: () -> Unit,
    viewModel: MainViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.testNotification()
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding(),
        topBar = {
            @OptIn(ExperimentalMaterial3Api::class)
            TopAppBar(
                title = { Text(stringResource(R.string.nav_settings)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        val scrollState = rememberScrollState()
        val saintDisplayName = (uiState.todaySaint?.name ?: "...").trim()

        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.today_celebration),
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = saintDisplayName,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(24.dp))

            WidgetCustomizationSection(
                saintName = uiState.todaySaint?.name ?: stringResource(R.string.unknown),
                skinConfig = uiState.widgetSkinConfig,
                onSelectPreset = viewModel::selectWidgetPreset,
                onFontStyleChange = viewModel::updateWidgetFontStyle,
                onBackgroundColorChange = viewModel::updateWidgetBackgroundColor,
                onBackgroundAlphaChange = viewModel::updateWidgetBackgroundAlpha,
                onTitleColorChange = viewModel::updateWidgetTitleColor,
                onNameColorChange = viewModel::updateWidgetNameColor,
                onTextOutlineColorChange = viewModel::updateWidgetTextOutlineColor,
                onOrnamentColorChange = viewModel::updateWidgetOrnamentColor,
                onShowFleurDeLisChange = viewModel::updateWidgetShowFleurDeLis,
                onShowBorderChange = viewModel::updateWidgetShowBorder,
                onShowTextOutlineChange = viewModel::updateWidgetShowTextOutline,
                onResetSkin = viewModel::resetWidgetSkin
            )

            Spacer(modifier = Modifier.height(28.dp))

            Text(
                text = stringResource(R.string.notification_settings),
                style = MaterialTheme.typography.titleLarge
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.only_contacts_label),
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = uiState.onlyContacts,
                    onCheckedChange = { viewModel.updateOnlyContacts(it) }
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.notification_time_label),
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = String.format(Locale.getDefault(), "%02d:%02d", uiState.notificationHour, uiState.notificationMinute),
                    style = MaterialTheme.typography.bodyLarge
                )
            }

            Button(onClick = {
                TimePickerDialog(
                    context,
                    { _, hour, minute -> viewModel.updateNotificationTime(hour, minute) },
                    uiState.notificationHour,
                    uiState.notificationMinute,
                    true
                ).show()
            }) {
                Text(stringResource(R.string.change_time_button))
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                    ) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        viewModel.testNotification()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.test_notification_button))
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
