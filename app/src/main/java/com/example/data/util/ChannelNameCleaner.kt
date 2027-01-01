package com.example.data.util

import com.example.data.model.VortixSettings

object ChannelNameCleaner {

    fun clean(rawTitle: String, settings: VortixSettings): String =
        clean(
            rawTitle = rawTitle,
            enabled = settings.channelNameEditorEnabled,
            prefixesCsv = settings.channelPrefixesToRemove,
            suffixesCsv = settings.channelSuffixesToRemove
        )

    fun clean(
        rawTitle: String,
        enabled: Boolean,
        prefixesCsv: String,
        suffixesCsv: String
    ): String {
        if (!enabled || rawTitle.isBlank()) return rawTitle
        if (prefixesCsv.isBlank() && suffixesCsv.isBlank()) return rawTitle

        val prefixes = prefixesCsv
            .split(',')
            .filter { it.isNotBlank() }
            .sortedByDescending { it.trim().length }

        val suffixes = suffixesCsv
            .split(',')
            .filter { it.isNotBlank() }
            .sortedByDescending { it.trim().length }

        if (prefixes.isEmpty() && suffixes.isEmpty()) return rawTitle

        var current = rawTitle.trim()
        var changed = true
        var guard = 0
        while (changed && guard < 16) {
            changed = false
            guard++

            for (raw in prefixes) {
                val candidates = buildPrefixCandidates(raw)
                var matched = false
                for (tok in candidates) {
                    if (current.startsWith(tok, ignoreCase = true)) {
                        current = current.substring(tok.length).trimStart()
                        changed = true
                        matched = true
                        break
                    }
                }
                if (matched) break
            }

            for (raw in suffixes) {
                val candidates = buildSuffixCandidates(raw)
                var matched = false
                for (tok in candidates) {
                    if (current.endsWith(tok, ignoreCase = true)) {
                        current = current.substring(0, current.length - tok.length).trimEnd()
                        changed = true
                        matched = true
                        break
                    }
                }
                if (matched) break
            }
        }

        return current.trim().ifBlank { rawTitle }
    }

    private fun buildPrefixCandidates(raw: String): List<String> {
        val list = ArrayList<String>(3)
        if (raw.isNotEmpty()) list.add(raw)
        val trimmedStart = raw.trimStart()
        if (trimmedStart.isNotEmpty() && trimmedStart != raw) list.add(trimmedStart)
        val trimmed = raw.trim()
        if (trimmed.isNotEmpty() && trimmed != raw && trimmed != trimmedStart) list.add(trimmed)
        return list
    }

    private fun buildSuffixCandidates(raw: String): List<String> {
        val list = ArrayList<String>(3)
        if (raw.isNotEmpty()) list.add(raw)
        val trimmedEnd = raw.trimEnd()
        if (trimmedEnd.isNotEmpty() && trimmedEnd != raw) list.add(trimmedEnd)
        val trimmed = raw.trim()
        if (trimmed.isNotEmpty() && trimmed != raw && trimmed != trimmedEnd) list.add(trimmed)
        return list
    }
}
