package com.onechat.app.auth

import com.onechat.app.ui.theme.OnechatNotice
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

@Composable
internal fun AuthScreen(model: AuthViewModel) {
    var signup by rememberSaveable { mutableStateOf(false) }
    var username by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    val password = model.authPassword

    LaunchedEffect(model.registered) {
        if (model.registered) {
            signup = false
            model.updateAuthPassword("")
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().imePadding()
            .verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 400.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Onechat", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
            if (!model.restoring) Text(
                if (signup) "Create account" else "Sign in",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                    )
                    Button(
                        enabled = !model.busy && username.isNotBlank() &&
                            if (signup) email.isNotBlank() && password.length >= 8 else password.isNotEmpty(),
                        onClick = {
                            if (signup) model.signUp(username, email, password) else model.signIn(username, password)
                        },
                        modifier = Modifier.fillMaxWidth(),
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
        }
    }
}
