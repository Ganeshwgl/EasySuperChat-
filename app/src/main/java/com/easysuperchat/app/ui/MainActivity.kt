package com.easysuperchat.app.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.easysuperchat.app.bubble.EasySuperChatBubbleService
import com.easysuperchat.app.data.LanguagePreferences

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val languagePrefs = LanguagePreferences(this)

        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    EasySuperChatHomeScreen(languagePrefs)
                }
            }
        }
    }
}

@Composable
fun EasySuperChatHomeScreen(languagePrefs: LanguagePreferences) {
    val context = LocalContext.current
    val profile by languagePrefs.profile.collectAsState()
    var bubbleActive by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "EasySuperChat",
            style = MaterialTheme.typography.headlineMedium
        )
        Text(
            text = "ఒకే కీబోర్డ్. ఒకే వాయిస్. ప్రతి భాష.",
            style = MaterialTheme.typography.bodyLarge
        )

        HorizontalDivider()

        // Language Settings (C2)
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("ప్రస్తుత భాషా సెట్టింగ్‌లు:", style = MaterialTheme.typography.titleMedium)
                Text("• వచ్చే మెసేజ్‌ల భాష (Incoming): ${profile.incomingLanguageCode.uppercase()}")
                Text("• పంపే మెసేజ్‌ల భాష (Outgoing): ${profile.outgoingLanguageCode.uppercase()}")

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { languagePrefs.updateLanguages("te", "en") }) {
                        Text("తెలుగు ➔ English")
                    }
                    OutlinedButton(onClick = { languagePrefs.updateLanguages("te", "hi") }) {
                        Text("తెలుగు ➔ हिन्दी")
                    }
                }
            }
        }

        // Keyboard Setup (C1)
        Button(
            onClick = {
                context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
            },
            modifier = Modifier.fillMaxWidth().height(56.dp)
        ) {
            Text("1. సెట్టింగ్స్‌లో EasySuperChat కీబోర్డ్ ఆన్ చేయండి")
        }

        OutlinedButton(
            onClick = {
                val imm = context.getSystemService(InputMethodManager::class.java)
                imm?.showInputMethodPicker()
            },
            modifier = Modifier.fillMaxWidth().height(56.dp)
        ) {
            Text("2. EasySuperChat కీబోర్డ్ ఎంచుకోండి")
        }

        // Floating Bubble Toggle (C4)
        Button(
            onClick = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(context)) {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:${context.packageName}")
                    )
                    context.startActivity(intent)
                } else {
                    val svcIntent = Intent(context, EasySuperChatBubbleService::class.java)
                    if (!bubbleActive) {
                        context.startService(svcIntent)
                        bubbleActive = true
                    } else {
                        context.stopService(svcIntent)
                        bubbleActive = false
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().height(56.dp)
        ) {
            Text(if (bubbleActive) "3. Floating Bubble ఆఫ్ చేయండి" else "3. Floating Bubble ఆన్ చేయండి")
        }

        // Test Box (C16)
        var testInput by remember { mutableStateOf("") }
        OutlinedTextField(
            value = testInput,
            onValueChange = { testInput = it },
            label = { Text("ఇక్కడ నొక్కి కీబోర్డ్ పరీక్షించండి") },
            modifier = Modifier.fillMaxWidth()
        )
    }
}
