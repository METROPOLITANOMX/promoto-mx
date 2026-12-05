package com.example

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.attemptAutoSignIn
import com.example.core.authStateFlow
import com.example.core.configureAppCheck
import com.example.core.signOut
import com.example.data.model.AppRole
import com.example.data.model.DemoMode
import com.example.data.repository.AiEngineerRepository
import com.example.data.repository.LocalPrefsRepository
import com.example.data.repository.MxRepository
import com.example.ui.MetropolitanoViewModel
import com.example.ui.screens.AccessScreen
import com.example.ui.screens.CameraAntennaScreen
import com.example.ui.screens.DirectorControlTowerScreen
import com.example.ui.screens.GlobalAdminScreen
import com.example.ui.screens.PilotWorkspaceScreen
import com.example.ui.theme.MetropolitanoMxTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            MetropolitanoMxTheme {
                MetropolitanoRootApp()
            }
        }
    }
}

@Composable
fun MetropolitanoRootApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val currentUser by remember { Firebase.auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    var demoModeSelection by remember { mutableStateOf(DemoMode.NONE) }
    var authErrorBanner by remember { mutableStateOf<String?>(null) }

    // Silent auto sign-in check on startup
    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {},
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val vmKey = currentUser?.uid ?: "guest_${demoModeSelection.name}"
    val vm: MetropolitanoViewModel = viewModel(
        key = vmKey,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                MetropolitanoViewModel(
                    appContext = app,
                    mxRepo = MxRepository(db),
                    aiRepo = AiEngineerRepository(),
                    prefsRepo = LocalPrefsRepository(app)
                )
            }
        }
    )

    // Sync Auth or Demo State into ViewModel cleanly
    LaunchedEffect(currentUser?.uid, demoModeSelection) {
        val user = currentUser
        if (user != null) {
            demoModeSelection = DemoMode.NONE
            vm.onSignedIn(user.uid, user.email, user.displayName)
        } else if (demoModeSelection == DemoMode.MOTO_DEMO) {
            vm.enterDemoMode(rally = false)
        } else if (demoModeSelection == DemoMode.RALLY_DEMO) {
            vm.enterDemoMode(rally = true)
        } else {
            vm.onSignedOut()
        }
    }

    val state by vm.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.toastMessage, state.errorMessage, authErrorBanner) {
        val msg = state.errorMessage ?: state.toastMessage ?: authErrorBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            vm.clearToast()
            vm.clearError()
            authErrorBanner = null
        }
    }

    // BackHandler for non-Navigation-Compose multi-role / modal / tab backstack
    BackHandler(enabled = state.activeRole != AppRole.ACCESS || state.pocketOledMode || state.showTourModal) {
        vm.navigateBack()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            when (state.activeRole) {
                AppRole.ACCESS -> AccessScreen(
                    state = state,
                    onGoogleSignInSuccess = {
                        val u = Firebase.auth.currentUser
                        if (u != null) vm.onSignedIn(u.uid, u.email, u.displayName)
                    },
                    onGoogleSignInError = { err ->
                        Log.w("Auth", err)
                        authErrorBanner = err
                    },
                    onSignOut = {
                        signOut(
                            credentialManager = credentialManager,
                            scope = scope,
                            onBeforeSignOut = { vm.stopFirestoreListeners() },
                            onSignOutComplete = {
                                demoModeSelection = DemoMode.NONE
                                vm.onSignedOut()
                            }
                        )
                    },
                    onSelectRole = { role -> vm.selectRole(role) },
                    onSaveProfile = { n, d, c, sc, m -> vm.updatePilotProfile(n, d, c, sc, m) },
                    onEnterDemoMoto = {
                        demoModeSelection = DemoMode.MOTO_DEMO
                        vm.enterDemoMode(rally = false)
                    },
                    onEnterDemoRally = {
                        demoModeSelection = DemoMode.RALLY_DEMO
                        vm.enterDemoMode(rally = true)
                    }
                )

                AppRole.PILOT -> PilotWorkspaceScreen(state = state, vm = vm)
                AppRole.DIRECTOR -> DirectorControlTowerScreen(state = state, vm = vm)
                AppRole.CAMERA -> CameraAntennaScreen(state = state, vm = vm)
                AppRole.ADMIN -> GlobalAdminScreen(state = state, vm = vm)
            }
        }
    }
}
