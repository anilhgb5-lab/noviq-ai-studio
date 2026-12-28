package com.noviq.life

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.noviq.life.core.calculator.CalculatorEngine
import com.noviq.life.core.planner.BasicCommandRouter
import com.noviq.life.core.planner.RoutedRequest
import java.text.DecimalFormat

private val NoviqBlue = Color(0xFF268BFF)
private val Night = Color(0xFF08111F)
private val Panel = Color(0xFF111E30)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { NoviqTheme { NoviqHome(this) } }
    }
}

@Composable
private fun NoviqTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = darkColorScheme(
        primary = NoviqBlue, background = Night, surface = Panel,
        onBackground = Color.White, onSurface = Color.White
    ), content = content)
}

private data class UtilityTile(val title: String, val subtitle: String, val prompt: String)

@Composable
private fun NoviqHome(context: Context) {
    var request by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("Your task results will appear here.") }
    var note by remember {
        mutableStateOf(context.getSharedPreferences("noviq_notes", Context.MODE_PRIVATE)
            .getString("quick_note", "") ?: "")
    }
    val utilities = listOf(
        UtilityTile("Calculate", "Offline arithmetic", "calculate 125 * (8 + 2)"),
        UtilityTile("Convert", "Units and measures", "convert 5 km to miles"),
        UtilityTile("Documents", "PDF and text tools", "open document tools"),
        UtilityTile("Translate", "Languages and text", "translate hello to Hindi"),
        UtilityTile("Organize", "Quick notes", "save a note"),
        UtilityTile("Create", "Documents and ideas", "help me write a letter")
    )

    fun runCommand() {
        when (val routed = BasicCommandRouter().route(request)) {
            is RoutedRequest.OpenCapability -> {
                if (routed.capabilityId == "noviq.calculate.basic") {
                    val calculation = CalculatorEngine().calculate(routed.userText)
                    result = calculation.fold(
                        onSuccess = { "Result: " + DecimalFormat("0.##########").format(it) },
                        onFailure = { "Calculator: " + (it.message ?: "Could not calculate.") }
                    )
                } else if (routed.capabilityId == "noviq.convert.length") {
                    result = "Converter request detected: ${routed.userText}\nThe next build step will add the interactive unit selector."
                } else {
                    result = "Request routed to ${routed.capabilityId}. This capability is not active yet."
                }
            }
            is RoutedRequest.Explain -> result = routed.message
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = Night) {
        Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
            Text("NOVIQ", style = MaterialTheme.typography.headlineLarge, color = NoviqBlue)
            Text("Think Beyond. Discover More.", style = MaterialTheme.typography.titleMedium)
            Text("One App. Infinite Possibilities.", color = Color.LightGray)
            Spacer(Modifier.height(22.dp))
            Text("What would you like to accomplish?", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = request, onValueChange = { request = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Try: calculate 12 * (4 + 3)") },
                minLines = 2, shape = RoundedCornerShape(16.dp)
            )
            Spacer(Modifier.height(8.dp))
            Button(onClick = { runCommand() }, modifier = Modifier.fillMaxWidth(),
                enabled = request.isNotBlank()) { Text("Run task") }
            Spacer(Modifier.height(10.dp))
            Card(colors = CardDefaults.cardColors(containerColor = Panel),
                shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Text(result, modifier = Modifier.padding(16.dp), color = Color.White)
            }
            Spacer(Modifier.height(18.dp))
            Text("Explore capabilities", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(10.dp))
            LazyVerticalGrid(
                columns = GridCells.Fixed(2), modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(utilities) { utility ->
                    Card(colors = CardDefaults.cardColors(containerColor = Panel),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.clickable { request = utility.prompt }) {
                        Column(Modifier.padding(14.dp)) {
                            Text(utility.title, color = NoviqBlue, style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(5.dp))
                            Text(utility.subtitle, color = Color.LightGray, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            Text("Quick note (saved on this device)", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = note, onValueChange = { note = it },
                    modifier = Modifier.weight(1f), placeholder = { Text("Keep a thought…") },
                    singleLine = true)
                Button(onClick = {
                    context.getSharedPreferences("noviq_notes", Context.MODE_PRIVATE)
                        .edit().putString("quick_note", note).apply()
                    result = "Quick note saved locally on this device."
                }) { Text("Save") }
            }
        }
    }
}
