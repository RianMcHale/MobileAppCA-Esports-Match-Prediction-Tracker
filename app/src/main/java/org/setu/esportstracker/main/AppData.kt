package org.setu.esportstracker.main

import android.content.Context
import org.setu.esportstracker.predictions.PredictionJSONStore
import org.setu.esportstracker.predictions.PredictionStore
import java.io.File

// holds the one prediction store that every screen shares.
object AppData {

    // set once when the app starts, then read by the activities.
    lateinit var predictions: PredictionStore
        private set

    // creates the store using a json file in the app's private storage.
    fun initialize(context: Context) {
        val file = File(
            context.filesDir,
            "predictions.json"
        )

        predictions = PredictionJSONStore(file)
    }
}
