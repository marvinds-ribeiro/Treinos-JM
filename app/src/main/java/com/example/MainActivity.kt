package com.example

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.example.ui.components.Panel
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ExerciseTutorScreen
import com.example.ui.screens.GymEquipmentScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.ProfilesScreen
import com.example.ui.screens.TrainScreen
import com.example.ui.screens.WorkoutDetailScreen
import com.example.ui.theme.ClinicalSage
import com.example.ui.theme.CrimsonSoftContainer
import com.example.ui.theme.OnCrimsonSoft
import com.example.ui.theme.PaleMintContainer
import com.example.ui.theme.TreinosMvTheme
import com.example.ui.viewmodel.DataUiState
import com.example.ui.viewmodel.GenerationUiState
import com.example.ui.viewmodel.TreinosViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // O App Check precisa estar configurado antes de qualquer tela ou ViewModel.
        configureAppCheck(this, intent)

        // O app é sempre claro: ícones escuros nas barras do sistema, qualquer que seja o tema do aparelho.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )

        setContent {
            TreinosMvTheme {
                TreinosRoot()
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

private const val MODE_PREFS = "app_mode"
private const val KEY_LOCAL_MODE = "local_mode"

private fun currentFirebaseUser(): FirebaseUser? = runCatching { Firebase.auth.currentUser }.getOrNull()

@Composable
private fun TreinosRoot() {
    val context = LocalContext.current
    val modePrefs = remember(context) { context.getSharedPreferences(MODE_PREFS, Context.MODE_PRIVATE) }
    var currentUser by remember { mutableStateOf(currentFirebaseUser()) }
    var localMode by remember { mutableStateOf(modePrefs.getBoolean(KEY_LOCAL_MODE, false)) }
    // Só tenta o login automático na primeira abertura; depois de sair, a pessoa escolhe.
    var autoSignIn by remember { mutableStateOf(true) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
        val attached = runCatching { Firebase.auth.addAuthStateListener(listener) }.isSuccess
        onDispose { if (attached) runCatching { Firebase.auth.removeAuthStateListener(listener) } }
    }

    fun setLocalMode(enabled: Boolean) {
        modePrefs.edit().putBoolean(KEY_LOCAL_MODE, enabled).apply()
        localMode = enabled
    }

    val user = currentUser
    when {
        user != null -> key(user.uid) {
            AppShell(
                storageKey = user.uid,
                userEmail = user.email,
                localMode = false,
                onSignedOut = {
                    autoSignIn = false
                    currentUser = null
                },
                onSignIn = {}
            )
        }

        localMode -> key("local") {
            AppShell(
                storageKey = "local",
                userEmail = null,
                localMode = true,
                onSignedOut = {},
                onSignIn = { setLocalMode(false) }
            )
        }

        else -> AuthScreen(
            onAuthSuccess = { currentUser = currentFirebaseUser() },
            onUseLocal = { setLocalMode(true) },
            tryAutoSignIn = autoSignIn
        )
    }
}

@Composable
private fun AppShell(
    storageKey: String,
    userEmail: String?,
    localMode: Boolean,
    onSignedOut: () -> Unit,
    onSignIn: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: TreinosViewModel = viewModel(
        key = storageKey,
        factory = TreinosViewModel.provideFactory(context, localMode)
    )

    val profilesState by viewModel.profilesState.collectAsStateWithLifecycle()
    val gymEquipmentState by viewModel.gymEquipmentState.collectAsStateWithLifecycle()
    val workoutsState by viewModel.workoutsState.collectAsStateWithLifecycle()
    val sessionsState by viewModel.sessionsState.collectAsStateWithLifecycle()
    val activeProfile by viewModel.activeProfile.collectAsStateWithLifecycle()
    val generationState by viewModel.generationState.collectAsStateWithLifecycle()
    val customEquipAnalyzeState by viewModel.customEquipAnalyzeState.collectAsStateWithLifecycle()
    val pendingCreatedWorkouts by viewModel.pendingCreatedWorkouts.collectAsStateWithLifecycle()
    val coachState by viewModel.coachState.collectAsStateWithLifecycle()
    val setProgressMap by viewModel.setProgressMap.collectAsStateWithLifecycle()
    val restTimer by viewModel.restTimer.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()
    val aiSettings by viewModel.aiSettings.collectAsStateWithLifecycle()
    val mediaState by viewModel.mediaState.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(MainTab.TRAIN) }
    var activeWorkoutId by rememberSaveable { mutableStateOf<String?>(null) }
    var activeExerciseIndex by rememberSaveable { mutableStateOf<Int?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(bannerMessage) {
        val message = bannerMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearBannerMessage()
        }
    }

    // Abre o treino recém-montado.
    LaunchedEffect(generationState) {
        val state = generationState
        if (state is GenerationUiState.Success) {
            activeWorkoutId = state.workoutId
            activeExerciseIndex = null
            viewModel.resetGenerationState()
        }
    }

    val profiles = (profilesState as? DataUiState.Success)?.data.orEmpty()
    val gymConfig = (gymEquipmentState as? DataUiState.Success)?.data ?: GymEquipmentConfig(userId = storageKey)
    val workouts = (workoutsState as? DataUiState.Success)?.data.orEmpty()
    val sessions = (sessionsState as? DataUiState.Success)?.data.orEmpty()

    val selectedWorkout = workouts.firstOrNull { it.id == activeWorkoutId }
        ?: activeWorkoutId?.let { pendingCreatedWorkouts[it] }
    val exerciseIndex = activeExerciseIndex
    val selectedExercise = if (selectedWorkout != null && exerciseIndex != null) {
        selectedWorkout.exercises.getOrNull(exerciseIndex)
    } else null

    // Deixa os vídeos do treino aberto prontos antes de chegar em cada exercício.
    LaunchedEffect(selectedWorkout?.id) {
        selectedWorkout?.let { viewModel.prefetchMedia(it) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when {
            selectedWorkout != null && selectedExercise != null && exerciseIndex != null -> {
                val workoutProfile = profiles.firstOrNull { it.id == selectedWorkout.profileId } ?: activeProfile
                val sets = setProgressMap["${selectedWorkout.id}:${selectedExercise.exerciseId}"]
                    ?.takeIf { it.size == selectedExercise.sets }
                    ?: viewModel.getOrInitSets(selectedWorkout, selectedExercise)

                ExerciseTutorScreen(
                    workout = selectedWorkout,
                    exerciseIndex = exerciseIndex,
                    exercise = selectedExercise,
                    activeProfile = workoutProfile,
                    sets = sets,
                    restTimer = restTimer,
                    coachState = coachState,
                    alternatives = {
                        workoutProfile?.let { viewModel.alternativesFor(selectedWorkout, exerciseIndex, it) }.orEmpty()
                    },
                    onBack = { activeExerciseIndex = null },
                    onGoToExercise = { target ->
                        if (target in selectedWorkout.exercises.indices) activeExerciseIndex = target
                    },
                    onToggleSet = { index -> viewModel.toggleSetCompleted(selectedWorkout, selectedExercise, index) },
                    onAdjustLoad = { index, delta -> viewModel.updateSetLoad(selectedWorkout, selectedExercise, index, delta) },
                    onAdjustReps = { index, delta -> viewModel.updateSetReps(selectedWorkout, selectedExercise, index, delta) },
                    onTogglePauseTimer = viewModel::togglePauseRestTimer,
                    onAddTimerSeconds = viewModel::addRestSeconds,
                    onDismissTimer = viewModel::dismissRestTimer,
                    onReplaceExercise = { candidate ->
                        workoutProfile?.let {
                            viewModel.replaceExercise(selectedWorkout, it, exerciseIndex, candidate)
                        }
                    },
                    onAskCoach = { question ->
                        workoutProfile?.let { viewModel.askCoach(it, selectedExercise, question) }
                    },
                    onResetCoach = viewModel::resetCoachState
                )
            }

            selectedWorkout != null -> {
                WorkoutDetailScreen(
                    workout = selectedWorkout,
                    setProgressMap = setProgressMap,
                    restTimer = restTimer,
                    onBack = { activeWorkoutId = null },
                    onOpenExercise = { index -> activeExerciseIndex = index },
                    onTogglePauseTimer = viewModel::togglePauseRestTimer,
                    onAddTimerSeconds = viewModel::addRestSeconds,
                    onDismissTimer = viewModel::dismissRestTimer,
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
            }

            else -> BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavRail = maxWidth >= 600.dp

                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    bottomBar = {
                        if (!useNavRail) {
                            NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
                                MainTab.entries.forEach { tab ->
                                    val selected = currentTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = null
                                            )
                                        },
                                        label = { Text(tab.label, style = MaterialTheme.typography.labelMedium) },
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
                            NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                                MainTab.entries.forEach { tab ->
                                    val selected = currentTab == tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = null
                                            )
                                        },
                                        label = { Text(tab.label) }
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                            val contentModifier = Modifier.widthIn(max = 680.dp)
                            when (val state = profilesState) {
                                is DataUiState.Loading -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = ClinicalSage)
                                }

                                is DataUiState.Error -> Panel(
                                    color = CrimsonSoftContainer,
                                    modifier = Modifier.padding(24.dp)
                                ) {
                                    Text(state.message, color = OnCrimsonSoft, style = MaterialTheme.typography.bodyMedium)
                                }

                                is DataUiState.Success -> when (currentTab) {
                                    MainTab.TRAIN -> TrainScreen(
                                        profiles = profiles,
                                        activeProfile = activeProfile,
                                        gymEquipment = gymConfig,
                                        workouts = workouts,
                                        setProgressMap = setProgressMap,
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
                                        onSaveConfig = { config, silent -> viewModel.saveGymEquipment(config, silent) },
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
                                        isLocalMode = localMode,
                                        aiSettings = aiSettings,
                                        mediaState = mediaState,
                                        appVersion = BuildConfig.VERSION_NAME,
                                        onSelectProfile = viewModel::selectProfile,
                                        onSaveProfile = { profile -> viewModel.saveProfile(profile) },
                                        onDeleteProfile = viewModel::deleteProfile,
                                        onSaveAiSettings = viewModel::updateAiSettings,
                                        onDownloadMedia = viewModel::downloadAllMedia,
                                        onClearMedia = viewModel::clearMedia,
                                        onSignOut = {
                                            signOutUser(
                                                credentialManager = credentialManager,
                                                scope = scope,
                                                onSignOutComplete = onSignedOut
                                            )
                                        },
                                        onSignIn = onSignIn,
                                        modifier = contentModifier
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (selectedWorkout != null) {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 56.dp)
            )
        } else {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 92.dp)
            )
        }
    }
}
