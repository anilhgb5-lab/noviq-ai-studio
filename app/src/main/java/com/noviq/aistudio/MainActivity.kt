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

            Spacer(modifier = Modifier.height(4.dp))
            Text(message, style = MaterialTheme.typography.bodyMedium)
            Text("Your project details stay on this phone. AI video generation is a future step.", style = MaterialTheme.typography.labelSmall)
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
