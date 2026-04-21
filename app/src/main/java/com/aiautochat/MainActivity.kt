package com.aiautochat

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.SeekBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.aiautochat.databinding.ActivityMainBinding
import com.aiautochat.settings.AppPreferences
import com.aiautochat.speech.TextToSpeechManager

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var prefs: AppPreferences
    private var ttsManager: TextToSpeechManager? = null

    private val providerIds = listOf(
        AppPreferences.PROVIDER_CLAUDE,
        AppPreferences.PROVIDER_DEEPSEEK,
        AppPreferences.PROVIDER_OPENAI,
        AppPreferences.PROVIDER_CUSTOM
    )

    private val providerNames = listOf(
        "Claude (Anthropic)",
        "DeepSeek",
        "OpenAI",
        "Custom (OpenAI Compatible)"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = AppPreferences(this)
        ttsManager = TextToSpeechManager(this)

        setupProviderSpinner()
        loadSettings()
        setupListeners()
        updateMicPermissionButton()
    }

    private fun setupProviderSpinner() {
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, providerNames)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerProvider.adapter = adapter
    }

    private fun loadSettings() {
        val providerIndex = providerIds.indexOf(prefs.selectedProvider).coerceAtLeast(0)
        binding.spinnerProvider.setSelection(providerIndex)

        binding.editClaudeApiKey.setText(prefs.claudeApiKey)
        binding.editClaudeModel.setText(prefs.claudeModel.ifEmpty { AppPreferences.DEFAULT_CLAUDE_MODEL })

        binding.editDeepseekApiKey.setText(prefs.deepseekApiKey)
        binding.editDeepseekModel.setText(prefs.deepseekModel.ifEmpty { AppPreferences.DEFAULT_DEEPSEEK_MODEL })

        binding.editOpenaiApiKey.setText(prefs.openaiApiKey)
        binding.editOpenaiModel.setText(prefs.openaiModel.ifEmpty { AppPreferences.DEFAULT_OPENAI_MODEL })

        binding.editCustomApiKey.setText(prefs.customApiKey)
        binding.editCustomEndpoint.setText(prefs.customApiEndpoint)
        binding.editCustomModel.setText(prefs.customModel)

        binding.editSystemPrompt.setText(prefs.systemPrompt)

        // Speed slider: 0.5x–2.5x mapped to 0–20
        val speedProgress = ((prefs.ttsSpeechRate - 0.5f) / 0.1f).toInt().coerceIn(0, 20)
        binding.seekBarSpeed.progress = speedProgress
        binding.textSpeedValue.text = String.format("%.1fx", prefs.ttsSpeechRate)

        updateProviderVisibility(providerIds[providerIndex])
    }

    private fun setupListeners() {
        binding.spinnerProvider.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                updateProviderVisibility(providerIds[position])
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        binding.seekBarSpeed.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val rate = 0.5f + progress * 0.1f
                binding.textSpeedValue.text = String.format("%.1fx", rate)
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        binding.buttonSave.setOnClickListener { saveSettings() }
        binding.buttonTestTts.setOnClickListener { testTts() }
        binding.buttonGrantMic.setOnClickListener { requestMicPermission() }
    }

    private fun updateProviderVisibility(provider: String) {
        binding.groupClaude.visibility = if (provider == AppPreferences.PROVIDER_CLAUDE) android.view.View.VISIBLE else android.view.View.GONE
        binding.groupDeepseek.visibility = if (provider == AppPreferences.PROVIDER_DEEPSEEK) android.view.View.VISIBLE else android.view.View.GONE
        binding.groupOpenai.visibility = if (provider == AppPreferences.PROVIDER_OPENAI) android.view.View.VISIBLE else android.view.View.GONE
        binding.groupCustom.visibility = if (provider == AppPreferences.PROVIDER_CUSTOM) android.view.View.VISIBLE else android.view.View.GONE
    }

    private fun saveSettings() {
        val selectedProvider = providerIds[binding.spinnerProvider.selectedItemPosition]
        prefs.selectedProvider = selectedProvider

        prefs.claudeApiKey = binding.editClaudeApiKey.text.toString().trim()
        prefs.claudeModel = binding.editClaudeModel.text.toString().trim()
            .ifEmpty { AppPreferences.DEFAULT_CLAUDE_MODEL }

        prefs.deepseekApiKey = binding.editDeepseekApiKey.text.toString().trim()
        prefs.deepseekModel = binding.editDeepseekModel.text.toString().trim()
            .ifEmpty { AppPreferences.DEFAULT_DEEPSEEK_MODEL }

        prefs.openaiApiKey = binding.editOpenaiApiKey.text.toString().trim()
        prefs.openaiModel = binding.editOpenaiModel.text.toString().trim()
            .ifEmpty { AppPreferences.DEFAULT_OPENAI_MODEL }

        prefs.customApiKey = binding.editCustomApiKey.text.toString().trim()
        prefs.customApiEndpoint = binding.editCustomEndpoint.text.toString().trim()
        prefs.customModel = binding.editCustomModel.text.toString().trim()

        prefs.systemPrompt = binding.editSystemPrompt.text.toString().trim()
            .ifEmpty { AppPreferences.DEFAULT_SYSTEM_PROMPT }

        val rate = 0.5f + binding.seekBarSpeed.progress * 0.1f
        prefs.ttsSpeechRate = rate

        binding.textStatus.text = "Settings saved!"
        Toast.makeText(this, "Settings saved", Toast.LENGTH_SHORT).show()
    }

    private fun testTts() {
        ttsManager?.setSpeechRate(0.5f + binding.seekBarSpeed.progress * 0.1f)
        ttsManager?.let { mgr ->
            if (mgr.isReady()) {
                mgr.stop()
                val selectedProvider = providerNames[binding.spinnerProvider.selectedItemPosition]
                lifecycleScope.launch {
                    mgr.speak("Voice test. AI Auto Chat is ready. Using $selectedProvider.")
                }
            } else {
                Toast.makeText(this, "TTS engine is initializing, try again in a moment", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun requestMicPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            == PackageManager.PERMISSION_GRANTED
        ) {
            binding.textStatus.text = "Microphone permission already granted!"
            return
        }
        ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), MIC_PERMISSION_CODE)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == MIC_PERMISSION_CODE) {
            if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
                binding.textStatus.text = "Microphone permission granted!"
            } else {
                binding.textStatus.text = "Microphone permission denied. Voice input won't work."
            }
            updateMicPermissionButton()
        }
    }

    private fun updateMicPermissionButton() {
        val hasPermission = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        binding.buttonGrantMic.text = if (hasPermission) "Microphone: Granted" else "Grant Microphone Permission"
        binding.buttonGrantMic.isEnabled = !hasPermission
    }

    override fun onDestroy() {
        super.onDestroy()
        ttsManager?.destroy()
    }

    companion object {
        private const val MIC_PERMISSION_CODE = 101
    }
}
