package com.alfie.assistant

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private val http = OkHttpClient.Builder().callTimeout(45, TimeUnit.SECONDS).build()
    private val askMic = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startListening()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        setContent { AlfieScreen(onSend = ::handleMessage, onMic = ::requestMic) }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) tts?.language = Locale("en", "IN")
    }

    private fun requestMic() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            startListening()
        } else askMic.launch(Manifest.permission.RECORD_AUDIO)
    }

    private fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            speak("Speech recognition is not available on this phone.")
            return
        }
        speechRecognizer?.destroy()
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onError(error: Int) { }
            override fun onResults(results: Bundle?) {
                val words = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!words.isNullOrBlank()) handleMessage(words)
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "en-IN")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to ALFIE")
        }
        speechRecognizer?.startListening(intent)
    }

    private fun handleMessage(raw: String) {
        val text = raw.trim()
        val lower = text.lowercase(Locale.ROOT)
        when {
            lower in listOf("hello", "hi alfie", "hello alfie") -> speak("Hello. ALFIE is online. How can I help?")
            lower.contains("what time") || lower == "time" -> speak("The time is " + SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date()))
            lower.contains("what date") || lower.contains("today's date") -> speak("Today is " + SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(Date()))
            lower.startsWith("open youtube") -> openApp("com.google.android.youtube", "YouTube")
            lower.startsWith("open whatsapp") -> openApp("com.whatsapp", "WhatsApp")
            lower.startsWith("open camera") -> openIntent(Intent("android.media.action.IMAGE_CAPTURE"), "Camera")
            lower.startsWith("open settings") -> openIntent(Intent(android.provider.Settings.ACTION_SETTINGS), "Settings")
            else -> askCloud(text)
        }
    }

    private fun openApp(pkg: String, label: String) {
        val launch = packageManager.getLaunchIntentForPackage(pkg)
        if (launch != null) startActivity(launch) else speak("$label is not installed.")
    }

    private fun openIntent(intent: Intent, label: String) {
        try { startActivity(intent) } catch (_: Exception) { speak("I couldn't open $label.") }
    }

    private fun askCloud(message: String) {
        Thread {
            try {
                val json = JSONObject().put("message", message)
                val body = json.toString().toRequestBody("application/json".toMediaType())
                val request = Request.Builder()
                    .url("https://alfie-jp3p.onrender.com/api/chat")
                    .post(body)
                    .build()
                http.newCall(request).execute().use { response ->
                    val payload = JSONObject(response.body?.string().orEmpty())
                    val reply = if (response.isSuccessful) payload.optString("reply") else payload.optString("error", "ALFIE cloud is unavailable.")
                    runOnUiThread { speak(reply) }
                }
            } catch (_: Exception) {
                runOnUiThread { speak("I can't reach the ALFIE cloud right now. Please check your internet connection.") }
            }
        }.start()
    }

    private fun speak(text: String) { tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "alfie-reply") }

    override fun onDestroy() {
        speechRecognizer?.destroy()
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}

private data class ChatLine(val text: String, val fromUser: Boolean)

@Composable
private fun AlfieScreen(onSend: (String) -> Unit, onMic: () -> Unit) {
    var input by remember { mutableStateOf("") }
    var listening by remember { mutableStateOf(false) }
    val messages = remember { mutableStateListOf(ChatLine("Systems ready. I am ALFIE. How may I assist you?", false)) }
    val transition = rememberInfiniteTransition(label = "core")
    val pulse by transition.animateFloat(1f, 1.12f, infiniteRepeatable(tween(1400), RepeatMode.Reverse), label = "pulse")
    val bg = Brush.verticalGradient(listOf(Color(0xFF061322), Color(0xFF02060D), Color(0xFF071B2B)))

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Color(0xFF38D9FF), secondary = Color(0xFF00A6C7),
        background = Color(0xFF020914), surface = Color(0xFF0B1A29)
    )) {
        Column(Modifier.fillMaxSize().background(bg).padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("ALFIE", color = Color(0xFF61E5FF), fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    Text("PERSONAL AI SYSTEM  •  ONLINE", color = Color(0xFF8CAFC4), fontSize = 10.sp)
                }
                Text("● ACTIVE", color = Color(0xFF5EF2B0), fontSize = 11.sp)
            }
            Spacer(Modifier.height(22.dp))
            Box(Modifier.fillMaxWidth().weight(0.9f), contentAlignment = Alignment.Center) {
                Box(Modifier.size(190.dp).scale(pulse).background(
                    Brush.radialGradient(listOf(Color(0x5538D9FF), Color(0x2238D9FF), Color.Transparent)), CircleShape
                ))
                Surface(
                    modifier = Modifier.size(142.dp),
                    shape = CircleShape,
                    color = Color(0xFF0B2437),
                    border = androidx.compose.foundation.BorderStroke(2.dp, Color(0xFF38D9FF))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("A", color = Color(0xFF8CEEFF), fontSize = 66.sp, fontWeight = FontWeight.Light)
                    }
                }
            }
            Text("YOUR ASSISTANT", color = Color(0xFF8CAFC4), fontSize = 10.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
            Spacer(Modifier.height(14.dp))
            LazyColumn(Modifier.weight(1.2f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(messages) { line ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (line.fromUser) Arrangement.End else Arrangement.Start) {
                        Surface(color = if (line.fromUser) Color(0xFF123D54) else Color(0xFF0D1D2B), shape = RoundedCornerShape(14.dp)) {
                            Text(line.text, color = Color(0xFFE2F5FF), modifier = Modifier.padding(12.dp))
                        }
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = input, onValueChange = { input = it }, modifier = Modifier.weight(1f),
                    placeholder = { Text("Ask ALFIE anything…", color = Color(0xFF7894A8)) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFF38D9FF), unfocusedBorderColor = Color(0xFF28516A)
                    ), maxLines = 3
                )
                IconButton(onClick = {
                    val value = input.trim()
                    if (value.isNotEmpty()) {
                        messages.add(ChatLine(value, true)); input = ""; onSend(value)
                    }
                }) { Icon(Icons.Default.Send, contentDescription = "Send", tint = Color(0xFF38D9FF)) }
            }
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { onMic(); listening = !listening },
                modifier = Modifier.fillMaxWidth().height(58.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0D789B)),
                shape = RoundedCornerShape(18.dp)
            ) {
                Icon(Icons.Default.Mic, contentDescription = null)
                Spacer(Modifier.width(10.dp))
                Text("TAP TO SPEAK", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(6.dp))
            Text("Voice recognition runs while the app is open.", color = Color(0xFF6F8DA2), fontSize = 10.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
        }
    }
}
