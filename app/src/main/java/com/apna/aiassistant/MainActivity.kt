package com.apna.aiassistant

import android.Manifest
import android.animation.ObjectAnimator
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var busy = false
    private var pulse: ObjectAnimator? = null
    private val chatHistory = JSONArray()
    private lateinit var status: TextView
    private lateinit var chatList: LinearLayout
    private lateinit var chatScroll: ScrollView
    private lateinit var language: Spinner
    private lateinit var typed: EditText
    private lateinit var micButton: TextView
    private val languages = listOf("ਪੰਜਾਬੀ", "हिन्दी", "English")
    private val locales = listOf("pa-IN", "hi-IN", "en-IN")
    private val bg = Color.rgb(5, 9, 20)
    private val surface = Color.rgb(14, 23, 42)
    private val cyan = Color.rgb(67, 224, 255)
    private val white = Color.rgb(239, 246, 255)
    private val muted = Color.rgb(143, 160, 188)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        tts = TextToSpeech(this, this)
        buildUi()
    }

    private fun rounded(color: Int, radius: Float, stroke: Int = Color.TRANSPARENT): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius
            if (stroke != Color.TRANSPARENT) setStroke(1, stroke)
        }

    private fun gradient(start: Int, end: Int, radius: Float): GradientDrawable =
        GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(start, end)).apply { cornerRadius = radius }

    private fun label(value: String, size: Float, color: Int, bold: Boolean = false): TextView =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 10, 16, 12)
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(5, 9, 20), Color.rgb(10, 20, 42), Color.rgb(5, 9, 20)))
        }

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(2, 4, 2, 12)
        }
        val logo = TextView(this).apply {
            text = "R"
            textSize = 24f
            gravity = Gravity.CENTER
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Color.rgb(4, 17, 29))
            background = gradient(cyan, Color.rgb(105, 255, 211), 18f)
        }
        top.addView(logo, LinearLayout.LayoutParams(46, 46))
        val brand = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 0, 0, 0)
            addView(label("ROCKET AI", 20f, white, true))
            addView(label("YOUR VOICE. YOUR ASSISTANT.", 9f, muted, true))
        }
        top.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        val ready = label("● ONLINE", 10f, Color.rgb(107, 255, 190), true).apply {
            setPadding(11, 8, 11, 8)
            background = rounded(Color.rgb(13, 48, 43), 30f)
        }
        top.addView(ready)
        root.addView(top)

        val scrollContent = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val mainScroll = ScrollView(this).apply {
            isFillViewport = false
            clipToPadding = false
            addView(scrollContent)
        }
        chatScroll = mainScroll
        root.addView(mainScroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(16, 18, 16, 18)
            background = rounded(Color.rgb(13, 27, 51), 26f, Color.rgb(34, 83, 119))
        }
        hero.addView(label("HOW CAN I HELP YOU?", 11f, muted, true))
        micButton = TextView(this).apply {
            text = "MIC"
            textSize = 23f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(4, 18, 29))
            background = gradient(cyan, Color.rgb(102, 255, 207), 100f)
            elevation = 8f
            contentDescription = "Tap to speak to Rocket AI"
            setOnClickListener { if (busy) return@setOnClickListener else startListening() }
        }
        hero.addView(micButton, LinearLayout.LayoutParams(104, 104).apply {
            topMargin = 15
            bottomMargin = 12
        })
        status = label("TAP THE MIC AND START SPEAKING", 10f, cyan, true).apply {
            gravity = Gravity.CENTER
        }
        hero.addView(status)
        hero.addView(label("Punjabi  •  Hindi  •  English", 12f, muted).apply {
            gravity = Gravity.CENTER
            setPadding(0, 7, 0, 0)
        })
        scrollContent.addView(hero, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 14 })

        val langRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(4, 0, 4, 8)
        }
        langRow.addView(label("RESPONSE LANGUAGE", 10f, muted, true), LinearLayout.LayoutParams(0, -2, 1f))
        language = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, languages).also {
                it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            }
            background = rounded(Color.rgb(19, 34, 57), 14f, Color.rgb(43, 75, 105))
            setPadding(8, 0, 8, 0)
        }
        langRow.addView(language, LinearLayout.LayoutParams(145, 42))
        scrollContent.addView(langRow)

        val chatHeading = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(3, 8, 3, 8)
            addView(label("CONVERSATION", 11f, white, true), LinearLayout.LayoutParams(0, -2, 1f))
            addView(label("SECURE SESSION  ✦", 9f, cyan, true))
        }
        scrollContent.addView(chatHeading)
        val chatPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 13, 12, 13)
            background = rounded(Color.rgb(9, 16, 31), 22f, Color.rgb(29, 48, 75))
        }
        chatList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        chatPanel.addView(chatList)
        addBubble("ROCKET AI", "Sat Sri Akal! I'm ready. Tap the microphone or type a message below.", false)
        scrollContent.addView(chatPanel, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 12 })

        scrollContent.addView(label("QUICK ACTIONS", 10f, muted, true).apply {
            setPadding(3, 3, 0, 8)
        })
        val quickScroll = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        val quickRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        fun chip(caption: String, command: String) {
            val view = TextView(this).apply {
                text = caption
                textSize = 12f
                setTextColor(white)
                gravity = Gravity.CENTER
                setPadding(15, 11, 15, 11)
                background = rounded(Color.rgb(18, 34, 57), 22f, Color.rgb(39, 75, 105))
                setOnClickListener { handleCommand(command) }
            }
            quickRow.addView(view, LinearLayout.LayoutParams(-2, -2).apply { rightMargin = 8 })
        }
        chip("◷  Time", "What time is it?")
        chip("◎  Instagram", "Open Instagram")
        chip("▶  YouTube", "Open YouTube")
        chip("⌕  Google", "Search Google")
        quickScroll.addView(quickRow)
        scrollContent.addView(quickScroll)

        val composer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(9, 7, 7, 7)
            background = rounded(Color.rgb(14, 24, 43), 25f, Color.rgb(42, 69, 98))
        }
        typed = EditText(this).apply {
            hint = "Message Rocket AI…"
            textSize = 14f
            setTextColor(white)
            setHintTextColor(muted)
            setSingleLine(true)
            imeOptions = EditorInfo.IME_ACTION_SEND
            setPadding(10, 8, 6, 8)
            background = null
            setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_SEND) {
                    submitTyped()
                    true
                } else false
            }
        }
        composer.addView(typed, LinearLayout.LayoutParams(0, 48, 1f))
        val send = TextView(this).apply {
            text = "➤"
            textSize = 22f
            gravity = Gravity.CENTER
            setTextColor(bg)
            background = gradient(cyan, Color.rgb(104, 255, 210), 20f)
            setOnClickListener { submitTyped() }
        }
        composer.addView(send, LinearLayout.LayoutParams(48, 46).apply { leftMargin = 5 })
        root.addView(composer, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 10 })

        root.setOnApplyWindowInsetsListener { view, insets ->
            view.setPadding(16, 10 + insets.systemWindowInsetTop, 16, 12 + insets.systemWindowInsetBottom)
            insets
        }
        root.requestApplyInsets()

        val privacy = label("🔒  MICROPHONE IS USED ONLY WHEN YOU TAP", 9f, muted, true).apply {
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 0)
        }
        root.addView(privacy)
        setContentView(root)
    }

    private fun submitTyped() {
        val message = typed.text.toString().trim()
        if (message.isNotEmpty() && !busy) {
            typed.setText("")
            handleCommand(message)
        }
    }

    private fun addBubble(sender: String, message: String, fromUser: Boolean) {
        val bubble = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(13, 10, 13, 11)
            background = rounded(
                if (fromUser) Color.rgb(17, 53, 72) else Color.rgb(19, 29, 49),
                17f,
                if (fromUser) Color.rgb(35, 111, 135) else Color.rgb(38, 58, 86)
            )
        }
        bubble.addView(label(sender, 9f, if (fromUser) cyan else Color.rgb(125, 196, 255), true))
        bubble.addView(label(message, 14f, white).apply {
            setPadding(0, 5, 0, 0)
            setLineSpacing(3f, 1f)
        })
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = if (fromUser) Gravity.END else Gravity.START
            addView(bubble, LinearLayout.LayoutParams(-1, -2).apply {
                leftMargin = if (fromUser) 34 else 0
                rightMargin = if (fromUser) 0 else 34
            })
        }
        chatList.addView(row, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 9 })
        chatScroll?.post { chatScroll.fullScroll(View.FOCUS_DOWN) }
    }

    private fun showMessage(sender: String, message: String, fromUser: Boolean) {
        addBubble(sender, message, fromUser)
    }

    private fun setListening(active: Boolean) {
        pulse?.cancel()
        pulse = null
        if (active) {
            micButton.text = "◉"
            micButton.setTextColor(Color.WHITE)
            micButton.background = gradient(Color.rgb(255, 105, 112), Color.rgb(211, 55, 91), 100f)
            pulse = ObjectAnimator.ofFloat(micButton, View.SCALE_X, 1f, 1.10f, 1f).apply {
                duration = 850
                repeatCount = ObjectAnimator.INFINITE
                start()
            }
            micButton.pivotY = micButton.height / 2f
            status.text = "● LISTENING… SPEAK NOW"
            status.setTextColor(Color.rgb(255, 145, 155))
        } else {
            micButton.text = "🎙"
            micButton.setTextColor(Color.rgb(4, 18, 29))
            micButton.background = gradient(cyan, Color.rgb(102, 255, 207), 100f)
            micButton.scaleX = 1f
            status.setTextColor(cyan)
        }
    }

    private fun startListening() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 10)
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            status.text = "SPEECH SERVICE UNAVAILABLE • TYPE BELOW"
            return
        }
        try {
            recognizer?.destroy()
            recognizer = SpeechRecognizer.createSpeechRecognizer(this)
            val locale = locales[language.selectedItemPosition]
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, locale)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, locale)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            }
            recognizer?.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) { setListening(true) }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {
                    setListening(false)
                    status.text = "PROCESSING YOUR VOICE…"
                }
                override fun onError(error: Int) {
                    setListening(false)
                    status.text = "DIDN'T CATCH THAT • TAP TO TRY AGAIN"
                }
                override fun onResults(results: Bundle?) {
                    setListening(false)
                    val said = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                    if (said.isNotBlank()) handleCommand(said) else status.text = "NO SPEECH DETECTED"
                }
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            status.text = "STARTING MICROPHONE…"
            recognizer?.startListening(intent)
        } catch (_: Exception) {
            setListening(false)
            status.text = "MIC ERROR • CHECK PERMISSION"
        }
    }

    private fun handleCommand(raw: String) {
        val cleaned = raw.trim().replace(Regex("(?i)^(hey\\s+)?rocket[, ]*"), "").trim()
        val commandText = if (cleaned.isBlank()) "Hello Rocket" else cleaned
        val command = commandText.lowercase(Locale.ROOT)
        showMessage("YOU", raw, true)
        if (command.contains("developer") || command.contains("who made you") || command.contains("who created you") ||
            command.contains("ਕਿਸ ਨੇ ਬਣਾਇਆ") || command.contains("ਕਿਸਨੇ ਬਣਾਇਆ") || command.contains("डेवलपर") || command.contains("किसने बनाया")) {
            val reply = "ROCKET AI • Created by Pindu-Tiwana"
            showMessage("ROCKET AI", reply, false)
            speak(reply)
            status.text = "READY • ROCKET AI"
            return
        }
        val reply: String = when {
            command.contains("time") || command.contains("समय") || command.contains("ਟਾਈਮ") || command.contains("ਵਕਤ") ->
                "The time is " + SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
            command.contains("date") || command.contains("today") || command.contains("तारीख") || command.contains("ਅੱਜ") || command.contains("ਤਾਰੀਖ") ->
                "Today is " + SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(Date())
            command.contains("whatsapp") || command.contains("व्हाट्सऐप") || command.contains("ਵਟਸਐਪ") -> {
                if (command.contains("message") || command.contains("msg") || command.contains("मैसेज") || command.contains("ਮੈਸੇਜ")) {
                    val msg = raw.replace(Regex("(?i).*?(message|msg|मैसेज|मੈसेਜ)\\s*"), "").trim()
                    if (msg.isNotBlank() && !msg.equals(raw, true)) {
                        openUrl("https://wa.me/?text=" + Uri.encode(msg))
                        "WhatsApp draft opened. Choose the recipient, review it, then send it yourself."
                    } else openApp("com.whatsapp", "WhatsApp")
                } else openApp("com.whatsapp", "WhatsApp")
            }
            command.contains("instagram") || command.contains("इंस्टाग्राम") -> openApp("com.instagram.android", "Instagram")
            command.contains("youtube") || command.contains("ਯੂਟਿਊਬ") || command.contains("यूट्यूब") -> openApp("com.google.android.youtube", "YouTube")
            command.contains("chrome") -> openApp("com.android.chrome", "Chrome")
            command.contains("camera") || command.contains("कैमरा") || command.contains("ਕੈਮਰਾ") -> {
                try { startActivity(Intent("android.media.action.IMAGE_CAPTURE")); "Opening Camera." }
                catch (_: Exception) { "Couldn't open Camera." }
            }
            command.contains("maps") -> openApp("com.google.android.apps.maps", "Maps")
            command.contains("settings") || command.contains("सेटिंग") || command.contains("ਸੈਟਿੰਗ") -> {
                try { startActivity(Intent(android.provider.Settings.ACTION_SETTINGS)); "Opening Settings." }
                catch (_: Exception) { "Couldn't open Settings." }
            }
            command.contains("search") || command.contains("google") || command.contains("खोज") || command.contains("सर्च") || command.contains("ਖੋਜ") -> {
                val query = raw.replace(Regex("(?i)search for|search|google|खोज|सर्च|ਖੋਜ"), "").trim()
                openUrl("https://www.google.com/search?q=" + Uri.encode(query.ifBlank { raw }))
                "Opening Google search results."
            }
            command.contains("hello") || command.contains("ਸਤ ਸ੍ਰੀ ਅਕਾਲ") || command.contains("नमस्ते") ->
                when (language.selectedItemPosition) {
                    0 -> "ਸਤ ਸ੍ਰੀ ਅਕਾਲ! ਮੈਂ ਤੁਹਾਡੀ ਕਿਵੇਂ ਮਦਦ ਕਰ ਸਕਦਾ ਹਾਂ?"
                    1 -> "नमस्ते! मैं आपकी कैसे मदद कर ਸਕਦਾ हूँ?"
                    else -> "Hello! How can I help you?"
                }
            else -> { askAI(commandText); return }
        }
        showMessage("ROCKET AI", reply, false)
        status.text = "READY • TAP THE MIC TO SPEAK"
        speak(reply)
    }

    private fun askAI(raw: String) {
        if (busy) return
        busy = true
        status.text = "✦ ROCKET IS THINKING…"
        showMessage("ROCKET AI", "Thinking…", false)
        val history = JSONArray()
        val start = (chatHistory.length() - 8).coerceAtLeast(0)
        for (i in start until chatHistory.length()) history.put(chatHistory.getJSONObject(i))
        AiClient.ask(raw, locales[language.selectedItemPosition], history) { answer, error ->
            runOnUiThread {
                busy = false
                if (answer != null) {
                    chatHistory.put(JSONObject().put("role", "user").put("content", raw))
                    chatHistory.put(JSONObject().put("role", "assistant").put("content", answer))
                    while (chatHistory.length() > 12) chatHistory.remove(0)
                    showMessage("ROCKET AI", answer, false)
                    status.text = "READY • ROCKET AI"
                    speak(answer)
                } else {
                    val failure = "I couldn't connect to the AI service. Check your internet and try again. " + (error ?: "")
                    showMessage("ROCKET AI", failure, false)
                    status.text = "CONNECTION ISSUE • TRY AGAIN"
                }
            }
        }
    }

    private fun openApp(packageName: String, appLabel: String): String {
        return try {
            val launch = packageManager.getLaunchIntentForPackage(packageName)
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(launch)
                "Opening $appLabel."
            } else if (appLabel == "WhatsApp" || appLabel == "Instagram") {
                openUrl(if (appLabel == "WhatsApp") "https://www.whatsapp.com/" else "https://www.instagram.com/")
                "$appLabel app wasn't detected. Opening its website."
            } else "Couldn't find $appLabel installed. Check that it is installed and enabled."
        } catch (_: Exception) {
            "Couldn't open $appLabel. Check that the app is installed and enabled."
        }
    }

    private fun openUrl(url: String) {
        try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
        catch (_: Exception) { Toast.makeText(this, "Couldn't open link.", Toast.LENGTH_SHORT).show() }
    }

    private fun speak(message: String) {
        if (!ttsReady) {
            status.text = "REPLY SHOWN • VOICE ENGINE LOADING"
            return
        }
        val desired = Locale.forLanguageTag(locales[language.selectedItemPosition])
        val result = tts?.setLanguage(desired) ?: TextToSpeech.ERROR
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts?.language = Locale("en", "IN")
            Toast.makeText(this, "Selected voice unavailable. Check Android Text-to-Speech voice data.", Toast.LENGTH_LONG).show()
        }
        tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "rocket-reply")
    }

    override fun onInit(statusCode: Int) {
        if (statusCode == TextToSpeech.SUCCESS) {
            ttsReady = true
            val punjabi = Locale.forLanguageTag("pa-IN")
            val available = tts?.isLanguageAvailable(punjabi) ?: TextToSpeech.LANG_NOT_SUPPORTED
            if (available >= TextToSpeech.LANG_AVAILABLE) {
                tts?.language = punjabi
                status?.text = "READY • PUNJABI VOICE AVAILABLE"
            } else {
                tts?.language = Locale("en", "IN")
                status?.text = "READY • VOICE DEPENDS ON PHONE"
            }
        } else {
            status?.text = "VOICE ENGINE UNAVAILABLE • CHECK TTS SETTINGS"
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 10 && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) startListening()
        else status.text = "MIC PERMISSION REQUIRED FOR VOICE INPUT"
    }

    override fun onDestroy() {
        pulse?.cancel()
        recognizer?.destroy()
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
