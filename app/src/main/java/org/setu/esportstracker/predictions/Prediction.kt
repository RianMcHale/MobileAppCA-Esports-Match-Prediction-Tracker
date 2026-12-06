package org.setu.esportstracker.predictions

import org.setu.esportstracker.matches.EsportsMatch

// keeps the user's choice and the match details needed by history.
data class Prediction(
    val matchId: Long, // identifies the predicted match.
    val predictedTeamId: Long, // identifies the team the user picked.
    val createdAtUtcMillis: Long, // records when the pick was saved.
    val match: EsportsMatch, // keeps the teams available after the list changes.
    val note: String? = null, // the user's reason for the pick. older saves have no note.
    val watchedLatitude: Double? = null, // where the user watched the match, from the map picker.
    val watchedLongitude: Double? = null,
    val imageUri: String? = null // a photo from the match, saved as a uri string (lab 07).
) {
    // checks the prediction before it is saved. require() throws an error with the message if a check fails.
    fun validate() {
        require(!note.isNullOrBlank()) {
            "Please add a note about your pick."
        }

        require(predictedTeamId == match.teamOneId || predictedTeamId == match.teamTwoId) {
            "The pick must be one of the two teams."
        }

        // the watched location is optional, but if it is set it must be a real place (lab 07).
        watchedLatitude?.let {
            require(it.isFinite() && it in -90.0..90.0) {
                "Latitude must be between -90 and 90."
            }
        }
        watchedLongitude?.let {
            require(it.isFinite() && it in -180.0..180.0) {
                "Longitude must be between -180 and 180."
            }
        }
    }
}