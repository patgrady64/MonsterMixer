package com.pgdevhouse.monstermixer

import android.content.Context
import android.media.MediaPlayer
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import androidx.activity.compose.setContent

// DataStore Setup
val Context.dataStore by preferencesDataStore(name = "game_history")
val HISTORY_KEY = stringPreferencesKey("history_list")

// Monster Laboratory Colors
val DarkLabBackground = Color(0xFF1C1B1F)
val LabGreen = Color(0xFFD0F8D7) // Neonish light
val LabPurple = Color(0xFFD0BCFF)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = DarkLabBackground,
                    surface = Color(0xFF2D2B30),
                    primary = LabGreen,
                    secondary = LabPurple,
                    onBackground = Color.White
                )
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    MonsterMixerApp()
                }
            }
        }
    }
}

@Composable
fun MonsterMixerApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // State
    var adjPool by remember { mutableStateOf(listOf<String>()) }
    var animalPool by remember { mutableStateOf(listOf<String>()) }
    var powerPool by remember { mutableStateOf(listOf<String>()) }
    var adjIterator by remember { mutableStateOf(mutableListOf<String>()) }
    var animalIterator by remember { mutableStateOf(mutableListOf<String>()) }
    var powerIterator by remember { mutableStateOf(mutableListOf<String>()) }
    var monsterText by remember { mutableStateOf("Ready to experiment?") }

    var connorScore by remember { mutableStateOf(0) }
    var maxScore by remember { mutableStateOf(0) }
    var history by remember { mutableStateOf(listOf<String>()) }

    var timeLeft by remember { mutableStateOf(120000L) }
    var isRunning by remember { mutableStateOf(false) }
    var showModal by remember { mutableStateOf(false) }
    var inputTime by remember { mutableStateOf("120") }

    // Init
    LaunchedEffect(Unit) {
        adjPool = context.assets.open("adjectives.txt").bufferedReader().readLines()
        animalPool = context.assets.open("animals.txt").bufferedReader().readLines()
        powerPool = context.assets.open("powers.txt").bufferedReader().readLines()
        adjIterator = adjPool.shuffled().toMutableList()
        animalIterator = animalPool.shuffled().toMutableList()
        powerIterator = powerPool.shuffled().toMutableList()

        val prefs = context.dataStore.data.first()
        val savedHistory = prefs[HISTORY_KEY]
        if (savedHistory != null) {
            history = savedHistory.split("|||")
        }
    }

    // Timer logic
    LaunchedEffect(isRunning, timeLeft) {
        if (isRunning && timeLeft > 0) {
            kotlinx.coroutines.delay(1000)
            timeLeft -= 1000
        } else if (timeLeft <= 0 && isRunning) {
            isRunning = false
            val mp = MediaPlayer.create(context, R.raw.celebration)
            mp.start()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp) // Perfect spacing between all main cards
    ) {
        Text("MONSTER LAB", style = MaterialTheme.typography.headlineLarge, color = LabGreen, fontWeight = FontWeight.Bold)

        // Timer Area
// Timer Card
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth() // Ensure the column fills the card width
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally, // Centers the content horizontally
                verticalArrangement = Arrangement.Center // Centers the content vertically
            ) {
                Text(
                    text = "${(timeLeft / 60000)}:${((timeLeft % 60000) / 1000).toString().padStart(2, '0')}",
                    style = MaterialTheme.typography.displayMedium
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally) // Centers the row of buttons
                ) {
                    Button(onClick = { isRunning = !isRunning }) {
                        Text(if (isRunning) "Pause" else "Start Timer")
                    }
                    Button(
                        onClick = { showModal = true },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                    ) {
                        Text("Set Time")
                    }
                }
            }
        }

        // Generator Area (Made bigger and centered)
        Card(modifier = Modifier.fillMaxWidth().height(180.dp)) {
            Column(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(monsterText, style = MaterialTheme.typography.headlineSmall, color = LabPurple, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = {
                        if (adjIterator.isEmpty()) adjIterator = adjPool.shuffled().toMutableList()
                        if (animalIterator.isEmpty()) animalIterator = animalPool.shuffled().toMutableList()
                        if (powerIterator.isEmpty()) powerIterator = powerPool.shuffled().toMutableList()

                        monsterText = "${adjIterator.removeAt(0)} ${animalIterator.removeAt(0)} with ${powerIterator.removeAt(0)}"
                    },
                    modifier = Modifier.fillMaxWidth(0.8f) // Button takes 80% width
                ) { Text("Mix It Up!", style = MaterialTheme.typography.titleMedium) }
            }
        }

        // Scoreboard Area
        Card(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(24.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly // Even spacing between Connor and Max
            ) {
                ScoreControl("Connor", connorScore, { connorScore-- }, { connorScore++ })
                ScoreControl("Max", maxScore, { maxScore-- }, { maxScore++ })
            }
// Save Button
            Button(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
                onClick = {
                    // 1. Create the timestamp
                    val current = LocalDateTime.now()
                    val formatter = DateTimeFormatter.ofPattern("MM/dd/yyyy - h:mma")
                    val timestamp = current.format(formatter).lowercase()

                    // 2. Add to history with the timestamp
                    val newEntry = "$timestamp | Connor: $connorScore, Max: $maxScore"
                    val updatedHistory = history + newEntry
                    history = updatedHistory

                    // 3. Save to DataStore
                    scope.launch {
                        context.dataStore.edit { prefs ->
                            prefs[HISTORY_KEY] = updatedHistory.joinToString("|||")
                        }
                    }

                    // 4. Reset scores
                    connorScore = 0
                    maxScore = 0
                }
            ) { Text("Save Score & Reset") }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // History
        Text("RESEARCH LOG", style = MaterialTheme.typography.titleLarge, color = LabGreen, fontWeight = FontWeight.Bold)

        history.forEachIndexed { index, entry ->
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Entry Text
                    Text(
                        text = entry,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Delete Action
                    IconButton(onClick = {
                        val updatedHistory = history.toMutableList().apply { removeAt(index) }
                        history = updatedHistory
                        scope.launch { context.dataStore.edit { prefs -> prefs[HISTORY_KEY] = updatedHistory.joinToString("|||") } }
                    }) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete",
                            tint = MaterialTheme.colorScheme.error // Makes the icon stand out as an action
                        )
                    }
                }
            }
        }
    }

    if (showModal) {
        AlertDialog(onDismissRequest = { showModal = false }, title = { Text("Set Seconds") }, text = {
            OutlinedTextField(value = inputTime, onValueChange = { inputTime = it }, label = { Text("Seconds") })
        }, confirmButton = {
            Button(onClick = {
                val seconds = inputTime.toLongOrNull() ?: 120L
                timeLeft = seconds * 1000L
                showModal = false
            }) { Text("Confirm") }
        })
    }
}

// Updated ScoreControl for better button spacing
@Composable
fun ScoreControl(name: String, score: Int, onMinus: () -> Unit, onPlus: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp) // Adds space between name, score, and buttons
    ) {
        Text(name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
        Text("$score", style = MaterialTheme.typography.displaySmall)

        // Row for the buttons
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp) // Spacing between - and +
        ) {
            // Styled buttons to look consistent
            FilledIconButton(onClick = onMinus, modifier = Modifier.size(48.dp)) {
                Text("-", style = MaterialTheme.typography.headlineSmall)
            }
            FilledIconButton(onClick = onPlus, modifier = Modifier.size(48.dp)) {
                Text("+", style = MaterialTheme.typography.headlineSmall)
            }
        }
    }
}