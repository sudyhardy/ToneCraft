package com.example.tonecraft.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import androidx.lifecycle.lifecycleScope
import com.example.tonecraft.BuildConfig
import com.example.tonecraft.R
import com.example.tonecraft.data.RewriteOutcome
import com.example.tonecraft.data.RewriteRequest
import com.example.tonecraft.data.RewriteResult
import com.example.tonecraft.databinding.ActivityCompareBinding
import com.example.tonecraft.util.AppContainer
import com.example.tonecraft.util.EspressoIdlingHelper
import com.example.tonecraft.util.TextDiffHelper
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class CompareActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCompareBinding
    private var request: RewriteRequest? = null
    private var result: RewriteResult? = null
    private var readOnly: Boolean = false
    private var rewriteJob: Job? = null
    private var loadingCopyJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCompareBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { finish() }

        readOnly = intent.getBooleanExtra(EXTRA_READ_ONLY, false) ||
            savedInstanceState?.getBoolean(EXTRA_READ_ONLY, false) == true

        result = savedInstanceState.parcelable(EXTRA_RESULT)
            ?: IntentCompat.getParcelableExtra(intent, EXTRA_RESULT, RewriteResult::class.java)

        request = savedInstanceState.parcelable(EXTRA_REQUEST)
            ?: IntentCompat.getParcelableExtra(intent, EXTRA_REQUEST, RewriteRequest::class.java)

        if (result == null && request == null) {
            Log.e(TAG_UI, "Missing RewriteRequest/RewriteResult extra")
            finish()
            return
        }

        setupActions()

        if (savedInstanceState != null) {
            binding.switchShowChanges.isChecked =
                savedInstanceState.getBoolean(STATE_SHOW_CHANGES, false)
        }

        when {
            result != null -> bindResult(result!!)
            request != null -> {
                bindRequestPlaceholder(request!!)
                runRewrite(request!!)
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        result?.let { outState.putParcelable(EXTRA_RESULT, it) }
        request?.let { outState.putParcelable(EXTRA_REQUEST, it) }
        outState.putBoolean(EXTRA_READ_ONLY, readOnly)
        outState.putBoolean(STATE_SHOW_CHANGES, binding.switchShowChanges.isChecked)
    }

    private fun bindRequestPlaceholder(req: RewriteRequest) {
        binding.tvMeta.text = getString(
            R.string.meta_tone_length,
            req.tone.displayName,
            req.lengthLevel.displayName
        )
        binding.tvOriginal.text = req.originalText
        binding.tvRewritten.text = ""
        binding.tvReadOnlyBanner.visibility = View.GONE
        binding.btnRegenerate.visibility = View.VISIBLE
        binding.btnRetry.visibility = View.GONE
    }

    private fun bindResult(item: RewriteResult) {
        request = RewriteRequest(item.originalText, item.tone, item.lengthLevel)
        binding.tvMeta.text = getString(
            R.string.meta_tone_length,
            item.tone.displayName,
            item.lengthLevel.displayName
        )
        binding.tvOriginal.text = item.originalText
        binding.tvReadOnlyBanner.visibility = if (readOnly) View.VISIBLE else View.GONE
        binding.btnRegenerate.visibility = if (readOnly) View.GONE else View.VISIBLE
        binding.btnRetry.visibility = View.GONE
        renderRewritten(item)
    }

    private fun setupActions() {
        binding.switchShowChanges.setOnCheckedChangeListener { _, _ ->
            result?.let { renderRewritten(it) }
        }

        binding.btnCopy.setOnClickListener {
            val text = result?.rewrittenText.orEmpty()
            if (text.isBlank()) return@setOnClickListener
            val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("ToneCraft", text))
            binding.btnCopy.text = "✓"
            Snackbar.make(binding.compareRoot, R.string.copied, Snackbar.LENGTH_SHORT).show()
            binding.btnCopy.postDelayed({
                binding.btnCopy.setText(R.string.btn_copy)
            }, 1200)
        }

        binding.btnShare.setOnClickListener {
            val text = result?.rewrittenText.orEmpty()
            if (text.isBlank()) return@setOnClickListener
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
            }
            startActivity(Intent.createChooser(send, getString(R.string.share_chooser_title)))
        }

        binding.btnEmail.setOnClickListener {
            val text = result?.rewrittenText.orEmpty()
            if (text.isBlank()) return@setOnClickListener
            val email = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:")
                putExtra(Intent.EXTRA_SUBJECT, getString(R.string.email_subject))
                putExtra(Intent.EXTRA_TEXT, text)
            }
            runCatching { startActivity(email) }
                .onFailure {
                    Snackbar.make(
                        binding.compareRoot,
                        R.string.error_generic,
                        Snackbar.LENGTH_SHORT
                    ).show()
                }
        }

        binding.btnSave.setOnClickListener {
            result?.let {
                AppContainer.historyStore.add(it)
                Snackbar.make(binding.compareRoot, R.string.saved_to_history, Snackbar.LENGTH_SHORT)
                    .show()
            }
        }

        binding.btnRegenerate.setOnClickListener { regenerate() }
        binding.btnRetry.setOnClickListener { regenerate() }
    }

    private fun regenerate() {
        val req = request ?: result?.let {
            RewriteRequest(it.originalText, it.tone, it.lengthLevel)
        } ?: return
        runRewrite(req)
    }

    private fun runRewrite(req: RewriteRequest) {
        request = req
        setCompareLoading(true)
        rewriteJob?.cancel()
        rewriteJob = lifecycleScope.launch {
            EspressoIdlingHelper.increment()
            try {
                if (BuildConfig.DEBUG) {
                    Log.d(TAG_AI, "Rewrite tone=${req.tone} length=${req.lengthLevel}")
                }
                when (val outcome = AppContainer.rewriterService.rewrite(req)) {
                    is RewriteOutcome.Success -> {
                        result = outcome.result
                        AppContainer.historyStore.add(outcome.result)
                        bindResult(outcome.result)
                        binding.cardRewritten.animate().alpha(0.35f).setDuration(100).withEndAction {
                            binding.cardRewritten.animate().alpha(1f).setDuration(180).start()
                        }.start()
                    }
                    is RewriteOutcome.Error -> {
                        // Keep original draft visible; show full error (Snackbar truncates).
                        binding.tvOriginal.text = req.originalText
                        binding.tvRewritten.text = outcome.message
                        binding.btnRetry.visibility = View.VISIBLE
                        if (BuildConfig.DEBUG) {
                            Log.e(TAG_AI, "Rewrite failed: ${outcome.message}")
                        }
                        Snackbar.make(binding.compareRoot, outcome.message, Snackbar.LENGTH_LONG)
                            .setAction(R.string.btn_retry) { regenerate() }
                            .show()
                    }
                }
            } finally {
                EspressoIdlingHelper.decrement()
                setCompareLoading(false)
            }
        }
    }

    private fun renderRewritten(item: RewriteResult) {
        if (binding.switchShowChanges.isChecked) {
            val bg = ContextCompat.getColor(this, R.color.diff_highlight_bg)
            val fg = ContextCompat.getColor(this, R.color.diff_highlight_fg)
            binding.tvRewritten.text = TextDiffHelper.highlightChanges(
                original = item.originalText,
                rewritten = item.rewrittenText,
                highlightBgColor = bg,
                highlightFgColor = fg
            )
        } else {
            binding.tvRewritten.text = item.rewrittenText
        }
    }

    private fun setCompareLoading(loading: Boolean) {
        binding.loadingCompare.visibility = if (loading) View.VISIBLE else View.GONE
        binding.tvRewritten.visibility = if (loading) View.INVISIBLE else View.VISIBLE
        binding.btnRegenerate.isEnabled = !loading
        binding.btnRetry.isEnabled = !loading
        binding.btnCopy.isEnabled = !loading
        binding.btnShare.isEnabled = !loading
        binding.btnEmail.isEnabled = !loading
        binding.btnSave.isEnabled = !loading
        binding.switchShowChanges.isEnabled = !loading

        loadingCopyJob?.cancel()
        if (loading) {
            val messages = listOf(
                getString(R.string.loading_smoothing),
                getString(R.string.loading_tightening),
                getString(R.string.loading_polishing)
            )
            loadingCopyJob = lifecycleScope.launch {
                var i = 0
                while (isActive) {
                    binding.tvCompareLoading.text = messages[i % messages.size]
                    i++
                    delay(900)
                }
            }
        }
    }

    private inline fun <reified T : android.os.Parcelable> Bundle?.parcelable(key: String): T? {
        if (this == null) return null
        return if (Build.VERSION.SDK_INT >= 33) {
            getParcelable(key, T::class.java)
        } else {
            @Suppress("DEPRECATION")
            getParcelable(key) as? T
        }
    }

    companion object {
        const val EXTRA_REQUEST = "extra_rewrite_request"
        const val EXTRA_RESULT = "extra_rewrite_result"
        const val EXTRA_READ_ONLY = "extra_read_only"
        private const val STATE_SHOW_CHANGES = "state_show_changes"
        private const val TAG_AI = "ToneCraftAI"
        private const val TAG_UI = "ToneCraftUI"

        fun createIntent(
            context: Context,
            request: RewriteRequest
        ): Intent = Intent(context, CompareActivity::class.java).apply {
            putExtra(EXTRA_REQUEST, request)
            putExtra(EXTRA_READ_ONLY, false)
        }

        fun createIntent(
            context: Context,
            result: RewriteResult,
            readOnly: Boolean
        ): Intent = Intent(context, CompareActivity::class.java).apply {
            putExtra(EXTRA_RESULT, result)
            putExtra(EXTRA_READ_ONLY, readOnly)
        }
    }
}
