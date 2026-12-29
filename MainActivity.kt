package com.example.btcbot

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.input.PasswordVisualTransformation

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                var key by remember { mutableStateOf("") }
                var secret by remember { mutableStateOf("") }
                var running by remember { mutableStateOf(false) }

                Column(Modifier.padding(24.dp).fillMaxSize()) {
                    Text("BTC Bot - Binance Testnet", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(16.dp))
                    OutlinedTextField(key, { key = it }, label = { Text("API Key") }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        secret, { secret = it }, label = { Text("Secret Key") },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            val i = Intent(this@MainActivity, BotService::class.java)
                                .putExtra("key", key).putExtra("secret", secret)
                            startForegroundService(i)
                            running = true
                        },
                        enabled = !running && key.isNotBlank() && secret.isNotBlank()
                    ) { Text("Start bot") }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            stopService(Intent(this@MainActivity, BotService::class.java))
                            running = false
                        },
                        enabled = running
                    ) { Text("Stop") }
                }
            }
        }
    }
}
