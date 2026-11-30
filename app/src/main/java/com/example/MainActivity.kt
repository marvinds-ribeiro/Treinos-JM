package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.firebase.configureAppCheck
import com.example.data.firebase.signOutUser
import com.example.domain.GymEquipmentConfig
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ExerciseTutorScreen
import com.example.ui.screens.GymEquipmentScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.ProfilesScreen
import com.example.ui.screens.TrainScreen
import com.example.ui.screens.WorkoutDetailScreen
import com.example.ui.theme.ClinicalSage
import com.example.ui.theme.PaleMintContainer
import com.example.ui.theme.TreinosMvTheme
import com.example.ui.viewmodel.DataUiState
import com.example.ui.viewmodel.GenerationUiState
import com.example.ui.viewmodel.ImageGenUiState
import com.example.ui.viewmodel.TreinosViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1 (REQUIRED): Configure App Check with launch intent BEFORE setContent or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            TreinosMvTheme {
                TreinosMvRoot()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        configureAppCheck(this, intent)
    }
}

private enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    TRAIN("Treinar", Icons.Rounded.PlayCircle, Icons.Outlined.PlayCircleOutline),
    GYM("Academia", Icons.Rounded.FitnessCenter, Icons.Outlined.FitnessCenter),
    HISTORY("Histórico", Icons.Rounded.History, Icons.Outlined.History),
    PROFILES("Perfis", Icons.Rounded.People, Icons.Outlined.PeopleOutline)
}

@Composable
private fun TreinosMvRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = currentUser!!.uid
        val email = currentUser!!.email
        key(uid) {
            AuthenticatedAppShell(
                currentUserId = uid,
                userEmail = email,
                onSignedOut = { currentUser = null }
            )
        }
    }
}

