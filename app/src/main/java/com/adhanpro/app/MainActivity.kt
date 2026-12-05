package com.adhanpro.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.adhanpro.app.ui.MainViewModel
import com.adhanpro.app.ui.navigation.AppRoutes
import com.adhanpro.app.ui.navigation.BottomNavTab
import com.adhanpro.app.ui.screens.*
import com.adhanpro.app.ui.theme.AdhanProTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val viewModel: MainViewModel = viewModel()
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val homeState by viewModel.homeState.collectAsStateWithLifecycle()
            val quranDownloadState by viewModel.quranDownloadState.collectAsStateWithLifecycle()
            val quranReaderState by viewModel.quranReaderState.collectAsStateWithLifecycle()

            val context = LocalContext.current
            val isArabic = settings.language.isArabic

            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) { grants ->
                val locGranted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                    grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
                if (locGranted) {
                    viewModel.refreshGpsLocation()
                }
            }

            // Request POST_NOTIFICATIONS on Android 13+ on first launch
            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!granted) {
                        permissionLauncher.launch(arrayOf(Manifest.permission.POST_NOTIFICATIONS))
                    }
                }
            }

            fun requestLocationAndRefresh() {
                val fineGranted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
                val coarseGranted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED

                if (fineGranted || coarseGranted) {
                    viewModel.refreshGpsLocation()
                } else {
                    val perms = mutableListOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        perms.add(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    permissionLauncher.launch(perms.toTypedArray())
                }
            }

            AdhanProTheme(
                darkTheme = settings.isDarkTheme,
                isArabic = isArabic
            ) {
                val navController = rememberNavController()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route
                val showBottomBar = BottomNavTab.allTabs.any { it.route == currentRoute }

                Scaffold(
                    bottomBar = {
                        if (showBottomBar) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                BottomNavTab.allTabs.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            navController.navigate(tab.route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = { Icon(tab.icon, contentDescription = tab.localizedTitle(isArabic)) },
                                        label = { Text(tab.localizedTitle(isArabic), maxLines = 1) }
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = BottomNavTab.Home.route,
                        modifier = Modifier.padding(innerPadding)
                    ) {
                        composable(BottomNavTab.Home.route) {
                            HomeScreen(
                                settings = settings,
                                homeState = homeState,
                                onRefreshLocation = { requestLocationAndRefresh() },
                                onOpenCityPicker = { navController.navigate(AppRoutes.CITY_PICKER) },
                                onTogglePrayer = { prayer, enabled ->
                                    viewModel.togglePrayerEnabled(prayer, enabled)
                                }
                            )
                        }

                        composable(BottomNavTab.Qibla.route) {
                            QiblaScreen(
                                settings = settings,
                                qiblaBearing = viewModel.getQiblaBearing(),
                                distanceKm = viewModel.getDistanceToMakkahKm()
                            )
                        }

                        composable(BottomNavTab.Quran.route) {
                            QuranScreen(
                                settings = settings,
                                surahs = viewModel.allSurahs,
                                downloadState = quranDownloadState,
                                onOpenSurah = { surahNum ->
                                    navController.navigate(AppRoutes.quranReaderRoute(surahNum))
                                },
                                onDownloadFullQuran = { viewModel.downloadFullQuran() }
                            )
                        }

                        composable(BottomNavTab.Adhkar.route) {
                            AdhkarScreen(
                                settings = settings,
                                categories = viewModel.adhkarCategories,
                                onIncrementTasbih = { viewModel.incrementTasbih() },
                                onResetTasbih = { viewModel.resetTasbih() },
                                onSelectTasbihTarget = { viewModel.setTasbihTarget(it) },
                                onSelectTasbihPhrase = { viewModel.setTasbihPhraseIndex(it) }
                            )
                        }

                        composable(BottomNavTab.Settings.route) {
                            SettingsScreen(
                                settings = settings,
                                onLanguageChange = { viewModel.setLanguage(it) },
                                onThemeChange = { viewModel.setDarkTheme(it) },
                                onOpenCityPicker = { navController.navigate(AppRoutes.CITY_PICKER) },
                                onRefreshGps = { requestLocationAndRefresh() },
                                onMethodChange = { viewModel.setCalculationMethod(it) },
                                onMadhhabChange = { viewModel.setMadhhab(it) },
                                onTogglePrayer = { p, e -> viewModel.togglePrayerEnabled(p, e) },
                                onAdhanModeChange = { viewModel.setAdhanMode(it) },
                                onMuezzinVoiceChange = { viewModel.setMuezzinVoice(it) },
                                onCustomAudioSelected = { viewModel.setCustomAudioUri(it) },
                                onVolumeChange = { viewModel.setAdhanVolume(it) },
                                onRespectDndChange = { viewModel.setRespectSilentAndDnd(it) },
                                onTestAdhan = { viewModel.testAdhanPlayback() },
                                onStopAdhan = { viewModel.stopAdhanPlayback() },
                                onQuranFontSizeChange = { viewModel.setQuranFontSize(it) },
                                onQuranNightModeChange = { viewModel.setQuranNightMode(it) },
                                onTasbihHapticChange = { viewModel.setTasbihHaptic(it) },
                                onOpenAboutPrivacy = { navController.navigate(AppRoutes.ABOUT_PRIVACY) }
                            )
                        }

                        composable(
                            route = AppRoutes.QURAN_READER,
                            arguments = listOf(navArgument("surahNumber") { type = NavType.IntType })
                        ) { backStack ->
                            val surahNumber = backStack.arguments?.getInt("surahNumber") ?: 1
                            QuranReaderScreen(
                                surahNumber = surahNumber,
                                settings = settings,
                                readerState = quranReaderState,
                                onLoadSurah = { viewModel.loadSurah(it) },
                                onBack = { navController.popBackStack() },
                                onFontSizeChange = { viewModel.setQuranFontSize(it) },
                                onToggleNightMode = { viewModel.setQuranNightMode(it) },
                                onBookmarkAyah = { s, a -> viewModel.saveLastReadPosition(s, a) }
                            )
                        }

                        composable(AppRoutes.CITY_PICKER) {
                            CityPickerScreen(
                                settings = settings,
                                cities = viewModel.offlineCities,
                                onSelectCity = { viewModel.selectManualCity(it) },
                                onUseGps = { requestLocationAndRefresh() },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(AppRoutes.ABOUT_PRIVACY) {
                            AboutPrivacyScreen(
                                isArabic = isArabic,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
