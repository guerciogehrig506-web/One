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
import com.example.one.data.QuoteRepository

class QuoteFragment : Fragment() {

    private lateinit var tvQuote: TextView
    private var currentQuote = ""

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
        currentQuote = savedInstanceState?.getString(KEY_QUOTE) ?: QuoteRepository.daily()
        tvQuote.text = currentQuote

        view.findViewById<ImageButton>(R.id.btnBack).setOnClickListener {
            findNavController().popBackStack()
        }
        view.findViewById<ImageButton>(R.id.btnCopyQuote).setOnClickListener {
            val clipboard = requireContext().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("随机语录", currentQuote))
            Toast.makeText(requireContext(), "语录已复制", Toast.LENGTH_SHORT).show()
        }
        view.findViewById<ImageButton>(R.id.btnRefreshQuote).setOnClickListener {
            currentQuote = QuoteRepository.random(excluding = currentQuote)
            tvQuote.text = currentQuote
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_QUOTE, currentQuote)
    }

    companion object {
        private const val KEY_QUOTE = "current_quote"
    }
}
