package com.jesterace.flosskeeper.data

import kotlin.math.abs
import kotlin.math.max

/** One piece of text on a PDF page. [x] and [y] are its left edge and baseline, with y growing downwards. */
class Glyph(val text: String, val x: Float, val y: Float, val width: Float, val height: Float)

/**
 * What was found in a pattern. [unsure] are numbers that might be DMC codes but have nothing to back
 * them up. [unknown] are entries in the colour key that aren't in the app's colour list.
 */
data class PatternScan(
    val sure: List<DmcColor> = emptyList(),
    val unsure: List<DmcColor> = emptyList(),
    val unknown: List<String> = emptyList(),
    val hasText: Boolean = true,
)

/**
 * Finds the DMC codes in a pattern's text. Patterns are full of other numbers (stitch counts, grid
 * numbers, sizes), so a number only counts as a colour when something backs it up: its own DMC name
 * beside it, "DMC" in front of it, or sitting in the same column of the colour key as codes like that.
 */
class PatternKeyFinder(private val colors: List<DmcColor>) {
    private class Token(val text: String, val x: Float, val right: Float, val glued: Boolean) {
        val isNumber = text.any { it.isDigit() }
        /** Set on numbers and words that could be a DMC code. */
        var color: DmcColor? = null
        /** The same for "310,321", which could also be one big number, so it needs more care. */
        var listed: DmcColor? = null
    }

    private class Line(val y: Float, val height: Float, val tokens: List<Token>, val gaps: List<String>)

    private val nameWords = colors.associate { it.code to words(it.name) }

    fun find(pages: List<List<Glyph>>): PatternScan {
        val sure = linkedSetOf<DmcColor>()
        val unsure = linkedSetOf<DmcColor>()
        val unknown = linkedSetOf<String>()
        var hasText = false
        for (page in pages) {
            val lines = lines(page)
            if (lines.any { l -> l.tokens.any { it.text.length > 1 && !it.isNumber } }) hasText = true
            scanPage(lines, sure, unsure, unknown)
        }
        val order = colors.withIndex().associate { it.value.code to it.index }
        return PatternScan(
            sure.sortedBy { order[it.code] },
            (unsure - sure).sortedBy { order[it.code] },
            unknown.toList(),
            hasText,
        )
    }

    private fun scanPage(
        lines: List<Line>, sure: MutableSet<DmcColor>, unsure: MutableSet<DmcColor>, unknown: MutableSet<String>,
    ) {
        val accepted = mutableSetOf<Token>()
        for (line in lines) accepted += codesAfterDmc(line)
        accepted += namedCodes(lines)
        followColumns(lines, accepted, unknown)
        followHeaders(lines, accepted, unknown)
        for (line in lines) addBlends(line, accepted)
        accepted.mapNotNullTo(sure) { it.color }

        // Three or more digits is the least that's worth asking about; small numbers are nearly always counts.
        for (line in lines) {
            if (isGridLine(line)) continue
            line.tokens.forEachIndexed { i, t ->
                if (t in accepted || !t.isNumber || t.text.length < 3) return@forEachIndexed
                (t.color ?: t.listed?.takeIf { looksLikeList(line, i) })?.let(unsure::add)
            }
        }
    }

    /** "310,321,666" rather than "1,200": every number in the run is long enough to be a code. */
    private fun looksLikeList(line: Line, i: Int): Boolean {
        val t = line.tokens
        fun joined(right: Int) = right in 1 until t.size && line.gaps[right] == "," && t[right].isNumber && t[right - 1].isNumber
        var from = i
        while (joined(from)) from--
        var to = i
        while (joined(to + 1)) to++
        return (from..to).all { t[it].text.length >= 3 && t[it].listed != null }
    }

    /** Codes with their own DMC name beside them: "307 Lemon", or "Lemon 307". */
    private fun namedCodes(lines: List<Line>): Set<Token> {
        fun candidates(line: Line, skip: Int) = line.tokens.indices.filter {
            line.tokens[it].isNumber && isCode(line.tokens[it]) && nameFollows(line.tokens, it, skip)
        }
        // One other number may sit in between, such as a stitch count or another brand's code.
        val beside = lines.map { candidates(it, skip = 0) }
        val apart = lines.map { candidates(it, skip = 1) }
        val matches = lines.indices.flatMap { row -> (beside[row] + apart[row]).map { lines[row].tokens[it] } }
        val headings = lines.flatMap { line -> line.tokens.filter { it.text.equals("DMC", true) }.map { line.y to it } }

        // "321 150 Red" fits both numbers. The real code is in the column headed DMC, or the one with most matches.
        fun weight(line: Line, t: Token): Int =
            matches.count { lined(it, t) } + if (headings.any { (y, head) -> y < line.y && lined(head, t) }) 1000 else 0

        val found = mutableSetOf<Token>()
        lines.forEachIndexed { row, line ->
            val t = line.tokens
            val near = beside[row].filter { it == 0 || !t[it - 1].isNumber || weight(line, t[it - 1]) <= weight(line, t[it]) }
            found += near.map { t[it] }
            found += apart[row].filter { it + 1 !in near }.map { t[it] }
            if (beside[row].isEmpty() && apart[row].isEmpty()) found += codesAfterName(t)
        }
        return found
    }

