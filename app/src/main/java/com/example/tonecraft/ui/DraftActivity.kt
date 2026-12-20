package com.example.tonecraft.ui

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.inputmethod.InputMethodManager
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.widget.doAfterTextChanged
import com.example.tonecraft.BuildConfig
import com.example.tonecraft.R
import com.example.tonecraft.data.LengthLevel
import com.example.tonecraft.data.RewriteRequest
import com.example.tonecraft.data.Tone
import com.example.tonecraft.databinding.ActivityDraftBinding
import com.example.tonecraft.util.AppContainer
import com.example.tonecraft.util.DraftValidator
import com.google.android.material.snackbar.Snackbar

class DraftActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDraftBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDraftBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        binding.toolbar.inflateMenu(R.menu.menu_draft)
        binding.toolbar.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_history -> {
                    startActivity(Intent(this, HistoryActivity::class.java))
                    true
                }
                R.id.action_theme -> {
                    toggleTheme()
                    true
                }
                else -> false
            }
        }

        setupEditor()
        setupToneChips()
        setupLengthSlider()
        setupExamples()
        setupApiKeyGate()
        binding.btnRewrite.setOnClickListener { onRewriteClicked() }

        handleIncomingShare(intent)
        restoreUiState(savedInstanceState)
    }

    private fun setupApiKeyGate() {
        val hasKey = AppContainer.hasLiveApiKey()
        binding.cardApiKeyBanner.visibility = if (hasKey) View.GONE else View.VISIBLE
        binding.btnRewrite.isEnabled = hasKey
        binding.btnRewrite.alpha = if (hasKey) 1f else 0.5f
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingShare(intent)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_DRAFT, binding.etDraft.text?.toString().orEmpty())
        outState.putString(STATE_TONE, selectedTone().name)
        outState.putFloat(STATE_LENGTH, binding.sliderLength.value)
    }

    private fun restoreUiState(savedInstanceState: Bundle?) {
        if (savedInstanceState == null) return
        binding.etDraft.setText(savedInstanceState.getString(STATE_DRAFT).orEmpty())
        val tone = savedInstanceState.getString(STATE_TONE)?.let {
            runCatching { Tone.valueOf(it) }.getOrNull()
        }
        if (tone != null) selectTone(tone)
        binding.sliderLength.value = savedInstanceState.getFloat(STATE_LENGTH, 1f)
        updateLengthLabel(binding.sliderLength.value)
    }

    private fun setupEditor() {
        binding.tvCharCounter.text = getString(R.string.char_counter, 0)
        binding.etDraft.doAfterTextChanged { text ->
            val count = text?.length ?: 0
            binding.tvCharCounter.text = getString(R.string.char_counter, count)
            if (binding.tilDraft.error != null && !text.isNullOrBlank()) {
                binding.tilDraft.error = null
            }
        }
    }

    private fun setupToneChips() {
        val haptic = View.OnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
        binding.chipProfessional.setOnClickListener(haptic)
        binding.chipFriendly.setOnClickListener(haptic)
        binding.chipConcise.setOnClickListener(haptic)
        binding.chipPoliteDecline.setOnClickListener(haptic)
    }

    private fun setupLengthSlider() {
        updateLengthLabel(binding.sliderLength.value)
        binding.sliderLength.addOnChangeListener { _, value, fromUser ->
            updateLengthLabel(value)
            if (fromUser) {
                binding.sliderLength.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }
        }
    }

    private fun setupExamples() {
        binding.chipExampleAwkward.setOnClickListener {
            binding.etDraft.setText(getString(R.string.sample_awkward_decline))
            selectTone(Tone.POLITE_DECLINE)
        }
        binding.chipExampleLate.setOnClickListener {
            binding.etDraft.setText(getString(R.string.sample_late_update))
            selectTone(Tone.PROFESSIONAL)
        }
        binding.chipExampleAsk.setOnClickListener {
            binding.etDraft.setText(getString(R.string.sample_quick_ask))
            selectTone(Tone.FRIENDLY)
        }
    }

    private fun handleIncomingShare(intent: Intent?) {
        if (intent == null) return
        val shared = when (intent.action) {
            Intent.ACTION_SEND -> intent.getStringExtra(Intent.EXTRA_TEXT)
            Intent.ACTION_PROCESS_TEXT -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString()
                } else null
            }
            else -> null
        }
        if (!shared.isNullOrBlank()) {
            if (BuildConfig.DEBUG) {
                Log.d(TAG_INTENT, "Incoming text length=${shared.length}")
            }
            binding.etDraft.setText(shared)
            binding.etDraft.setSelection(shared.length.coerceAtMost(binding.etDraft.text?.length ?: 0))
        }
    }

    private fun onRewriteClicked() {
        hideKeyboard()
        if (!AppContainer.hasLiveApiKey()) {
            binding.cardApiKeyBanner.visibility = View.VISIBLE
            Snackbar.make(
                binding.draftRoot,
                R.string.error_api_key_required,
                Snackbar.LENGTH_LONG
            ).show()
            return
        }
        val validation = DraftValidator.validate(binding.etDraft.text?.toString())
        if (!validation.isValid) {
            binding.tilDraft.error = validation.errorMessage
                ?: getString(R.string.error_empty_draft)
            return
        }
        binding.tilDraft.error = null

        val request = RewriteRequest(
            originalText = validation.trimmedText,
            tone = selectedTone(),
            lengthLevel = LengthLevel.fromSlider(binding.sliderLength.value)
        )

        if (BuildConfig.DEBUG) {
            Log.d(TAG_UI, "Navigate Compare tone=${request.tone} length=${request.lengthLevel}")
        }
        startActivity(CompareActivity.createIntent(this, request))
    }

    private fun selectedTone(): Tone = when {
        binding.chipFriendly.isChecked -> Tone.FRIENDLY
        binding.chipConcise.isChecked -> Tone.CONCISE
        binding.chipPoliteDecline.isChecked -> Tone.POLITE_DECLINE
        else -> Tone.PROFESSIONAL
    }

    private fun selectTone(tone: Tone) {
        binding.chipProfessional.isChecked = tone == Tone.PROFESSIONAL
        binding.chipFriendly.isChecked = tone == Tone.FRIENDLY
        binding.chipConcise.isChecked = tone == Tone.CONCISE
        binding.chipPoliteDecline.isChecked = tone == Tone.POLITE_DECLINE
    }

    private fun updateLengthLabel(value: Float) {
        val level = LengthLevel.fromSlider(value)
        binding.tvLengthLabel.text = getString(R.string.length_label, level.displayName)
        binding.sliderLength.contentDescription = level.displayName
    }

    private fun toggleTheme() {
        val night = AppCompatDelegate.getDefaultNightMode()
        val next = if (night == AppCompatDelegate.MODE_NIGHT_YES) {
            AppCompatDelegate.MODE_NIGHT_NO
        } else {
            AppCompatDelegate.MODE_NIGHT_YES
        }
        AppCompatDelegate.setDefaultNightMode(next)
    }

    private fun hideKeyboard() {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        currentFocus?.let { imm.hideSoftInputFromWindow(it.windowToken, 0) }
    }

    companion object {
        private const val TAG_UI = "ToneCraftUI"
        private const val TAG_INTENT = "ToneCraftIntent"
        private const val STATE_DRAFT = "state_draft"
        private const val STATE_TONE = "state_tone"
        private const val STATE_LENGTH = "state_length"
    }
}
