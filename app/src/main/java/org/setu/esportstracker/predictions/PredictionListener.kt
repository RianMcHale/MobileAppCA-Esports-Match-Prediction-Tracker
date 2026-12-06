package org.setu.esportstracker.predictions

// lets the adapter tell the history screen when a card is tapped or held.
interface PredictionListener {
    // called on a normal tap.
    fun onPredictionClick(prediction: Prediction)

    // called on a long press. returns true when the press was handled.
    fun onPredictionLongClick(prediction: Prediction): Boolean
}