@Composable
private fun AuthenticatedAppShell(
    currentUserId: String,
    userEmail: String?,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: TreinosViewModel = viewModel(
        key = currentUserId,
        factory = TreinosViewModel.provideFactory(context)
    )

    val profilesState by viewModel.profilesState.collectAsStateWithLifecycle()
    val gymEquipmentState by viewModel.gymEquipmentState.collectAsStateWithLifecycle()
    val workoutsState by viewModel.workoutsState.collectAsStateWithLifecycle()
    val sessionsState by viewModel.sessionsState.collectAsStateWithLifecycle()
    val activeProfile by viewModel.activeProfile.collectAsStateWithLifecycle()
    val generationState by viewModel.generationState.collectAsStateWithLifecycle()
    val swapState by viewModel.swapState.collectAsStateWithLifecycle()
    val imageGenMap by viewModel.imageGenMap.collectAsStateWithLifecycle()
    val customEquipAnalyzeState by viewModel.customEquipAnalyzeState.collectAsStateWithLifecycle()
    val pendingCreatedWorkouts by viewModel.pendingCreatedWorkouts.collectAsStateWithLifecycle()
    val coachState by viewModel.coachState.collectAsStateWithLifecycle()
    val setProgressMap by viewModel.setProgressMap.collectAsStateWithLifecycle()
    val restTimer by viewModel.restTimer.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(MainTab.TRAIN) }
    var activeWorkoutId by remember { mutableStateOf<String?>(null) }
    var activeExerciseIndex by remember { mutableStateOf<Int?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(bannerMessage) {
        val msg = bannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBannerMessage()
        }
    }

    // Automatically open newly generated workout plan
    LaunchedEffect(generationState) {
        if (generationState is GenerationUiState.Success) {
            activeWorkoutId = (generationState as GenerationUiState.Success).workoutId
            activeExerciseIndex = null
            viewModel.resetGenerationState()
        }
    }

    val profiles = (profilesState as? DataUiState.Success)?.data.orEmpty()
    val gymConfig = (gymEquipmentState as? DataUiState.Success)?.data ?: GymEquipmentConfig(userId = currentUserId)
    val workouts = (workoutsState as? DataUiState.Success)?.data.orEmpty()
    val sessions = (sessionsState as? DataUiState.Success)?.data.orEmpty()

    val selectedWorkout = workouts.firstOrNull { it.id == activeWorkoutId }
        ?: activeWorkoutId?.let { pendingCreatedWorkouts[it] }
    val selectedExercise = if (selectedWorkout != null && activeExerciseIndex != null) {
        selectedWorkout.exercises.getOrNull(activeExerciseIndex!!)
    } else null

    // Full-screen Exercise Tutor destination
    if (selectedWorkout != null && selectedExercise != null && activeExerciseIndex != null) {
        val sets = viewModel.getOrInitSets(selectedWorkout.id, selectedExercise)
        val plateKey = "${selectedWorkout.id}:${selectedExercise.exerciseId}"
        val plateState = imageGenMap[plateKey] ?: ImageGenUiState.Idle

        ExerciseTutorScreen(
            workout = selectedWorkout,
            exerciseIndex = activeExerciseIndex!!,
            exercise = selectedExercise,
            activeProfile = activeProfile ?: profiles.firstOrNull { it.id == selectedWorkout.profileId },
            sets = sets,
            restTimer = restTimer,
            imageGenState = plateState,
            swapState = swapState,
            coachState = coachState,
            onBack = { activeExerciseIndex = null },
            onToggleSet = { setIdx -> viewModel.toggleSetCompleted(selectedWorkout.id, selectedExercise, setIdx) },
            onAdjustLoad = { setIdx, delta -> viewModel.updateSetLoad(selectedWorkout.id, selectedExercise, setIdx, delta) },
            onAdjustReps = { setIdx, delta -> viewModel.updateSetReps(selectedWorkout.id, selectedExercise, setIdx, delta) },
            onStartTimer = { secs -> viewModel.startRestTimer(secs, selectedExercise.name) },
            onTogglePauseTimer = { viewModel.togglePauseRestTimer() },
            onAddTimerSeconds = { extra -> viewModel.addRestSeconds(extra) },
            onDismissTimer = { viewModel.dismissRestTimer() },
            onGenerateAiPlate = { viewModel.generateAnatomicalPlate(selectedWorkout, selectedExercise) },
            onSwapExercise = { reason ->
                val prof = activeProfile ?: profiles.firstOrNull { it.id == selectedWorkout.profileId }
                if (prof != null) {
                    viewModel.swapExerciseInWorkout(
                        workout = selectedWorkout,
                        profile = prof,
                        exerciseIndex = activeExerciseIndex!!,
                        reason = reason,
                        onSwapped = { viewModel.resetSwapState() }
                    )
                }
            },
            onAskCoach = { q ->
                val prof = activeProfile ?: profiles.firstOrNull { it.id == selectedWorkout.profileId }
                if (prof != null) {
                    viewModel.askBiomechanicsCoach(prof, selectedExercise, q)
                }
            },
            onResetCoach = { viewModel.resetCoachState() }
        )
        return
    }

    // Full-screen Workout Overview destination
    if (selectedWorkout != null) {
        WorkoutDetailScreen(
            workout = selectedWorkout,
            setProgressMap = setProgressMap,
            restTimer = restTimer,
            onBack = { activeWorkoutId = null },
            onOpenExercise = { idx -> activeExerciseIndex = idx },
            onDismissTimer = { viewModel.dismissRestTimer() },
            onFinishWorkout = { rpe, comfort, notes ->
                viewModel.completeWorkoutSession(
                    workout = selectedWorkout,
                    perceivedExertion = rpe,
                    comfortStatus = comfort,
                    notes = notes,
                    onComplete = {
                        activeWorkoutId = null
                        currentTab = MainTab.HISTORY
                    }
                )
            }
        )
        return
    }

    // Adaptive Root Tabs Shell (NavigationBar on Compact, NavigationRail on Expanded)
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ClinicalSage,
                                    selectedTextColor = ClinicalSage,
                                    indicatorColor = PaleMintContainer
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = Modifier.widthIn(max = 680.dp)

                    if (profilesState is DataUiState.Loading) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = ClinicalSage)
                        }
                    } else if (profilesState is DataUiState.Error) {
                        Surface(
                            modifier = Modifier.padding(24.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Text(
                                text = (profilesState as DataUiState.Error).message,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    } else {
                        when (currentTab) {
                            MainTab.TRAIN -> TrainScreen(
                                profiles = profiles,
                                activeProfile = activeProfile,
                                gymEquipment = gymConfig,
                                workouts = workouts,
                                generationState = generationState,
                                onSelectProfile = viewModel::selectProfile,
                                onGoToProfiles = { currentTab = MainTab.PROFILES },
                                onGoToEquipment = { currentTab = MainTab.GYM },
                                onGenerateWorkout = viewModel::generateWorkout,
                                onOpenWorkout = { plan -> activeWorkoutId = plan.id },
                                onDeleteWorkout = viewModel::deleteWorkout,
                                modifier = contentModifier
                            )

                            MainTab.GYM -> GymEquipmentScreen(
                                currentConfig = gymConfig,
                                customEquipAnalyzeState = customEquipAnalyzeState,
                                onSaveConfig = { cfg, silent -> viewModel.saveGymEquipment(cfg, silent) },
                                onAnalyzeCustomEquipment = { name, onAdded ->
                                    viewModel.analyzeAndAddCustomEquipment(name, onAdded)
                                },
                                onRemoveCustomEquipment = viewModel::removeCustomEquipment,
                                onResetAnalyzeState = viewModel::resetCustomEquipAnalyzeState,
                                modifier = contentModifier
                            )

                            MainTab.HISTORY -> HistoryScreen(
                                sessions = sessions,
                                activeProfile = activeProfile,
                                modifier = contentModifier
                            )

                            MainTab.PROFILES -> ProfilesScreen(
                                profiles = profiles,
                                activeProfile = activeProfile,
                                userEmail = userEmail,
                                onSelectProfile = viewModel::selectProfile,
                                onSaveProfile = { profile -> viewModel.saveProfile(profile) },
                                onDeleteProfile = viewModel::deleteProfile,
                                onSignOut = {
                                    signOutUser(
                                        credentialManager = credentialManager,
                                        scope = scope,
                                        onSignOutComplete = onSignedOut
                                    )
                                },
                                modifier = contentModifier
                            )
                        }
                    }
                }
            }
        }
    }
}
