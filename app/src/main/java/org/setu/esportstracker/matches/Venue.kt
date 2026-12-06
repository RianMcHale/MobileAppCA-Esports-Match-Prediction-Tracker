package org.setu.esportstracker.matches

import java.util.Locale

// turns the venue codes pandascore gives into names people can read.
object Venue {

    // pandascore region codes. both european codes become one "Europe" pin.
    private val regionNames = mapOf(
        "WEU" to "Europe",
        "EEU" to "Europe",
        "NA" to "North America",
        "SA" to "South America",
        "ASIA" to "Asia",
        "OCE" to "Oceania",
        "ME" to "Middle East",
        "AF" to "Africa"
    )

    // a lan match with a country uses the country, everything else uses the region.
    fun name(match: EsportsMatch): String {
        val country = match.country
        return if (!match.online && country != null) {
            // locale turns a code like "SE" into "Sweden".
            Locale("", country).displayCountry
        } else {
            regionNames[match.region] ?: "Unknown"
        }
    }
}
