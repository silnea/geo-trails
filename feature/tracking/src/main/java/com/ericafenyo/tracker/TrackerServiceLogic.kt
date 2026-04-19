/*
 * The MIT License (MIT)
 *
 * Copyright (C) 2024 Eric Afenyo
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

package com.ericafenyo.tracker

import android.content.Context
import androidx.work.WorkManager
import com.ericafenyo.geotrails.logger.Logger
import com.ericafenyo.geotrails.model.CredentialsManager
import com.ericafenyo.geotrails.repositories.sensor.SensorRepository
import com.ericafenyo.geotrails.repositories.trip.TripRepository
import com.ericafenyo.tracker.Tracker.State.IDLE
import com.ericafenyo.tracker.Tracker.State.ONGOING
import com.ericafenyo.tracker.Tracker.State.PAUSE
import com.ericafenyo.tracker.analysis.worker.AnalysisWorker
import com.ericafenyo.tracker.database.Cache
import com.ericafenyo.tracker.database.record.Record
import com.ericafenyo.tracker.location.LocationUpdatesAction
import com.ericafenyo.tracker.sensor.SensorCollector
import com.google.android.gms.tasks.Task
import kotlin.coroutines.resume
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.suspendCancellableCoroutine

private const val TAG = "TrackerServiceLogic"

// M-2: TrackerAction sealed type deleted — action strings from TrackerService.ACTION_* are used directly

/**
 * Contains all stateful logic for the tracker state machine.
 *
 * Extracted from [TrackerService] so that the logic is testable without an Android Service
 * context (M-1). [TrackerService] delegates every operation here.
 *
 * @param context   Application context — never the Service instance (L-2).
 * @param scope     The scope tied to the Service lifecycle (lifecycleScope).
 * @param onStateChange Callback fired after each state transition so the Service can
 *                  update its foreground notification.
 * @param onStop    Callback fired when the state machine decides the service should stop.
 */
class TrackerServiceLogic(
  private val context: Context,
  private val scope: CoroutineScope,
  private val stateStore: TrackerStateStore,
  private val tripRepository: TripRepository,
  private val credentialsManager: CredentialsManager,
  // M-8: SensorRepository replaces direct DAO parameters
  private val sensorRepository: SensorRepository,
  private val recordCache: Cache<Record>,
  private val onStateChange: suspend (Tracker.State) -> Unit,
  private val onStop: () -> Unit,
) {
  // M-6: single LocationUpdatesAction val — stable PendingIntent across calls (L-2: context = applicationContext)
  private val locationUpdates = LocationUpdatesAction(context)

  private var sensorCollector: SensorCollector? = null
  var state: Tracker.State = IDLE
    private set

  // C-8: CONFLATED channel — rapid taps are coalesced, queue never grows unbounded
  // M-2: Channel<String> — sends TrackerService.ACTION_* strings directly; TrackerAction sealed type deleted
  val actions = Channel<String>(capacity = Channel.CONFLATED)

  /**
   * Restores persisted state and trip ID from DataStore, then runs the action loop.
   * Must be called inside a coroutine (not on main thread) to avoid blocking disk I/O (C-6).
   */
  suspend fun processActions() {
    // C-6: state restoration inside coroutine — no runBlocking on main thread
    state = stateStore.getState()
    Logger.debug(context, TAG, "Restored state=$state tripId=${stateStore.getTripId()}")

    for (action in actions) {
      Logger.debug(context, TAG, "action=$action state=$state")
      when (action) {
        TrackerService.ACTION_START if state == IDLE -> doStart()
        TrackerService.ACTION_PAUSE if state == ONGOING -> doPause()
        TrackerService.ACTION_RESUME if state == PAUSE -> doResume()
        TrackerService.ACTION_STOP if state != IDLE -> doStop()
        else -> Logger.debug(context, TAG, "Ignoring invalid transition: $action in $state")
      }
    }
  }

  private suspend fun doStart() {
    // C-3: abort if unauthenticated — never store trips with no user attribution
    if (!credentialsManager.hasValidCredentials()) {
      Logger.error(context, TAG, "doStart aborted — user is not authenticated")
      return
    }
    val userId = credentialsManager.getCredentials().accessToken

    locationUpdates.start().awaitOrLog("start location updates") ?: return

    val tripId = tripRepository.createTrip(userId = userId)
    stateStore.updateTripId(tripId)  // C-4: persist tripId to DataStore
    Logger.debug(context, TAG, "Trip created: $tripId")

    sensorCollector = SensorCollector(
      context = context,
      tripId = tripId,
      sensorRepository = sensorRepository,  // M-8
      scope = scope,                         // C-7: scope is the service's lifecycleScope
    ).also { it.start() }

    recordCache.clear()

    persistState(ONGOING)
  }

  private suspend fun doPause() {
    locationUpdates.stop().awaitOrLog("stop location updates") ?: return
    val tripId = stateStore.getTripId()  // C-4: read from DataStore, survives process death
    if (tripId != null) tripRepository.recordPause(tripId)
    persistState(PAUSE)
  }

  private suspend fun doResume() {
    locationUpdates.start().awaitOrLog("resume location updates") ?: return
    val tripId = stateStore.getTripId()  // C-4: read from DataStore
    if (tripId != null) tripRepository.recordResume(tripId)
    persistState(ONGOING)
  }

  private suspend fun doStop() {
    locationUpdates.stop().awaitOrLog("stop location updates on stop")

    sensorCollector?.stop()
    sensorCollector = null

    val tripId = stateStore.getTripId()  // C-4: read from DataStore
    if (tripId != null) {
      // C-5 + M-10: only close a pause event when the trip is actually paused
      if (state == PAUSE) {
        try {
          tripRepository.recordResume(tripId)
        } catch (e: Exception) {
          Logger.error(context, TAG, "recordResume failed — continuing to completeTrip: $e")
        }
      }
      // C-5: always call completeTrip, even if recordResume threw
      tripRepository.completeTrip(tripId)
      stateStore.updateTripId(null)  // C-4: clear persisted tripId
      Logger.debug(context, TAG, "Trip $tripId marked as COMPLETED")
    }

    WorkManager.getInstance(context).enqueue(AnalysisWorker.request)

    persistState(IDLE)
    onStop()
  }

  private suspend fun persistState(newState: Tracker.State) {
    stateStore.updateState(newState)
    state = newState
    Logger.debug(context, TAG, "State updated to $newState")
    onStateChange(newState)
  }

  /**
   * Suspends until the Task completes. Returns Unit on success, null if the task itself was null
   * or on failure. Failure is logged, not thrown (C-2) so a location error never crashes the
   * service or leaves it in a partial state.
   */
  private suspend fun Task<Void>?.awaitOrLog(operation: String): Unit? {
    this ?: run {
      Logger.debug(context, TAG, "$operation — task was null, skipping")
      return null
    }
    return suspendCancellableCoroutine { cont ->
      addOnSuccessListener { cont.resume(Unit) }
      addOnFailureListener { e ->
        Logger.error(context, TAG, "$operation failed: $e")
        // C-2: resume with null on failure — callers use ?: return guard, not exception handling
        cont.resume(null)
      }
    }
  }
}
