package io.github.saddexrnx.radardz.data

import android.content.Context
import io.github.saddexrnx.radardz.core.Detection
import io.github.saddexrnx.radardz.core.Fires
import io.github.saddexrnx.radardz.core.HeatSite
import io.github.saddexrnx.radardz.core.Outline
import io.github.saddexrnx.radardz.core.PlacedQuake
import io.github.saddexrnx.radardz.core.PlacedSpot
import io.github.saddexrnx.radardz.core.Places
import io.github.saddexrnx.radardz.core.Quake

/** The files inside the app: border, places and the sites that glow every day. */
class Ground(val border: Outline, val places: Places, private val sites: List<HeatSite>) {
    fun place(detections: List<Detection>): List<PlacedSpot> =
        Fires.group(detections, sites).map { PlacedSpot(it, places.nearest(it.at)) }

    /** Keeps earthquakes in Algeria and those close enough to be felt there, for example at sea. */
    fun placeQuakes(quakes: List<Quake>): List<PlacedQuake> =
        quakes.map { PlacedQuake(it, places.nearest(it.at)) }
            .filter { border.contains(it.quake.at) || (it.near != null && it.near.km <= 80) }

    companion object {
        fun load(context: Context): Ground {
            fun text(name: String) = context.assets.open(name).bufferedReader().use { it.readText() }
            return Ground(
                Outline.parse(text("border.tsv")),
                Places.parse(text("wilayas.tsv"), text("communes.tsv")),
                Fires.parseSites(text("heat_sites.tsv")),
            )
        }
    }
}
