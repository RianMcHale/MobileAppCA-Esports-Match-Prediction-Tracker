package org.setu.esportstracker.predictions

import com.google.gson.GsonBuilder
import com.google.gson.reflect.TypeToken
import timber.log.Timber
import java.io.File

// keeps predictions in a json file so they are still there after the app closes.
class PredictionJSONStore(private val file: File) : PredictionStore {

    // the predictions currently loaded from the file.
    private val predictions = ArrayList<Prediction>()

    // pretty printing makes the saved file easy to read when testing.
    private val gson = GsonBuilder()
        .setPrettyPrinting()
        .create()

    // reads the saved file as soon as the store is created.
    init {
        load()
    }

    // returns all saved predictions as a list.
    override fun findAll(): List<Prediction> = predictions.toList()

    // returns the prediction for a match, if one exists.
    override fun findOne(matchId: Long): Prediction? =
        predictions.find { it.matchId == matchId }

    // saves a choice only when its match and team ids are valid.
    override fun save(prediction: Prediction): Boolean {
        // stops an invalid prediction being written to the file.
        prediction.validate()

        val match = prediction.match

        // the prediction must point to the match it carries.
        if (prediction.matchId != match.id) return false

        // the pick must be one of the two teams in that match.
        if (prediction.predictedTeamId != match.teamOneId &&
            prediction.predictedTeamId != match.teamTwoId
        ) return false

        // a second pick for the same match is not allowed.
        if (findOne(prediction.matchId) != null) return false

        predictions.add(prediction)
        save()
        Timber.d("Created prediction for match %d", prediction.matchId)
        return true
    }

    // places a valid official winner into the saved match copy.
    override fun applyOfficialResult(matchId: Long, winnerTeamId: Long): Boolean {
        // cannot update a prediction that was never saved.
        val index = predictions.indexOfFirst { it.matchId == matchId }
        if (index == -1) return false

        val prediction = predictions[index]
        val match = prediction.match

        // rejects an id that is not one of this match's teams.
        if (winnerTeamId != match.teamOneId &&
            winnerTeamId != match.teamTwoId
        ) return false

        // copies the prediction because its data class values cannot be changed directly.
        predictions[index] = prediction.copy(
            match = match.copy(winnerTeamId = winnerTeamId)
        )
        save()
        return true
    }

    // swaps the picked team on a saved prediction and saves the file.
    override fun update(prediction: Prediction): Boolean {
        // checks the new values before changing the saved prediction.
        prediction.validate()

        val index = predictions.indexOfFirst { it.matchId == prediction.matchId }

        // cannot update a prediction that was never saved.
        if (index == -1) return false

        val match = predictions[index].match

        // the new pick must still be one of the two teams.
        if (prediction.predictedTeamId != match.teamOneId &&
            prediction.predictedTeamId != match.teamTwoId
        ) return false

        predictions[index] = predictions[index].copy(
            predictedTeamId = prediction.predictedTeamId,
            note = prediction.note,
            watchedLatitude = prediction.watchedLatitude,
            watchedLongitude = prediction.watchedLongitude,
            imageUri = prediction.imageUri
        )
        save()
        Timber.d("Updated prediction for match %d", prediction.matchId)
        return true
    }

    // removes a prediction and saves the file again.
    override fun delete(matchId: Long): Boolean {
        val removed = predictions.removeIf { it.matchId == matchId }

        // only rewrites the file when something was actually removed.
        if (removed) {
            save()
            Timber.d("Deleted prediction for match %d", matchId)
        }
        return removed
    }

    // loads the json file into the predictions list.
    private fun load() {
        // nothing has been saved yet the first time the app runs.
        if (!file.exists()) return

        // tells gson the file holds a list of prediction objects.
        val type = object : TypeToken<ArrayList<Prediction>>() {}.type

        // reads the file text and turns it back into prediction objects.
        val loaded: ArrayList<Prediction> =
            gson.fromJson(file.readText(), type) ?: arrayListOf()

        predictions.clear()
        predictions.addAll(loaded)
        Timber.d("Loaded %d predictions from %s", predictions.size, file.name)
    }

    // writes the whole list back to the json file.
    private fun save() {
        file.parentFile?.mkdirs()
        file.writeText(gson.toJson(predictions))
    }
}
