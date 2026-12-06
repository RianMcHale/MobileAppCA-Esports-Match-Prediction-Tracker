package org.setu.esportstracker.predictions

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.IntentCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.appbar.MaterialToolbar
import org.setu.esportstracker.R
import org.setu.esportstracker.main.AppData
import org.setu.esportstracker.matches.EsportsMatch
import org.setu.esportstracker.matches.Venue
import timber.log.Timber
import java.text.DateFormat
import java.util.Date

// lets the user pick a winner for an upcoming match.
class PredictionActivity : AppCompatActivity() {

    // the coordinates picked on the map. null until a pin is chosen.
    private var selectedLatitude: Double? = null
    private var selectedLongitude: Double? = null

    // the photo picked for this prediction (lab 07).
    private lateinit var imagePreview: ImageView
    private var selectedImageUri: Uri? = null

    // keeps the names used when another activity sends match data here.
    companion object {
        const val EXTRA_MATCH_ID = "org.setu.esportstracker.extra.MATCH_ID"
        const val EXTRA_MATCH = "org.setu.esportstracker.extra.MATCH"
    }

    // creates the form and reads the selected match.
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_prediction)

        // stops system bars from covering the form.
        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById(R.id.predictionRoot)
        ) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        // sets the form title and back arrow.
        val toolbar = findViewById<MaterialToolbar>(R.id.predictionToolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.apply {
            title = getString(R.string.prediction_title)
            setDisplayHomeAsUpEnabled(true)
            setHomeActionContentDescription(R.string.back_to_matches)
        }

        // reads the id sent by the match list.
        val matchId = intent.getLongExtra(EXTRA_MATCH_ID, -1L)

        // reads the match object and checks it agrees with the id.
        val match = IntentCompat.getSerializableExtra(
            intent,
            EXTRA_MATCH,
            EsportsMatch::class.java
        )?.takeIf { it.id == matchId }

        // closes the form if the sent match is missing or mismatched.
        if (match == null) {
            Toast.makeText(this, R.string.match_not_found, Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        // shows the teams and competition before the user picks.
        findViewById<TextView>(R.id.predictionMatchTitle).text =
            getString(R.string.match_teams, match.teamOneName, match.teamTwoName)

        findViewById<TextView>(R.id.predictionCompetition).text =
            getString(R.string.match_game_competition, match.game, match.competition)

        // shows the venue the same way as the match cards.
        findViewById<TextView>(R.id.predictionVenue).text = if (match.online) {
            getString(R.string.venue_online, Venue.name(match))
        } else {
            getString(R.string.venue_lan, Venue.name(match))
        }

        // shows the start time in the phone's own time zone.
        val localTime = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
            .format(Date(match.startTimeUtcMillis))
        findViewById<TextView>(R.id.predictionTime).text =
            getString(R.string.match_scheduled, localTime)

        // finds the inputs, error message, save button, and saved status.
        val teamOneRadio = findViewById<RadioButton>(R.id.teamOneRadio)
        val teamTwoRadio = findViewById<RadioButton>(R.id.teamTwoRadio)
        val teamChoices = findViewById<RadioGroup>(R.id.teamChoiceGroup)
        val selectionError = findViewById<TextView>(R.id.selectionError)
        val status = findViewById<TextView>(R.id.predictionStatus)
        val saveButton = findViewById<Button>(R.id.savePredictionButton)
        val noteInput = findViewById<EditText>(R.id.predictionNote)
        val watchLocationText = findViewById<TextView>(R.id.watchLocationText)

        // waits for the map picker to send back the chosen coordinates (lab 08).
        val mapPicker =
            registerForActivityResult(
                ActivityResultContracts.StartActivityForResult()
            ) { result ->
                if (result.resultCode == RESULT_OK) {
                    val data = result.data ?: return@registerForActivityResult
                    selectedLatitude = data.getDoubleExtra("latitude", 0.0)
                    selectedLongitude = data.getDoubleExtra("longitude", 0.0)

                    watchLocationText.text = getString(
                        R.string.watch_location,
                        selectedLatitude,
                        selectedLongitude
                    )
                }
            }

        // opens the map picker screen, at the saved location if there is one (lab 08).
        findViewById<Button>(R.id.pickLocationButton).setOnClickListener {
            val intent = Intent(this, MapPickerActivity::class.java)
            val lat = selectedLatitude
            val lng = selectedLongitude
            if (lat != null && lng != null) {
                intent.putExtra("latitude", lat)
                intent.putExtra("longitude", lng)
            }
            mapPicker.launch(intent)
        }

        // opens the phone's file picker and shows the chosen photo (lab 07).
        imagePreview = findViewById(R.id.predictionImage)
        val imagePicker =
            registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
                if (uri != null) {
                    // keeps access to the photo after the app restarts, when supported.
                    try {
                        contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    } catch (_: SecurityException) {
                        // some providers may not grant persistable access.
                    }

                    selectedImageUri = uri
                    imagePreview.setImageURI(uri)
                }
            }
        findViewById<Button>(R.id.imagePickButton).setOnClickListener {
            imagePicker.launch(arrayOf("image/*"))
        }

        // names each radio button after its team.
        teamOneRadio.text = match.teamOneName
        teamTwoRadio.text = match.teamTwoName

        // a pick can only be changed before the match starts.
        val canEdit = match.winnerTeamId == null &&
                match.startTimeUtcMillis > System.currentTimeMillis()

        // shows an existing pick, and locks it once the match has started.
        fun showSavedPrediction(prediction: Prediction) {
            val choseTeamOne = prediction.predictedTeamId == match.teamOneId
            val teamName = if (choseTeamOne) match.teamOneName else match.teamTwoName

            // checks the radio button that matches the saved team id.
            teamChoices.check(
                if (choseTeamOne) R.id.teamOneRadio else R.id.teamTwoRadio
            )

            // puts the saved note back in the box.
            noteInput.setText(prediction.note ?: "")

            // puts the saved photo back in the preview (lab 07).
            selectedImageUri = prediction.imageUri?.let { Uri.parse(it) }
            if (selectedImageUri != null) {
                imagePreview.setImageURI(selectedImageUri)
            } else {
                imagePreview.setImageResource(android.R.drawable.ic_menu_gallery)
            }

            // puts the saved watched location back on the form.
            val lat = prediction.watchedLatitude
            val lng = prediction.watchedLongitude
            if (lat != null && lng != null) {
                selectedLatitude = lat
                selectedLongitude = lng
                watchLocationText.text = getString(R.string.watch_location, lat, lng)
            }

            if (canEdit) {
                // the same form is reused to edit the pick.
                saveButton.setText(R.string.update_prediction)
            } else {
                // locks the choices and save button once the match has started.
                teamOneRadio.isEnabled = false
                teamTwoRadio.isEnabled = false
                noteInput.isEnabled = false
                saveButton.isEnabled = false
            }

            // tells the user which team was saved.
            status.text = getString(R.string.prediction_saved_for, teamName)
            status.visibility = View.VISIBLE
        }

        // clears the missing-choice error when the user selects a team.
        teamChoices.setOnCheckedChangeListener { _, _ ->
            selectionError.visibility = View.GONE
        }

        // restores a pick if the user already predicted this match.
        AppData.predictions.findOne(match.id)?.let {
            showSavedPrediction(it)
        }

        // checks the selected radio button when save is pressed.
        saveButton.setOnClickListener {
            val chosenTeamId = when (teamChoices.checkedRadioButtonId) {
                R.id.teamOneRadio -> match.teamOneId
                R.id.teamTwoRadio -> match.teamTwoId
                else -> null
            }

            // refuses an empty choice.
            if (chosenTeamId == null) {
                selectionError.visibility = View.VISIBLE
                return@setOnClickListener
            }

            // stores the chosen team, current time, and match details together.
            val prediction = Prediction(
                matchId = match.id,
                predictedTeamId = chosenTeamId,
                createdAtUtcMillis = System.currentTimeMillis(),
                match = match,
                note = noteInput.text.toString().trim(),
                watchedLatitude = selectedLatitude,
                watchedLongitude = selectedLongitude,
                imageUri = selectedImageUri?.toString()
            )

            // validation: shows the message in a toast and stops if a check fails.
            try {
                prediction.validate()
            } catch (e: IllegalArgumentException) {
                Toast.makeText(
                    this,
                    e.message ?: getString(R.string.check_values),
                    Toast.LENGTH_LONG
                ).show()
                return@setOnClickListener
            }

            // updates the pick if one exists already, otherwise saves a new one.
            val existing = AppData.predictions.findOne(match.id)
            Timber.d("Saving pick %d for match %d", chosenTeamId, match.id)
            val saved = if (existing != null) {
                AppData.predictions.update(prediction)
            } else {
                AppData.predictions.save(prediction)
            }

            // shows the saved pick, or the existing pick if it was rejected.
            if (saved) {
                showSavedPrediction(prediction)
            } else {
                AppData.predictions.findOne(match.id)?.let {
                    showSavedPrediction(it)
                }
            }
        }
    }

    // closes the form when the toolbar back arrow is pressed.
    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}