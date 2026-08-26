package com.adityaverma.liftify.navigation

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.adityaverma.liftify.LiftifySplashScreen
import com.adityaverma.liftify.auth.data.repository.AuthRepositoryImpl
import com.adityaverma.liftify.auth.domain.repository.AuthRepository
import com.adityaverma.liftify.auth.presentation.forgotpassword.ForgotPasswordScreen
import com.adityaverma.liftify.auth.presentation.forgotpassword.ForgotPasswordViewModel
import com.adityaverma.liftify.auth.presentation.login.LoginScreen
import com.adityaverma.liftify.auth.presentation.login.LoginViewModel
import com.adityaverma.liftify.auth.presentation.register.RegisterScreen
import com.adityaverma.liftify.auth.presentation.register.RegisterViewModel
import com.adityaverma.liftify.health.data.repository.HealthConnectRepositoryImpl
import com.adityaverma.liftify.health.domain.repository.HealthConnectRepository
import com.adityaverma.liftify.health.presentation.screens.HealthConnectSettingsScreen
import com.adityaverma.liftify.health.presentation.viewmodel.HealthConnectViewModel
import com.adityaverma.liftify.profile.data.repository.FirestoreUserProfileRepository
import com.adityaverma.liftify.profile.presentation.screens.EditProfileScreen
import com.adityaverma.liftify.screens.dashboard.DashboardTabScreen
import com.adityaverma.liftify.screens.home.HomeViewModel
import com.adityaverma.liftify.screens.profile.ProfileScreen
import com.adityaverma.liftify.screens.profile.ProfileViewModel
import com.adityaverma.liftify.screens.settings.SettingsScreen
import com.adityaverma.liftify.screens.settings.viewmodel.SettingsViewModel
import com.adityaverma.liftify.screens.welcome.WelcomeScreen
import com.adityaverma.liftify.screens.workout_tab.WorkoutTabScreen
import com.adityaverma.liftify.settings.data.repository.SharedPreferencesSettingsRepository
import com.adityaverma.liftify.settings.domain.repository.SettingsRepository
import com.adityaverma.liftify.ui.LiftifyViewModelFactory
import com.adityaverma.liftify.workout.data.repository.FirestoreWorkoutRepository
import com.adityaverma.liftify.workout.data.repository.MockExerciseRepository
import com.adityaverma.liftify.workout.data.repository.MockWorkoutRepository
import com.adityaverma.liftify.workout.data.repository.SyncWorkoutRepository
import com.adityaverma.liftify.workout.domain.model.Exercise
import com.adityaverma.liftify.workout.domain.model.Routine
import com.adityaverma.liftify.workout.domain.repository.WorkoutRepository
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.adityaverma.liftify.workout.presentation.active.ActiveWorkoutBar
import com.adityaverma.liftify.workout.presentation.active.ActiveWorkoutScreen
import com.adityaverma.liftify.workout.presentation.active.WorkoutSummaryScreen
import com.adityaverma.liftify.workout.presentation.active.WorkoutViewModel
import com.adityaverma.liftify.workout.presentation.exercise.ExerciseDetailScreen
import com.adityaverma.liftify.workout.presentation.exercise.ExerciseListScreen
import com.adityaverma.liftify.workout.presentation.exercise.ExerciseViewModel
import com.adityaverma.liftify.workout.presentation.history.HistoryScreen
import com.adityaverma.liftify.workout.presentation.history.HistoryViewModel
import com.adityaverma.liftify.workout.presentation.history.WorkoutDetailScreen
import com.adityaverma.liftify.workout.presentation.history.WorkoutDetailViewModel
import com.adityaverma.liftify.workout.presentation.routine.RoutineDetailScreen
import com.adityaverma.liftify.workout.presentation.routine.RoutineEditorScreen
import com.adityaverma.liftify.workout.presentation.routine.RoutineSearchScreen
import com.adityaverma.liftify.workout.presentation.routine.RoutineViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val SplashDelayMillis = 1_500L

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LiftifyNavHost(
    navController: NavHostController = rememberNavController(),
    startDestination: String = LiftifyRoute.Splash
) {
    val context = LocalContext.current
    val authRepository = remember { AuthRepositoryImpl() }
    val settingsRepository = remember { SharedPreferencesSettingsRepository(context) }
    val userProfileRepository = remember { 
        FirestoreUserProfileRepository(
            FirebaseFirestore.getInstance(),
            FirebaseStorage.getInstance()
        ) 
    }
    
    // Workout Repositories
    val exerciseRepository = remember { MockExerciseRepository(context) }
    val localWorkoutRepository = remember { MockWorkoutRepository(context) }
    val firestoreWorkoutRepository = remember { FirestoreWorkoutRepository(FirebaseFirestore.getInstance()) }
    val workoutRepository = remember { 
        SyncWorkoutRepository(
            localWorkoutRepository,
            firestoreWorkoutRepository,
            authRepository
        )
    }
    val healthConnectRepository = remember { HealthConnectRepositoryImpl(context) }

    val liftifyViewModelFactory = remember(workoutRepository) { 
        LiftifyViewModelFactory(authRepository, userProfileRepository, settingsRepository, workoutRepository) 
    }

    // Added Exercises for Routine Editor (Shared state for navigation)
    val addedExercises = remember { mutableStateListOf<Exercise>() }
    val routineName = remember { mutableStateOf("") }
    val editingRoutineId = remember { mutableStateOf<String?>(null) }

    val workoutViewModel: WorkoutViewModel = viewModel(factory = liftifyViewModelFactory)

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val currentRoute = currentDestination?.route

    // Pager state for the 3 main tabs
    val pagerState = rememberPagerState(pageCount = { 3 })
    val coroutineScope = rememberCoroutineScope()

    val workoutUiState by workoutViewModel.uiState.collectAsState()
    var showDiscardWorkoutDialog by remember { mutableStateOf(false) }

    // Control Bottom Bar visibility
    val hideBottomBarRoutes = listOf(
        LiftifyRoute.Splash, 
        LiftifyRoute.Welcome, 
        LiftifyRoute.Login, 
        LiftifyRoute.Register, 
        LiftifyRoute.ForgotPassword,
        LiftifyRoute.ActiveWorkout
    )
    val showBottomBar = currentRoute != null && currentRoute !in hideBottomBarRoutes
    val showActiveWorkoutBar = workoutUiState.isActive && currentRoute != LiftifyRoute.ActiveWorkout

    Scaffold(
        bottomBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (showActiveWorkoutBar) {
                    ActiveWorkoutBar(
                        workoutName = workoutUiState.name,
                        durationSeconds = workoutUiState.durationSeconds,
                        currentExerciseName = workoutUiState.exercises.lastOrNull()?.exercise?.name,
                        onClick = { 
                            navController.navigate(LiftifyRoute.ActiveWorkout) {
                                launchSingleTop = true
                            }
                        },
                        onDeleteClick = { showDiscardWorkoutDialog = true }
                    )
                }

                AnimatedVisibility(
                    visible = showBottomBar,
                    enter = fadeIn() + expandVertically(expandFrom = Alignment.Bottom),
                    exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Bottom)
                ) {
                    NavigationBar {
                        val tabs = listOf(
                            Triple(Icons.Default.Home, "Home", 0),
                            Triple(Icons.Default.FitnessCenter, "Workout", 1),
                            Triple(Icons.Default.Person, "Profile", 2)
                        )
                        
                        tabs.forEach { (icon, label, index) ->
                            NavigationBarItem(
                                icon = { Icon(icon, contentDescription = label) },
                                label = { Text(label) },
                                selected = currentRoute == LiftifyRoute.Main && pagerState.currentPage == index,
                                onClick = {
                                    if (currentRoute != LiftifyRoute.Main) {
                                        navController.navigate(LiftifyRoute.Main) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                    if (pagerState.currentPage != index) {
                                        coroutineScope.launch {
                                            pagerState.scrollToPage(index)
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            enterTransition = {
                slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(300))
            },
            exitTransition = {
                slideOutHorizontally(targetOffsetX = { -it / 4 }, animationSpec = tween(300))
            },
            popEnterTransition = {
                slideInHorizontally(initialOffsetX = { -it / 4 }, animationSpec = tween(300))
            },
            popExitTransition = {
                slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(300))
            }
        ) {
            composable(LiftifyRoute.Splash) {
                val isAuthenticatedState by authRepository.isAuthenticated.collectAsState(initial = null)
                
                LaunchedEffect(isAuthenticatedState) {
                    if (isAuthenticatedState != null) {
                        delay(SplashDelayMillis)
                        val targetRoute = if (isAuthenticatedState == true) LiftifyRoute.Main else LiftifyRoute.Welcome
                        navController.navigate(targetRoute) {
                            popUpTo(LiftifyRoute.Splash) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                }
                LiftifySplashScreen()
            }

            composable(LiftifyRoute.Welcome) {
                val loginViewModel: LoginViewModel = viewModel(factory = liftifyViewModelFactory)
                WelcomeScreen(
                    onGoogleSignInSuccess = { idToken ->
                        loginViewModel.onGoogleSignInResult(idToken)
                        navController.navigate(LiftifyRoute.Main) {
                            launchSingleTop = true
                            popUpTo(LiftifyRoute.Welcome) { inclusive = true }
                        }
                    },
                    onGoogleSignInError = { _ ->
                        navController.navigate(LiftifyRoute.Login)
                    },
                    onContinueWithEmail = {
                        navController.navigate(LiftifyRoute.Login)
                    },
                    onLoginClick = {
                        navController.navigate(LiftifyRoute.Login)
                    },
                    onTestLoginClick = {
                        loginViewModel.onTestLoginClick {
                            navController.navigate(LiftifyRoute.Main) {
                                launchSingleTop = true
                                popUpTo(LiftifyRoute.Welcome) { inclusive = true }
                            }
                        }
                    }
                )
            }

            composable(LiftifyRoute.Main) {
                MainPagerScreen(
                    pagerState = pagerState,
                    workoutRepository = workoutRepository,
                    settingsRepository = settingsRepository,
                    liftifyViewModelFactory = liftifyViewModelFactory,
                    onHistoryClick = { navController.navigate(LiftifyRoute.History) },
                    onSettingsClick = { navController.navigate(LiftifyRoute.Settings) },
                    onEditProfileClick = { navController.navigate(LiftifyRoute.EditProfile) },
                    onStartEmptyWorkout = {
                        if (workoutViewModel.uiState.value.isActive) {
                            navController.navigate(LiftifyRoute.ActiveWorkout)
                        } else {
                            workoutViewModel.startWorkout("New Workout", emptyList())
                            navController.navigate(LiftifyRoute.ActiveWorkout)
                        }
                    },
                    onRoutineClick = { routineId ->
                        navController.navigate(LiftifyRoute.RoutineDetail.replace("{routineId}", routineId))
                    },
                    onPlayRoutineClick = { routine ->
                        if (workoutViewModel.uiState.value.isActive) {
                            navController.navigate(LiftifyRoute.ActiveWorkout)
                        } else {
                            workoutViewModel.startWorkout(routine.name, routine.exercises)
                            navController.navigate(LiftifyRoute.ActiveWorkout)
                        }
                    },
                    onCreateRoutineClick = {
                        addedExercises.clear()
                        routineName.value = ""
                        editingRoutineId.value = null
                        navController.navigate(LiftifyRoute.RoutineEditor)
                    },
                    onRoutineSearchClick = {
                        navController.navigate(LiftifyRoute.RoutineSearch)
                    }
                )
            }

            composable(LiftifyRoute.RoutineSearch) {
                val routineViewModel: RoutineViewModel = viewModel(factory = object : androidx.lifecycle.ViewModelProvider.Factory {
                    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                        return RoutineViewModel(workoutRepository) as T
                    }
                })
                RoutineSearchScreen(
                    viewModel = routineViewModel,
                    onRoutineClick = { routineId ->
                        navController.navigate(LiftifyRoute.RoutineDetail.replace("{routineId}", routineId))
                    },
                    onPlayRoutineClick = { routine ->
                        if (workoutViewModel.uiState.value.isActive) {
                            navController.navigate(LiftifyRoute.ActiveWorkout)
                        } else {
                            workoutViewModel.startWorkout(routine.name, routine.exercises)
                            navController.navigate(LiftifyRoute.ActiveWorkout)
                        }
                    },
                    onBackClick = {
                        navController.popBackStack()
                    }
                )
            }

            composable(LiftifyRoute.Login) {
                val viewModel: LoginViewModel = viewModel(factory = liftifyViewModelFactory)
                LoginScreen(
                    viewModel = viewModel,
                    onLoginSuccess = {
                        navController.navigate(LiftifyRoute.Main) {
                            popUpTo(LiftifyRoute.Welcome) { inclusive = true }
                        }
                    },
                    onForgotPasswordClick = {
                        navController.navigate(LiftifyRoute.ForgotPassword)
                    },
                    onSignUpClick = {
                        navController.navigate(LiftifyRoute.Register)
                    }
                )
            }
            
            // ... rest of the routes remain as separate root destinations
            composable(LiftifyRoute.Register) {
                val viewModel: RegisterViewModel = viewModel(factory = liftifyViewModelFactory)
                RegisterScreen(
                    viewModel = viewModel,
                    onRegisterSuccess = {
                        navController.navigate(LiftifyRoute.Main) {
                            popUpTo(LiftifyRoute.Welcome) { inclusive = true }
                        }
                    },
                    onLoginClick = {
                        navController.popBackStack()
                    }
                )
            }
            composable(LiftifyRoute.ForgotPassword) {
                val viewModel: ForgotPasswordViewModel = viewModel(factory = liftifyViewModelFactory)
                ForgotPasswordScreen(
                    viewModel = viewModel,
                    onBackToLoginClick = {
                        navController.popBackStack()
                    }
                )
            }
            
            composable(LiftifyRoute.Settings) {
                val settingsViewModel: SettingsViewModel = viewModel(factory = object : androidx.lifecycle.ViewModelProvider.Factory {
                    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                        return SettingsViewModel(
                            SharedPreferencesSettingsRepository(context),
                            authRepository,
                            healthConnectRepository
                        ) as T
                    }
                })
                val currentUser by authRepository.currentUser.collectAsState(initial = null)
                SettingsScreen(
                    viewModel = settingsViewModel,
                    onBackClick = {
                        navController.popBackStack()
                    },
                    onHealthConnectClick = {
                        navController.navigate(LiftifyRoute.HealthConnectSettings)
                    },
                    onAccountClick = {
                        if (currentUser == null) {
                            navController.navigate(LiftifyRoute.Welcome)
                        } else {
                            navController.navigate(LiftifyRoute.EditProfile)
                        }
                    }
                )
            }

            composable(LiftifyRoute.EditProfile) {
                val profileViewModel: ProfileViewModel = viewModel(factory = liftifyViewModelFactory)
                EditProfileScreen(
                    viewModel = profileViewModel,
                    onBackClick = {
                        navController.popBackStack()
                    }
                )
            }

            composable(LiftifyRoute.HealthConnectSettings) {
                val healthConnectViewModel: HealthConnectViewModel = viewModel(factory = object : androidx.lifecycle.ViewModelProvider.Factory {
                    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                        return HealthConnectViewModel(healthConnectRepository) as T
                    }
                })
                HealthConnectSettingsScreen(
                    viewModel = healthConnectViewModel,
                    onBackClick = {
                        navController.popBackStack()
                    }
                )
            }

            composable(LiftifyRoute.History) {
                val historyViewModel: HistoryViewModel = viewModel(factory = object : androidx.lifecycle.ViewModelProvider.Factory {
                    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                        return HistoryViewModel(workoutRepository, settingsRepository) as T
                    }
                })
                HistoryScreen(
                    viewModel = historyViewModel,
                    onBackClick = { navController.popBackStack() },
                    onWorkoutClick = { workoutId ->
                        navController.navigate(LiftifyRoute.WorkoutDetail.replace("{workoutId}", workoutId))
                    }
                )
            }

            composable(LiftifyRoute.WorkoutDetail) { backStackEntry ->
                val workoutId = backStackEntry.arguments?.getString("workoutId") ?: return@composable
                val workoutDetailViewModel: WorkoutDetailViewModel = viewModel(factory = object : androidx.lifecycle.ViewModelProvider.Factory {
                    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                        return WorkoutDetailViewModel(workoutRepository, workoutId) as T
                    }
                })
                WorkoutDetailScreen(
                    viewModel = workoutDetailViewModel,
                    onBackClick = { navController.popBackStack() }
                )
            }

            composable(LiftifyRoute.RoutineEditor) {
                val routineViewModel: RoutineViewModel = viewModel(factory = object : androidx.lifecycle.ViewModelProvider.Factory {
                    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                        return RoutineViewModel(workoutRepository) as T
                    }
                })
                RoutineEditorScreen(
                    title = if (editingRoutineId.value == null) "Create Routine" else "Edit Routine",
                    routineName = routineName.value,
                    onNameChange = { routineName.value = it },
                    onSave = { name, exercises ->
                        routineViewModel.saveRoutine(editingRoutineId.value, name, exercises)
                        navController.popBackStack()
                    },
                    onBackClick = { navController.popBackStack() },
                    onAddExerciseClick = {
                        navController.navigate("exercise_list?from=routine")
                    },
                    addedExercises = addedExercises,
                    onRemoveExercise = { addedExercises.remove(it) }
                )
            }

            composable(LiftifyRoute.RoutineDetail) { backStackEntry ->
                val routineId = backStackEntry.arguments?.getString("routineId") ?: return@composable
                RoutineDetailScreen(
                    routineId = routineId,
                    workoutRepository = workoutRepository,
                    onBackClick = { navController.popBackStack() },
                    onEditClick = { routine ->
                        editingRoutineId.value = routine.id
                        routineName.value = routine.name
                        addedExercises.clear()
                        addedExercises.addAll(routine.exercises)
                        navController.navigate(LiftifyRoute.RoutineEditor)
                    },
                    onStartWorkout = { routine ->
                        if (workoutViewModel.uiState.value.isActive) {
                            navController.navigate(LiftifyRoute.ActiveWorkout)
                        } else {
                            workoutViewModel.startWorkout(routine.name, routine.exercises)
                            navController.navigate(LiftifyRoute.ActiveWorkout)
                        }
                    }
                )
            }

            composable(
                route = LiftifyRoute.ExerciseList,
                arguments = listOf(navArgument("from") { defaultValue = "" })
            ) { backStackEntry ->
                val from = backStackEntry.arguments?.getString("from") ?: ""
                val exerciseViewModel: ExerciseViewModel = viewModel(factory = object : androidx.lifecycle.ViewModelProvider.Factory {
                    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                        return ExerciseViewModel(exerciseRepository) as T
                    }
                })
                ExerciseListScreen(
                    viewModel = exerciseViewModel,
                    onBackClick = { navController.popBackStack() },
                    onCreateExerciseClick = { /* TODO: Implement Create Exercise */ },
                    onInfoClick = { exerciseId ->
                        navController.navigate(LiftifyRoute.ExerciseDetail.replace("{exerciseId}", exerciseId))
                    },
                    onExerciseClick = { exerciseId ->
                        val exercise = exerciseViewModel.exercises.value.find { it.id == exerciseId }
                        
                        if (exercise != null) {
                            if (from == "routine") {
                                addedExercises.add(exercise)
                                navController.popBackStack()
                            } else if (from == "workout") {
                                workoutViewModel.addExercise(exercise)
                                navController.popBackStack()
                            }
                        }
                    }
                )
            }

            composable(LiftifyRoute.ExerciseDetail) { backStackEntry ->
                val exerciseId = backStackEntry.arguments?.getString("exerciseId") ?: return@composable
                ExerciseDetailScreen(
                    exerciseId = exerciseId,
                    exerciseRepository = exerciseRepository,
                    onBackClick = { navController.popBackStack() }
                )
            }

            composable(LiftifyRoute.ActiveWorkout) {
                ActiveWorkoutScreen(
                    viewModel = workoutViewModel,
                    onFinishWorkout = { workoutId ->
                        navController.navigate(LiftifyRoute.WorkoutSummary.replace("{workoutId}", workoutId)) {
                            popUpTo(LiftifyRoute.Main)
                        }
                    },
                    onAddExerciseClick = {
                        navController.navigate("exercise_list?from=workout")
                    },
                    onBackClick = {
                        navController.popBackStack()
                    }
                )
            }

            composable(LiftifyRoute.WorkoutSummary) { backStackEntry ->
                val workoutId = backStackEntry.arguments?.getString("workoutId") ?: return@composable
                WorkoutSummaryScreen(
                    workoutId = workoutId,
                    workoutRepository = workoutRepository,
                    onDoneClick = {
                        workoutViewModel.resetState(context)
                        navController.navigate(LiftifyRoute.Main) {
                            popUpTo(LiftifyRoute.Main) { inclusive = true }
                        }
                    }
                )
            }
        }
    }
    if (showDiscardWorkoutDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardWorkoutDialog = false },
            title = { Text("Discard Workout?") },
            text = { Text("Are you sure you want to discard your current workout?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        workoutViewModel.resetState(context)
                        showDiscardWorkoutDialog = false
                        // Navigate back to Main screen after discarding
                        navController.navigate(LiftifyRoute.Main) {
                            popUpTo(LiftifyRoute.Main) { inclusive = true }
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Discard")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardWorkoutDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MainPagerScreen(
    pagerState: androidx.compose.foundation.pager.PagerState,
    workoutRepository: WorkoutRepository,
    settingsRepository: SettingsRepository,
    liftifyViewModelFactory: LiftifyViewModelFactory,
    onHistoryClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onEditProfileClick: () -> Unit,
    onStartEmptyWorkout: () -> Unit,
    onRoutineClick: (String) -> Unit,
    onPlayRoutineClick: (Routine) -> Unit,
    onCreateRoutineClick: () -> Unit,
    onRoutineSearchClick: () -> Unit
) {
    HorizontalPager(
        state = pagerState,
        modifier = Modifier.fillMaxSize(),
        beyondViewportPageCount = 2,
        userScrollEnabled = true
    ) { page ->
        when (page) {
            0 -> {
                val homeViewModel: HomeViewModel = viewModel(factory = object : androidx.lifecycle.ViewModelProvider.Factory {
                    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                        return HomeViewModel(workoutRepository, settingsRepository) as T
                    }
                })
                DashboardTabScreen(
                    viewModel = homeViewModel,
                    onHistoryClick = onHistoryClick
                )
            }
            1 -> {
                val routineViewModel: RoutineViewModel = viewModel(factory = object : androidx.lifecycle.ViewModelProvider.Factory {
                    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                        return RoutineViewModel(workoutRepository) as T
                    }
                })
                WorkoutTabScreen(
                    viewModel = routineViewModel,
                    onStartEmptyWorkout = onStartEmptyWorkout,
                    onRoutineClick = onRoutineClick,
                    onPlayRoutineClick = onPlayRoutineClick,
                    onCreateRoutineClick = onCreateRoutineClick,
                    onRoutineSearchClick = onRoutineSearchClick
                )
            }
            2 -> {
                val profileViewModel: ProfileViewModel = viewModel(factory = liftifyViewModelFactory)
                ProfileScreen(
                    viewModel = profileViewModel,
                    onSettingsClick = onSettingsClick,
                    onEditProfileClick = onEditProfileClick
                )
            }
        }
    }
}
