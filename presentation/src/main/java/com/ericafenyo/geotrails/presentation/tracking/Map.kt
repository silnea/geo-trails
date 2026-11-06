/*
 * The MIT License (MIT)
 *
 * Copyright (C) 2026 Eric Afenyo
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package com.ericafenyo.geotrails.presentation.tracking

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.ericafenyo.geotrails.domain.model.RecordingBlocker
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import com.ericafenyo.geotrails.Constants
import com.ericafenyo.geotrails.presentation.shared.ui.components.LoadingState
import com.ericafenyo.geotrails.presentation.shared.ui.components.dialog.FullScreenDialog
import com.ericafenyo.geotrails.presentation.tracking.TrackingScreenAction.OPEN_CAMERA
import com.ericafenyo.geotrails.presentation.tracking.TrackingScreenAction.PAUSE
import com.ericafenyo.geotrails.presentation.tracking.TrackingScreenAction.RESUME
import com.ericafenyo.geotrails.presentation.tracking.TrackingScreenAction.START
import com.ericafenyo.geotrails.presentation.tracking.TrackingScreenAction.STOP
import com.ericafenyo.geotrails.presentation.tracking.TrackingScreenAction.TOGGLE_LOCK
import com.ericafenyo.geotrails.presentation.photo.AddPhoto
import com.ericafenyo.geotrails.presentation.R
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.Granularity
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import java.io.File
import java.util.UUID
import org.koin.compose.viewmodel.koinViewModel
import org.maplibre.android.maps.MapView as MapLibreView
import timber.log.Timber

@Composable
fun MapContent(
  viewModel: TrackerViewModel = koinViewModel(),
  onNavigateToEditTrail: (String) -> Unit = {},
) {
  val context = LocalContext.current

  // Fine location is what recording needs; notifications let the recording notice show on 13+.
  // Once granted, the Start the user already pressed is retried rather than asked for again.
  val locationPermissionRequest = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestMultiplePermissions(),
    onResult = { grants ->
      if (grants[Manifest.permission.ACCESS_FINE_LOCATION] == true) {
        viewModel.dispatch(TrackingScreenAction.START)
      }
    }
  )

  LaunchedEffect(Unit) {
    viewModel.navigationEvent.collect { event ->
      when (event) {
        is TrackerNavigationEvent.EditTrail -> onNavigateToEditTrail(event.tripId)
        is TrackerNavigationEvent.Blocked -> when (event.blocker) {
          RecordingBlocker.MISSING_PERMISSION ->
            locationPermissionRequest.launch(recordingPermissions())
          RecordingBlocker.LOCATION_DISABLED ->
            Toast.makeText(context, R.string.tracking_location_disabled, Toast.LENGTH_LONG).show()
        }
      }
    }
  }

  // There is no broadcast for a permission being granted in Settings, so look again whenever the
  // screen comes back.
  val lifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) viewModel.recheck()
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  Map(viewModel)
}

private fun recordingPermissions(): Array<String> = buildList {
  add(Manifest.permission.ACCESS_FINE_LOCATION)
  add(Manifest.permission.ACCESS_COARSE_LOCATION)
  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    add(Manifest.permission.POST_NOTIFICATIONS)
  }
}.toTypedArray()

@Composable
fun Map(viewModel: TrackerViewModel) {
  when (val state: TrackerUiState = viewModel.state.collectAsState().value) {
    is TrackerUiState.Loading -> LoadingState()
    is TrackerUiState.Success -> Map(viewModel, state)
  }
}

@Composable
fun Map(
  viewModel: TrackerViewModel,
  state: TrackerUiState.Success
) {
  val trackerState = when {
    state.isRecording -> TrackingState.ONGOING
    state.isPaused -> TrackingState.PAUSE
    else -> TrackingState.IDLE
  }
  val context: Context = LocalContext.current
  var showAddPhotoDialog by remember { mutableStateOf(false) }
  var isLocked by rememberSaveable { mutableStateOf(false) }
  var options: Options by remember { mutableStateOf(Options.EMPTY) }
  val cameraRequest = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.TakePicture(),
    onResult = { success ->
      showAddPhotoDialog = true
      Timber.tag("DEBUGGING_LOG").i("Device photo successful: $success")
    }
  )

  val cameraPermissionRequest = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
    onResult = { granted ->
      if (granted) {
        val fileOptions = generateOptions(context)
        options = fileOptions
        cameraRequest.launch(fileOptions.uri)
      }
    }
  )
  Box(modifier = Modifier.fillMaxSize()) {
    if (showAddPhotoDialog) {
      FullScreenDialog(title = stringResource(id = R.string.title_add_photo), onDismiss = {
        showAddPhotoDialog = false
      }) {
        AddPhoto(name = options.name, uri = options.uri, file = options.file)
      }
    }

    MapView()

    Column(modifier = Modifier.align(Alignment.BottomCenter)) {
      val time = state.formattedElapsed

      Speedometer()
      CardOngoingTrail(
        modifier = Modifier.padding(16.dp),
        time = time,
      )
      TrackingControls(
        trackerState = trackerState,
        // Lock only applies while recording; pausing or finishing clears it.
        isLocked = isLocked && trackerState == TrackingState.ONGOING,
        dispatch = { action ->
          when (action) {
            OPEN_CAMERA -> {
              // M-5: OPEN_CAMERA handled here — launches camera permission before dispatching
              cameraPermissionRequest.launch(Manifest.permission.CAMERA)
            }
            PAUSE -> viewModel.dispatch(action)
            RESUME -> viewModel.dispatch(action)
            START -> viewModel.dispatch(action)
            STOP -> viewModel.dispatch(action)
            // Lock is screen-local UI state, so it never reaches the view model.
            TOGGLE_LOCK -> isLocked = !isLocked
            is TrackingScreenAction.LABEL_TRIP -> viewModel.dispatch(action)
          }
        },
        modifier = Modifier.padding(bottom = 36.dp),
      )
    }
  }
}


@Composable
fun Speedometer() {
  Card(
    shape = CircleShape,
    elevation = CardDefaults.elevatedCardElevation(),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiary),
    modifier = Modifier
      .padding(16.dp)
      .size(80.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxSize(),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center
    ) {
      Text(
        text = "8",
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onTertiary
      )
      Text(
        text = "km/h",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onTertiary
      )
    }
  }
}


@SuppressLint("MissingPermission")
fun getLocation(context: Context) {
  val services = LocationServices.getFusedLocationProviderClient(context)
  val request = CurrentLocationRequest.Builder()
    .setGranularity(Granularity.GRANULARITY_FINE)
    .setMaxUpdateAgeMillis(0)
    .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
    .build()

  services.getCurrentLocation(request, null)
    .addOnSuccessListener { location ->
      Timber.tag("DEBUGGING_LOG").i("This is the photo location: $location")
    }.addOnFailureListener { exception ->
      Timber.tag("DEBUGGING_LOG").e(exception, "This is the failed photo location:")
    }
}

@Composable
fun MapView(modifier: Modifier = Modifier) {
  val context = LocalContext.current
  AndroidView(
    factory = {
      MapLibreView(context).apply {
        getMapAsync { map ->
          map.setStyle("https://tiles.openfreemap.org/styles/liberty")
        }
      }
    },
    modifier = modifier.fillMaxSize()
  )
}

fun generateOptions(context: Context): Options {
  val folder = File("${context.filesDir}/photos")
  if (!folder.exists()) {
    folder.mkdirs()
  }

  val name = UUID.randomUUID()
  val file = File("$folder/$name")
  val uri = FileProvider.getUriForFile(context, Constants.FILE_PROVIDER_AUTHORITY, file)

  return Options(
    file = file,
    name = name,
    uri = uri,
  )
}

data class Options(
  val name: UUID,
  val file: File,
  val uri: Uri,
) {
  companion object {
    val EMPTY = Options(
      name = UUID.randomUUID(),
      file = File(""),
      uri = Uri.EMPTY
    )
  }
}
