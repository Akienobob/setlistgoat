package com.setlistgoat.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.setlistgoat.ui.screens.metronome.MetronomeScreen
import com.setlistgoat.ui.screens.setlists.SetlistsScreen
import com.setlistgoat.ui.screens.songs.SongEditorScreen
import com.setlistgoat.ui.screens.songs.SongLibraryScreen
import com.setlistgoat.ui.screens.songs.StructureEditorScreen
import com.setlistgoat.ui.screens.settings.SettingsScreen
import com.setlistgoat.ui.theme.SetlistGoatTheme
import com.setlistgoat.ui.utils.PlatformBackHandler
import com.setlistgoat.ui.utils.ProvideAppLocale
import com.setlistgoat.viewmodel.AppViewModel
import org.jetbrains.compose.resources.*
import setlistgoat.composeapp.generated.resources.*
import kotlinx.coroutines.delay

private data class NavItem(
    val labelRes: StringResource?, 
    val icon: ImageVector,
    val screen: AppViewModel.Screen
)

@Composable
fun SetlistGoatApp(appViewModel: AppViewModel) {
    val darkTheme by appViewModel.isDarkTheme.collectAsState()
    val fontScale by appViewModel.fontScale.collectAsState()
    val language by appViewModel.language.collectAsState()
    
    ProvideAppLocale(language) {
        SetlistGoatTheme(darkTheme = darkTheme, fontScale = fontScale) {
            val screen by appViewModel.currentScreen.collectAsState()

            if (screen is AppViewModel.Screen.Splash) {
                SplashScreen(onFinished = { appViewModel.replace(AppViewModel.Screen.SongLibrary) })
            } else {
                MainAppContent(appViewModel, screen, darkTheme)
            }
        }
    }
}

@Composable
private fun MainAppContent(appViewModel: AppViewModel, screen: AppViewModel.Screen, darkTheme: Boolean) {
    val isRootScreen = screen is AppViewModel.Screen.SongLibrary
            || screen is AppViewModel.Screen.Setlists
            || screen is AppViewModel.Screen.Metronome
            || screen is AppViewModel.Screen.Settings

    PlatformBackHandler(enabled = !isRootScreen) {
        appViewModel.navigateBack()
    }

    Box(modifier = Modifier
        .fillMaxSize()
        .background(if (darkTheme) Color.Black else Color.White)
        .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top))
    ) {
        if (darkTheme) {
            Image(
                painter = painterResource(Res.drawable.bg_studio),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                alpha = 0.5f 
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (darkTheme) {
                        Brush.verticalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.3f), Color.Black.copy(alpha = 0.8f))
                        )
                    } else {
                        Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.9f), Color.White)
                        )
                    }
                )
        )

        Scaffold(
            containerColor = Color.Transparent,
            // ВАЖНО: Отключаем автоматические отступы Scaffold, чтобы убрать лишнее пустое место снизу
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (isRootScreen) {
                    BottomAppBar(appViewModel, screen, darkTheme)
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (screen) {
                    is AppViewModel.Screen.SongLibrary ->
                        SongLibraryScreen(appViewModel.songLibraryViewModel, appViewModel)

                    is AppViewModel.Screen.SongEditor ->
                        SongEditorScreen(
                            songId = screen.songId.takeIf { it > 0 },
                            appViewModel = appViewModel,
                            onBack = appViewModel::navigateBack,
                            onNavigateToStructure = { id ->
                                appViewModel.navigate(AppViewModel.Screen.StructureEditor(id))
                            }
                        )

                    is AppViewModel.Screen.StructureEditor ->
                        StructureEditorScreen(
                            songId = screen.songId,
                            variantId = screen.variantId,
                            context = appViewModel.context,
                            metronomeEngine = appViewModel.metronomeEngine,
                            onBack = appViewModel::navigateBack
                        )

                    is AppViewModel.Screen.Setlists,
                    is AppViewModel.Screen.SetlistEditor ->
                        SetlistsScreen(
                            viewModel = appViewModel.setlistViewModel, 
                            appViewModel = appViewModel,
                            fileHandler = appViewModel.fileHandler
                        )

                    is AppViewModel.Screen.Metronome ->
                        MetronomeScreen(appViewModel.metronomeViewModel)
                    
                    is AppViewModel.Screen.Settings ->
                        SettingsScreen(appViewModel)
                    
                    else -> {} 
                }
            }
        }
    }
}

@Composable
private fun SplashScreen(onFinished: () -> Unit) {
    LaunchedEffect(Unit) {
        delay(2500) 
        onFinished()
    }

    Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
        Image(
            painter = painterResource(Res.drawable.bg_splash), 
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit,
            alignment = Alignment.Center
        )
        
        Column(
            modifier = Modifier.fillMaxSize().padding(bottom = 64.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Bottom
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(32.dp),
                color = Color(0xFFFFB300), 
                strokeWidth = 3.dp
            )
        }
    }
}

@Composable
private fun BottomAppBar(
    appViewModel: AppViewModel,
    currentScreen: AppViewModel.Screen,
    darkTheme: Boolean
) {
    val navItems = listOf(
        NavItem(Res.string.nav_songs,     Icons.Default.Home,         AppViewModel.Screen.SongLibrary),
        NavItem(Res.string.nav_setlists,  Icons.AutoMirrored.Filled.List, AppViewModel.Screen.Setlists),
        NavItem(Res.string.nav_metronome, Icons.Default.PlayArrow,    AppViewModel.Screen.Metronome),
        NavItem(null,                    Icons.Default.MoreVert,     AppViewModel.Screen.Settings), 
    )

    Surface(
        color = Color.Transparent,
        tonalElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Bottom)),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = 800.dp)
                    .padding(vertical = 4.dp), 
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                navItems.forEach { item ->
                    val selected = when (currentScreen) {
                        is AppViewModel.Screen.SongLibrary -> item.screen is AppViewModel.Screen.SongLibrary
                        is AppViewModel.Screen.Setlists -> item.screen is AppViewModel.Screen.Setlists
                        is AppViewModel.Screen.Metronome -> item.screen is AppViewModel.Screen.Metronome
                        is AppViewModel.Screen.Settings -> item.screen is AppViewModel.Screen.Settings
                        else -> false
                    }

                    Box(
                        modifier = Modifier
                            .width(80.dp)
                            .wrapContentHeight()
                            .clip(MaterialTheme.shapes.medium)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(color = MaterialTheme.colorScheme.primary),
                                onClick = { 
                                    if (selected) {
                                        if (item.screen is AppViewModel.Screen.Setlists) {
                                            appViewModel.setlistViewModel.closeDetail()
                                        }
                                        appViewModel.replace(item.screen)
                                    } else {
                                        appViewModel.replace(item.screen)
                                    }
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 48.dp, height = 24.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.3f) else Color.Transparent),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    item.icon,
                                    contentDescription = item.labelRes?.let { stringResource(it) } ?: "Settings",
                                    tint = if (selected) MaterialTheme.colorScheme.primary else (if(darkTheme) Color.Gray else Color.DarkGray),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            
                            item.labelRes?.let { res ->
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = stringResource(res),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else (if(darkTheme) Color.Gray else Color.DarkGray),
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
