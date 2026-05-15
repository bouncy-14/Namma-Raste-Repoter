# Namma-Raste Reporter

Namma-Raste Reporter is a beginner-friendly Android app built with Kotlin and XML. It lets users capture a road issue photo, fetch the current GPS location, save the report in Firestore, and view submitted reports with their ticket status.

## Features

- Capture road issue photos with CameraX.
- Save the captured image locally on the device.
- Fetch GPS latitude and longitude using Fused Location Provider.
- Submit reports with issue type, severity, unique ticket ID, and status.
- Store report metadata in Firebase Firestore.
- Keep the captured image available locally on the same device for the detail screen.
- View submitted reports in a RecyclerView-based status screen.

## Project Structure

```text
app/
  src/main/java/com/nammaraste/reporter/
    data/FirebaseService.kt
    model/Report.kt
    ui/MainActivity.kt
    ui/CaptureActivity.kt
    ui/StatusActivity.kt
    ui/adapter/ReportAdapter.kt
  src/main/res/layout/
    activity_main.xml
    activity_capture.xml
    activity_status.xml
    item_report.xml
```

## Firebase Setup

1. Open [Firebase Console](https://console.firebase.google.com/).
2. Create a new Firebase project.
3. Add an Android app with package name `com.nammaraste.reporter`.
4. Download the `google-services.json` file.
5. Place `google-services.json` inside `app/`.
6. In Firebase Console, enable Firestore Database.
7. Start Firestore in test mode for development, or add your own security rules.

## Suggested Development Rules

Use this simple free-plan Firestore setup for development:

### Firestore

```text
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /users/{userId} {
      allow read, write: if request.auth != null && request.auth.uid == userId;
    }

    match /reports/{reportId} {
      allow read, write: if true;
    }
  }
}
```

## Android Studio Setup

1. Open this folder in Android Studio.
2. Let Gradle sync and install any requested SDK components for Android API 34.
3. Make sure an emulator or physical device is running Android 7.0 or above.
4. Add the missing `google-services.json` file before building.
5. Click **Run**.

## Architecture

- `MainActivity`: simple home screen and navigation.
- `CaptureActivity`: CameraX preview, image capture, location fetching, and report submission.
- `StatusActivity`: fetches submitted reports from Firestore and displays them in a RecyclerView.
- `FirebaseService`: keeps Firebase upload and fetch logic separate from the UI.
- `Report`: data model used for Firestore documents.

## Permissions Used

- Camera
- Fine and coarse location
- Internet

## How the App Works

1. Tap **Report Issue** on the home screen.
2. Grant camera and location permissions.
3. Capture an image of the pothole or broken streetlight.
4. Confirm that the latitude and longitude appear on screen.
5. Choose the issue type and severity.
6. Tap **Submit Report**.
7. The app generates a ticket ID like `NR-1714381234567`.
8. The report is saved in Firestore and the image stays stored locally on the device.
9. Open **View Submitted Reports** to see all submitted reports.

## Firestore Document Shape

```json
{
  "ticketId": "NR-1714381234567",
  "imageUrl": "file:///local-device-image.jpg",
  "latitude": 12.97160,
  "longitude": 77.59460,
  "locationAddress": "Sample road, Bengaluru",
  "issueType": "Pothole",
  "severity": "High",
  "description": "Large pothole near the signal",
  "timestamp": 1714381234567,
  "status": "Pending"
}
```
