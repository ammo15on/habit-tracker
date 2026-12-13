package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.ui.HabitViewModel
import com.example.ui.components.HamburgerMenuDialog
import com.example.ui.screens.DetailScreen
import com.example.ui.screens.FullScreenNotesHubDialog
import com.example.ui.screens.PlanScreen
import com.example.ui.screens.TrackerScreen
import com.example.ui.theme.MyApplicationTheme
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class MainNavigationTab(val title: String, val icon: ImageVector) {
  TRACKER("Tracker", Icons.Default.CheckCircle),
  PLAN("Planner", Icons.Default.CalendarMonth),
  DETAIL("NEET & AI", Icons.Default.Analytics)
}

class MainActivity : ComponentActivity() {
  private val viewModel: HabitViewModel by viewModels {
    val db = com.example.data.db.AppDatabase.getDatabase(applicationContext)
    val repo = com.example.data.repository.HabitRepository(db.habitDao())
    val themePrefs = com.example.util.ThemePreferences(applicationContext)
    val goalPrefs = com.example.util.GoalPreferences(applicationContext)
    HabitViewModel.provideFactory(repo, themePrefs, goalPrefs, applicationContext)
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    // Request notification permission for live tracking on Android 13+
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
      if (androidx.core.content.ContextCompat.checkSelfPermission(
          this,
          android.Manifest.permission.POST_NOTIFICATIONS
        ) != android.content.pm.PackageManager.PERMISSION_GRANTED
      ) {
        requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 101)
      }
    }

    setContent {
      val customColorHex by viewModel.selectedColorHex.collectAsStateWithLifecycle()
      val customFontHex by viewModel.selectedFontHex.collectAsStateWithLifecycle()
      val currentBgUri by viewModel.selectedBackgroundImageUri.collectAsStateWithLifecycle()
      val currentUiOpacity by viewModel.selectedUiOpacity.collectAsStateWithLifecycle()
      val currentTextScale by viewModel.selectedTextSizeScale.collectAsStateWithLifecycle()
      val isHamburgerOpen by viewModel.isHamburgerOpen.collectAsStateWithLifecycle()
      val notesLaunchRequest by viewModel.notesLaunchRequest.collectAsStateWithLifecycle()

      var currentTab by remember { mutableStateOf(MainNavigationTab.TRACKER) }

      MyApplicationTheme(
        uiHex = customColorHex,
        textHex = customFontHex,
        textSizeScale = currentTextScale
      ) {
        Surface(
          modifier = Modifier.fillMaxSize(),
          color = MaterialTheme.colorScheme.background
        ) {
          val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
          val coroutineScope = rememberCoroutineScope()

          // Sync state from ViewModel -> DrawerState
          LaunchedEffect(isHamburgerOpen) {
            if (isHamburgerOpen) {
              drawerState.open()
            } else {
              drawerState.close()
            }
          }

          // Sync state from DrawerState -> ViewModel
          LaunchedEffect(drawerState.currentValue) {
            if (drawerState.currentValue == DrawerValue.Open) {
              viewModel.openHamburger()
            } else {
              viewModel.closeHamburger()
            }
          }

          ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = true,
            drawerContent = {
              Box(
                modifier = Modifier
                  .width(360.dp)
                  .fillMaxHeight()
              ) {
                HamburgerMenuDialog(
                  viewModel = viewModel,
                  onDismiss = {
                    coroutineScope.launch { drawerState.close() }
                  }
                )
              }
            }
          ) {
            Box(
              modifier = Modifier.fillMaxSize()
            ) {
              // Optional Background Wallpaper
              if (!currentBgUri.isNullOrBlank()) {
                AsyncImage(
                  model = currentBgUri,
                  contentDescription = null,
                  modifier = Modifier.fillMaxSize(),
                  contentScale = ContentScale.Crop
                )
                Box(
                  modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF090B10).copy(alpha = currentUiOpacity.coerceIn(0.2f, 0.95f)))
                )
              }

              MainAppScaffold(
                viewModel = viewModel,
                currentTab = currentTab,
                onTabSelected = { currentTab = it }
              )
            }
          }

          notesLaunchRequest?.let { req ->
            FullScreenNotesHubDialog(
              viewModel = viewModel,
              launchRequest = req,
              onDismiss = { viewModel.closeFullScreenNotes() }
            )
          }
        }
      }
    }
  }
}

