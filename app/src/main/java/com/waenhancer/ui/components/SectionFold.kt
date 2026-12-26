package com.waenhancer.ui.components

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateMap

/**
 * Which settings sections the user folded.
 *
 * The bottom-nav pager drops a tab's composition when you leave it, so a
 * `remember` map comes back expanded. This keeps the fold in two places:
 * the pager's saved state (tab switches) and a private prefs file (process death).
 */
object SectionFold {
    private const val FILE = "tsun_section_fold"
    private const val KEY = "folded"

    fun isOpen(context: Context, screen: String, section: String): Boolean =
        token(screen, section) !in read(context)

    fun setOpen(context: Context, screen: String, section: String, open: Boolean) {
        val prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        val next = read(context).toMutableSet()
        val token = token(screen, section)
        if (open) next.remove(token) else next.add(token)
        prefs.edit().putString(KEY, next.joinToString("\n")).commit()
    }

    private fun read(context: Context): Set<String> {
        val raw = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .getString(KEY, "")
            .orEmpty()
        return raw.lineSequence().filter { it.isNotEmpty() }.toSet()
    }

    private fun token(screen: String, section: String) = "$screen\u001f$section"
}

private val expansionSaver = Saver<SnapshotStateMap<String, Boolean>, String>(
    save = { map ->
        map.entries.joinToString("\n") { "${it.key}\u001f${it.value}" }
    },
    restore = { raw ->
        mutableStateMapOf<String, Boolean>().apply {
            raw.lineSequence().forEach { line ->
                val split = line.lastIndexOf('\u001f')
                if (split > 0) put(line.substring(0, split), line.substring(split + 1) == "true")
            }
        }
    }
)

/** Live fold map that survives leaving the tab. Missing keys fall back to [SectionFold]. */
@Composable
fun rememberSectionExpansion(): SnapshotStateMap<String, Boolean> =
    rememberSaveable(saver = expansionSaver) { SnapshotStateMap() }
