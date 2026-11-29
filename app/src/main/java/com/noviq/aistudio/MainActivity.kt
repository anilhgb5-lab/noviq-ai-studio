package com.noviq.aistudio

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import org.json.JSONObject

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { NOVIQHome() } }
    }
}

@Composable
private fun NOVIQHome() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("noviq_projects", android.content.Context.MODE_PRIVATE) }

    var prompt by remember { mutableStateOf(prefs.getString("prompt", "") ?: "") }
    var selectedImage by remember { mutableStateOf(prefs.getString("image_uri", null)) }
    var voiceover by remember { mutableStateOf(prefs.getBoolean("voiceover", true)) }
    var captions by remember { mutableStateOf(prefs.getBoolean("captions", false)) }
    var language by remember { mutableStateOf(prefs.getString("language", "Hindi") ?: "Hindi") }
    val durationOptions = listOf(8, 15, 30, 60, 90, 180)
    var durationSeconds by remember { mutableIntStateOf(prefs.getInt("duration_seconds", 60)) }
    var durationMenuExpanded by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("Your saved project will appear here.") }

    val backupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            try {
                val backup = JSONObject()
                    .put("app", "NOVIQ AI Studio")
                    .put("version", 1)
                    .put("prompt", prompt)
                    .put("voiceover", voiceover)
                    .put("captions", captions)
                    .put("language", language)
                    .put("duration_seconds", durationSeconds)
                    .put("saved_at", prefs.getLong("saved_at", 0L))
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
                    it.write(backup.toString(2))
                } ?: throw IllegalStateException("Could not open the selected backup location.")
                message = "Backup exported successfully. Keep the JSON file safe. Re-select your image after restoring."
            } catch (error: Exception) {
                message = "Backup failed: ${error.localizedMessage ?: "Please try again."}"
            }
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val jsonText = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: throw IllegalStateException("Could not read the selected file.")
                val backup = JSONObject(jsonText)
                if (backup.optString("app") != "NOVIQ AI Studio" || backup.optInt("version", -1) != 1) {
                    throw IllegalArgumentException("This is not a supported NOVIQ backup file.")
                }
                val restoredPrompt = backup.optString("prompt", "")
                val restoredVoiceover = backup.optBoolean("voiceover", true)
                val restoredCaptions = backup.optBoolean("captions", false)
                val restoredLanguage = if (backup.optString("language", "Hindi") == "English") "English" else "Hindi"
                val restoredDuration = backup.optInt("duration_seconds", 60).let { if (it in durationOptions) it else 60 }
                prefs.edit()
                    .putString("prompt", restoredPrompt)
                    .remove("image_uri")
                    .putBoolean("voiceover", restoredVoiceover)
                    .putBoolean("captions", restoredCaptions)
                    .putString("language", restoredLanguage)
                    .putInt("duration_seconds", restoredDuration)
                    .putLong("saved_at", backup.optLong("saved_at", System.currentTimeMillis()))
                    .apply()
                prompt = restoredPrompt
                selectedImage = null
                voiceover = restoredVoiceover
                captions = restoredCaptions
                language = restoredLanguage
                durationSeconds = restoredDuration
                message = "Project restored successfully. Choose your image again if the project used one."
            } catch (error: Exception) {
                message = "Restore failed: ${error.localizedMessage ?: "Choose a valid NOVIQ backup JSON file."}"
            }
        }
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
                // The image can still be used during this app session if permission cannot be persisted.
            }
            selectedImage = uri.toString()
            prefs.edit().putString("image_uri", uri.toString()).apply()
            message = "Image selected. Save your project to keep its details on this phone."
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("NOVIQ AI Studio", style = MaterialTheme.typography.headlineMedium)
            Text("Create short videos from an idea or an image.", style = MaterialTheme.typography.bodyLarge)

            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Describe your video") },
                placeholder = { Text("Example: A 60-second Hindi health awareness video...") },
                minLines = 3
            )

            OutlinedButton(
                onClick = { imagePicker.launch(arrayOf("image/*")) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (selectedImage == null) "Choose an image (optional)" else "Change selected image")
            }
            if (selectedImage != null) {
                Text("Image attached", style = MaterialTheme.typography.bodyMedium)
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Video settings", style = MaterialTheme.typography.titleMedium)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Video duration:")
                        androidx.compose.foundation.layout.Box {
                            OutlinedButton(onClick = { durationMenuExpanded = true }) {
                                Text("$durationSeconds seconds  ·  Change")
                            }
                            DropdownMenu(expanded = durationMenuExpanded, onDismissRequest = { durationMenuExpanded = false }) {
                                durationOptions.forEach { seconds ->
                                    DropdownMenuItem(
                                        text = { Text(if (seconds == 60) "60 seconds (Recommended)" else "$seconds seconds") },
                                        onClick = { durationSeconds = seconds; durationMenuExpanded = false }
                                    )
                                }
                            }
                        }
                    }
                    SettingSwitch("Voiceover", voiceover) { voiceover = it }
                    SettingSwitch("Add captions", captions) { captions = it }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Voice language:")
                        OutlinedButton(onClick = { language = if (language == "Hindi") "English" else "Hindi" }) {
                            Text("$language  ·  Change")
                        }
                    }
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Free AI video tools", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Open a free external creator. Sign-in, free credits, watermarks and regional availability depend on each service.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedButton(
                        onClick = { openExternalWebsite(context, "https://labs.google/fx/tools/flow") },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Open Google Flow") }
                    OutlinedButton(
                        onClick = { openExternalWebsite(context, "https://app.pixverse.ai/") },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Open PixVerse") }
                    OutlinedButton(
                        onClick = { openExternalWebsite(context, "https://dreamina.capcut.com/ai-tool/home?type=video") },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Open Dreamina") }
                    OutlinedButton(
                        onClick = {
                            if (prompt.isBlank()) {
                                message = "Enter your video idea first, then copy it."
                            } else {
                                val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                clipboard.setPrimaryClip(android.content.ClipData.newPlainText("NOVIQ video idea", prompt))
                                message = "Video idea copied. Paste it into your chosen AI video tool."
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Copy video idea") }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Find more AI tools", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Explore specialist tools and compare free plans before spending money. These directories are optional discovery links, not required subscriptions.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedButton(
                        onClick = { openExternalWebsite(context, "https://theresanaiforthat.com/") },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Explore There's An AI For That") }
                    OutlinedButton(
                        onClick = { openExternalWebsite(context, "https://www.aitoolindex.org/best/video/") },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Compare free & budget video AI tools") }
                }
            }

            Button(
                onClick = {
                    if (prompt.isBlank() && selectedImage == null) {
                        message = "Please enter a video idea or choose an image."
                    } else {
                        prefs.edit()
                            .putString("prompt", prompt)
                            .putString("image_uri", selectedImage)
                            .putBoolean("voiceover", voiceover)
                            .putBoolean("captions", captions)
                            .putString("language", language)
                            .putInt("duration_seconds", durationSeconds)
                            .putLong("saved_at", System.currentTimeMillis())
                            .apply()
                        message = "Project saved on this phone. Video generation is not connected yet."
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save project")
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Project backup", style = MaterialTheme.typography.titleMedium)
                    Text("Export your idea and settings to a JSON file before changing or reinstalling the app. Images are not included.", style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(
                        onClick = { backupLauncher.launch("noviq-project-backup.json") },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Back up project") }
                    OutlinedButton(
                        onClick = { restoreLauncher.launch(arrayOf("application/json", "text/*")) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Restore project") }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(message, style = MaterialTheme.typography.bodyMedium)
            Text("Your project details stay on this phone unless you export a backup. AI video generation is a future step.", style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun SettingSwitch(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}


private fun openExternalWebsite(context: android.content.Context, url: String) {
    try {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url))
        )
    } catch (_: Exception) {
        android.widget.Toast.makeText(context, "Could not open the website. Please try your browser.", android.widget.Toast.LENGTH_LONG).show()
    }
}