    private fun codesAfterName(t: List<Token>): List<Token> = t.indices.filter { i ->
        t[i].isNumber && isCode(t[i]) && matchesName(t[i], t.subList(0, i).takeLastWhile { !it.isNumber }.map { it.text })
    }.map { t[it] }

    private fun nameFollows(t: List<Token>, i: Int, skip: Int): Boolean {
        var rest = t.drop(i + 1)
        if (skip == 1) {
            if (rest.firstOrNull()?.isNumber != true) return false
            rest = rest.drop(1)
        }
        return matchesName(t[i], rest.takeWhile { !it.isNumber }.take(8).map { it.text })
    }

    private fun matchesName(code: Token, nearby: List<String>): Boolean {
        val name = nameWords[code.color?.code].orEmpty()
        return words(nearby.joinToString(" ")).any { it in name }
    }

    /** "DMC 310", and lists such as "DMC: 310, 321 and Blanc". */
    private fun codesAfterDmc(line: Line): List<Token> {
        val t = line.tokens
        val found = mutableListOf<Token>()
        for (start in t.indices.filter { t[it].text.equals("DMC", ignoreCase = true) }) {
            var i = start + 1
            while (i < t.size && t[i].text.lowercase() in LIST_WORDS) i++
            val first = i
            while (i < t.size) {
                // "DMC 310,321" is a list, but "DMC 1,200 stitches" isn't.
                if (!isCode(t[i]) && (i > first || t[i].text.length >= 3)) t[i].color = t[i].listed
                if (!isCode(t[i])) break
                val next = t.getOrNull(i + 1)
                // "DMC 2 strands", "DMC 14 count": a small number needs a leading zero to stand alone.
                val small = t[i].text.length < 3 && !t[i].text.startsWith("0")
                if (small && next?.text?.lowercase() in UNIT_WORDS) break
                found += t[i]
                val joined = line.gaps.getOrNull(i + 1).orEmpty().trim()
                i++
                if (next?.text?.lowercase() == "and") i++ else if (joined.isEmpty() || joined.any { it !in ",;/+&" }) break
            }
        }
        return found
    }

    /** Fills in the rest of the key: codes lined up above or below one that is already certain. */
    private fun followColumns(lines: List<Line>, accepted: MutableSet<Token>, unknown: MutableSet<String>) {
        for ((row, line) in lines.withIndex()) for (seed in line.tokens.filter { it in accepted }.toList()) {
            walk(lines, row, seed, -1, accepted, unknown)
            walk(lines, row, seed, 1, accepted, unknown)
        }
    }

    /** Keys without colour names: a heading such as "DMC" or "No." with codes right under it. */
    private fun followHeaders(lines: List<Line>, accepted: MutableSet<Token>, unknown: MutableSet<String>) {
        for ((row, line) in lines.withIndex()) for (head in line.tokens.filter { it.text.lowercase() in HEADINGS }) {
            val next = lines.getOrNull(row + 1) ?: continue
            val first = next.tokens.firstOrNull { isCode(it) && lined(head, it) } ?: continue
            if (first in accepted) continue
            // A second code underneath rules out a lone number that happens to sit below a word.
            val second = lines.getOrNull(row + 2)?.tokens?.any { isCode(it) && lined(first, it) } == true
            val dmcOnly = head.text.equals("DMC", ignoreCase = true)
            if (!second && !dmcOnly) continue
            accepted += first
            walk(lines, row + 1, first, 1, accepted, unknown)
        }
    }

    private fun walk(
        lines: List<Line>, from: Int, seed: Token, step: Int,
        accepted: MutableSet<Token>, unknown: MutableSet<String>,
    ) {
        var last = lines[from]
        var i = from + step
        val skipped = mutableListOf<String>()
        while (i in lines.indices) {
            val line = lines[i]
            i += step
            // Long names wrap and symbols can sit on their own line, so allow a few rows without a code.
            if (abs(line.y - last.y) > ROW_REACH * max(last.height, 6f)) return
            val hit = line.tokens.firstOrNull { lined(seed, it) && (isCode(it) || looksLikeCode(it)) } ?: continue
            if (hit in accepted) return
            if (isCode(hit)) {
                accepted += hit
                unknown += skipped
                skipped.clear()
            } else {
                // Only reported when a real code follows, so a page number under the key isn't.
                skipped += hit.text
            }
            last = line
        }
    }

