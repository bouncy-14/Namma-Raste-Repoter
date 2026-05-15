package com.nammaraste.reporter.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.ArrayAdapter
import android.widget.Spinner
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationSettingsRequest
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.nammaraste.reporter.R
import com.nammaraste.reporter.data.FirebaseService
import com.nammaraste.reporter.data.LocalReportStore
import com.nammaraste.reporter.databinding.ActivityCaptureBinding
import com.nammaraste.reporter.model.Report
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class CaptureActivity : AppCompatActivity() {

    companion object {
        private const val LOCATION_TIMEOUT_MS = 12000L
    }

    private lateinit var binding: ActivityCaptureBinding
    private lateinit var cameraExecutor: ExecutorService
    private lateinit var firebaseService: FirebaseService
    private lateinit var localReportStore: LocalReportStore
    private val mainHandler = Handler(Looper.getMainLooper())
    private var imageCapture: ImageCapture? = null
    private var savedImageUri: Uri? = null
    private var currentLatitude: Double? = null
    private var currentLongitude: Double? = null
    private var currentMapsUrl: String? = null
    private var currentAddress: String = ""
    private var currentAccuracyMeters: Float? = null
    private var activeLocationCallback: LocationCallback? = null
    private var activeLocationListener: LocationListener? = null
    private var isLocationRequestRunning = false

    private val permissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val cameraGranted = permissions[Manifest.permission.CAMERA] == true
        val locationGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true

        if (cameraGranted) {
            startCamera()
        } else {
            showMessage("Camera permission is required to capture an issue.")
        }

        if (locationGranted) {
            fetchCurrentLocation()
        } else {
            binding.locationText.text = getString(R.string.location_unavailable)
            showMessage("Location permission denied. You can still capture an image.")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCaptureBinding.inflate(layoutInflater)
        setContentView(binding.root)

        firebaseService = FirebaseService()
        localReportStore = LocalReportStore(this)
        cameraExecutor = Executors.newSingleThreadExecutor()

        setupDropdowns()
        setupClickListeners()
        requestRequiredPermissions()
    }

    private fun setupDropdowns() {
        setupSpinner(binding.issueTypeSpinner, R.array.issue_types)
        setupSpinner(binding.severitySpinner, R.array.severity_levels)
        binding.severitySpinner.setSelection(1)
    }

    private fun setupSpinner(spinner: Spinner, arrayResId: Int) {
        ArrayAdapter.createFromResource(
            this,
            arrayResId,
            android.R.layout.simple_spinner_item
        ).also { adapter ->
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            spinner.adapter = adapter
        }
    }

    private fun setupClickListeners() {
        binding.captureButton.setOnClickListener { captureImage() }
        binding.refreshLocationButton.setOnClickListener { fetchCurrentLocation() }
        binding.openMapsButton.setOnClickListener { openLocationInMaps() }
        binding.submitButton.setOnClickListener { submitReport() }
    }

    private fun requestRequiredPermissions() {
        // We request camera and location together because the submit flow needs both.
        val cameraGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        val locationGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

        if (cameraGranted) {
            startCamera()
        }

        if (locationGranted) {
            fetchCurrentLocation()
        }

        if (!cameraGranted || !locationGranted) {
            permissionsLauncher.launch(
                arrayOf(
                    Manifest.permission.CAMERA,
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(binding.previewView.surfaceProvider)
            }

            val captureUseCase = ImageCapture.Builder().build()
            imageCapture = captureUseCase

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    this,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    captureUseCase
                )
            } catch (exception: Exception) {
                showMessage(exception.message ?: "Unable to start camera.")
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun captureImage() {
        val imageCapture = imageCapture ?: run {
            showMessage("Camera is not ready yet.")
            return
        }

        val imageDirectory = externalCacheDir ?: cacheDir
        val imageFile = File(
            imageDirectory,
            "issue_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())}.jpg"
        )

        val outputOptions = ImageCapture.OutputFileOptions.Builder(imageFile).build()
        imageCapture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(this),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    savedImageUri = Uri.fromFile(imageFile)
                    binding.capturedImageView.setImageURI(savedImageUri)
                    binding.capturedImageView.alpha = 1f
                    binding.imageStatusText.text = getString(R.string.image_captured_success)
                    showMessage("Image captured successfully.")
                }

                override fun onError(exception: ImageCaptureException) {
                    showMessage(exception.message ?: "Could not capture image.")
                }
            }
        )
    }

    private fun fetchCurrentLocation() {
        if (isLocationRequestRunning) return

        val locationClient = LocationServices.getFusedLocationProviderClient(this)
        val locationManager = getSystemService(LOCATION_SERVICE) as LocationManager
        val fineLocationGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseLocationGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!fineLocationGranted && !coarseLocationGranted) {
            binding.locationText.text = getString(R.string.location_unavailable)
            return
        }

        val gpsEnabled = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
        val networkEnabled = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        if (!gpsEnabled && !networkEnabled) {
            binding.locationText.text = getString(R.string.location_disabled_message)
            showMessage("Turn on location services on your phone.")
            startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
            return
        }

        binding.locationText.text = getString(R.string.fetching_location)

        val priority = if (fineLocationGranted) {
            Priority.PRIORITY_HIGH_ACCURACY
        } else {
            Priority.PRIORITY_BALANCED_POWER_ACCURACY
        }

        val locationRequest = LocationRequest.Builder(priority, 2000L)
            .setWaitForAccurateLocation(fineLocationGranted)
            .setMinUpdateIntervalMillis(1000L)
            .setMaxUpdates(1)
            .build()

        val settingsRequest = LocationSettingsRequest.Builder()
            .addLocationRequest(locationRequest)
            .build()

        isLocationRequestRunning = true
        LocationServices.getSettingsClient(this)
            .checkLocationSettings(settingsRequest)
            .addOnSuccessListener {
                requestBestAvailableLocation(locationClient, locationRequest, priority)
            }
            .addOnFailureListener {
                isLocationRequestRunning = false
                binding.locationText.text = getString(R.string.location_settings_not_satisfied)
                showMessage("Enable precise location or high accuracy on your phone.")
                startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
            }
    }

    private fun requestBestAvailableLocation(
        locationClient: com.google.android.gms.location.FusedLocationProviderClient,
        locationRequest: LocationRequest,
        priority: Int
    ) {
        val timeoutRunnable = Runnable {
            stopLocationUpdates(locationClient)
            tryNativeLocationFallback(locationClient)
        }

        val locationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                mainHandler.removeCallbacks(timeoutRunnable)
                stopLocationUpdates(locationClient)
                isLocationRequestRunning = false
                val location = locationResult.lastLocation
                if (location != null) {
                    updateLocation(
                        latitude = location.latitude,
                        longitude = location.longitude,
                        accuracyMeters = location.accuracy
                    )
                } else {
                    tryNativeLocationFallback(locationClient)
                }
            }
        }

        activeLocationCallback = locationCallback
        mainHandler.postDelayed(timeoutRunnable, LOCATION_TIMEOUT_MS)

        locationClient.getCurrentLocation(priority, null)
            .addOnSuccessListener { currentLocation ->
                if (currentLocation != null) {
                    mainHandler.removeCallbacks(timeoutRunnable)
                    stopLocationUpdates(locationClient)
                    isLocationRequestRunning = false
                    updateLocation(
                        latitude = currentLocation.latitude,
                        longitude = currentLocation.longitude,
                        accuracyMeters = currentLocation.accuracy
                    )
                }
            }

        locationClient.requestLocationUpdates(
            locationRequest,
            locationCallback,
            mainLooper
        ).addOnFailureListener {
            mainHandler.removeCallbacks(timeoutRunnable)
            stopLocationUpdates(locationClient)
            tryNativeLocationFallback(locationClient)
        }
    }

    private fun tryNativeLocationFallback(
        locationClient: com.google.android.gms.location.FusedLocationProviderClient
    ) {
        val locationManager = getSystemService(LOCATION_SERVICE) as LocationManager
        val fineLocationGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseLocationGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!fineLocationGranted && !coarseLocationGranted) {
            isLocationRequestRunning = false
            binding.locationText.text = getString(R.string.location_unavailable)
            showMessage("Location permission is missing.")
            return
        }

        val provider = when {
            fineLocationGranted && locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) ->
                LocationManager.GPS_PROVIDER
            locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) ->
                LocationManager.NETWORK_PROVIDER
            else -> null
        }

        if (provider == null) {
            useLastKnownLocation(locationClient)
            return
        }

        val nativeTimeout = Runnable {
            stopNativeLocationUpdates(locationManager)
            useLastKnownLocation(locationClient)
        }

        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                mainHandler.removeCallbacks(nativeTimeout)
                stopNativeLocationUpdates(locationManager)
                isLocationRequestRunning = false
                updateLocation(
                    latitude = location.latitude,
                    longitude = location.longitude,
                    accuracyMeters = location.accuracy
                )
            }
        }

        activeLocationListener = listener
        mainHandler.postDelayed(nativeTimeout, 8000L)

        try {
            locationManager.requestLocationUpdates(
                provider,
                0L,
                0f,
                listener,
                mainLooper
            )
        } catch (_: SecurityException) {
            mainHandler.removeCallbacks(nativeTimeout)
            stopNativeLocationUpdates(locationManager)
            useLastKnownLocation(locationClient)
        }
    }

    private fun useLastKnownLocation(
        locationClient: com.google.android.gms.location.FusedLocationProviderClient
    ) {
        locationClient.lastLocation
            .addOnSuccessListener { lastLocation ->
                isLocationRequestRunning = false
                if (lastLocation != null) {
                    updateLocation(
                        latitude = lastLocation.latitude,
                            longitude = lastLocation.longitude,
                            accuracyMeters = lastLocation.accuracy
                        )
                        showMessage("Using last known location. Tap refresh if needed.")
                    } else {
                        binding.locationText.text = getString(R.string.location_unavailable)
                        showMessage("Unable to fetch location. Turn on precise location and try again.")
                    }
                }
            .addOnFailureListener {
                isLocationRequestRunning = false
                binding.locationText.text = getString(R.string.location_unavailable)
                showMessage("Unable to fetch location. Turn on precise location and try again.")
            }
    }

    private fun stopLocationUpdates(
        locationClient: com.google.android.gms.location.FusedLocationProviderClient
    ) {
        activeLocationCallback?.let { callback ->
            locationClient.removeLocationUpdates(callback)
        }
        activeLocationCallback = null
    }

    private fun stopNativeLocationUpdates(locationManager: LocationManager) {
        activeLocationListener?.let { listener ->
            locationManager.removeUpdates(listener)
        }
        activeLocationListener = null
    }

    private fun updateLocation(latitude: Double, longitude: Double, accuracyMeters: Float?) {
        currentLatitude = latitude
        currentLongitude = longitude
        currentAccuracyMeters = accuracyMeters
        currentAddress = ""
        currentMapsUrl = "https://www.google.com/maps/search/?api=1&query=$latitude,$longitude"
        binding.locationText.text = getString(
            R.string.resolving_location,
            latitude,
            longitude,
            accuracyMeters ?: 0f
        )
        binding.openMapsButton.visibility = android.view.View.VISIBLE
        resolveReadableAddress(latitude, longitude)
    }

    private fun resolveReadableAddress(latitude: Double, longitude: Double) {
        if (!Geocoder.isPresent()) {
            binding.locationText.text = getString(R.string.location_format, latitude, longitude)
            return
        }

        cameraExecutor.execute {
            val addressText = try {
                val geocoder = Geocoder(this, Locale.getDefault())
                val addresses = geocoder.getFromLocation(latitude, longitude, 1)
                addresses?.firstOrNull()?.getAddressLine(0)
            } catch (_: IOException) {
                null
            } catch (_: IllegalArgumentException) {
                null
            }

            runOnUiThread {
                currentAddress = addressText.orEmpty()
                binding.locationText.text = if (!addressText.isNullOrBlank()) {
                    getString(
                        R.string.full_location_format,
                        addressText,
                        latitude,
                        longitude,
                        currentAccuracyMeters ?: 0f
                    )
                } else {
                    getString(
                        R.string.location_format,
                        latitude,
                        longitude,
                        currentAccuracyMeters ?: 0f
                    )
                }
            }
        }
    }

    private fun openLocationInMaps() {
        val mapsUrl = currentMapsUrl ?: run {
            showMessage("Location is not ready yet.")
            return
        }

        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(mapsUrl))
        startActivity(intent)
    }

    private fun submitReport() {
        val issueType = binding.issueTypeSpinner.selectedItem?.toString().orEmpty().trim()
        val severity = binding.severitySpinner.selectedItem?.toString().orEmpty().trim()
        val description = binding.issueDescriptionInput.text?.toString().orEmpty().trim()

        when {
            savedImageUri == null -> {
                showMessage("Capture an image before submitting.")
                return
            }

            currentLatitude == null || currentLongitude == null -> {
                showMessage("Current location is required to submit a report.")
                return
            }

            issueType.isBlank() -> {
                showMessage("Please choose an issue type.")
                return
            }
        }

        val imageUri = savedImageUri ?: return
        val latitude = currentLatitude ?: return
        val longitude = currentLongitude ?: return
        val ticketId = "NR-${System.currentTimeMillis()}"
        val timestamp = System.currentTimeMillis()
        val draftReport = Report(
            ticketId = ticketId,
            imageUrl = imageUri.toString(),
            latitude = latitude,
            longitude = longitude,
            locationAddress = currentAddress,
            issueType = issueType,
            severity = severity,
            description = description,
            timestamp = timestamp,
            status = "Pending Sync",
            syncError = ""
        )

        localReportStore.saveReport(draftReport)

        val report = Report(
            ticketId = ticketId,
            imageUrl = imageUri.toString(),
            latitude = latitude,
            longitude = longitude,
            locationAddress = currentAddress,
            issueType = issueType,
            severity = severity,
            description = description,
            timestamp = timestamp,
            status = "Pending",
            syncError = ""
        )

        showMessage("Report saved successfully. Sync will continue in background.")
        startActivity(Intent(this, StatusActivity::class.java))
        finish()

        firebaseService.submitReport(
            report = report,
            onSuccess = {
                localReportStore.saveReport(report)
            },
            onError = { errorMessage ->
                draftReport.status = "Pending Sync"
                draftReport.syncError = errorMessage
                localReportStore.saveReport(draftReport)
            }
        )
    }

    private fun setSubmissionLoading(isLoading: Boolean) {
        binding.submitButton.isEnabled = !isLoading
        binding.submitButton.text = if (isLoading) {
            getString(R.string.submitting_report)
        } else {
            getString(R.string.submit_report)
        }
    }

    private fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    override fun onDestroy() {
        super.onDestroy()
        val locationClient = LocationServices.getFusedLocationProviderClient(this)
        val locationManager = getSystemService(LOCATION_SERVICE) as LocationManager
        stopLocationUpdates(locationClient)
        stopNativeLocationUpdates(locationManager)
        mainHandler.removeCallbacksAndMessages(null)
        cameraExecutor.shutdown()
    }
}
