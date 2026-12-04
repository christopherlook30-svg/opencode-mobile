package com.christopherlook.opencodemobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.christopherlook.opencodemobile.data.Api
import com.christopherlook.opencodemobile.data.Prefs
import kotlinx.coroutines.launch

private val Accent = Color(0xFF8B7CFF)
private val AccentAlt = Color(0xFF4FD1C5)
private val Muted = Color(0xFF8E8EA6)
private val CardBg = Color(0xFF14141C)
private val Border = Color(0xFF3A3A4E)

@Composable
fun ConnectScreen(prefs: Prefs, onConnected: () -> Unit) {
    val scope = rememberCoroutineScope()
    var url by remember { mutableStateOf(prefs.baseUrl) }
    var password by remember { mutableStateOf(prefs.password) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    var failed by remember { mutableStateOf(false) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        focusedBorderColor = Accent,
        unfocusedBorderColor = Border,
        focusedLabelColor = Accent,
        unfocusedLabelColor = Muted,
        cursorColor = Accent,
        focusedPlaceholderColor = Color(0xFF6E6E85),
        unfocusedPlaceholderColor = Color(0xFF6E6E85),
    )

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0B0B10), Color(0xFF1A1236), Color(0xFF0B0B10))
                )
            )
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(16.dp))

            Box(
                Modifier
                    .size(76.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(Accent, AccentAlt))),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    ">_",
                    color = Color(0xFF0B0B10),
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                )
            }

            Spacer(Modifier.height(18.dp))
            Text("OpenCode", color = Color.White, style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "Ton agent de code, dans ta poche.",
                color = Muted,
                style = MaterialTheme.typography.bodyMedium,
            )

            Spacer(Modifier.height(28.dp))

            Surface(color = CardBg, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp)) {
                    Text("Connexion au serveur", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(14.dp))

                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it },
                        label = { Text("URL du serveur") },
                        placeholder = { Text("http://127.0.0.1:4099") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Mot de passe") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                busy = true
                                status = null
                                scope.launch {
                                    try {
                                        val v = Api(url, password).version()
                                        failed = false
                                        status = "Connecté · OpenCode $v"
                                    } catch (e: Exception) {
                                        failed = true
                                        status = e.message ?: "Connexion impossible"
                                    } finally {
                                        busy = false
                                    }
                                }
                            },
                            enabled = !busy && url.isNotBlank() && password.isNotBlank(),
                            modifier = Modifier.weight(1f),
                        ) {
                            if (busy) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                            else Text("Tester")
                        }
                        Button(
                            onClick = {
                                prefs.baseUrl = url.trim()
                                prefs.password = password
                                onConnected()
                            },
                            enabled = url.isNotBlank() && password.isNotBlank(),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Continuer")
                        }
                    }

                    status?.let {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            it,
                            color = if (failed) Color(0xFFFF7B7B) else AccentAlt,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Surface(color = CardBg, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp)) {
                    Text("Démarrer le serveur", color = Muted, style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "opencode serve --port 4099",
                        color = AccentAlt,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Termux sur ce téléphone, ou un PC/VPS distant. Le mot de passe s'affiche au démarrage du serveur. Pour un serveur distant, utilise l'IP locale ou un tunnel HTTPS.",
                        color = Muted,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                "Photos, PDF, dictée et choix du modèle sont gérés par l'app. Les commandes sur l'appareil passent par le serveur (shell / Termux:API).",
                color = Color(0xFF6E6E85),
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}
