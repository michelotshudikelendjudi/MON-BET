package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.MonBetPreferences
import com.example.data.firebase.MonBetFirestoreRepository
import com.example.data.firebase.authStateFlow
import com.example.data.firebase.signOutFromFirebase
import com.example.model.ThemeMode
import com.example.ui.MonBetScreen
import com.example.ui.MonBetViewModel
import com.example.ui.components.FirebaseAuthScreen
import com.example.ui.theme.MonBetTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MonBetAppRoot()
        }
    }
}

@Composable
private fun MonBetAppRoot() {
    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        MonBetTheme(darkTheme = isSystemInDarkTheme()) {
            FirebaseAuthScreen(
                onAuthSuccess = { /* AuthStateListener drives navigation */ }
            )
        }
    } else {
        key(user.uid) {
            AuthenticatedMonBetContent(
                currentUserId = user.uid,
                userEmail = user.email.orEmpty(),
                userDisplayName = user.displayName.orEmpty()
            )
        }
    }
}

@Composable
private fun AuthenticatedMonBetContent(
    currentUserId: String,
    userEmail: String,
    userDisplayName: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val monBetViewModel: MonBetViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val repository = MonBetFirestoreRepository(db = db)
                val preferences = MonBetPreferences(app.applicationContext)
                MonBetViewModel(
                    preferences = preferences,
                    firestoreRepository = repository,
                    currentUserId = currentUserId,
                    cloudUserEmail = userEmail,
                    cloudUserDisplayName = userDisplayName,
                    formatString = { resId, args ->
                        if (args.isEmpty()) app.getString(resId)
                        else app.getString(resId, *args)
                    }
                )
            }
        }
    )

    val uiState by monBetViewModel.uiState.collectAsStateWithLifecycle()
    val darkTheme = when (uiState.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    MonBetTheme(darkTheme = darkTheme) {
        MonBetScreen(
            viewModel = monBetViewModel,
            onSignOut = {
                monBetViewModel.detachCloudListeners()
                signOutFromFirebase(
                    credentialManager = credentialManager,
                    scope = scope
                )
            }
        )
    }
}
