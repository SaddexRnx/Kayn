package io.github.saddexrnx.radardz.core

/** Places people look for in a hurry. The names are the ones in assets/useful.tsv. */
enum class UsefulKind { HOSPITAL, PHARMACY, CLINIC, RESCUE, POLICE, GENDARMERIE, FUEL, BLOOD }

/** From OpenStreetMap, so it can be out of date. Empty text means not known. */
data class Useful(
    val kind: UsefulKind, val at: LatLng, val nameFr: String, val nameAr: String, val phone: String,
    /** Open day and night, or a hospital with emergencies, says the map. */
    val always: Boolean,
)

class UsefulPlaces(all: List<Useful>) {
    private val byKind = all.groupBy { it.kind }
    fun of(kind: UsefulKind): List<Useful> = byKind[kind].orEmpty()

    /** The closest ones first, with their distance in km. */
    fun nearest(kind: UsefulKind, from: LatLng, count: Int): List<Pair<Useful, Double>> =
        of(kind).map { it to distanceKm(from, it.at) }.sortedBy { it.second }.take(count)

    companion object {
        fun parse(text: String): UsefulPlaces = UsefulPlaces(
            text.lineSequence().mapNotNull { line ->
                val p = line.split('\t')
                val kind = UsefulKind.entries.find { it.name == p[0] } ?: return@mapNotNull null
                Useful(kind, LatLng(p[1].toDouble(), p[2].toDouble()), p[3], p[4], p[5], p[6] == "1")
            }.toList(),
        )
    }
}
