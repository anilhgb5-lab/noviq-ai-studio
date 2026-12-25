package com.noviq.life

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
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

private val NoviqBlue = Color(0xFF268BFF)
private val Night = Color(0xFF08111F)
private val Panel = Color(0xFF111E30)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { NoviqTheme { NoviqHome() } }
    }
}

@Composable
private fun NoviqTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = darkColorScheme(
        primary = NoviqBlue,
        background = Night,
        surface = Panel,
        onBackground = Color.White,
        onSurface = Color.White
    ), content = content)
}

private data class UtilityTile(val title: String, val subtitle: String)

@Composable
private fun NoviqHome() {
    var request by remember { mutableStateOf("") }
    val utilities = listOf(
        UtilityTile("Calculate", "Numbers and formulas"),
        UtilityTile("Convert", "Units and measures"),
        UtilityTile("Documents", "PDF and text tools"),
        UtilityTile("Translate", "Languages and text"),
        UtilityTile("Organize", "Notes and reminders"),
        UtilityTile("Create", "Documents and ideas")
    )

    Surface(modifier = Modifier.fillMaxSize(), color = Night) {
        Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
            Text("NOVIQ", style = MaterialTheme.typography.headlineLarge, color = NoviqBlue)
            Text("Think Beyond. Discover More.", style = MaterialTheme.typography.titleMedium)
            Text("One App. Infinite Possibilities.", color = Color.LightGray)
            Spacer(Modifier.height(24.dp))
            Text("What would you like to accomplish?", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = request,
                onValueChange = { request = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Describe a task or ask NOVIQ…") },
                minLines = 2,
                shape = RoundedCornerShape(16.dp)
            )
            Spacer(Modifier.height(8.dp))
            Button(onClick = { /* Intent routing will be implemented in the next milestone. */ },
                modifier = Modifier.fillMaxWidth(), enabled = request.isNotBlank()) {
                Text("Explore task")
            }
            Spacer(Modifier.height(24.dp))
            Text("Explore capabilities", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(12.dp))
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(utilities) { utility ->
                    Card(colors = CardDefaults.cardColors(containerColor = Panel),
                        shape = RoundedCornerShape(18.dp)) {
                        Column(Modifier.padding(16.dp)) {
                            Text(utility.title, color = NoviqBlue, style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(6.dp))
                            Text(utility.subtitle, color = Color.LightGray, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}
