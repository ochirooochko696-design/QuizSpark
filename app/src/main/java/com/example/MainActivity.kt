package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.QuizRepository
import com.example.data.signOutUser
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CreatorScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LiveRoomScreen
import com.example.ui.screens.LiveRoomsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SoloPlayScreen
import com.example.ui.theme.QuizSparkTheme
import com.example.viewmodel.QuizSparkViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            QuizSparkTheme {
                QuizSparkAppRoot()
            }
        }
    }
}

private enum class AppTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    HOME(R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    ROOMS(R.string.nav_rooms, Icons.Rounded.Groups, Icons.Outlined.Groups, "nav_rooms"),
    CREATE(R.string.nav_create, Icons.Rounded.AddCircle, Icons.Outlined.AddCircleOutline, "nav_create"),
    PROFILE(R.string.nav_profile, Icons.Rounded.EmojiEvents, Icons.Outlined.EmojiEvents, "nav_profile"),
}

@Composable
private fun QuizSparkAppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = user.uid
        key(uid) {
            QuizSparkAuthenticatedShell(
                currentUserId = uid,
                authDisplayName = user.displayName ?: user.email?.substringBefore("@") ?: "Сурагч",
                authEmail = user.email.orEmpty(),
            )
        }
    }
}

@Composable
private fun QuizSparkAuthenticatedShell(
    currentUserId: String,
    authDisplayName: String,
    authEmail: String,
) {
    val vm: QuizSparkViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                QuizSparkViewModel(
                    repository = QuizRepository(db),
                    currentUserId = currentUserId,
                    authDisplayName = authDisplayName,
                )
            }
        },
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(vm) {
        vm.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val profileState by vm.userProfile.collectAsStateWithLifecycle()
    val matchResultsState by vm.matchResults.collectAsStateWithLifecycle()
    val publicQuizzesState by vm.publicQuizzes.collectAsStateWithLifecycle()
    val myQuizzesState by vm.myQuizzes.collectAsStateWithLifecycle()
    val myRoomsState by vm.myRooms.collectAsStateWithLifecycle()
    val busyAction by vm.busyAction.collectAsStateWithLifecycle()
    val soloGame by vm.soloGame.collectAsStateWithLifecycle()
    val activeRoomPin by vm.activeRoomPin.collectAsStateWithLifecycle()
    val activeRoomState by vm.activeRoom.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(AppTab.HOME) }

    // Full-screen Solo Play overlay
    val activeSolo = soloGame
    if (activeSolo != null) {
        SoloPlayScreen(
            state = activeSolo,
            onSelectAnswer = vm::submitSoloAnswer,
            onNextQuestion = vm::nextSoloQuestion,
            onPlayAgain = { vm.startSoloQuiz(activeSolo.quiz) },
            onExit = vm::exitSoloGame,
        )
        return
    }

    // Full-screen Live Multiplayer Room overlay
    if (activeRoomPin != null) {
        LiveRoomScreen(
            roomState = activeRoomState,
            currentUserId = currentUserId,
            onHostStart = vm::hostStartLiveGame,
            onHostReveal = vm::hostRevealLiveResult,
            onHostAdvance = vm::hostAdvanceOrFinish,
            onSubmitAnswer = vm::submitLiveAnswer,
            onLeave = vm::leaveRoom,
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        val tabContent: @Composable (Modifier) -> Unit = { mod ->
            when (currentTab) {
                AppTab.HOME -> HomeScreen(
                    displayName = authDisplayName,
                    profileState = profileState,
                    publicQuizzesState = publicQuizzesState,
                    busyAction = busyAction,
                    onPlaySolo = vm::startSoloQuiz,
                    onHostLive = { quiz -> vm.createLiveRoom(quiz) },
                    onJoinByPin = { pin -> vm.joinLiveRoom(pin) },
                    onGoToCreate = { currentTab = AppTab.CREATE },
                    modifier = mod,
                )
                AppTab.ROOMS -> LiveRoomsScreen(
                    currentUserId = currentUserId,
                    roomsState = myRoomsState,
                    myQuizzesState = myQuizzesState,
                    busyAction = busyAction,
                    onJoinByPin = { pin -> vm.joinLiveRoom(pin) },
                    onCreateRoom = { quiz -> vm.createLiveRoom(quiz) },
                    onEnterRoom = vm::enterRoom,
                    onDeleteRoom = vm::deleteRoom,
                    modifier = mod,
                )
                AppTab.CREATE -> CreatorScreen(
                    myQuizzesState = myQuizzesState,
                    busyAction = busyAction,
                    onSaveQuiz = vm::saveQuiz,
                    onDeleteQuiz = vm::deleteQuiz,
                    onPlaySolo = vm::startSoloQuiz,
                    onHostLive = { quiz -> vm.createLiveRoom(quiz) },
                    modifier = mod,
                )
                AppTab.PROFILE -> ProfileScreen(
                    authDisplayName = authDisplayName,
                    authEmail = authEmail,
                    profileState = profileState,
                    resultsState = matchResultsState,
                    onUpdateAvatar = vm::updateAvatar,
                    onUpdateName = vm::updateDisplayName,
                    onSignOut = {
                        signOutUser(credentialManager, scope)
                    },
                    modifier = mod,
                )
            }
        }

        if (useRail) {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing,
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        tabContent(Modifier.fillMaxSize())
                    }
                }
            }
        } else {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                },
            ) { innerPadding ->
                tabContent(
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                )
            }
        }
    }
}
