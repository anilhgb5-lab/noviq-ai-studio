package com.noviq.aistudio

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.media3.common.util.UnstableApi
import java.util.Locale
import java.io.File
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
    var generatedScript by remember { mutableStateOf("") }
    var ttsReady by remember { mutableStateOf(false) }
    var ttsStatus by remember { mutableStateOf("Preparing phone voice engine…") }
    val ttsEngine = remember { mutableStateOf<TextToSpeech?>(null) }
    var sceneImages by remember { mutableStateOf<List<android.net.Uri>>(emptyList()) }
    var voiceoverAudioUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var isRendering by remember { mutableStateOf(false) }
    var pendingVideoFile by remember { mutableStateOf<File?>(null) }
    val activeTransformer = remember { mutableStateOf<androidx.media3.transformer.Transformer?>(null) }

    DisposableEffect(context) {
        val engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
                ttsStatus = "Phone voice engine is ready."
            } else {
                ttsReady = false
                ttsStatus = "Text-to-Speech could not start. Check your phone's speech services."
            }
        }
        ttsEngine.value = engine
        onDispose {
            engine.stop()
            engine.shutdown()
            ttsEngine.value = null
            ttsReady = false
        }
    }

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

    val scriptExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
                    it.write(generatedScript)
                } ?: throw IllegalStateException("Could not write the script file.")
                message = "Script and scene plan exported successfully."
            } catch (error: Exception) {
                message = "Export failed: ${error.localizedMessage ?: "Please try again."}"
            }
        }
    }

    val audioExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("audio/wav")
    ) { destinationUri ->
        if (destinationUri != null) {
            val engine = ttsEngine.value
            val spokenText = generatedScript.lineSequence()
                .filter { it.startsWith("VOICEOVER: ") }
                .joinToString(". ") { it.removePrefix("VOICEOVER: ").trim() }
            if (!ttsReady || engine == null) {
                message = "Phone voice engine is not ready. Please wait and try again."
            } else if (spokenText.isBlank()) {
                message = "Generate a script first to create its voiceover audio."
            } else {
                val locale = if (language == "Hindi") Locale.forLanguageTag("hi-IN") else Locale.US
                val languageResult = engine.setLanguage(locale)
                if (languageResult == TextToSpeech.LANG_MISSING_DATA || languageResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                    message = "The $language voice is not installed or supported. Install it in Android Text-to-Speech settings, then try again."
                } else {
                    val audioFile = File(context.cacheDir, "noviq-voiceover-${System.currentTimeMillis()}.wav")
                    val utteranceId = "noviq-audio-${System.currentTimeMillis()}"
                    message = "Creating voiceover audio. Keep NOVIQ open until it finishes."
                    engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(id: String?) = Unit

                        override fun onDone(id: String?) {
                            if (id == utteranceId) {
                                Handler(Looper.getMainLooper()).post {
                                    try {
                                        context.contentResolver.openOutputStream(destinationUri, "w")?.use { output ->
                                            audioFile.inputStream().use { input -> input.copyTo(output) }
                                        } ?: throw IllegalStateException("Could not write to the selected location.")
                                        message = "Voiceover audio saved successfully as WAV."
                                    } catch (error: Exception) {
                                        message = "Audio save failed: ${error.localizedMessage ?: "Please try another folder."}"
                                    } finally {
                                        audioFile.delete()
                                    }
                                }
                            }
                        }

                        override fun onError(id: String?) {
                            if (id == utteranceId) {
                                Handler(Looper.getMainLooper()).post {
                                    audioFile.delete()
                                    message = "The phone voice engine could not create the audio. Try another installed voice."
                                }
                            }
                        }

                        override fun onError(id: String?, errorCode: Int) {
                            onError(id)
                        }
                    })
                    val result = engine.synthesizeToFile(spokenText, Bundle(), audioFile, utteranceId)
                    if (result == TextToSpeech.ERROR) {
                        audioFile.delete()
                        message = "Audio creation could not start. Check the installed phone voice and try again."
                    }
                }
            }
        }
    }

    val sceneImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            uris.forEach { uri ->                try {
                    context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } catch (_: SecurityException) {
                    // Temporary read access is still valid for this session.
                }
            }
            val combinedImages = (sceneImages + uris).distinct()
            sceneImages = combinedImages
            message = "${uris.size} image(s) added. ${combinedImages.size} scene image(s) selected in total."
        }
    }

    val voiceoverAudioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: SecurityException) {
                // Temporary read access is still valid for this session.
            }
            voiceoverAudioUri = uri
            message = "Voiceover audio selected."
        }
    }

    val videoSaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("video/mp4")
    ) { destinationUri ->
        val renderedFile = pendingVideoFile
        if (destinationUri != null && renderedFile != null && renderedFile.exists()) {
            try {
                context.contentResolver.openOutputStream(destinationUri, "w")?.use { output ->
                    renderedFile.inputStream().use { input -> input.copyTo(output) }
                } ?: throw IllegalStateException("Could not save the MP4 to the selected folder.")
                message = "Your 9:16 MP4 video was saved successfully."
            } catch (error: Exception) {
                message = "MP4 save failed: ${error.localizedMessage ?: "Please choose another folder."}"
            } finally {
                renderedFile.delete()
                pendingVideoFile = null
                activeTransformer.value = null
            }
        } else {
            renderedFile?.delete()
            pendingVideoFile = null
            activeTransformer.value = null
            message = "Video export was not saved. You can render it again when ready."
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
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("NOVIQ Script & Scene Studio", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Build a ready-to-edit script and scene plan on your phone. This starter tool works offline and does not use paid AI credits.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Button(
                        onClick = {
                            if (prompt.isBlank()) {
                                message = "Enter your video idea above to build its script."
                            } else {
                                generatedScript = buildProductionPlan(prompt, language, durationSeconds)
                                message = "Your script and scene plan are ready."
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Generate script & scene plan") }
                    if (generatedScript.isNotBlank()) {
                        Text(generatedScript, style = MaterialTheme.typography.bodyMedium)
                        Text("Phone voiceover · $language", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Uses the speech voice installed on your Android phone. Voice quality and language availability depend on your device settings.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(ttsStatus, style = MaterialTheme.typography.bodySmall)
                        Button(
                            onClick = {
                                val engine = ttsEngine.value
                                if (!ttsReady || engine == null) {
                                    message = "Phone voice engine is not ready yet. Please wait a moment."
                                } else {
                                    val locale = if (language == "Hindi") Locale.forLanguageTag("hi-IN") else Locale.US
                                    val languageResult = engine.setLanguage(locale)
                                    if (languageResult == TextToSpeech.LANG_MISSING_DATA || languageResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                                        message = "The $language voice is not installed or supported. Install it in Android Text-to-Speech settings, then try again."
                                    } else {
                                        val spokenText = generatedScript.lineSequence()
                                            .filter { it.startsWith("VOICEOVER: ") }
                                            .joinToString(". ") { it.removePrefix("VOICEOVER: ").trim() }
                                        if (spokenText.isBlank()) {
                                            message = "Generate a script first to preview its voiceover."
                                        } else {
                                            engine.speak(spokenText, TextToSpeech.QUEUE_FLUSH, null, "noviq-voice-preview")
                                            message = "Playing $language voiceover preview."
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = ttsReady
                        ) { Text("Play voiceover preview") }
                        OutlinedButton(
                            onClick = {
                                ttsEngine.value?.stop()
                                message = "Voiceover preview stopped."
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Stop voiceover") }

                        OutlinedButton(
                            onClick = {
                                if (generatedScript.isBlank()) {
                                    message = "Generate a script first to save its voiceover."                                } else {
                                    audioExportLauncher.launch(
                                        if (language == "Hindi") "noviq-voiceover-hindi.wav" else "noviq-voiceover-english.wav"
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = ttsReady
                        ) { Text("Save voiceover audio (WAV)") }
                        OutlinedButton(
                            onClick = {
                                val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                clipboard.setPrimaryClip(android.content.ClipData.newPlainText("NOVIQ script", generatedScript))
                                message = "Script copied to clipboard."
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Copy script") }
                        OutlinedButton(
                            onClick = { scriptExportLauncher.launch("noviq-script-and-scenes.txt") },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Export script as text file") }
                    }
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("NOVIQ Video Maker · v0.7.0", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Create a real vertical MP4 slideshow on your phone using your scene images and optional WAV voiceover. No paid video API is used.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedButton(
                        onClick = { sceneImagePicker.launch(arrayOf("image/*")) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (sceneImages.isEmpty()) "Choose scene images" else "Add more scene images") }
                    Text(
                        if (sceneImages.isEmpty()) "No scene images selected." else "${sceneImages.size} scene image(s) ready. Add more in another selection; duplicates are ignored.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (sceneImages.isNotEmpty()) {
                        OutlinedButton(
                            onClick = {
                                sceneImages = emptyList()
                                message = "Scene image selection cleared."
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Clear scene images") }
                    }
                    OutlinedButton(
                        onClick = { voiceoverAudioPicker.launch(arrayOf("audio/wav", "audio/*")) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (voiceoverAudioUri == null) "Add WAV voiceover (optional)" else "Change voiceover audio") }
                    Text(
                        if (voiceoverAudioUri == null) "You can render without audio, or add the WAV exported above." else "Voiceover audio attached.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Button(
                        onClick = {
                            if (sceneImages.isEmpty()) {
                                message = "Choose at least one scene image before rendering."
                            } else {
                                val totalMs = durationSeconds * 1000L
                                val sceneCaptions = if (captions) {
                                    generatedScript.lineSequence()
                                        .filter { it.startsWith("ON-SCREEN TEXT: ") }
                                        .map { it.removePrefix("ON-SCREEN TEXT: ").trim() }
                                        .toList()
                                } else emptyList()
                                val outputFile = File(context.cacheDir, "noviq-video-${System.currentTimeMillis()}.mp4")
                                isRendering = true
                                message = "Rendering your MP4 on this phone. Keep NOVIQ open until export finishes."
                                try {
                                    activeTransformer.value = renderNoviqSlideshow(
                                        context = context,
                                        imageUris = sceneImages,
                                        audioUri = voiceoverAudioUri,
                                        captions = sceneCaptions,
                                        totalDurationMs = totalMs,
                                        outputFile = outputFile,
                                        onCompleted = { completedFile ->
                                            isRendering = false
                                            pendingVideoFile = completedFile
                                            message = "MP4 rendered. Choose where to save it."
                                            videoSaveLauncher.launch("NOVIQ-video-${System.currentTimeMillis()}.mp4")
                                        },
                                        onError = { errorMessage ->
                                            isRendering = false
                                            activeTransformer.value = null
                                            outputFile.delete()
                                            message = "Video rendering failed: $errorMessage"
                                        }
                                    )
                                } catch (error: Exception) {
                                    isRendering = false
                                    outputFile.delete()
                                    message = "Could not start video rendering: ${error.localizedMessage ?: "Please try again."}"
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isRendering && sceneImages.isNotEmpty()
                    ) { Text(if (isRendering) "Rendering video…" else "Render vertical MP4 video") }
                }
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



private fun buildProductionPlan(topic: String, language: String, duration: Int): String {
    val cleanPrompt = topic.trim().replace(Regex("\\s+"), " ")
    val lower = cleanPrompt.lowercase(Locale.ROOT)
    val isHindi = language == "Hindi"
    val isSoldierStory = listOf("soldier", "army", "jawan", "sainik", "fauji", "military", "भारतीय सैनिक", "जवान", "सैनिक", "फौजी")
        .any { lower.contains(it) }
    val isVisualPrompt = isSoldierStory || listOf(
        "cinematic", "visual", "scene", "realistic", "sunrise", "sunset", "walking",
        "mountain", "camera", "shot", "portrait", "animation", "inspirational atmosphere",
        "दृश्य", "सिनेमैटिक", "पहाड़", "सूर्योदय"
    ).any { lower.contains(it) }

    val title = if (isSoldierStory) {
        if (isHindi) "पहाड़ों में बढ़ता एक भारतीय जवान" else "An Indian soldier moving through the mountains"
    } else cleanPrompt

    val hindiVoice: List<String>
    val hindiVisuals: List<String>
    val hindiCaptions: List<String>
    val englishVoice: List<String>
    val englishVisuals: List<String>
    val englishCaptions: List<String>

    if (isSoldierStory) {
        hindiVoice = listOf(
            "सूरज की पहली किरणों के साथ, एक भारतीय जवान पहाड़ों की कठिन राह पर आगे बढ़ रहा है। उसके हर कदम में साहस और कर्तव्य का संकल्प है।",
            "ऊँचे पहाड़ हों, ठंडी हवाएँ हों या लंबा रास्ता—वर्दी पहनने वाला यह जवान जानता है कि उसकी जिम्मेदारी आराम से कहीं बड़ी है।",
            "देश की रक्षा केवल सीमा पर खड़े रहने का नाम नहीं। यह अनुशासन, त्याग और हर परिस्थिति में डटे रहने की भावना है।",
            "ऐसे ही अनगिनत जवानों के हौसले से देश सुरक्षित महसूस करता है। उनके साहस और समर्पण को दिल से सलाम।"
        )
        hindiVisuals = listOf(
            "सूर्योदय के समय विशाल हिमालयी पहाड़। एक भारतीय सैनिक दूर से फ्रेम में दिखाई देता है और पथरीली पहाड़ी पगडंडी पर आगे बढ़ता है। वाइड सिनेमैटिक शॉट, सुनहरी रोशनी, यथार्थवादी दृश्य।",
            "सैनिक के मजबूत बूटों के कदमों का लो-एंगल क्लोज़-अप। ठंडी हवा में वर्दी हल्की हिलती है, पीछे धुंध से ढकी पहाड़ियाँ। धीमा ट्रैकिंग शॉट।",
            "सैनिक कुछ पल रुककर दूर फैली पर्वत-श्रृंखला को देखता है। चेहरे पर शांत दृढ़ता, प्राकृतिक सुबह की रोशनी, भावनात्मक मिड शॉट।",
            "सैनिक फिर से पहाड़ी रास्ते पर आगे बढ़ता है। कैमरा धीरे-धीरे पीछे हटता है और विशाल पर्वतों के बीच उसका दृढ़ सिल्हूट दिखाई देता है। प्रेरणादायक सिनेमैटिक समापन।"
        )
        hindiCaptions = listOf("हर कदम में साहस", "कर्तव्य सबसे पहले", "अनुशासन और त्याग", "जवानों को सलाम")
        englishVoice = listOf(
            "With the first light of sunrise, an Indian soldier walks along a rugged mountain trail. Every step carries courage and a promise of duty.",
            "High mountains, cold winds and long roads do not weaken this resolve. A soldier knows that responsibility is greater than comfort.",
            "Serving the nation is more than standing at a border. It is discipline, sacrifice and the determination to keep moving through every challenge.",
            "The courage of countless soldiers gives a nation strength. Today, we salute their dedication and service."
        )
        englishVisuals = listOf(
            "Wide cinematic shot of a lone Indian soldier walking along a rugged Himalayan trail at sunrise, golden light, realistic mountains and atmospheric mist.",
            "Low-angle close-up of military boots stepping on the rocky trail, uniform moving gently in the cold mountain wind, slow tracking shot.",
            "Medium shot of the soldier pausing to look across the mountain range, calm determined expression, natural dawn lighting.",
            "The soldier continues along the ridge as the camera slowly pulls back, revealing the vast mountains and a determined silhouette, inspirational cinematic ending."
        )
        englishCaptions = listOf("Courage in every step", "Duty before comfort", "Discipline and sacrifice", "Salute to our soldiers")
    } else if (isVisualPrompt) {
        hindiVoice = listOf(
            "हर यादगार सफ़र की शुरुआत एक छोटे से कदम से होती है। कभी-कभी एक दृश्य भी हमें नई उम्मीद दे जाता है।",
            "रास्ते की खूबसूरती सिर्फ मंज़िल में नहीं, बल्कि हर उस पल में होती है जिसे हम हिम्मत और विश्वास के साथ जीते हैं।",
            "चुनौतियाँ आएँ तो रुकिए मत। अपने उद्देश्य को याद रखिए और एक कदम आगे बढ़ाते रहिए।",
            "क्योंकि असली प्रेरणा मंज़िल तक पहुँचने में ही नहीं, बल्कि हौसले के साथ चलते रहने में है।"
        )
        hindiVisuals = listOf(
            "दिए गए विचार के मुख्य विषय को स्थापित करने वाला भव्य वाइड शॉट। प्राकृतिक रोशनी, यथार्थवादी बनावट और धीमा कैमरा मूवमेंट।",
            "मुख्य विषय का भावनात्मक क्लोज़-अप। वातावरण और छोटी-छोटी गतिविधियों को विस्तार से दिखाएँ।",
            "कहानी में प्रगति दिखाने वाला मिड शॉट। कैमरा विषय के साथ सहज गति से आगे बढ़े।",
            "एक यादगार वाइड फाइनल शॉट, संतुलित फ्रेमिंग और प्रेरणादायक मूड के साथ।"
        )
        hindiCaptions = listOf("एक नई शुरुआत", "हर पल की अपनी कहानी", "हौसला बनाए रखें", "आगे बढ़ते रहें")
        englishVoice = listOf(
            "Every memorable journey begins with a single step. Sometimes, one powerful moment is enough to give us hope.",
            "The beauty of a journey is not only in its destination, but in every moment we experience with courage and belief.",
            "When challenges appear, remember your purpose and keep moving forward, one step at a time.",
            "Because inspiration is not only about reaching the destination. It is about having the courage to continue."
        )
        englishVisuals = listOf(
            "Establish the main subject from the supplied idea in a cinematic wide shot, natural lighting, realistic textures and a slow camera movement.",
            "Emotional close-up of the main subject, showing atmosphere, texture and small natural movements in detail.",
            "A medium tracking shot showing progress in the story, with smooth camera movement and consistent subject appearance.",
            "A memorable final wide shot with balanced composition and an uplifting cinematic mood."
        )
        englishCaptions = listOf("A new beginning", "Every moment has a story", "Keep your courage", "Keep moving forward")
    } else {
        hindiVoice = listOf(
            "क्या आप जानते हैं कि ${cleanPrompt} हमारे रोज़मर्रा के जीवन से कैसे जुड़ता है? आइए इसे आसान भाषा में समझते हैं।",
            "इस विषय को समझने का पहला कदम है सही जानकारी और उसके पीछे का कारण जानना। अधूरी बातों पर भरोसा न करें।",
            "एक उपयोगी कदम यह है कि जानकारी को अपनी परिस्थिति के अनुसार अपनाएँ और ज़रूरत पड़ने पर योग्य विशेषज्ञ से सलाह लें।",
            "सही जानकारी बेहतर फैसले लेने में मदद करती है। इस वीडियो को उस व्यक्ति तक पहुँचाएँ जिसे इससे फायदा हो सकता है।"
        )
        hindiVisuals = listOf(
            "विषय को तुरंत पहचानने योग्य रोज़मर्रा के दृश्य से शुरू करें। साफ़ फ्रेम और दर्शक का ध्यान खींचने वाला शुरुआती शॉट।",
            "मुख्य विचार को सरल प्रतीकों या वास्तविक उदाहरण से समझाने वाला मिड शॉट।",
            "दर्शक को दिखाएँ कि इस जानकारी को व्यवहार में कैसे अपनाया जा सकता है।",
            "मुख्य संदेश को दोहराने वाला साफ़ और यादगार समापन दृश्य।"
        )
        hindiCaptions = listOf("जानिए क्यों", "सही जानकारी ज़रूरी", "काम की सलाह", "जानकारी साझा करें")
        englishVoice = listOf(
            "Do you know how ${cleanPrompt} connects with everyday life? Let's understand it in simple terms.",
            "The first step is to understand the facts and the reasons behind them. Do not rely on incomplete information.",
            "Apply what you learn to your own situation and consult a qualified professional when needed.",
            "Good information helps us make better decisions. Share this video with someone who may benefit."
        )
        englishVisuals = listOf(
            "Open with a relatable real-life scene that immediately communicates the topic, using a clear attention-grabbing shot.",
            "Explain the central idea through a simple visual metaphor or realistic example in a medium shot.",
            "Show how the viewer can apply the information in a practical everyday situation.",
            "End with a clean, memorable visual that reinforces the key message."
        )
        englishCaptions = listOf("Why it matters", "Facts matter", "A useful takeaway", "Share what you learn")
    }

    val voices = if (isHindi) hindiVoice else englishVoice
    val visuals = if (isHindi) hindiVisuals else englishVisuals
    val captions = if (isHindi) hindiCaptions else englishCaptions
    val labels = if (isHindi) listOf("हुक", "कहानी आगे बढ़े", "मुख्य संदेश", "समापन") else listOf("Hook", "Build the story", "Key message", "Closing")
    val sceneCount = if (duration <= 15) 3 else 4
    val boundaries = (0..sceneCount).map { duration * it / sceneCount }

    return buildString {
        appendLine("NOVIQ AI STUDIO — SCRIPT & SCENE PLAN")
        appendLine("Topic: $title")
        appendLine("Language: $language")
        appendLine("Target duration: $duration seconds")
        appendLine("Input type: ${if (isVisualPrompt) "Visual / cinematic prompt" else "Informational topic"}")
        appendLine()
        appendLine(if (isHindi) "वॉइसओवर स्क्रिप्ट और दृश्य योजना" else "VOICEOVER SCRIPT & VISUAL PLAN")
        for (i in 0 until sceneCount) {
            appendLine()
            appendLine("${labels[i]} | ${boundaries[i]}–${boundaries[i + 1]} sec")
            appendLine("VOICEOVER: ${voices[i]}")
            appendLine("VISUAL: ${visuals[i]}")
            appendLine("ON-SCREEN TEXT: ${captions[i]}")
        }
        appendLine()
        appendLine(if (isHindi) "एडिटिंग नोट: 9:16 वर्टिकल फ्रेम रखें। हर दृश्य के लिए अलग इमेज चुनें, एक जैसी रंग-शैली बनाए रखें और कैप्शन को आवाज़ के साथ मिलाएँ।" else "EDITING NOTE: Use a 9:16 vertical frame. Choose a separate image for each scene, keep a consistent visual style and synchronize captions with narration.")
        appendLine(if (isHindi) "ध्यान दें: यह ऑफलाइन स्क्रिप्ट ड्राफ्ट है। प्रकाशित करने से पहले भाषा और तथ्यों की जाँच करें।" else "NOTE: This is an offline script draft. Review wording and facts before publishing.")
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