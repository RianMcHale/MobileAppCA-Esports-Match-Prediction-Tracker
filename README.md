# Mobile App Development - CA2

## Esports Match Prediction Tracker

An Android app (Kotlin) for browsing CS2 matches, predicting which team will win, and tracking how accurate your picks are. Match data and official results come from the [PandaScore API](https://pandascore.co/).

CA2 builds on the CA1 app using the Placemark labs (weeks 04 to 10): JSON persistence, update and delete, validation, maps and images.

## Features

### From CA1
- Home screen with buttons for **Matches**, **Prediction History** and **Venue Map**.
- Match list split into **Upcoming**, **Live** and **Completed** tabs, loaded from PandaScore.
- Tap an upcoming match to predict the winner.
- Prediction history marks each pick as correct, incorrect or pending, and shows overall accuracy.

### New in CA2
- **JSON persistence:** predictions are saved to `predictions.json` on the phone with Gson, so they are kept after the app closes.
- **Edit a prediction:** tap a prediction in history to change the pick, note, location or photo. Picks lock once the match starts.
- **Delete a prediction:** long press a prediction in history and confirm in a dialog.
- **Notes and validation:** each prediction needs a note about the pick. `validate()` checks the note is not blank, the pick is one of the two teams, and the coordinates are in range. Errors show as a Toast.
- **History filter:** tabs for All, Correct, Incorrect and Pending.
- **Venue on the prediction screen:** shows where the match is played (LAN country or online region) and the local start time.
- **Venue map:** an OpenStreetMap world map with a pin for each venue that has upcoming matches. Tap a pin to see its matches and open one to predict. Filter the map by LAN or Online.
- **Where you watched:** pick a location on a map for each prediction. It is saved with the prediction, shown in history, and the map opens there when editing.
- **Photo:** add a photo to a prediction from the phone. It shows on the history card and comes back when editing.
- **Colours and night mode:** app colours are set in `colors.xml` and the theme. Night mode uses its own colours from `values-night`.
- **Logging:** Timber logs saves, updates and deletes.

## Not From the Labs

These parts were not covered in the labs. I learned them myself and added them to fit the app:

- **PandaScore API** and the match tabs (from CA1).
- **Venue data:** the country, region and LAN/online type come from PandaScore. The pin coordinates for each country and region (`Venue.kt`) are a lookup table I wrote.
- **LAN / Online filter** on the venue map.
- **History filter** tabs.
- **Night mode** colours in `values-night`.

## Project Structure

```
app/src/main/java/org/setu/esportstracker/
├── main/
│   ├── AppData.kt                    # Creates the JSON store when the app starts
│   └── MainActivity.kt               # Home screen and navigation
├── matches/
│   ├── EsportsMatch.kt               # Match data model (with country, region, online)
│   ├── MatchCategory.kt              # Upcoming / Live / Completed tabs and their API paths
│   ├── MatchStore.kt                 # Match store interface
│   ├── PandaScoreMatchStore.kt       # Fetches and parses matches from PandaScore
│   ├── PandaScoreResultService.kt    # Fetches official winners for saved predictions
│   ├── InMemoryMatchStore.kt         # Original fixed sample data (no longer used by the UI)
│   ├── MatchAdapter.kt               # RecyclerView adapter for match cards
│   ├── MatchListActivity.kt          # Tabbed match list screen
│   ├── Venue.kt                      # Venue names and map coordinates
│   └── VenueMapActivity.kt           # World map of match venues
└── predictions/
    ├── Prediction.kt                 # Prediction data model and validate()
    ├── PredictionStore.kt            # Prediction store interface
    ├── PredictionJSONStore.kt        # Saves predictions to predictions.json
    ├── PredictionAccuracy.kt         # Calculates accuracy from completed predictions
    ├── PredictionActivity.kt         # Add / edit prediction form
    ├── PredictionAdapter.kt          # RecyclerView adapter for history cards
    ├── PredictionListener.kt         # Click and long click on a history card
    ├── PredictionHistoryActivity.kt  # History, filter, edit and delete
    └── MapPickerActivity.kt          # Map for picking where you watched

app/src/main/res/
├── layout/                           # One layout per screen, plus item_match and item_prediction
├── values/                           # strings.xml, colors.xml, themes.xml
└── values-night/                     # Night mode colours and theme
```

## Setup

1. Clone the repository and open it in Android Studio.
2. Create a free account at [PandaScore](https://pandascore.co/) to get an API token.
3. Create a `.env` file in the project root (next to `settings.gradle.kts`):

   ```
   PANDASCORE_TOKEN=your_token_here
   ```

4. Sync Gradle and run the **debug** build on an emulator or device (min SDK 24).
5. To test the photo picker, drag an image onto the emulator first.

The token is read at build time into `BuildConfig.PANDASCORE_TOKEN`. `.env` is in `.gitignore`, so the token is not committed.

## Libraries

- [Gson](https://github.com/google/gson) for JSON persistence
- [Timber](https://github.com/JakeWharton/timber) for logging
- [osmdroid](https://github.com/osmdroid/osmdroid) for OpenStreetMap maps

## Notes

- Predictions are stored in `predictions.json` in the app's private storage.
- Only debug builds receive the API token.
- The map tiles need an internet connection.

## AI Usage Disclaimer

AI tools were used in the following parts of this project:

- **CA1:** Codex was used for code comments, issue and release descriptions, and planning.
- **CA2:** Claude was used to help plan the issues, write issue and release descriptions per my own project plan. I wrote, reviewed, tested and committed every change myself.

## License

This project is licensed under the MIT License. See [LICENSE](LICENSE) for details.
