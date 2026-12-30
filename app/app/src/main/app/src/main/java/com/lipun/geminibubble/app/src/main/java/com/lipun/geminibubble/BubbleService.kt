package com.lipun.geminibubble

import android.app.Service
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

class BubbleService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var bubbleBtn: Button
    private lateinit var chatBox: LinearLayout
    private var isChatOpen = false

    // Yahan apni Gemini API key daalo:
    private val apiKey = "AQ.Ab8RN6LWip1wFSEMQkqg685VC1l_WBiyKxVqn69PTBPRQ705gQ"

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        val layoutFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            WindowManager.LayoutParams.TYPE_PHONE
        }

        bubbleBtn = Button(this).apply {
            text = "AI"
            textSize = 18f
            setBackgroundColor(Color.parseColor("#1A73E8"))
            setTextColor(Color.WHITE)
        }

        val bubbleParams = WindowManager.LayoutParams(
            140, 140, layoutFlag,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = 20
            y = 300
        }

        chatBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#1E1E1E"))
            setPadding(30, 30, 30, 30)
            visibility = View.GONE
        }

        val input = EditText(this).apply {
            hint = "Gemini se kuch bhi pucho..."
            setHintTextColor(Color.GRAY)
            setTextColor(Color.WHITE)
        }

        val replyView = TextView(this).apply {
            text = "Reply yahan aayega..."
            setTextColor(Color.WHITE)
            setPadding(0, 20, 0, 20)
        }

        val btnRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }

        val sendBtn = Button(this).apply { text = "Ask" }
        val copyBtn = Button(this).apply { text = "Copy" }
        val closeBtn = Button(this).apply { text = "X" }

        btnRow.addView(sendBtn)
        btnRow.addView(copyBtn)
        btnRow.addView(closeBtn)

        chatBox.addView(input)
        chatBox.addView(btnRow)
        chatBox.addView(replyView)

        val chatParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutFlag,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP
            y = 150
        }

        bubbleBtn.setOnClickListener {
            isChatOpen = !isChatOpen
            chatBox.visibility = if (isChatOpen) View.VISIBLE else View.GONE
        }

        closeBtn.setOnClickListener {
            isChatOpen = false
            chatBox.visibility = View.GONE
        }

        copyBtn.setOnClickListener {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = ClipData.newPlainText("Gemini Reply", replyView.text.toString())
            clipboard.setPrimaryClip(clip)
            Toast.makeText(this, "Copied! Ab Gboard se paste karo", Toast.LENGTH_SHORT).show()
        }

        sendBtn.setOnClickListener {
            val prompt = input.text.toString().trim()
            if (prompt.isNotEmpty()) {
                replyView.text = "Soch raha hoon..."
                askGemini(prompt) { answer ->
                    Handler(Looper.getMainLooper()).post {
                        replyView.text = answer
                    }
                }
            }
        }

        windowManager.addView(bubbleBtn, bubbleParams)
        windowManager.addView(chatBox, chatParams)
    }

    private fun askGemini(prompt: String, callback: (String) -> Unit) {
        thread {
            try {
                val url = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$apiKey")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.setRequestProperty("Content-Type", "application/json")
                conn.doOutput = true

                val body = JSONObject().put(
                    "contents", JSONArray().put(
                        JSONObject().put(
                            "parts", JSONArray().put(
                                JSONObject().put("text", prompt)
                            )
                        )
                    )
                )

                OutputStreamWriter(conn.outputStream).use { it.write(body.toString()) }

                val response = conn.inputStream.bufferedReader().readText()
                val json = JSONObject(response)
                val reply = json.getJSONArray("candidates")
                    .getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text")
                callback(reply)
            } catch (e: Exception) {
                callback("Error: ${e.message}")
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::bubbleBtn.isInitialized) windowManager.removeView(bubbleBtn)
        if (::chatBox.isInitialized) windowManager.removeView(chatBox)
    }
}
