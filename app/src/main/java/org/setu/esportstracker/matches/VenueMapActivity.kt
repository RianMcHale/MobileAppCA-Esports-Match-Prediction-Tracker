package org.setu.esportstracker.matches

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.tabs.TabLayout
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.Marker
import org.setu.esportstracker.BuildConfig
import org.setu.esportstracker.R
import org.setu.esportstracker.predictions.PredictionActivity
import timber.log.Timber

// shows a world map with a pin for every place that has upcoming matches (lab 10 map list).
class VenueMapActivity : AppCompatActivity() {
    private lateinit var mapView: MapView
    private lateinit var venueTitle: TextView
    private lateinit var venueDetails: TextView
    private lateinit var matchesList: RecyclerView

    // every upcoming match, kept so the filter tabs can redraw the pins without downloading again.
    private var allMatches: List<EsportsMatch> = emptyList()

    // the selected filter tab: 0 all, 1 lan, 2 online.
    private var filterPosition = 0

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
        matchesList = findViewById(R.id.venueMatchesList)
        matchesList.layoutManager = LinearLayoutManager(this)

        // sets up openstreetmap, zoomed out to show the whole world.
        mapView.setTileSource(TileSourceFactory.MAPNIK)
        mapView.setMultiTouchControls(true)
        mapView.overlays.add(CopyrightOverlay(this))
        mapView.controller.setZoom(2.0)
        mapView.controller.setCenter(GeoPoint(30.0, 0.0))

        // redraws the pins when a filter tab is picked.
        val tabs = findViewById<TabLayout>(R.id.venueTabs)
        tabs.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                filterPosition = tab.position
                showMarkers()
            }

            override fun onTabUnselected(tab: TabLayout.Tab) {
            }

            override fun onTabReselected(tab: TabLayout.Tab) {
            }
        })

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
                    allMatches = matches
                    showMarkers()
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
    private fun showMarkers() {
        // keeps only lan or online matches when that tab is picked.
        val matches = when (filterPosition) {
            1 -> allMatches.filter { !it.online }
            2 -> allMatches.filter { it.online }
            else -> allMatches
        }

        // removes the old pins and clears the panel before adding the new ones.
        mapView.overlays.removeAll { it is Marker }
        matchesList.adapter = null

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

    // shows the selected venue's name, how many matches are there, and the matches themselves.
    private fun displayVenue(name: String, venueMatches: List<EsportsMatch>) {
        venueTitle.text = name
        venueDetails.text = getString(R.string.venue_match_count, venueMatches.size)
        Timber.d("Selected venue %s with %d matches", name, venueMatches.size)

        // reuses the match list adapter. tapping a match opens the prediction form.
        matchesList.adapter = MatchAdapter(venueMatches, MatchCategory.UPCOMING) { match ->
            val intent = Intent(this, PredictionActivity::class.java)
            intent.putExtra(PredictionActivity.EXTRA_MATCH_ID, match.id)
            intent.putExtra(PredictionActivity.EXTRA_MATCH, match)
            startActivity(intent)
        }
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
