package com.irken.keyboard

import android.content.ClipDescription
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.inputmethodservice.InputMethodService
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.FileProvider
import androidx.core.view.inputmethod.InputConnectionCompat
import androidx.core.view.inputmethod.InputContentInfoCompat
import java.io.File
import java.io.FileOutputStream

class IrkenKeyboardService : InputMethodService() {

    private var isIrkenMode = false
    private var isShifted = false
    private lateinit var modeLabel: TextView
    private val letterKeys = mutableListOf<Triple<String, Button, ImageButton>>()

    override fun onCreateInputView(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(4, 8, 4, 8)
            setBackgroundColor(0xFF141418.toInt())
        }

        // Top toolbar (like Samsung's toolbar) + ENG / IRKEN toggle
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(12, 0, 12, 8)
        }
        modeLabel = TextView(this).apply {
            text = "MODE: ENG"
            setTextColor(0xFF00FFAA.toInt())
            textSize = 13f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val toggleBtn = Button(this).apply {
            text = "ENG / IRKEN"
            textSize = 12f
            setPadding(20, 4, 20, 4)
            setBackgroundColor(0xFF6B0F1A.toInt())
            setTextColor(0xFFFFFFFF.toInt())
            setOnClickListener {
                isIrkenMode = !isIrkenMode
                modeLabel.text = if (isIrkenMode) "MODE: IRKEN (PNG)" else "MODE: ENG"
                refreshKeys()
            }
        }
        topBar.addView(modeLabel)
        topBar.addView(toggleBtn)
        root.addView(topBar)

        // Row 1: Samsung Number Row
        root.addView(buildTextRow(listOf("1","2","3","4","5","6","7","8","9","0"), 95))

        // Row 2: Q - P
        root.addView(buildLetterRow(listOf("Q","W","E","R","T","Y","U","I","O","P"), 0f))

        // Row 3: A - L (slightly indented like Samsung)
        root.addView(buildLetterRow(listOf("A","S","D","F","G","H","J","K","L"), 0.5f))

        // Row 4: Shift + Z - M + Backspace
        val row4 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val shiftBtn = createActionKey("⇧", 1.4f, 0xFF32323D.toInt()) {
            isShifted = !isShifted
            refreshKeys()
        }
        row4.addView(shiftBtn)
        listOf("Z","X","C","V","B","N","M").forEach { letter ->
            row4.addView(createDualKey(letter))
        }
        val delBtn = createActionKey("⌫", 1.4f, 0xFF3A1E24.toInt()) {
            currentInputConnection?.deleteSurroundingText(1, 0)
        }
        row4.addView(delBtn)
        root.addView(row4)

        // Row 5: Samsung Bottom Row (!#1 | , | Space | . | Enter)
        val bottomRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        bottomRow.addView(createActionKey("!#1", 1.3f, 0xFF32323D.toInt()) {
            // Placeholder for symbol page toggle
        })
        bottomRow.addView(createActionKey(",", 0.9f, 0xFF282832.toInt()) {
            currentInputConnection?.commitText(",", 1)
        })
        bottomRow.addView(createActionKey("English / Irken", 4.0f, 0xFF282832.toInt()) {
            currentInputConnection?.commitText(" ", 1)
        })
        bottomRow.addView(createActionKey(".", 0.9f, 0xFF282832.toInt()) {
            currentInputConnection?.commitText(".", 1)
        })
        bottomRow.addView(createActionKey("↵", 1.4f, 0xFF6B0F1A.toInt()) {
            currentInputConnection?.commitText("\n", 1)
        })
        root.addView(bottomRow)

        return root
    }

    private fun buildTextRow(keys: List<String>, heightPx: Int): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        keys.forEach { label ->
            val btn = Button(this).apply {
                text = label
                textSize = 15f
                setPadding(0, 0, 0, 0)
                setAllCaps(false)
                setTextColor(0xFFD0D0D8.toInt())
                setBackgroundColor(0xFF22222A.toInt())
                layoutParams = LinearLayout.LayoutParams(0, heightPx, 1f).apply {
                    setMargins(2, 3, 2, 3)
                }
                setOnClickListener { currentInputConnection?.commitText(label, 1) }
            }
            row.addView(btn)
        }
        return row
    }

    private fun buildLetterRow(keys: List<String>, sideWeight: Float): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        if (sideWeight > 0f) {
            row.addView(View(this).apply {
                layoutParams = LinearLayout.LayoutParams(0, 1, sideWeight)
            })
        }
        keys.forEach { letter ->
            row.addView(createDualKey(letter))
        }
        if (sideWeight > 0f) {
            row.addView(View(this).apply {
                layoutParams = LinearLayout.LayoutParams(0, 1, sideWeight)
            })
        }
        return row
    }

    private fun createDualKey(letter: String): LinearLayout {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, 118, 1f).apply {
                setMargins(2, 3, 2, 3)
            }
        }

        val textBtn = Button(this).apply {
            text = letter.lowercase()
            textSize = 17f
            setPadding(0, 0, 0, 0)
            setAllCaps(false)
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundColor(0xFF282832.toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
            setOnClickListener { onLetterTap(letter) }
        }

        val imgBtn = ImageButton(this).apply {
            val resId = getIrkenDrawableId(letter)
            if (resId != 0) {
                setImageResource(resId)
            }
            scaleType = ImageView.ScaleType.FIT_CENTER
            setPadding(12, 12, 12, 12)
            setBackgroundColor(0xFF282832.toInt())
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
            setOnClickListener { onLetterTap(letter) }
        }

        letterKeys.add(Triple(letter, textBtn, imgBtn))
        container.addView(textBtn)
        container.addView(imgBtn)
        return container
    }

    private fun createActionKey(label: String, weight: Float, bgColor: Int, action: () -> Unit): Button {
        return Button(this).apply {
            text = label
            textSize = 15f
            setPadding(0, 0, 0, 0)
            setAllCaps(false)
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundColor(bgColor)
            layoutParams = LinearLayout.LayoutParams(0, 118, weight).apply {
                setMargins(2, 3, 2, 3)
            }
            setOnClickListener { action() }
        }
    }

    private fun getIrkenDrawableId(letter: String): Int {
        return resources.getIdentifier("irken_${letter.lowercase()}", "drawable", packageName)
    }

    private fun refreshKeys() {
        letterKeys.forEach { (letter, textBtn, imgBtn) ->
            val hasPng = getIrkenDrawableId(letter) != 0
            if (isIrkenMode && hasPng) {
                textBtn.visibility = View.GONE
                imgBtn.visibility = View.VISIBLE
            } else {
                imgBtn.visibility = View.GONE
                textBtn.visibility = View.VISIBLE
                textBtn.text = if (isShifted) letter.uppercase() else letter.lowercase()
            }
        }
    }

    private fun onLetterTap(letter: String) {
        val ic = currentInputConnection ?: return
        if (!isIrkenMode) {
            ic.commitText(if (isShifted) letter.uppercase() else letter.lowercase(), 1)
            return
        }

        val resId = getIrkenDrawableId(letter)
        if (resId == 0) {
            // Fallback until you drop irken_a.png ... irken_z.png into res/drawable/
            ic.commitText(letter.lowercase(), 1)
            return
        }

        sendIrkenSticker(letter, resId)
    }

    private fun sendIrkenSticker(letter: String, resId: Int) {
        val ic = currentInputConnection ?: return
        val editorInfo = currentInputEditorInfo ?: return

        val stickerDir = File(cacheDir, "stickers").apply { mkdirs() }
        val outFile = File(stickerDir, "irken_${letter.lowercase()}.png")
        if (!outFile.exists()) {
            val bitmap = BitmapFactory.decodeResource(resources, resId)
            FileOutputStream(outFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
        }

        val contentUri = FileProvider.getUriForFile(
            this,
            "com.irken.keyboard.fileprovider",
            outFile
        )

        val contentInfo = InputContentInfoCompat(
            contentUri,
            ClipDescription("Irken $letter", arrayOf("image/png")),
            null
        )

        InputConnectionCompat.commitContent(
            ic,
            editorInfo,
            contentInfo,
            InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION,
            null
        )
    }
}
