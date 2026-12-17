package com.ideacatcher

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val SignInPhrases = listOf(
    "Let's imagine together",
    "Welcome back to the spark",
    "The next idea is close",
)

private val SignUpPhrases = listOf(
    "Let's imagine together",
    "Begin with a picture in mind",
    "Keep the ideas you don't want to lose",
)

@Composable
fun AuthScreen(model: AppModel) {
    var register by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var server by remember { mutableStateOf(model.serverUrl) }
    var appeared by remember { mutableStateOf(false) }
    var phraseIndex by remember { mutableIntStateOf(0) }
    val phrases = if (register) SignUpPhrases else SignInPhrases
    val snackbar = remember { SnackbarHostState() }
    val notice = model.notice

    LaunchedEffect(Unit) { appeared = true }
    LaunchedEffect(register) {
        phraseIndex = 0
        while (true) {
            delay(3600)
            phraseIndex = (phraseIndex + 1) % phrases.size
        }
    }
    LaunchedEffect(notice?.id) {
        notice?.let { snackbar.showSnackbar(it.text) }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .size(200.dp)
                    .offset(x = (-110).dp, y = (-110).dp)
                    .clip(CircleShape)
                    .background(Coral.copy(alpha = 0.45f)),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(160.dp)
                    .offset(x = 70.dp, y = (-40).dp)
                    .clip(CircleShape)
                    .background(Apricot.copy(alpha = 0.55f)),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(150.dp)
                    .offset(x = 40.dp, y = 50.dp)
                    .clip(CircleShape)
                    .background(Crimson.copy(alpha = 0.14f)),
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .padding(horizontal = 24.dp, vertical = 36.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                AnimatedVisibility(
                    visible = appeared,
                    enter = fadeIn(tween(700)),
                ) {
                    Text(
                        "IDEA CATCHER",
                        style = MaterialTheme.typography.labelLarge,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 3.sp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                AnimatedVisibility(
                    visible = appeared,
                    enter = fadeIn(tween(durationMillis = 900, delayMillis = 180)),
                ) {
                    Crossfade(
                        targetState = phrases[phraseIndex],
                        animationSpec = tween(800),
                        label = "auth-phrase",
                    ) { phrase ->
                        Text(
                            phrase,
                            modifier = Modifier.heightIn(min = 84.dp),
                            style = MaterialTheme.typography.headlineLarge,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                AnimatedVisibility(
                    visible = appeared,
                    enter = fadeIn(tween(durationMillis = 800, delayMillis = 420)),
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Crossfade(
                                targetState = register,
                                animationSpec = tween(450),
                                label = "auth-mode",
                            ) { isRegister ->
                                Text(
                                    if (isRegister) "Create a seeker account." else "Sign in, then let's imagine together.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (model.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                            AnimatedVisibility(
                                visible = register,
                                enter = fadeIn(tween(450)) + expandVertically(),
                                exit = fadeOut(tween(250)) + shrinkVertically(),
                            ) {
                                OutlinedTextField(
                                    value = name,
                                    onValueChange = { name = it },
                                    label = { Text("Full name") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                )
                            }
                            OutlinedTextField(
                                value = email,
                                onValueChange = { email = it },
                                label = { Text("Email") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            )
                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it },
                                label = { Text("Password") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                            )
                            OutlinedTextField(
                                value = server,
                                onValueChange = {
                                    server = it
                                    model.updateServer(it)
                                },
                                label = { Text("Server") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                            )
                            WideButton(
                                text = if (register) "Create account" else "Sign in",
                                enabled = !model.busy && email.isNotBlank() && password.isNotBlank() && (!register || name.isNotBlank()),
                            ) {
                                if (register) model.register(name, email, password) else model.login(email, password)
                            }
                            TextButton(onClick = { register = !register }) {
                                Crossfade(
                                    targetState = register,
                                    animationSpec = tween(400),
                                    label = "auth-toggle",
                                ) { isRegister ->
                                    Text(if (isRegister) "I already have an account" else "Create an account")
                                }
                            }
                            TextButton(onClick = {
                                email = "lorna@ideacatcher.app"
                                password = "password"
                            }) {
                                Text("Use the sample seeker")
                            }
                            TextButton(onClick = model::checkServer, enabled = !model.busy) {
                                Text("Check server")
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Sample seeker: lorna@ideacatcher.app / password. Start the server before signing in.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
