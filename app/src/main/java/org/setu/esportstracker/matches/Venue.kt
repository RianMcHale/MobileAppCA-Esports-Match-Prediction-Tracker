package org.setu.esportstracker.matches

import org.osmdroid.util.GeoPoint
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

    // map coordinates (latitude, longitude) for each region pin.
    private val regionPoints = mapOf(
        "Europe" to GeoPoint(50.0, 10.0),
        "North America" to GeoPoint(40.0, -100.0),
        "South America" to GeoPoint(-15.0, -55.0),
        "Asia" to GeoPoint(35.0, 105.0),
        "Oceania" to GeoPoint(-25.0, 135.0),
        "Middle East" to GeoPoint(25.0, 45.0),
        "Africa" to GeoPoint(5.0, 20.0)
    )

    // map coordinates for countries that host cs2 lan events, roughly the middle of each country.
    private val countryPoints = mapOf(
        "AR" to GeoPoint(-34.6, -58.4),
        "AU" to GeoPoint(-33.9, 151.2),
        "BR" to GeoPoint(-23.5, -46.6),
        "CA" to GeoPoint(43.7, -79.4),
        "CN" to GeoPoint(31.2, 121.5),
        "CZ" to GeoPoint(50.1, 14.4),
        "DE" to GeoPoint(51.2, 10.4),
        "DK" to GeoPoint(55.7, 12.6),
        "ES" to GeoPoint(40.4, -3.7),
        "FI" to GeoPoint(60.2, 24.9),
        "FR" to GeoPoint(48.9, 2.4),
        "GB" to GeoPoint(51.5, -0.1),
        "HK" to GeoPoint(22.3, 114.2),
        "IE" to GeoPoint(53.3, -6.3),
        "IS" to GeoPoint(64.1, -21.9),
        "KZ" to GeoPoint(43.2, 76.9),
        "LV" to GeoPoint(56.9, 24.1),
        "MN" to GeoPoint(47.9, 106.9),
        "MT" to GeoPoint(35.9, 14.5),
        "NL" to GeoPoint(52.4, 4.9),
        "PL" to GeoPoint(52.2, 21.0),
        "PT" to GeoPoint(38.7, -9.1),
        "RO" to GeoPoint(44.4, 26.1),
        "RS" to GeoPoint(44.8, 20.5),
        "RU" to GeoPoint(55.8, 37.6),
        "SA" to GeoPoint(24.7, 46.7),
        "SE" to GeoPoint(59.3, 18.1),
        "SG" to GeoPoint(1.35, 103.8),
        "SK" to GeoPoint(48.1, 17.1),
        "UA" to GeoPoint(50.5, 30.5),
        "US" to GeoPoint(39.8, -98.6)
    )

    // finds where to put a match's pin. an unknown country falls back to its region.
    fun point(match: EsportsMatch): GeoPoint? {
        val country = match.country
        if (!match.online && country != null) {
            countryPoints[country]?.let { return it }
        }
        return regionPoints[regionNames[match.region]]
    }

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
