package com.onechat.app.auth

import com.onechat.app.ui.theme.onechatFieldColors
import com.onechat.app.ui.theme.OnechatNotice
import com.onechat.app.ui.theme.OnechatMark
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.onechat.app.BuildConfig

@Composable
internal fun AuthScreen(model: AuthViewModel) {
    var signup by rememberSaveable { mutableStateOf(false) }
    var username by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    val password = model.authPassword
    val amber = Color(0xFFE4A15A)
    val backdrop = Color(0xFF0B0B0B)
    val field = Color(0xFF0F0F0F)

    LaunchedEffect(model.registered) {
        if (model.registered) {
            signup = false
            model.updateAuthPassword("")
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(backdrop).safeDrawingPadding().imePadding()
            .verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = Color(0xFF121212),
            contentColor = Color(0xFFF2EBDD),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OnechatMark(48.dp, fill = amber, ink = backdrop)
                    Text("Onechat", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
                }
                if (!model.restoring) Text(
                    if (signup) "Create account" else "Welcome back",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.semantics { heading() },
                )
                when {
                    model.restoring -> {
                        if (!model.busy) Button(onClick = model::restore) { Text("Retry session check") }
                    }
                    else -> {
                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it },
                            label = { Text(if (signup) "Username" else "Username or email") },
                            singleLine = true,
                            enabled = !model.busy,
                            modifier = Modifier.fillMaxWidth(),
                            colors = onechatFieldColors(container = field, focus = amber),
                        )
                        if (signup) {
                            OutlinedTextField(
                                value = email,
                                onValueChange = { email = it },
                                label = { Text("Email") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                singleLine = true,
                                enabled = !model.busy,
                                modifier = Modifier.fillMaxWidth(),
                                colors = onechatFieldColors(container = field, focus = amber),
                            )
                        }
                        OutlinedTextField(
                            value = password,
                            onValueChange = model::updateAuthPassword,
                            label = { Text("Password") },
                            supportingText = if (signup) ({ Text("At least 8 characters") }) else null,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            singleLine = true,
                            enabled = !model.busy,
                            modifier = Modifier.fillMaxWidth(),
                            colors = onechatFieldColors(container = field, focus = amber),
                        )
                        Button(
                            enabled = !model.busy && username.isNotBlank() &&
                                if (signup) email.isNotBlank() && password.length >= 8 else password.isNotEmpty(),
                            onClick = {
                                if (signup) model.signUp(username, email, password) else model.signIn(username, password)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = amber, contentColor = backdrop),
                        ) { Text(if (signup) "Create account" else "Sign in") }
                        TextButton(
                            enabled = !model.busy,
                            onClick = {
                                signup = !signup
                                model.updateAuthPassword("")
                                model.clearNotice()
                            },
                        ) { Text(if (signup) "Back to sign in" else "Create an account") }
                    }
                }
                if (model.busy) CircularProgressIndicator()
                model.notice?.let {
                    OnechatNotice(it)
                }
                Text(
                    "Version ${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
