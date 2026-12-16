package io.github.saddexrnx.radardz.core

import java.text.Normalizer
import java.util.Locale

data class Wilaya(val code: Int, val nameFr: String, val nameAr: String, val at: LatLng)

data class Commune(val nameFr: String, val nameAr: String, val wilaya: Wilaya, val at: LatLng)

data class Nearest(val commune: Commune, val km: Double)

class Places(val wilayas: List<Wilaya>, val communes: List<Commune>) {

    fun nearest(p: LatLng): Nearest? =
        communes.minByOrNull { distanceKm(p, it.at) }?.let { Nearest(it, distanceKm(p, it.at)) }

    fun searchWilayas(query: String): List<Wilaya> {
        val q = fold(query)
        if (q.isEmpty()) return wilayas
        return wilayas
            .filter { it.code.toString() == q || fold(it.nameFr).contains(q) || fold(it.nameAr).contains(q) }
            .sortedBy { if (fold(it.nameFr).startsWith(q) || fold(it.nameAr).startsWith(q)) 0 else 1 }
    }

    fun searchCommunes(query: String, limit: Int = 30): List<Commune> {
        val q = fold(query)
        if (q.length < 2) return emptyList()
        return communes
            .filter { fold(it.nameFr).contains(q) || fold(it.nameAr).contains(q) }
            .sortedBy { if (fold(it.nameFr).startsWith(q) || fold(it.nameAr).startsWith(q)) 0 else 1 }
            .take(limit)
    }

    companion object {
        private val MARKS = Regex("\\p{M}+")
        private val OTHER = Regex("[^\\p{L}\\p{N}]+")

        /** Makes "Béjaïa" match "bejaia" and "أقبو" match "اقبو". */
        fun fold(text: String): String =
            Normalizer.normalize(text.trim().lowercase(Locale.ROOT), Normalizer.Form.NFD)
                .replace(MARKS, "")
                .replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا')
                .replace('ة', 'ه').replace('ى', 'ي')
                .replace(OTHER, "")

        fun parse(wilayas: String, communes: String): Places {
            val list = rows(wilayas).map { (code, fr, ar, lat, lng) ->
                Wilaya(code.toInt(), fr, ar, LatLng(lat.toDouble(), lng.toDouble()))
            }
            val byCode = list.associateBy { it.code }
            return Places(
                list,
                rows(communes).mapNotNull { (fr, ar, code, lat, lng) ->
                    byCode[code.toInt()]?.let { Commune(fr, ar, it, LatLng(lat.toDouble(), lng.toDouble())) }
                },
            )
        }

        private fun rows(text: String): List<List<String>> =
            text.lineSequence().filter { it.isNotBlank() }.map { it.split('\t') }.toList()
    }
}
