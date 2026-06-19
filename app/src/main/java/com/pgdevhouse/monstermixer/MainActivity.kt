package com.pgdevhouse.monstermixer

import android.media.MediaPlayer
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import android.content.Context
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

val Context.dataStore by preferencesDataStore(name = "game_history")
val HISTORY_KEY = stringPreferencesKey("history_list")

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val scope = rememberCoroutineScope()
            val context = LocalContext.current

            // --- State ---
            var connorScore by remember { mutableStateOf(0) }
            var maxScore by remember { mutableStateOf(0) }
            var history by remember { mutableStateOf(listOf<String>()) }

            // --- Monster Generator State ---
            var adjPool by remember { mutableStateOf(listOf<String>()) }
            var animalPool by remember { mutableStateOf(listOf<String>()) }
            var powerPool by remember { mutableStateOf(listOf<String>()) }
            var adjIterator by remember { mutableStateOf(mutableListOf<String>()) }
            var animalIterator by remember { mutableStateOf(mutableListOf<String>()) }
            var powerIterator by remember { mutableStateOf(mutableListOf<String>()) }
            var monsterText by remember { mutableStateOf("Press the button!") }

            // --- Timer State ---
            var timeLeft by remember { mutableStateOf(120000L) }
            var isRunning by remember { mutableStateOf(false) }
            var showModal by remember { mutableStateOf(false) }
            var inputTime by remember { mutableStateOf("120") }

            // --- Initialization ---
            LaunchedEffect(Unit) {
                adjPool = context.assets.open("adjectives.txt").bufferedReader().readLines()
                animalPool = context.assets.open("animals.txt").bufferedReader().readLines()
                powerPool = context.assets.open("powers.txt").bufferedReader().readLines()

                adjIterator = adjPool.shuffled().toMutableList()
                animalIterator = animalPool.shuffled().toMutableList()
                powerIterator = powerPool.shuffled().toMutableList()
            }

            // --- Timer Logic ---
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

            // Load history when app starts
            LaunchedEffect(Unit) {
                val prefs = context.dataStore.data.first()
                val savedHistory = prefs[HISTORY_KEY]
                if (savedHistory != null) {
                    history = savedHistory.split("|||") // Using a separator to store list as string
                }
            }

            Column(modifier = Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {

                Button(onClick = {
// 1. Create the timestamp
                    val current = LocalDateTime.now()
                    val formatter = DateTimeFormatter.ofPattern("MM/dd/yyyy - h:mma")
                    val timestamp = current.format(formatter).lowercase()

                    val newEntry = "$timestamp | Connor: $connorScore, Max: $maxScore"
                    val updatedHistory = history + newEntry
                    history = updatedHistory

                    // Save to DataStore
                    scope.launch {
                        context.dataStore.edit { prefs ->
                            prefs[HISTORY_KEY] = updatedHistory.joinToString("|||")
                        }
                    }

                    connorScore = 0
                    maxScore = 0
                }) {
                    Text("Save Score & Reset")
                }

                // --- SCOREBOARD ---
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Connor: $connorScore")
                        Row {
                            Button(onClick = { connorScore-- }) { Text("-") }
                            Button(onClick = { connorScore++ }) { Text("+") }
                        }
                    }
                    Spacer(modifier = Modifier.width(20.dp))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Max: $maxScore")
                        Row {
                            Button(onClick = { maxScore-- }) { Text("-") }
                            Button(onClick = { maxScore++ }) { Text("+") }
                        }
                    }
                }

                // --- HISTORY LIST ---
                LazyColumn(modifier = Modifier.weight(1f)) {
                    // 1. Use itemsIndexed to track the position
                    itemsIndexed(history) { index, entry ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(entry, modifier = Modifier.weight(1f))
                            IconButton(onClick = {
                                // 2. Remove by index, not by text content
                                val updatedHistory = history.toMutableList().apply {
                                    removeAt(index)
                                }
                                history = updatedHistory

                                // 3. Save the new list to DataStore
                                scope.launch {
                                    context.dataStore.edit { prefs ->
                                        prefs[HISTORY_KEY] = updatedHistory.joinToString("|||")
                                    }
                                }
                            }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete record"
                                )
                            }
                        }
                    }
                }

                // Timer Display
                Text(
                    text = "${(timeLeft / 60000)}:${((timeLeft % 60000) / 1000).toString().padStart(2, '0')}",
                    style = MaterialTheme.typography.displayMedium
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row {
                    Button(onClick = { isRunning = !isRunning }) {
                        Text(if (isRunning) "Pause" else "Start Timer")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(onClick = { showModal = true }) { Text("Set Time") }
                }

                Spacer(modifier = Modifier.height(30.dp))

                Text(text = monsterText, style = MaterialTheme.typography.headlineSmall)

                Spacer(modifier = Modifier.height(20.dp))

                Button(onClick = {
                    if (adjIterator.isEmpty()) adjIterator = adjPool.shuffled().toMutableList()
                    if (animalIterator.isEmpty()) animalIterator = animalPool.shuffled().toMutableList()
                    if (powerIterator.isEmpty()) powerIterator = powerPool.shuffled().toMutableList()

                    monsterText = "${adjIterator.removeAt(0)} ${animalIterator.removeAt(0)} with ${powerIterator.removeAt(0)}"
                }) {
                    Text("Mix It Up!")
                }
            }

            // --- Modal ---
            if (showModal) {
                AlertDialog(
                    onDismissRequest = { showModal = false },
                    title = { Text("Set Seconds") },
                    text = {
                        OutlinedTextField(
                            value = inputTime,
                            onValueChange = { inputTime = it },
                            label = { Text("Enter seconds") }
                        )
                    },
                    confirmButton = {
                        Button(onClick = {
                            val seconds = inputTime.toLongOrNull() ?: 120L
                            timeLeft = seconds * 1000L
                            showModal = false
                        }) { Text("Confirm") }
                    }
                )
            }
        }
    }
}