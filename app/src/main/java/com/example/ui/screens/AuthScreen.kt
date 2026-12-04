package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.AppPreferences
import com.example.data.local.PreferencesStore
import com.example.data.remote.GitHubUpdateChecker
import com.example.data.remote.UpdateCheckOutcome
import com.example.ui.components.DeveloperCreditsCard
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldPulse
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

suspend fun performGoogleSignIn(context: Context): Pair<String, String> {
    val cm = CredentialManager.create(context)
    val option = GetSignInWithGoogleOption.Builder(
        context.getString(R.string.default_web_client_id)
    ).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(option)
        .build()
    val result = cm.getCredential(context, request)
    val googleCred = GoogleIdTokenCredential.createFrom(result.credential.data)
    val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
    val authRes = Firebase.auth.signInWithCredential(firebaseCred).await()
    val uid = authRes.user?.uid
        ?: throw IllegalStateException("Google sign-in completed without a valid account.")
    val name = authRes.user?.displayName.orEmpty()
    return uid to name
}

@Composable
fun AuthScreen(
    onSignedIn: (uid: String) -> Unit,
    onContinueWithName: (name: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefsStore = remember(context) { PreferencesStore(context.applicationContext) }
    val appPrefs by prefsStore.preferencesFlow.collectAsStateWithLifecycle(initialValue = AppPreferences())
    var dismissedUpdatePopup by remember { mutableStateOf(false) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var guestName by remember { mutableStateOf("") }
    var guestError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val snap = prefsStore.getSnapshot()
        when (val res = GitHubUpdateChecker.checkLatestRelease(snap.githubRepoSlug)) {
            is UpdateCheckOutcome.UpdateAvailable -> {
                prefsStore.setPendingApkUpdate(
                    version = res.latestVersion,
                    url = res.apkDownloadUrl,
                    notes = res.releaseNotes,
                    checkedAtMs = System.currentTimeMillis()
                )
            }
            is UpdateCheckOutcome.UpToDate,
            is UpdateCheckOutcome.NoReleasesYet -> {
                prefsStore.recordUpdateCheckedNoUpdate(System.currentTimeMillis())
            }
            is UpdateCheckOutcome.Error -> Unit
        }
    }

    fun launchGoogleSignIn() {
        if (isLoading) return
        isLoading = true
        errorMessage = null
        guestError = null
        scope.launch {
            try {
                val (uid, _) = performGoogleSignIn(context)
                onSignedIn(uid)
            } catch (e: GetCredentialCancellationException) {
                Log.w("Auth", "User cancelled sign-in", e)
            } catch (e: GetCredentialException) {
                Log.e("Auth", "Credential Manager error", e)
                errorMessage = "Google Sign-In unavailable on this device right now. (${e.localizedMessage ?: "Retry"})"
            } catch (e: Exception) {
                Log.e("Auth", "Firebase Auth sign-in failed", e)
                errorMessage = e.localizedMessage ?: "Sign-in failed. Please check connection and try again."
            } finally {
                isLoading = false
            }
        }
    }

    fun submitNameOnly() {
        val clean = guestName.trim()
        if (clean.length < 2) {
            guestError = "Please enter at least 2 characters for your name."
            return
        }
        guestError = null
        errorMessage = null
        onContinueWithName(clean.take(40))
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF060A11),
                            Color(0xFF0A1628),
                            Color(0xFF070B12)
                        )
                    )
                )
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 540.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.height(8.dp))
                    Image(
                        painter = painterResource(id = R.drawable.app_logo),
                        contentDescription = "AI Calisthenics App Logo",
                        modifier = Modifier
                            .size(132.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .border(2.dp, ElectricCyan.copy(alpha = 0.65f), RoundedCornerShape(28.dp))
                    )
                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = "AI CALISTHENICS",
                        style = MaterialTheme.typography.headlineLarge,
                        color = ElectricCyan,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Coach, Live Camera Body Tracker & Lifestyle Companion",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(22.dp))

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AuthFeatureRow(Icons.Default.Videocam, ElectricCyan, "Real-Time White Skeletal Camera Tracking")
                            AuthFeatureRow(Icons.Default.FitnessCenter, ChampionGold, "1,200+ Offline Exercises & Animated Stickman Teacher")
                            AuthFeatureRow(Icons.Default.AutoAwesome, EmeraldPulse, "Personalized Skill Unlocks & AI Coach Tutor")
                            AuthFeatureRow(Icons.Default.CloudSync, ElectricCyan, "Automatic Multi-Device Google Cloud Sync")
                        }
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (errorMessage != null) {
                        Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = CoralAlert,
                            textAlign = TextAlign.Center
                        )
                    }

                    Button(
                        onClick = { launchGoogleSignIn() },
                        enabled = !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("continue_with_google_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan,
                            contentColor = Color(0xFF001E28)
                        )
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp,
                                color = Color(0xFF001E28)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("Signing In...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Default.Security, contentDescription = null)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                "CONTINUE WITH GOOGLE",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
                        Text("OR", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
                    }

                    OutlinedTextField(
                        value = guestName,
                        onValueChange = {
                            guestName = it.take(40)
                            if (guestError != null) guestError = null
                        },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = ChampionGold) },
                        label = { Text("Use Your Name Only (No Account)") },
                        placeholder = { Text("Enter your name...") },
                        singleLine = true,
                        isError = guestError != null,
                        supportingText = guestError?.let { err -> { Text(err, color = CoralAlert) } },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("guest_name_input")
                    )

                    OutlinedButton(
                        onClick = { submitNameOnly() },
                        enabled = !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("continue_with_name_button"),
                        shape = RoundedCornerShape(16.dp),
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, ChampionGold),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ChampionGold)
                    ) {
                        Icon(Icons.Default.Person, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "CONTINUE WITH NAME ONLY",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = "Name-Only mode saves workouts & plans locally on this device. You can connect a Google account later in Settings.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    DeveloperCreditsCard(compact = true)
                }
            }
        }
    }

    if (!dismissedUpdatePopup && appPrefs.pendingUpdateVersion.isNotBlank() && appPrefs.pendingUpdateUrl.isNotBlank()) {
        AlertDialog(
            onDismissRequest = { dismissedUpdatePopup = true },
            icon = {
                Icon(Icons.Default.SystemUpdate, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(34.dp))
            },
            title = {
                Text("New APK Update Available (${appPrefs.pendingUpdateVersion})", fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "A newer release is available on ${appPrefs.githubRepoSlug}.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (appPrefs.pendingUpdateNotes.isNotBlank()) {
                        Text(
                            appPrefs.pendingUpdateNotes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        dismissedUpdatePopup = true
                        try {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(appPrefs.pendingUpdateUrl)))
                        } catch (_: Exception) {
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color(0xFF001E28))
                ) {
                    Text("Download APK", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    dismissedUpdatePopup = true
                    scope.launch { prefsStore.clearPendingApkUpdate() }
                }) {
                    Text("Later")
                }
            }
        )
    }
}

@Composable
private fun AuthFeatureRow(
    icon: ImageVector,
    tint: Color,
    text: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}
