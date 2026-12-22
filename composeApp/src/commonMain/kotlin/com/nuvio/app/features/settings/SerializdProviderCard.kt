package com.nuvio.app.features.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.app.features.serializd.SerializdTracker
import kotlinx.coroutines.launch

@Composable
internal fun SerializdProviderCard() {
    val state by SerializdTracker.account.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { SerializdTracker.ensureLoaded() }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Serializd", style = MaterialTheme.typography.titleMedium)
            Text("Automatically mark completed TV episodes watched. Experimental connection.")
            if (state.isConnected) {
                Text("Connected as ${state.email.orEmpty()}")
                if (state.pendingCount > 0) Text("${state.pendingCount} episode updates pending")
                TextButton(onClick = { SerializdTracker.account.retrySync() }) { Text("Retry sync") }
                TextButton(onClick = { SerializdTracker.account.disconnect() }) { Text("Disconnect") }
            } else {
                OutlinedTextField(email, { email = it }, label = { Text("Email") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(password, { password = it }, label = { Text("Password") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                Button(enabled = !state.isBusy && email.isNotBlank() && password.isNotEmpty(), onClick = {
                    val submitted = password
                    password = ""
                    scope.launch { SerializdTracker.account.signIn(email, submitted) }
                }) { Text(if (state.isBusy) "Connecting…" else "Connect Serializd") }
            }
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
    }
}
