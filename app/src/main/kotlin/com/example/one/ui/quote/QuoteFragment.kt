package com.example.one.ui.quote

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.one.R
import com.example.one.data.Quote
import com.example.one.data.QuoteRepository

class QuoteFragment : Fragment() {

    private lateinit var tvQuote: TextView
    private lateinit var tvQuoteSource: TextView
    private var currentQuote = Quote("")
    private val recentQuoteTexts = mutableListOf<String>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.fragment_quote, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        tvQuote = view.findViewById(R.id.tvQuote)
        tvQuoteSource = view.findViewById(R.id.tvQuoteSource)

        val savedText = savedInstanceState?.getString(KEY_QUOTE_TEXT)
        currentQuote = if (savedText == null) {
            QuoteRepository.daily()
        } else {
            Quote(savedText, savedInstanceState.getString(KEY_QUOTE_SOURCE).orEmpty())
        }
        savedInstanceState?.getStringArrayList(KEY_RECENT_QUOTES)?.let {
            recentQuoteTexts.addAll(it)
        }
        showCurrentQuote()

        view.findViewById<ImageButton>(R.id.btnBack).setOnClickListener {
            findNavController().popBackStack()
        }
        view.findViewById<ImageButton>(R.id.btnCopyQuote).setOnClickListener {
            val clipboard = requireContext().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val text = buildString {
                append(currentQuote.text)
                if (currentQuote.source.isNotBlank()) {
                    append("\n—— ").append(currentQuote.source)
                }
            }
            clipboard.setPrimaryClip(ClipData.newPlainText("随机语录", text))
            Toast.makeText(requireContext(), "语录已复制", Toast.LENGTH_SHORT).show()
        }
        view.findViewById<ImageButton>(R.id.btnRefreshQuote).setOnClickListener {
            currentQuote = QuoteRepository.random(excluding = recentQuoteTexts.toSet())
            showCurrentQuote()
        }
    }

    private fun showCurrentQuote() {
        tvQuote.text = currentQuote.text
        tvQuoteSource.text = if (currentQuote.source.isBlank()) "" else "—— ${currentQuote.source}"
        tvQuoteSource.visibility = if (currentQuote.source.isBlank()) View.GONE else View.VISIBLE

        recentQuoteTexts.remove(currentQuote.text)
        recentQuoteTexts.add(currentQuote.text)
        while (recentQuoteTexts.size > MAX_RECENT_QUOTES) {
            recentQuoteTexts.removeAt(0)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_QUOTE_TEXT, currentQuote.text)
        outState.putString(KEY_QUOTE_SOURCE, currentQuote.source)
        outState.putStringArrayList(KEY_RECENT_QUOTES, ArrayList(recentQuoteTexts))
    }

    companion object {
        private const val KEY_QUOTE_TEXT = "current_quote_text"
        private const val KEY_QUOTE_SOURCE = "current_quote_source"
        private const val KEY_RECENT_QUOTES = "recent_quotes"
        private const val MAX_RECENT_QUOTES = 20
    }
}
