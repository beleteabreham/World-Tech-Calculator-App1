package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.firebase.NovaCalcRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.authStateFlow
import com.example.ui.navigation.NovaCalcApp
import com.example.ui.state.NovaCalcViewModel
import com.example.ui.theme.NovaCalcTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NovaCalcRoot()
        }
    }
}

@Composable
fun NovaCalcRoot() {
    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        NovaCalcTheme(appearanceMode = "DARK") {
            AuthScreen(
                onAuthSuccess = {
                    // AuthStateListener updates currentUser reactively
                }
            )
        }
    } else {
        val uid = user.uid
        key(uid) {
            val viewModel: NovaCalcViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        NovaCalcViewModel(
                            repository = NovaCalcRepository(db, auth),
                            currentUserId = uid,
                            userDisplayName = user.displayName.orEmpty(),
                            userEmail = user.email.orEmpty()
                        )
                    }
                }
            )
            val appearanceMode by viewModel.appearanceMode.collectAsStateWithLifecycle()
            NovaCalcTheme(appearanceMode = appearanceMode) {
                NovaCalcApp(viewModel = viewModel)
            }
        }
    }
}
