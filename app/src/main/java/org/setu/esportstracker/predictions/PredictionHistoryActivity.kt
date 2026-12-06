package org.setu.esportstracker.predictions

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.tabs.TabLayout
import org.setu.esportstracker.BuildConfig
import org.setu.esportstracker.R
import org.setu.esportstracker.main.AppData
import org.setu.esportstracker.matches.PandaScoreResultService
import timber.log.Timber

// shows saved picks, official winners, and prediction accuracy.
class PredictionHistoryActivity : AppCompatActivity() {

    // the adapter fills the recyclerview with prediction cards.
    private lateinit var adapter: PredictionAdapter

    // the selected filter tab: 0 all, 1 correct, 2 incorrect, 3 pending.
    private var filterPosition = 0

    // creates the history screen and toolbar.
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_prediction_history)

        // keeps the content clear of the system bars.
        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById(R.id.historyRoot)
        ) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        // adds the title and back arrow.
        val toolbar = findViewById<MaterialToolbar>(R.id.historyToolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.apply {
            title = getString(R.string.history_title)
            setDisplayHomeAsUpEnabled(true)
            setHomeActionContentDescription(R.string.navigate_home)
        }

        // sets up the list with an empty adapter until onResume loads the data.
        val recyclerView = findViewById<RecyclerView>(R.id.historyRecyclerView)
        adapter = PredictionAdapter(
            predictions = emptyList(),
            listener = object : PredictionListener {

                // a tap opens the prediction form so the pick can be changed.
                override fun onPredictionClick(prediction: Prediction) {
                    editPrediction(prediction)
                }

                // a long press asks before deleting.
                override fun onPredictionLongClick(prediction: Prediction): Boolean {
                    confirmDelete(prediction)
                    return true
                }
            }
        )
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        // redraws the list when a filter tab is picked.
        val tabs = findViewById<TabLayout>(R.id.historyTabs)
        tabs.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                filterPosition = tab.position
                showHistory()
            }

            override fun onTabUnselected(tab: TabLayout.Tab) {
            }

            override fun onTabReselected(tab: TabLayout.Tab) {
            }
        })
    }

    // keeps only the predictions that match the selected tab.
    private fun filterPredictions(predictions: List<Prediction>): List<Prediction> {
        return when (filterPosition) {
            // correct: a winner is known and it is the team that was picked.
            1 -> predictions.filter {
                it.match.winnerTeamId != null && it.match.winnerTeamId == it.predictedTeamId
            }
            // incorrect: a winner is known but it is the other team.
            2 -> predictions.filter {
                it.match.winnerTeamId != null && it.match.winnerTeamId != it.predictedTeamId
            }
            // pending: no winner yet.
            3 -> predictions.filter { it.match.winnerTeamId == null }
            else -> predictions
        }
    }

    // redraws history and checks for new results when this screen opens.
    override fun onResume() {
        super.onResume()
        showHistory()
        refreshOfficialResults()
    }

    // fills the screen using the predictions loaded from the json file.
    private fun showHistory() {
        // newest picks appear first.
        val predictions = AppData.predictions.findAll()
            .sortedByDescending { it.createdAtUtcMillis }

        // pending matches are left out of the accuracy total.
        val summary = PredictionAccuracy.calculate(predictions)
        val summaryText = findViewById<TextView>(R.id.historySummary)
        val emptyMessage = findViewById<TextView>(R.id.historyEmptyMessage)

        // avoids showing a percentage when no match has a winner.
        summaryText.text = if (summary.evaluated == 0) {
            getString(R.string.no_completed_predictions)
        } else {
            getString(
                R.string.history_accuracy,
                summary.correct,
                summary.evaluated,
                summary.percentage
            )
        }

        // the accuracy above uses every prediction, the list below only the filtered ones.
        val shown = filterPredictions(predictions)

        // picks the right empty message for no predictions at all or an empty filter.
        if (predictions.isEmpty()) {
            emptyMessage.setText(R.string.no_predictions)
        } else {
            emptyMessage.setText(R.string.no_filtered_predictions)
        }
        emptyMessage.visibility = if (shown.isEmpty()) View.VISIBLE else View.GONE

        // gives the adapter the latest list so the cards are redrawn.
        adapter.updatePredictions(shown)
    }

    // opens the form for an upcoming match, the same way the match list does.
    private fun editPrediction(prediction: Prediction) {
        val match = prediction.match
        Timber.d("Editing prediction for match %d", match.id)

        // a started or finished match cannot be changed.
        if (match.winnerTeamId != null ||
            match.startTimeUtcMillis <= System.currentTimeMillis()
        ) {
            Toast.makeText(this, R.string.prediction_locked, Toast.LENGTH_SHORT).show()
            return
        }

        val intent = Intent(this, PredictionActivity::class.java)
        intent.putExtra(PredictionActivity.EXTRA_MATCH_ID, match.id)
        intent.putExtra(PredictionActivity.EXTRA_MATCH, match)
        startActivity(intent)
    }

    // shows a dialog so a prediction is not deleted by accident.
    private fun confirmDelete(prediction: Prediction) {
        val match = prediction.match

        AlertDialog.Builder(this)
            .setTitle(R.string.delete_prediction_title)
            .setMessage(
                getString(
                    R.string.delete_prediction_message,
                    match.teamOneName,
                    match.teamTwoName
                )
            )
            .setPositiveButton(R.string.delete) { _, _ ->
                Timber.d("Deleting prediction for match %d", prediction.matchId)

                // removes it from the json file, then redraws the list.
                AppData.predictions.delete(prediction.matchId)
                showHistory()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    // prevents a second result check starting before the first one finishes.
    private var checkingResults = false

    // asks pandascore whether saved matches now have official winners.
    private fun refreshOfficialResults() {
        if (checkingResults) return

        val predictions = AppData.predictions.findAll()
        if (predictions.isEmpty()) return

        val syncStatus = findViewById<TextView>(R.id.historySyncStatus)
        syncStatus.visibility = View.VISIBLE

        // tells the user why syncing cannot start without a token.
        if (BuildConfig.PANDASCORE_TOKEN.isBlank()) {
            syncStatus.setText(R.string.pandascore_token_missing)
            return
        }

        checkingResults = true
        syncStatus.setText(R.string.checking_results)

        // network calls cannot run on the screen's main thread.
        Thread {
            try {
                // sends saved match ids and recieves finished winners by id.
                val winners = PandaScoreResultService.fetchFinishedWinners(
                    predictions.map { it.matchId }
                )

                // updates the store and screen on android's main thread.
                runOnUiThread {
                    if (isFinishing || isDestroyed) return@runOnUiThread

                    // the store checks that each winner belongs to that match.
                    for ((matchId, winnerTeamId) in winners) {
                        AppData.predictions.applyOfficialResult(
                            matchId,
                            winnerTeamId
                        )
                    }

                    checkingResults = false
                    syncStatus.setText(R.string.results_checked)
                    showHistory()
                }
            } catch (error: Exception) {
                // keeps api failure details in logcat.
                Timber.e(error, "Could not check official results")

                runOnUiThread {
                    if (isFinishing || isDestroyed) return@runOnUiThread

                    // leaves existing picks visible if the check fails.
                    checkingResults = false
                    syncStatus.setText(R.string.results_check_failed)
                }
            }
        }.start()
    }

    // closes history when the toolbar back arrow is pressed.
    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}