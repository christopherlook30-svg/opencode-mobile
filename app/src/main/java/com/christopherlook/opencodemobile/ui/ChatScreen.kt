package com.christopherlook.opencodemobile.ui

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.christopherlook.opencodemobile.data.Api
import com.christopherlook.opencodemobile.data.Attachment
import com.christopherlook.opencodemobile.data.Model
import com.christopherlook.opencodemobile.data.Msg
import com.christopherlook.opencodemobile.data.Permission
import com.christopherlook.opencodemobile.data.Session
import com.christopherlook.opencodemobile.data.Skill
import com.christopherlook.opencodemobile.data.loadAttachment
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(api: Api, session: Session, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val listState = rememberLazyListState()

    var messages by remember { mutableStateOf<List<Msg>>(emptyList()) }
    var models by remember { mutableStateOf<List<Model>>(emptyList()) }
    var skills by remember { mutableStateOf<List<Skill>>(emptyList()) }
    var permissions by remember { mutableStateOf<List<Permission>>(emptyList()) }
    var selectedModel by remember { mutableStateOf(session.model) }
    var input by remember { mutableStateOf("") }
    var attachments by remember { mutableStateOf<List<Attachment>>(emptyList()) }
    var showModels by remember { mutableStateOf(false) }
    var showSkills by remember { mutableStateOf(false) }
    var showInstall by remember { mutableStateOf(false) }
    var installRequest by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var sending by remember { mutableStateOf(false) }
    var loadedOnce by remember { mutableStateOf(false) }
    var reported by remember { mutableStateOf(false) }

    val last = messages.lastOrNull()
    val awaiting = sending || (last != null && (last.role == "user" || (last.role == "assistant" && !last.completed)))
    val lastLength = last?.text?.length ?: 0

    LaunchedEffect(session.id) {
        while (true) {
            try {
                messages = api.messages(session.id)
                reported = false
            } catch (e: Exception) {
                if (!reported) {
                    error = e.message ?: "Connexion perdue"
                    reported = true
                }
            } finally {
                loadedOnce = true
            }
            try {
                permissions = api.permissions(session.id)
            } catch (_: Exception) {
            }
            // Read the state inside the loop: the effect is keyed on the session only.
            val current = messages.lastOrNull()
            val busy = sending || (current != null &&
                (current.role == "user" || (current.role == "assistant" && !current.completed)))
            delay(if (busy) 1200 else 4000)
        }
    }

    LaunchedEffect(Unit) {
        runCatching { models = api.models() }
        runCatching { skills = api.skills() }
    }

    LaunchedEffect(messages.size, lastLength, awaiting) {
        if (messages.isNotEmpty()) {
            val target = if (awaiting) messages.size else messages.lastIndex
            listState.animateScrollToItem(target)
        }
    }

    LaunchedEffect(error) {
        error?.let {
            snackbar.showSnackbar(it)
            error = null
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val attachment = loadAttachment(context, uri)
                if (attachment == null) error = "Fichier illisible ou trop lourd (max 8 Mo)"
                else attachments = attachments + attachment
            }
        }
    }

    val voice = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val heard = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!heard.isNullOrBlank()) input = if (input.isBlank()) heard else "$input $heard"
        }
    }

    fun startVoice() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fr-FR")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Parle, je t'écoute…")
        }
        try {
            voice.launch(intent)
        } catch (e: Exception) {
            error = "Aucun moteur de dictée disponible"
        }
    }

    fun send() {
        val text = input.trim()
        if ((text.isEmpty() && attachments.isEmpty()) || sending) return
        val files = attachments
        input = ""
        attachments = emptyList()
        sending = true
        scope.launch {
            try {
                api.prompt(session.id, text, files)
                messages = api.messages(session.id)
            } catch (e: Exception) {
                input = text
                attachments = files
                error = e.message ?: "Envoi impossible"
            } finally {
                sending = false
            }
        }
    }

    fun replyPermission(permission: Permission, decision: String) {
        scope.launch {
            try {
                api.replyPermission(session.id, permission.id, decision)
                permissions = permissions.filterNot { it.id == permission.id }
            } catch (e: Exception) {
                error = e.message ?: "Réponse impossible"
            }
        }
    }

    BackHandler(onBack = onBack)

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
                    }
                },
                title = {
                    Column {
                        Text(
                            session.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            selectedModel ?: "modèle du serveur",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                actions = {
                    if (awaiting) {
                        IconButton(
                            onClick = {
                                scope.launch {
                                    try {
                                        api.interrupt(session.id)
                                    } catch (e: Exception) {
                                        error = e.message ?: "Arrêt impossible"
                                    }
                                }
                            },
                        ) {
                            Icon(Icons.Filled.Stop, contentDescription = "Arrêter")
                        }
                    }
                    IconButton(onClick = { showModels = true }) {
                        Icon(Icons.Filled.Tune, contentDescription = "Modèles")
                    }
                    IconButton(onClick = { showSkills = true }) {
                        Icon(Icons.Filled.Extension, contentDescription = "Skills")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (!loadedOnce) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (messages.isEmpty() && loadedOnce) {
                    item {
                        Column(
                            Modifier.fillMaxWidth().padding(top = 60.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(">_", color = MaterialTheme.colorScheme.primary, fontFamily = FontFamily.Monospace)
                            Spacer(Modifier.height(8.dp))
                            Text("Dis bonjour à ton agent.", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Il peut lire tes fichiers, lancer des commandes et installer des skills.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                items(messages, key = { it.id }) { message ->
                    MessageBubble(message)
                }
                if (awaiting) {
                    item { TypingBubble() }
                }
            }

            if (permissions.isNotEmpty()) {
                val permission = permissions.first()
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text("Autorisation demandée", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            permission.action +
                                (if (permission.resources.isNotEmpty()) " : " + permission.resources.joinToString(", ") else ""),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                        permission.message?.let {
                            Text(
                                it,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(onClick = { replyPermission(permission, "once") }) {
                                Text("Une fois")
                            }
                            TextButton(onClick = { replyPermission(permission, "always") }) {
                                Text("Toujours")
                            }
                            TextButton(onClick = { replyPermission(permission, "reject") }) {
                                Text("Refuser")
                            }
                        }
                    }
                }
            }

            Surface(tonalElevation = 3.dp) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .imePadding()
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    if (attachments.isNotEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = 8.dp),
                        ) {
                            items(attachments) { attachment ->
                                InputChip(
                                    selected = false,
                                    onClick = { attachments = attachments - attachment },
                                    label = {
                                        Text(
                                            attachment.name,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            if (attachment.isImage) Icons.Filled.Image else Icons.Filled.InsertDriveFile,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    trailingIcon = {
                                        Icon(Icons.Filled.Close, contentDescription = "Retirer", modifier = Modifier.size(16.dp))
                                    },
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.Bottom) {
                        IconButton(
                            onClick = {
                                picker.launch(arrayOf("image/*", "application/pdf", "video/*", "audio/*"))
                            },
                        ) {
                            Icon(Icons.Filled.AttachFile, contentDescription = "Joindre un fichier")
                        }
                        OutlinedTextField(
                            value = input,
                            onValueChange = { input = it },
                            modifier = Modifier.weight(1f),
                            placeholder = { Text("Message…") },
                            maxLines = 5,
                            shape = MaterialTheme.shapes.large,
                        )
                        IconButton(onClick = { startVoice() }) {
                            Icon(Icons.Filled.Mic, contentDescription = "Dicter")
                        }
                        FilledIconButton(
                            onClick = { send() },
                            enabled = input.isNotBlank() || attachments.isNotEmpty(),
                        ) {
                            Icon(Icons.Filled.Send, contentDescription = "Envoyer", modifier = Modifier.size(20.dp))
                        }
                    }

                    if (attachments.any { !it.readable }) {
                        Text(
                            "Images et PDF sont lus par le modèle. Vidéos/audio : joints mais non analysés.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 10.dp, top = 4.dp),
                        )
                    }
                }
            }
        }
    }

    if (showModels) {
        ModelSheet(
            models = models,
            current = selectedModel,
            onPick = { model ->
                showModels = false
                scope.launch {
                    try {
                        api.setModel(session.id, model.providerID, model.id)
                        selectedModel = model.name
                    } catch (e: Exception) {
                        error = e.message ?: "Changement de modèle impossible"
                    }
                }
            },
            onDismiss = { showModels = false },
        )
    }

    if (showSkills) {
        SkillsSheet(
            skills = skills,
            onActivate = { skill ->
                showSkills = false
                scope.launch {
                    try {
                        api.activateSkill(session.id, skill.id)
                        snackbar.showSnackbar("Skill « ${skill.name} » activé")
                    } catch (e: Exception) {
                        error = e.message ?: "Activation impossible"
                    }
                }
            },
            onInstall = {
                showSkills = false
                showInstall = true
            },
            onDismiss = { showSkills = false },
        )
    }

    if (showInstall) {
        AlertDialog(
            onDismissRequest = { showInstall = false },
            title = { Text("Installer un skill") },
            text = {
                Column {
                    Text(
                        "Décris le skill à installer (nom, dépôt GitHub ou URL). L'agent l'ajoutera côté serveur.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedTextField(
                        value = installRequest,
                        onValueChange = { installRequest = it },
                        placeholder = { Text("ex. installe le skill … depuis github.com/…") },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        minLines = 3,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val request = installRequest.trim()
                        if (request.isNotEmpty()) {
                            showInstall = false
                            installRequest = ""
                            scope.launch {
                                try {
                                    api.prompt(
                                        session.id,
                                        "Installe ce skill sur le serveur puis explique-moi comment l'utiliser : $request",
                                        emptyList(),
                                    )
                                    messages = api.messages(session.id)
                                } catch (e: Exception) {
                                    error = e.message ?: "Demande impossible"
                                }
                            }
                        }
                    },
                ) {
                    Text("Demander")
                }
            },
            dismissButton = {
                TextButton(onClick = { showInstall = false }) { Text("Annuler") }
            },
        )
    }
}

@Composable
private fun MessageBubble(message: Msg) {
    if (message.role == "user") {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Surface(
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp),
                modifier = Modifier.widthIn(max = 320.dp),
            ) {
                Text(
                    message.text.ifBlank { "(pièce jointe)" },
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    } else {
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            shape = RoundedCornerShape(6.dp, 20.dp, 20.dp, 20.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(14.dp)) {
                if (message.reasoning.isNotBlank()) {
                    ReasoningBlock(message.reasoning)
                }
                if (message.tools.isNotEmpty()) {
                    Text(
                        "⚙ " + message.tools.joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
                if (message.text.isNotBlank()) {
                    SelectionContainer {
                        Text(message.text, style = MaterialTheme.typography.bodyLarge)
                    }
                } else if (message.reasoning.isBlank() && message.tools.isEmpty()) {
                    Text("…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (!message.completed) {
                    Text(
                        "en cours…",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ReasoningBlock(text: String) {
    var open by remember { mutableStateOf(false) }
    Column {
        TextButton(
            onClick = { open = !open },
            contentPadding = PaddingValues(0.dp),
            modifier = Modifier.heightIn(min = 28.dp),
        ) {
            Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                if (open) "Masquer la réflexion" else "Réflexion",
                style = MaterialTheme.typography.labelSmall,
            )
        }
        if (open) {
            Text(
                text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
    }
}

@Composable
private fun TypingBubble() {
    Row(
        Modifier.fillMaxWidth().padding(start = 4.dp, top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
        Spacer(Modifier.width(8.dp))
        Text(
            "L'agent travaille…",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ModelSheet(
    models: List<Model>,
    current: String?,
    onPick: (Model) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var freeOnly by remember { mutableStateOf(false) }

    val filtered = models.filter { model ->
        (!freeOnly || model.free) &&
            (query.isBlank() || model.name.contains(query, ignoreCase = true) || model.id.contains(query, ignoreCase = true))
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Text("Choisir un modèle", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Rechercher…") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilterChip(
                    selected = freeOnly,
                    onClick = { freeOnly = !freeOnly },
                    label = { Text("Gratuits") },
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "${filtered.size} modèle(s)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            LazyColumn(
                Modifier.fillMaxWidth().heightIn(max = 480.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                items(filtered, key = { it.providerID + "/" + it.id }) { model ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onPick(model) }.padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(model.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                model.providerID + " · " + model.id,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (model.inputs.contains("image")) {
                            Tag("image")
                            Spacer(Modifier.width(4.dp))
                        }
                        if (model.free) {
                            Tag("gratuit")
                            Spacer(Modifier.width(4.dp))
                        }
                        if (current == model.id || current == model.name) {
                            Icon(
                                Icons.Filled.Check,
                                contentDescription = "Sélectionné",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Tag(label: String) {
    Surface(
        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f),
        shape = RoundedCornerShape(6.dp),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SkillsSheet(
    skills: List<Skill>,
    onActivate: (Skill) -> Unit,
    onInstall: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Skills", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                TextButton(onClick = onInstall) { Text("Installer") }
            }
            Text(
                "Touche un skill pour l'activer dans cette session.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (skills.isEmpty()) {
                Text(
                    "Aucun skill trouvé sur le serveur.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            }
            LazyColumn(
                Modifier.fillMaxWidth().heightIn(max = 480.dp),
                contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
            ) {
                items(skills, key = { it.id }) { skill ->
                    Column(
                        Modifier.fillMaxWidth().clickable { onActivate(skill) }.padding(vertical = 10.dp)
                    ) {
                        Text(skill.name, style = MaterialTheme.typography.titleSmall)
                        Text(
                            skill.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