    /** "310/321" or "310 + 321": two threads used together. */
    private fun addBlends(line: Line, accepted: MutableSet<Token>) {
        for (i in 1 until line.tokens.size) {
            val joined = line.gaps[i].trim()
            if (joined.length != 1 || joined[0] !in "/+&") continue
            val a = line.tokens[i - 1]
            val b = line.tokens[i]
            if (a in accepted && isCode(b)) accepted += b else if (b in accepted && isCode(a)) accepted += a
        }
    }

    private fun isCode(t: Token) = t.color != null

    private fun looksLikeCode(t: Token) = !t.glued && Regex("[ESes]?\\d{3,4}").matches(t.text)

    /** Same column: left edges, right edges or middles line up. */
    private fun lined(a: Token, b: Token): Boolean =
        abs(a.x - b.x) < SLACK || abs(a.right - b.right) < SLACK || abs((a.x + a.right) - (b.x + b.right)) < 2 * SLACK

    /** Grid numbers along a chart: 100 110 120 130... */
    private fun isGridLine(line: Line): Boolean {
        val n = line.tokens.map { it.text.toIntOrNull() ?: return false }
        return n.all { it % 5 == 0 }
    }

    private fun lines(page: List<Glyph>): List<Line> {
        val rows = mutableListOf<MutableList<Glyph>>()
        for (g in page.filter { it.text.isNotBlank() }.sortedBy { it.y }) {
            val row = rows.lastOrNull()
            if (row != null && g.y - row.first().y <= 0.4f * max(g.height, row.first().height)) row += g else rows += mutableListOf(g)
        }
        return rows.map { row -> line(row.sortedBy { it.x }) }
    }

    private fun line(row: List<Glyph>): Line {
        val text = StringBuilder()
        val from = mutableListOf<Glyph>()
        var before: Glyph? = null
        for (g in row) {
            val b = before
            if (b != null) {
                // Some PDFs draw a letter twice to make it bold.
                if (g.text == b.text && abs(g.x - b.x) < 0.3f * max(b.width, 1f)) continue
                if (g.x - (b.x + b.width) > 0.18f * max(g.height, b.height)) { text.append(' '); from += g }
            }
            g.text.forEach { text.append(it); from += g }
            before = g
        }
        val tokens = mutableListOf<Token>()
        val gaps = mutableListOf<String>()
        var end = 0
        for (m in TOKEN.findAll(text)) {
            val a = m.range.first
            val z = m.range.last + 1
            val word = m.value
            val isNumber = word.any { it.isDigit() }
            // "1.71", "14ct", "50%" and "2026-12-22" aren't codes; "DMC310" and "310." are.
            val left = text.getOrNull(a - 1)
            val leftOk = left == null || !(left.isLetterOrDigit() || left == '_') ||
                text.substring(0, a).endsWith("DMC", ignoreCase = true)
            val right = text.getOrNull(z)
            val attached = isNumber && (
                !leftOk || right?.let { it.isLetterOrDigit() || it in "%_\"" } == true ||
                    (left != null && left in ".-:" && text.getOrNull(a - 2)?.isDigit() == true) ||
                    (right != null && right in ".-:" && text.getOrNull(z + 1)?.isDigit() == true)
                )
            val inList = isNumber && (
                (left == ',' && text.getOrNull(a - 2)?.isDigit() == true) ||
                    (right == ',' && text.getOrNull(z + 1)?.isDigit() == true)
                )
            val glued = attached || inList
            gaps += text.substring(end, a)
            end = z
            tokens += Token(word, from[a].x, from[z - 1].let { it.x + it.width }, glued).also { t ->
                if (attached || !(isNumber || word.lowercase() in WORD_CODES)) return@also
                val color = StashQueries.findColor(colors, word)
                if (inList) t.listed = color else t.color = color
            }
        }
        return Line(row.first().y, row.maxOf { it.height }, tokens, gaps)
    }

    private companion object {
        val TOKEN = Regex("[Bb]5200|[Ee]\\d{3,4}|\\d+|\\p{L}+")
        const val SLACK = 3f
        const val ROW_REACH = 6f
        val WORD_CODES = setOf("blanc", "ecru", "white")
        val HEADINGS = setOf("dmc", "no", "number", "code", "floss", "thread")
        val LIST_WORDS = setOf(
            "no", "nr", "number", "numbers", "code", "codes", "color", "colors", "colour", "colours",
            "floss", "thread", "threads", "cotton", "stranded", "embroidery", "used",
        )
        val UNIT_WORDS = setOf("strand", "strands", "skein", "skeins", "count", "ct", "x", "stitches", "colors", "colours")
        /** Shades appear in hundreds of names, so sharing one proves nothing. */
        val SHADES = setOf(
            "light", "lt", "dark", "dk", "drk", "medium", "med", "md", "very", "vy", "ultra", "ult", "pale",
            "bright", "deep", "the", "and", "off", "count", "white",
        )

        fun words(text: String): Set<String> =
            Regex("\\p{L}{3,}").findAll(text.lowercase().replace("grey", "gray")).map { it.value }.filter { it !in SHADES }.toSet()
    }
}