@Composable
fun MainAppScaffold(
  viewModel: HabitViewModel,
  currentTab: MainNavigationTab,
  onTabSelected: (MainNavigationTab) -> Unit
) {
  val isBottomBarVisible by viewModel.isBottomBarVisible.collectAsStateWithLifecycle()
  val currentUiOpacity by viewModel.selectedUiOpacity.collectAsStateWithLifecycle()

  Scaffold(
    bottomBar = {
      AnimatedVisibility(
        visible = isBottomBarVisible,
        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
      ) {
        val navBgColor = Color(0xFF131722).copy(alpha = currentUiOpacity.coerceIn(0.15f, 0.98f))
        val navBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(
          alpha = (currentUiOpacity * 0.45f).coerceIn(0.10f, 0.55f)
        )

        Surface(
          modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("bottom_nav_bar"),
          shape = RoundedCornerShape(24.dp),
          color = navBgColor,
          tonalElevation = (4 * currentUiOpacity).dp,
          shadowElevation = (6 * currentUiOpacity).dp,
          border = androidx.compose.foundation.BorderStroke(1.dp, navBorderColor)
        ) {
          NavigationBar(
            containerColor = Color.Transparent,
            tonalElevation = 0.dp,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
          ) {
            MainNavigationTab.entries.forEach { tab ->
              val isSelected = currentTab == tab
              NavigationBarItem(
                selected = isSelected,
                onClick = {
                  viewModel.setBarsVisible(true)
                  onTabSelected(tab)
                },
                icon = {
                  Icon(
                    tab.icon,
                    contentDescription = tab.title
                  )
                },
                label = {
                  Text(
                    tab.title,
                    fontSize = 11.sp,
                    fontWeight = if (isSelected) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.Normal
                  )
                },
                colors = NavigationBarItemDefaults.colors(
                  indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                  selectedIconColor = MaterialTheme.colorScheme.primary,
                  unselectedIconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                  selectedTextColor = MaterialTheme.colorScheme.primary,
                  unselectedTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
              )
            }
          }
        }
      }
    },
    containerColor = Color.Transparent
  ) { padding ->
    var composedTabs by remember { mutableStateOf(setOf(currentTab)) }
    LaunchedEffect(currentTab) {
      if (currentTab !in composedTabs) {
        composedTabs = composedTabs + currentTab
      }
    }
    LaunchedEffect(Unit) {
      delay(160L)
      composedTabs = composedTabs + MainNavigationTab.PLAN
      delay(120L)
      composedTabs = composedTabs + MainNavigationTab.DETAIL
    }

    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(padding)
    ) {
      MainNavigationTab.entries.forEach { tab ->
        if (tab in composedTabs) {
          val isSelected = currentTab == tab
          Box(
            modifier = Modifier
              .fillMaxSize()
              .zIndex(if (isSelected) 1f else 0f)
              .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                layout(placeable.width, placeable.height) {
                  if (isSelected) {
                    placeable.placeRelative(0, 0)
                  }
                }
              }
              .focusProperties { canFocus = isSelected }
              .then(if (!isSelected) Modifier.clearAndSetSemantics {} else Modifier)
          ) {
            when (tab) {
              MainNavigationTab.TRACKER -> TrackerScreen(viewModel = viewModel)
              MainNavigationTab.PLAN -> PlanScreen(
                viewModel = viewModel,
                onJumpToTask = { task ->
                  viewModel.setSelectedDate(task.date)
                  onTabSelected(MainNavigationTab.TRACKER)
                }
              )
              MainNavigationTab.DETAIL -> DetailScreen(
                viewModel = viewModel,
                onNavigateToDate = { date ->
                  viewModel.setSelectedDate(date)
                  onTabSelected(MainNavigationTab.TRACKER)
                }
              )
            }
          }
        }
      }
    }
  }
}
