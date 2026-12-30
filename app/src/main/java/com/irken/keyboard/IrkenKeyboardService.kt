package com.irken.keyboard

import android.inputmethodservice.InputMethodService
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class IrkenKeyboardService : InputMethodService() {

    private var isIrkenMode = false
    private lateinit var modeLabel: TextView
    private val keyButtons = mutableListOf<Pair<Button, String>>()

    override fun onCreateInputView(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(8, 12, 8, 12)
            setBackgroundColor(0xFF141418.toInt())
        }

        // Top Bar: Mode indicator + ENG / IRKEN toggle
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(8, 0, 8, 12)
        }

        modeLabel = TextView(this).apply {
            text = "MODE: ENG"
            setTextColor(0xFF00FFAA.toInt())
            textSize = 14f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val toggleBtn = Button(this).apply {
            text = "ENG / IRKEN"
            setBackgroundColor(0xFF6B0F1A.toInt())
            setTextColor(0xFFFFFFFF.toInt())
            setOnClickListener {
                isIrkenMode = !isIrkenMode
                modeLabel.text = if (isIrkenMode) "MODE: IRKEN" else "MODE: ENG"
                updateKeyLabels()
            }
        }

        topBar.addView(modeLabel)
        topBar.addView(toggleBtn)
        root.addView(topBar)

        // QWERTY Rows
        val rows = listOf(
            listOf("Q","W","E","R","T","Y","U","I","O","P"),
            listOf("A","S","D","F","G","H","J","K","L"),
            listOf("Z","X","C","V","B","N","M")
        )

        rows.forEach { rowKeys ->
            val rowLayout = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }
            rowKeys.forEach { letter ->
                val btn = Button(this).apply {
                    text = letter
                    textSize = 14f
                    setAllCaps(false)
                    setTextColor(0xFFFFFFFF.toInt())
                    setBackgroundColor(0xFF282832.toInt())
                    layoutParams = LinearLayout.LayoutParams(0, 120, 1f).apply {
                        setMargins(3, 4, 3, 4)
                    }
                    setOnClickListener { handleKeyPress(letter) }
                }
                keyButtons.add(Pair(btn, letter))
                rowLayout.addView(btn)
            }
            root.addView(rowLayout)
        }

        // Bottom Bar: Space + Backspace
        val bottomRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        val spaceBtn = Button(this).apply {
            text = "SPACE"
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundColor(0xFF282832.toInt())
            layoutParams = LinearLayout.LayoutParams(0, 120, 3f).apply {
                setMargins(3, 4, 3, 4)
            }
            setOnClickListener { currentInputConnection?.commitText(" ", 1) }
        }

        val delBtn = Button(this).apply {
            text = "DEL"
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundColor(0xFF3A1E24.toInt())
            layoutParams = LinearLayout.LayoutParams(0, 120, 1f).apply {
                setMargins(3, 4, 3, 4)
            }
            setOnClickListener { currentInputConnection?.deleteSurroundingText(1, 0) }
        }

        bottomRow.addView(spaceBtn)
        bottomRow.addView(delBtn)
        root.addView(bottomRow)

        return root
    }

    private fun updateKeyLabels() {
        // Shows plain English in ENG mode, and tags Irken mode so you know it flipped.
        // Swap this with your custom Irken typeface/glyph drawables once added to res/font or res/drawable!
        keyButtons.forEach { (btn, letter) ->
            btn.text = if (isIrkenMode) "[$letter]" else letter
        }
    }

    private fun handleKeyPress(letter: String) {
        val ic = currentInputConnection ?: return
        if (!isIrkenMode) {
            ic.commitText(letter.lowercase(), 1)
        } else {
            // Standard text fallback until Irken PNG stickers/commitContent are hooked up
            ic.commitText(letter.lowercase(), 1)
        }
    }
}
