package com.worldtech

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.worldtech.data.firebase.AiCloudRepository
import com.worldtech.data.firebase.WorldtechCalcRepository
import com.worldtech.data.firebase.configureAppCheck
import com.worldtech.data.local.AppDatabase
import com.worldtech.ui.auth.AuthScreen
import com.worldtech.ui.auth.authStateFlow
import com.worldtech.ui.navigation.WorldtechCalcApp
import com.worldtech.ui.state.WorldtechCalcViewModel
import com.worldtech.ui.theme.WorldtechCalcTheme
import com.worldtech.util.AppPreferencesManager
import com.worldtech.util.LanguageManager
import com.worldtech.util.NetworkMonitor
import com.worldtech.util.NotificationHelper
import com.worldtech.util.OfflineTrialManager
import com.worldtech.util.ProvideLocalizedContext
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check before any UI, ViewModels, or Firebase calls.
        configureAppCheck(this, intent)
        lifecycleScope.launch(Dispatchers.IO) {
            NotificationHelper.ensureChannels(applicationContext)
        }

        enableEdgeToEdge()
        setContent {
            WorldtechCalcRoot()
        }
    }
}

@Composable
fun WorldtechCalcRoot() {
    val context = LocalContext.current
    val auth = remember { Firebase.auth }
    val authFlow = remember(auth) { auth.authStateFlow() }
    val currentUser by authFlow
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val preferencesManager = remember(context) { AppPreferencesManager(context) }
    val appSettings by preferencesManager.state.collectAsStateWithLifecycle()

    // Show the welcome & sign-in interface when launched unauthenticated; users can sign in or continue offline.
    var showSignInScreen by rememberSaveable { mutableStateOf(true) }

    val user = currentUser
    if (user == null && showSignInScreen) {
        ProvideLocalizedContext(languageCode = appSettings.languageCode) {
            WorldtechCalcTheme(appearanceMode = appSettings.appearanceMode) {
                AuthScreen(
                    currentLanguageCode = appSettings.languageCode,
                    onSelectLanguage = { code ->
                        val clean = LanguageManager.sanitizeCode(code)
                        LanguageManager.saveLanguageCode(context, clean)
                        preferencesManager.update { it.copy(languageCode = clean) }
                    },
                    onAuthSuccess = {
                        showSignInScreen = false
                    },
                    onContinueOffline = {
                        showSignInScreen = false
                    }
                )
            }
        }
    } else {
        val uid = user?.uid ?: WorldtechCalcViewModel.OFFLINE_USER_ID
        val isGuestSession = user == null
        key(uid) {
            val viewModel: WorldtechCalcViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val lazyDb = lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
                            FirebaseFirestore.getInstance(databaseId)
                        }
                        WorldtechCalcViewModel(
                            repository = WorldtechCalcRepository(lazyDb, auth),
                            localDatabase = AppDatabase.getInstance(app),
                            networkMonitor = NetworkMonitor(app),
                            currentUserId = uid,
                            userDisplayName = user?.displayName.orEmpty(),
                            userEmail = user?.email.orEmpty(),
                            isOfflineMode = isGuestSession,
                            initialLanguageCode = LanguageManager.getSavedLanguageCode(app),
                            trialManager = OfflineTrialManager(app),
                            aiCloudRepository = AiCloudRepository(lazyDb, auth),
                            preferencesManager = preferencesManager,
                            appContext = app
                        )
                    }
                }
            )
            val appearanceMode by viewModel.appearanceMode.collectAsStateWithLifecycle()
            val languageCode by viewModel.languageCode.collectAsStateWithLifecycle()

            LaunchedEffect(languageCode) {
                LanguageManager.saveLanguageCode(context, languageCode)
            }

            ProvideLocalizedContext(languageCode = languageCode) {
                WorldtechCalcTheme(appearanceMode = appearanceMode) {
                    WorldtechCalcApp(
                        viewModel = viewModel,
                        onExitOfflineToSignIn = { showSignInScreen = true }
                    )
                }
            }
        }
    }
}
