package com.bandassistant.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bandassistant.ui.screens.metronome.MetronomeScreen
import com.bandassistant.ui.screens.setlists.SetlistsScreen
import com.bandassistant.ui.screens.songs.SongEditorScreen
import com.bandassistant.ui.screens.songs.SongLibraryScreen
import com.bandassistant.ui.screens.songs.StructureEditorScreen
import com.bandassistant.ui.theme.BandAssistantTheme
import com.bandassistant.ui.utils.PlatformBackHandler
import com.bandassistant.viewmodel.AppViewModel
import org.jetbrains.compose.resources.painterResource
import bandassistant.composeapp.generated.resources.*
import kotlinx.coroutines.delay

private data class NavItem(
    val label: String,
    val icon: ImageVector,
    val screen: AppViewModel.Screen
)

private val navItems = listOf(
    NavItem("Songs",     Icons.Default.Home,         AppViewModel.Screen.SongLibrary),
    NavItem("Setlists",  Icons.Default.List,         AppViewModel.Screen.Setlists),
    NavItem("Metronome", Icons.Default.PlayArrow,    AppViewModel.Screen.Metronome),
)

@Composable
fun BandAssistantApp(appViewModel: AppViewModel) {
    BandAssistantTheme {
        val screen by appViewModel.currentScreen.collectAsState()

        if (screen is AppViewModel.Screen.Splash) {
            SplashScreen(onFinished = { appViewModel.replace(AppViewModel.Screen.SongLibrary) })
        } else {
            MainAppContent(appViewModel, screen)
        }
    }
}

@Composable
private fun MainAppContent(appViewModel: AppViewModel, screen: AppViewModel.Screen) {
    val isRootScreen = screen is AppViewModel.Screen.SongLibrary
            || screen is AppViewModel.Screen.Setlists
            || screen is AppViewModel.Screen.Metronome

    PlatformBackHandler(enabled = !isRootScreen) {
        appViewModel.navigateBack()
    }

    Box(modifier = Modifier
        .fillMaxSize()
        .background(Color.Black)
        .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top))
    ) {
        Image(
            painter = painterResource(Res.drawable.bg_studio),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alpha = 0.5f 
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.3f),
                            Color.Black.copy(alpha = 0.8f)
                        )
                    )
                )
        )

        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                if (isRootScreen) {
                    BottomAppBar(appViewModel, screen)
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (val s = screen) {
                    is AppViewModel.Screen.SongLibrary ->
                        SongLibraryScreen(appViewModel.songLibraryViewModel, appViewModel)

                    is AppViewModel.Screen.SongEditor ->
                        SongEditorScreen(
                            songId = s.songId.takeIf { it > 0 },
                            appViewModel = appViewModel,
                            onBack = appViewModel::navigateBack
                        )

                    is AppViewModel.Screen.StructureEditor ->
                        StructureEditorScreen(
                            songId = s.songId,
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

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        // ТВОЙ ФОН: bg_splash. Теперь он помещается целиком и прижат к низу.
        Image(
            painter = painterResource(Res.drawable.bg_splash), 
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit,
            alignment = Alignment.BottomCenter
        )
        
        Column(
            modifier = Modifier.fillMaxSize().padding(bottom = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Bottom
        ) {
            Text(
                "SetListGOAT",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Black,
                color = Color.White.copy(alpha = 0.8f),
                letterSpacing = 4.sp
            )
            Spacer(Modifier.height(16.dp))
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                color = MaterialTheme.colorScheme.primary,
                strokeWidth = 2.dp
            )
        }
    }
}

@Composable
private fun BottomAppBar(
    appViewModel: AppViewModel,
    currentScreen: AppViewModel.Screen
) {
    Surface(
        color = Color.Black.copy(alpha = 0.6f),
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
                    .height(80.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                navItems.forEach { item ->
                    val selected = when (currentScreen) {
                        is AppViewModel.Screen.SongLibrary -> item.screen is AppViewModel.Screen.SongLibrary
                        is AppViewModel.Screen.Setlists -> item.screen is AppViewModel.Screen.Setlists
                        is AppViewModel.Screen.Metronome -> item.screen is AppViewModel.Screen.Metronome
                        else -> false
                    }

                    Box(
                        modifier = Modifier
                            .width(120.dp)
                            .fillMaxHeight()
                            .clip(MaterialTheme.shapes.medium)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(color = MaterialTheme.colorScheme.primary),
                                onClick = { if (!selected) appViewModel.replace(item.screen) }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 64.dp, height = 32.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.3f) else Color.Transparent),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    item.icon,
                                    contentDescription = null,
                                    tint = if (selected) MaterialTheme.colorScheme.primary else Color.Gray
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) Color.White else Color.Gray,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }
    }
}
