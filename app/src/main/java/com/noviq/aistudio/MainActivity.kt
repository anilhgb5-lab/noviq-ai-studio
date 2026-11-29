package com.noviq.aistudio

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { NOVIQHome() } }
    }
}

@Composable
private fun NOVIQHome() {
    var prompt by remember { mutableStateOf("") }
    var selectedImage by remember { mutableStateOf<String?>(null) }
    var voiceover by remember { mutableStateOf(true) }
    var captions by remember { mutableStateOf(false) }
    var language by remember { mutableStateOf("Hindi") }
    var message by remember { mutableStateOf("Your video project will appear here.") }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        selectedImage = uri?.toString()
        if (uri != null) message = "Image selected. Video generation will be connected in the next phase."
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
                placeholder = { Text("Example: A 30-second Hindi health awareness video...") },
                minLines = 3
            )

            OutlinedButton(
                onClick = { imagePicker.launch("image/*") },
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
                    message = when {
                        prompt.isBlank() && selectedImage == null -> "Please enter a video idea or choose an image."
                        else -> "Project details saved in this prototype. Video generation is not connected yet."
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Create my video")
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(message, style = MaterialTheme.typography.bodyMedium)
            Text("Prototype preview • Generation service coming next", style = MaterialTheme.typography.labelSmall)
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
