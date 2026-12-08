package com.din.fitness.ui.navigation

import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.din.fitness.AppContainer
import com.din.fitness.ui.checkin.CheckInScreen
import com.din.fitness.ui.checkin.CheckInViewModel
import com.din.fitness.ui.community.CloudAccountScreen
import com.din.fitness.ui.community.CommunityFilter
import com.din.fitness.ui.community.CommunityScreen
import com.din.fitness.ui.community.CommunityViewModel
import com.din.fitness.ui.community.CreatePostScreen
import com.din.fitness.ui.profile.ProfileScreen
import com.din.fitness.ui.profile.ProfileViewModel
import com.din.fitness.ui.profile.TrendsScreen
import com.din.fitness.ui.theme.CoralPrimary
import com.din.fitness.ui.theme.CoralSoft
import com.din.fitness.ui.theme.InkMuted
import com.din.fitness.ui.theme.WarmBackground
import com.din.fitness.ui.theme.WarmSurface
import com.din.fitness.ui.today.TodayScreen
import com.din.fitness.ui.today.TodayViewModel
import com.din.fitness.ui.workout.WorkoutDetailScreen
import com.din.fitness.ui.workout.WorkoutScreen
import com.din.fitness.ui.workout.WorkoutSessionScreen
import com.din.fitness.ui.workout.WorkoutViewModel

private data class TopLevelTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val topLevelTabs = listOf(
    TopLevelTab("today", "今日", Icons.Rounded.WbSunny, Icons.Outlined.WbSunny),
    TopLevelTab("checkin", "打卡", Icons.Rounded.TaskAlt, Icons.Outlined.TaskAlt),
    TopLevelTab("workout", "训练", Icons.Rounded.FitnessCenter, Icons.Outlined.FitnessCenter),
    TopLevelTab("community", "社区", Icons.Rounded.Explore, Icons.Outlined.Explore),
    TopLevelTab("profile", "我的", Icons.Rounded.Person, Icons.Outlined.PersonOutline)
)

@Composable
fun DinAppRoot(container: AppContainer) {
    val navController = rememberNavController()
    val context = LocalContext.current

    val todayViewModel: TodayViewModel = viewModel(
        factory = TodayViewModel.factory(
            container.healthRepository,
            container.workoutRepository,
            container.profileRepository
        )
    )
    val checkInViewModel: CheckInViewModel = viewModel(
        factory = CheckInViewModel.factory(
            container.checkInRepository,
            container.healthRepository,
            container.profileRepository,
            container.preferences
        )
    )
    val workoutViewModel: WorkoutViewModel = viewModel(
        factory = WorkoutViewModel.factory(container.workoutRepository)
    )
    val communityViewModel: CommunityViewModel = viewModel(
        factory = CommunityViewModel.factory(
            container.communityRepository,
            container.preferences,
            container.apiClient
        )
    )
    val profileViewModel: ProfileViewModel = viewModel(
        factory = ProfileViewModel.factory(
            container.profileRepository,
            container.healthRepository,
            container.workoutRepository,
            container.communityRepository
        )
    )

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomBar = topLevelTabs.any { it.route == currentRoute }

    fun navigateTopTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openCreatePost(tag: String? = null) {
        val encoded = Uri.encode(tag.orEmpty())
        navController.navigate("create_post?tag=$encoded")
    }

    Scaffold(
        containerColor = WarmBackground,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = WarmSurface,
                    tonalElevation = 0.dp
                ) {
                    topLevelTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateTopTab(tab.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = CoralPrimary,
                                selectedTextColor = CoralPrimary,
                                indicatorColor = CoralSoft,
                                unselectedIconColor = InkMuted,
                                unselectedTextColor = InkMuted
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            NavHost(
                navController = navController,
                startDestination = "today"
            ) {
                composable("today") {
                    TodayScreen(
                        viewModel = todayViewModel,
                        onGoWorkout = { navigateTopTab("workout") },
                        onGoTrends = { navController.navigate("trends") },
                        onGoProfile = { navigateTopTab("profile") },
                        onShareCheckIn = { tag -> openCreatePost(tag) }
                    )
                }

                composable("checkin") {
                    CheckInScreen(
                        viewModel = checkInViewModel,
                        onShareToCommunity = { badge -> openCreatePost(badge) }
                    )
                }

                composable("workout") {
                    WorkoutScreen(
                        viewModel = workoutViewModel,
                        onOpenCourse = { courseId ->
                            navController.navigate("workout_detail/$courseId")
                        },
                        onStartSession = { courseId ->
                            navController.navigate("workout_session/$courseId")
                        }
                    )
                }

                composable(
                    route = "workout_detail/{courseId}",
                    arguments = listOf(navArgument("courseId") { type = NavType.StringType })
                ) { entry ->
                    val courseId = entry.arguments?.getString("courseId").orEmpty()
                    val course = workoutViewModel.getCourseById(courseId)
                    WorkoutDetailScreen(
                        course = course,
                        onBack = { navController.popBackStack() },
                        onStartSession = { navController.navigate("workout_session/${course.id}") }
                    )
                }

                composable(
                    route = "workout_session/{courseId}",
                    arguments = listOf(navArgument("courseId") { type = NavType.StringType })
                ) { entry ->
                    val courseId = entry.arguments?.getString("courseId").orEmpty()
                    val course = workoutViewModel.getCourseById(courseId)
                    WorkoutSessionScreen(
                        course = course,
                        onFinishSave = { actualMins ->
                            workoutViewModel.logCompletedWorkout(course, actualMins)
                        },
                        onShareToCommunity = { badge ->
                            navController.popBackStack("workout", inclusive = false)
                            openCreatePost(badge)
                        },
                        onExit = { navController.popBackStack() }
                    )
                }

                composable("community") {
                    CommunityScreen(
                        viewModel = communityViewModel,
                        onCreatePost = { openCreatePost(null) },
                        onOpenCloudAccount = { navController.navigate("cloud_account") }
                    )
                }

                composable("cloud_account") {
                    CloudAccountScreen(
                        preferences = container.preferences,
                        apiClient = container.apiClient,
                        profileRepository = container.profileRepository,
                        onConnectedAndRefresh = { communityViewModel.refreshFromCloud() },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(
                    route = "create_post?tag={tag}",
                    arguments = listOf(navArgument("tag") {
                        type = NavType.StringType
                        defaultValue = ""
                    })
                ) { entry ->
                    val prefilled = entry.arguments?.getString("tag").orEmpty()
                    CreatePostScreen(
                        prefilledTag = prefilled.ifBlank { null },
                        onBack = { navController.popBackStack() },
                        onPublish = { content, imageUri, tag ->
                            communityViewModel.createPost(context, content, imageUri, tag) { err ->
                                if (err != null) {
                                    Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                                } else {
                                    navController.popBackStack()
                                    navigateTopTab("community")
                                }
                            }
                        }
                    )
                }

                composable("profile") {
                    ProfileScreen(
                        viewModel = profileViewModel,
                        onOpenTrends = { navController.navigate("trends") },
                        onOpenSavedPosts = {
                            communityViewModel.setFilter(CommunityFilter.SAVED)
                            navigateTopTab("community")
                        },
                        onOpenCloudAccount = { navController.navigate("cloud_account") }
                    )
                }

                composable("trends") {
                    TrendsScreen(
                        viewModel = profileViewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}
