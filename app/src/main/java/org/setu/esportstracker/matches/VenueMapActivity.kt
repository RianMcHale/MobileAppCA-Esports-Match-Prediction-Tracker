package org.setu.esportstracker.matches

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.appbar.MaterialToolbar
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.Marker
import org.setu.esportstracker.BuildConfig
import org.setu.esportstracker.R
import timber.log.Timber

// shows a world map with a pin for every place that has upcoming matches (lab 10 map list).
class VenueMapActivity : AppCompatActivity() {
    private lateinit var mapView: MapView
    private lateinit var venueTitle: TextView
    private lateinit var venueDetails: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // osmdroid needs a user agent before the map is created.
        Configuration.getInstance().userAgentValue = packageName
        setContentView(R.layout.activity_venue_map)

        // title and back arrow.
        val toolbar = findViewById<MaterialToolbar>(R.id.venueMapToolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.apply {
            title = getString(R.string.venue_map_title)
            setDisplayHomeAsUpEnabled(true)
        }

        // finds the map and the info panel views.
        mapView = findViewById(R.id.venueMap)
        venueTitle = findViewById(R.id.venueTitleText)
        venueDetails = findViewById(R.id.venueDetailsText)

        // sets up openstreetmap, zoomed out to show the whole world.
        mapView.setTileSource(TileSourceFactory.MAPNIK)
        mapView.setMultiTouchControls(true)
        mapView.overlays.add(CopyrightOverlay(this))
        mapView.controller.setZoom(2.0)
        mapView.controller.setCenter(GeoPoint(30.0, 0.0))

        loadMatches()
    }

    // downloads upcoming matches on a background thread, then adds the pins.
    private fun loadMatches() {
        if (BuildConfig.PANDASCORE_TOKEN.isBlank()) {
            venueDetails.setText(R.string.pandascore_token_missing)
            return
        }

        venueDetails.setText(R.string.loading_matches)

        Thread {
            try {
                val matches = PandaScoreMatchStore.refresh(MatchCategory.UPCOMING)

                runOnUiThread {
                    if (isFinishing || isDestroyed) return@runOnUiThread
                    showMarkers(matches)
                }
            } catch (error: Exception) {
                Timber.e(error, "Could not load matches for the venue map")

                runOnUiThread {
                    if (isFinishing || isDestroyed) return@runOnUiThread
                    venueDetails.setText(R.string.matches_load_failed)
                }
            }
        }.start()
    }

    // groups the matches by venue and adds one marker for each venue.
    private fun showMarkers(matches: List<EsportsMatch>) {
        // for example "Europe" -> every upcoming match being played online in europe.
        val venues = matches.groupBy { Venue.name(it) }

        for ((name, venueMatches) in venues) {
            // the coordinates come from the lookup in Venue.kt.
            val point = Venue.point(venueMatches.first()) ?: continue

            val marker = Marker(mapView)
            marker.position = point
            marker.title = name
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)

            // tapping a pin fills the info panel under the map.
            marker.setOnMarkerClickListener { _, _ ->
                displayVenue(name, venueMatches)
                true
            }

            mapView.overlays.add(marker)
        }

        venueTitle.setText(R.string.venue_map_hint)
        venueDetails.text = getString(R.string.venue_count, venues.size, matches.size)
        mapView.invalidate()
    }

    // shows the selected venue's name and how many matches are there.
    private fun displayVenue(name: String, venueMatches: List<EsportsMatch>) {
        venueTitle.text = name
        venueDetails.text = getString(R.string.venue_match_count, venueMatches.size)
    }

    override fun onResume() {
        super.onResume()
        mapView.onResume()
    }

    override fun onPause() {
        super.onPause()
        mapView.onPause()
    }

    override fun onDestroy() {
        mapView.onDetach()
        super.onDestroy()
    }

    // closes the map when the toolbar back arrow is pressed.
    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
