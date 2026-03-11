package com.effective.robot.data

import java.io.File

class KnownHostsRepository(private val file: File) {
    data class Entry(val hostPattern: String, val keyType: String, val key: String)

    fun loadAll(): List<Entry> {
        if (!file.exists()) return emptyList()
        return file.readLines()
            .map { it.trim() }
            .filter { it.isNotBlank() && !it.startsWith("#") }
            .mapNotNull { line ->
                val parts = line.split(Regex("\\s+"), limit = 3)
                if (parts.size < 3) return@mapNotNull null
                Entry(parts[0], parts[1], parts[2])
            }
    }

    fun upsert(entry: Entry): List<Entry> {
        val items = loadAll().toMutableList()
        val idx = items.indexOfFirst { it.hostPattern == entry.hostPattern }
        if (idx >= 0) {
            items[idx] = entry
        } else {
            items.add(entry)
        }
        writeAll(items)
        return items
    }

    fun delete(hostPattern: String): List<Entry> {
        val items = loadAll().filterNot { it.hostPattern == hostPattern }
        writeAll(items)
        return items
    }

    private fun writeAll(entries: List<Entry>) {
        val parent = file.parentFile
        if (parent != null && !parent.exists()) {
            parent.mkdirs()
        }
        val lines = entries.map { "${it.hostPattern} ${it.keyType} ${it.key}" }
        file.writeText(lines.joinToString("\n"))
    }
}
