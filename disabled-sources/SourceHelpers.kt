// Helpers partilhados (funções puras, sem Android) — usados tanto pelas
// fontes HttpSource como pelas ParsedHttpSource.
package eu.kanade.tachiyomi.extension.pt.multifontes

import java.text.SimpleDateFormat
import java.util.Locale

object SourceHelpers {
    fun parseDate(text: String, vararg patterns: String): Long {
        val clean = text.trim()
        for (p in patterns) {
            try {
                return SimpleDateFormat(p, Locale.ENGLISH).parse(clean)?.time ?: 0L
            } catch (_: Exception) { /* tenta o próximo formato */ }
        }
        return 0L
    }

    /** Extrai o número do capítulo de "Capitulo 3862" / "Ch. 42.5". */
    fun chapterNumberFrom(text: String): Float {
        val m = Regex("""(?i)(?:cap[ií]tulo|chapter|ch\.?)\s*([0-9]+(?:[.,][0-9]+)?)""").find(text)
        return m?.groupValues?.get(1)?.replace(',', '.')?.toFloatOrNull() ?: 0f
    }
}
