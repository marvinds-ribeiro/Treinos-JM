package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.firebase.attemptAutoSignIn
import com.example.data.firebase.onGoogleSignInClicked
import com.example.ui.components.PrimaryButton
import com.example.ui.components.QuietButton
import com.example.ui.theme.CrimsonSoftContainer
import com.example.ui.theme.OnCrimsonSoft

/**
 * Entrada do app. Duas portas: a nuvem (Google, sincroniza entre celulares)
 * ou só este aparelho (sem conta, funciona na hora).
 */
@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onUseLocal: () -> Unit,
    tryAutoSignIn: Boolean = true
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var loading by remember { mutableStateOf(false) }
    var checkingSession by remember { mutableStateOf(tryAutoSignIn) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        if (!tryAutoSignIn) return@LaunchedEffect
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                checkingSession = false
                onAuthSuccess()
            },
            onUnauthenticated = { checkingSession = false },
            scope = scope
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Spacer(modifier = Modifier.height(24.dp))
                Image(
                    painter = painterResource(id = R.drawable.treinos_jm_icon),
                    contentDescription = null,
                    modifier = Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(24.dp))
                )
                Spacer(modifier = Modifier.height(28.dp))
                Text("Treinos JM", style = MaterialTheme.typography.displaySmall)
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Treino pronto na hora para a academia do condomínio, com vídeo de cada exercício e descanso cronometrado.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Spacer(modifier = Modifier.height(32.dp))
                errorMessage?.let { message ->
                    Surface(color = CrimsonSoftContainer, shape = RoundedCornerShape(14.dp)) {
                        Text(
                            text = "$message Você pode usar o app sem conta e entrar depois.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = OnCrimsonSoft,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
                PrimaryButton(
                    text = "Entrar com o Google",
                    icon = Icons.AutoMirrored.Rounded.Login,
                    loading = loading || checkingSession,
                    onClick = {
                        errorMessage = null
                        loading = true
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                loading = false
                                onAuthSuccess()
                            },
                            onAuthError = { message ->
                                loading = false
                                errorMessage = "Não deu para entrar com o Google neste aparelho."
                                android.util.Log.w("AuthScreen", "Login Google falhou: $message")
                            },
                            scope = scope,
                            onAuthCancelled = { loading = false }
                        )
                    },
                    modifier = Modifier.testTag("google_sign_in_button")
                )
                QuietButton(
                    text = "Usar sem conta",
                    onClick = onUseLocal,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("use_local_button")
                )
                Text(
                    text = "Com o Google, perfis e histórico sincronizam entre os celulares. Sem conta, tudo fica guardado só neste aparelho.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
