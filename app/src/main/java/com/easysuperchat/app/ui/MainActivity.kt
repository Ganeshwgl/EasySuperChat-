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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EasySuperChatHomeScreen(languagePrefs: LanguagePreferences) {
    val context = LocalContext.current
    val profile by languagePrefs.profile.collectAsState()
    var bubbleActive by remember { mutableStateOf(false) }

    var incomingExpanded by remember { mutableStateOf(false) }
    var outgoingExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "EasySuperChat",
            style = MaterialTheme.typography.headlineMedium
        )
        Text(
            text = "25 భాషలు • ఏ భాష నుండైనా మార్చుకునే సౌకర్యం • కీబోర్డ్ & బబుల్",
            style = MaterialTheme.typography.bodyMedium
        )

        HorizontalDivider()

        // 25 Languages Bidirectional Selector
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("భాషా జత (25 భాషలు అందుబాటులో ఉన్నాయి):", style = MaterialTheme.typography.titleMedium)

                // Incoming / Source Language
                ExposedDropdownMenuBox(
                    expanded = incomingExpanded,
                    onExpandedChange = { incomingExpanded = !incomingExpanded }
                ) {
                    OutlinedTextField(
                        value = LanguagePreferences.labelFor(profile.incomingLanguageCode),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("మూల భాష (Source / Incoming)") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = incomingExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = incomingExpanded,
                        onDismissRequest = { incomingExpanded = false }
                    ) {
                        LanguagePreferences.SUPPORTED_25_LANGUAGES.forEach { lang ->
                            DropdownMenuItem(
                                text = { Text("${lang.nativeName} (${lang.englishName} - ${lang.code.uppercase()})") },
                                onClick = {
                                    languagePrefs.updateIncomingLanguage(lang.code)
                                    incomingExpanded = false
                                }
                            )
                        }
                    }
                }

                // Swap Button (e.g., Telugu <-> English)
                OutlinedButton(
                    onClick = { languagePrefs.swapLanguages() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("⇄ భాషలు తారుమారు చేయండి (Swap ${profile.incomingLanguageCode.uppercase()} ↔ ${profile.outgoingLanguageCode.uppercase()})")
                }

                // Outgoing / Target Language
                ExposedDropdownMenuBox(
                    expanded = outgoingExpanded,
                    onExpandedChange = { outgoingExpanded = !outgoingExpanded }
                ) {
                    OutlinedTextField(
                        value = LanguagePreferences.labelFor(profile.outgoingLanguageCode),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("అనువాద భాష (Target / Outgoing)") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = outgoingExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = outgoingExpanded,
                        onDismissRequest = { outgoingExpanded = false }
                    ) {
                        LanguagePreferences.SUPPORTED_25_LANGUAGES.forEach { lang ->
                            DropdownMenuItem(
                                text = { Text("${lang.nativeName} (${lang.englishName} - ${lang.code.uppercase()})") },
                                onClick = {
                                    languagePrefs.updateOutgoingLanguage(lang.code)
                                    outgoingExpanded = false
                                }
                            )
                        }
                    }
                }

                // Quick Presets
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { languagePrefs.updateLanguages("te", "en") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("తెలుగు ➔ EN")
                    }
                    OutlinedButton(
                        onClick = { languagePrefs.updateLanguages("en", "te") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("EN ➔ తెలుగు")
                    }
                }
            }
        }

        // 1. Enable Keyboard
        Button(
            onClick = { context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) },
            modifier = Modifier.fillMaxWidth().height(54.dp)
        ) {
            Text("1. సెట్టింగ్స్‌లో EasySuperChat కీబోర్డ్ ఆన్ చేయండి")
        }

        // 2. Select Input Method
        OutlinedButton(
            onClick = {
                val imm = context.getSystemService(InputMethodManager::class.java)
                imm?.showInputMethodPicker()
            },
            modifier = Modifier.fillMaxWidth().height(54.dp)
        ) {
            Text("2. EasySuperChat కీబోర్డ్ ఎంచుకోండి")
        }

        // 3. Floating Bubble Toggle + Overlay Permission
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
            modifier = Modifier.fillMaxWidth().height(54.dp)
        ) {
            Text(if (bubbleActive) "3. Floating Bubble ఆఫ్ చేయండి" else "3. Floating Bubble ఆన్ చేయండి")
        }

        // 4. Test Box
        var testInput by remember { mutableStateOf("") }
        OutlinedTextField(
            value = testInput,
            onValueChange = { testInput = it },
            label = { Text("ఇక్కడ నొక్కి కీబోర్డ్ & అనువాదం పరీక్షించండి") },
            modifier = Modifier.fillMaxWidth()
        )
    }
}
