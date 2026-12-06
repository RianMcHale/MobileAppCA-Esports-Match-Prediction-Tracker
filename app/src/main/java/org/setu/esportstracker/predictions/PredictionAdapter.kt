package org.setu.esportstracker.predictions

import android.view.LayoutInflater
import android.view.View
import android.net.Uri
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import org.setu.esportstracker.R

// puts saved predictions into the cards shown in the history list.
class PredictionAdapter(
    private var predictions: List<Prediction>, // predictions to display.
    private val listener: PredictionListener // the screen that handles taps.
) : RecyclerView.Adapter<PredictionAdapter.PredictionViewHolder>() {

    // keeps references to the text views inside one history card.
    class PredictionViewHolder(itemView: View) :
        RecyclerView.ViewHolder(itemView) {
        val matchText: TextView = itemView.findViewById(R.id.historyMatch)
        val pickText: TextView = itemView.findViewById(R.id.historyPick)
        val resultText: TextView = itemView.findViewById(R.id.historyResult)
        val noteText: TextView = itemView.findViewById(R.id.historyNote)
        val watchedText: TextView = itemView.findViewById(R.id.historyWatched)
        val imageView: ImageView = itemView.findViewById(R.id.historyImage)
    }

    // creates a card using the item_prediction layout.
    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): PredictionViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_prediction, parent, false)
        return PredictionViewHolder(view)
    }

    // fills one card with the prediction at this list position.
    override fun onBindViewHolder(holder: PredictionViewHolder, position: Int) {
        val prediction = predictions[position]
        val match = prediction.match
        val context = holder.itemView.context

        // shows both team names.
        holder.matchText.text = context.getString(
            R.string.match_teams,
            match.teamOneName,
            match.teamTwoName
        )

        // converts the chosen team id back to its display name.
        val pickedName =
            if (prediction.predictedTeamId == match.teamOneId) {
                match.teamOneName
            } else {
                match.teamTwoName
            }

        holder.pickText.text = context.getString(R.string.history_pick, pickedName)

        // shows the note, or hides the line for older picks without one.
        if (prediction.note.isNullOrBlank()) {
            holder.noteText.visibility = View.GONE
        } else {
            holder.noteText.visibility = View.VISIBLE
            holder.noteText.text = context.getString(R.string.history_note, prediction.note)
        }

        // shows the watched coordinates, or hides the line if none were picked.
        val lat = prediction.watchedLatitude
        val lng = prediction.watchedLongitude
        if (lat == null || lng == null) {
            holder.watchedText.visibility = View.GONE
        } else {
            holder.watchedText.visibility = View.VISIBLE
            holder.watchedText.text = context.getString(R.string.watch_location, lat, lng)
        }

        // shows the saved photo, or hides it if none was picked (lab 07).
        val imageUri = prediction.imageUri?.let { Uri.parse(it) }
        if (imageUri != null) {
            holder.imageView.visibility = View.VISIBLE
            holder.imageView.setImageURI(imageUri)
        } else {
            holder.imageView.visibility = View.GONE
        }

        val winnerId = match.winnerTeamId

        // an unknown winner means the prediction is still pending.
        holder.resultText.text = if (winnerId == null) {
            context.getString(R.string.result_pending)
        } else {
            // looks up the official winner's name.
            val winnerName =
                if (winnerId == match.teamOneId) {
                    match.teamOneName
                } else {
                    match.teamTwoName
                }

            // compares the user's team id with the winning team id.
            val verdict =
                if (prediction.predictedTeamId == winnerId) {
                    context.getString(R.string.result_correct)
                } else {
                    context.getString(R.string.result_incorrect)
                }

            context.getString(R.string.history_result, winnerName, verdict)
        }

        // the whole card is the button, so there are no separate edit or delete buttons.
        holder.itemView.setOnClickListener {
            listener.onPredictionClick(prediction)
        }

        holder.itemView.setOnLongClickListener {
            listener.onPredictionLongClick(prediction)
        }
    }

    // tells the recyclerview how many cards there are.
    override fun getItemCount(): Int = predictions.size

    // swaps in a new list and redraws the cards.
    fun updatePredictions(newPredictions: List<Prediction>) {
        predictions = newPredictions
        notifyDataSetChanged()
    }
}
