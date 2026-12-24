package com.jesterace.flosskeeper.data

import android.content.Context
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
import java.io.File
import java.io.StringWriter

/** Reads the text of a pattern PDF, on the phone, without sending it anywhere. */
object PatternPdf {
    class Locked : Exception()

    /** Text of each page with its place on the page. */
    fun read(context: Context, file: File): List<List<Glyph>> {
        PDFBoxResourceLoader.init(context)
        val memory = MemoryUsageSetting.setupTempFileOnly().setTempDir(context.cacheDir)
        val document = try {
            PDDocument.load(file, memory)
        } catch (e: InvalidPasswordException) {
            throw Locked()
        }
        return document.use { doc -> (1..doc.numberOfPages).map { PageReader(it).read(doc) } }
    }

    private class PageReader(page: Int) : PDFTextStripper() {
        private val glyphs = mutableListOf<Glyph>()

        init {
            startPage = page
            endPage = page
        }

        fun read(document: PDDocument): List<Glyph> {
            writeText(document, StringWriter())
            return glyphs
        }

        override fun processTextPosition(text: TextPosition) {
            val letters = text.unicode ?: return
            // The size as drawn on the page, so a comma and a capital on one line count as equally tall.
            glyphs += Glyph(letters, text.xDirAdj, text.yDirAdj, text.widthDirAdj, text.yScale)
        }
    }
}
