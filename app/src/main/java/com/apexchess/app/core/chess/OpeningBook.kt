package com.apexchess.app.core.chess

import android.content.Context

data class OpeningEntry(
    val eco: String,
    val name: String,
    val uciSequence: List<String>
)

/**
 * In-memory ECO opening book supporting O(1) longest-prefix matching on UCI move history
 * and position-based book move detection for Game Review and Bot opening repertoires.
 */
class OpeningBook(entries: List<OpeningEntry>) {

    private class TrieNode {
        val children = HashMap<String, TrieNode>()
        var entry: OpeningEntry? = null
    }

    private val root = TrieNode()

    init {
        for (entry in entries) {
            var node = root
            for (uci in entry.uciSequence) {
                node = node.children.getOrPut(uci) { TrieNode() }
            }
            node.entry = entry
        }
    }

    /** Returns the deepest matching named opening along [uciHistory]. */
    fun identifyOpening(uciHistory: List<String>): OpeningEntry? {
        var node = root
        var lastMatch: OpeningEntry? = null
        for (uci in uciHistory) {
            node = node.children[uci] ?: break
            if (node.entry != null) lastMatch = node.entry
        }
        return lastMatch
    }

    /** Returns true if the exact move sequence [uciHistory] is still inside book theory. */
    fun isInBook(uciHistory: List<String>): Boolean {
        if (uciHistory.isEmpty()) return true
        var node = root
        for (uci in uciHistory) {
            node = node.children[uci] ?: return false
        }
        return true
    }

    /** Returns all known book continuation moves after [uciHistory]. */
    fun bookContinuations(uciHistory: List<String>): List<String> {
        var node = root
        for (uci in uciHistory) {
            node = node.children[uci] ?: return emptyList()
        }
        return node.children.keys.toList()
    }

    companion object {
        fun fromTsvLines(lines: Sequence<String>): OpeningBook {
            val entries = mutableListOf<OpeningEntry>()
            for (line in lines) {
                val trimmed = line.trim()
                if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("eco\t")) continue
                val parts = trimmed.split('\t')
                if (parts.size < 3) continue
                val uci = parts[2].trim().split(' ').filter { it.isNotBlank() }
                if (uci.isNotEmpty()) {
                    entries.add(OpeningEntry(eco = parts[0].trim(), name = parts[1].trim(), uciSequence = uci))
                }
            }
            return OpeningBook(entries)
        }

        fun loadFromAssets(context: Context): OpeningBook =
            context.assets.open("openings/eco.tsv").bufferedReader().useLines { fromTsvLines(it) }
    }
}
