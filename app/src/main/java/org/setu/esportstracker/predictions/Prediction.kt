package org.setu.esportstracker.predictions

import org.setu.esportstracker.matches.EsportsMatch

// keeps the user's choice and the match details needed by history.
data class Prediction(
    val matchId: Long, // identifies the predicted match.
    val predictedTeamId: Long, // identifies the team the user picked.
    val createdAtUtcMillis: Long, // records when the pick was saved.
    val match: EsportsMatch, // keeps the teams available after the list changes.
    val note: String? = null // the user's reason for the pick. older saves have no note.
) {
    // checks the prediction before it is saved. require() throws an error with the message if a check fails.
    fun validate() {
        require(!note.isNullOrBlank()) {
            "Please add a note about your pick."
        }

        require(predictedTeamId == match.teamOneId || predictedTeamId == match.teamTwoId) {
            "The pick must be one of the two teams."
        }
    }
}