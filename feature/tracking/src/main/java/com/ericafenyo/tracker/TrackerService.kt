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

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.ericafenyo.geotrails.logger.Logger
import com.ericafenyo.geotrails.model.CredentialsManager
import com.ericafenyo.geotrails.repositories.sensor.SensorRepository
import com.ericafenyo.geotrails.repositories.trip.TripRepository
import com.ericafenyo.tracker.Tracker.State.IDLE
import com.ericafenyo.tracker.Tracker.State.ONGOING
import com.ericafenyo.tracker.Tracker.State.PAUSE
import com.ericafenyo.tracker.database.Cache
import com.ericafenyo.tracker.database.record.Record
import com.ericafenyo.tracker.util.ONGOING_NOTIFICATION_ID
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject

// C-1: LifecycleService ties the scope to the service lifecycle — no manual scope management
class TrackerService : LifecycleService() {

  private val stateStore: TrackerStateStore by inject()
  private val tripRepository: TripRepository by inject()
  private val credentialsManager: CredentialsManager by inject()

  // M-8: inject SensorRepository instead of individual DAOs
  private val sensorRepository: SensorRepository by inject()
  private val recordCache: Cache<Record> by inject()

  // M-1: logic extracted to TrackerServiceLogic — Service is now a thin dispatcher
  private lateinit var logic: TrackerServiceLogic

  override fun onBind(intent: Intent): IBinder? = super.onBind(intent)

  override fun onCreate() {
    super.onCreate()
    createNotificationChannel()

    logic = TrackerServiceLogic(
      context = applicationContext,        // L-2: applicationContext, not `this`
      scope = lifecycleScope,              // C-1: lifecycleScope — cancelled automatically on destroy
      stateStore = stateStore,
      tripRepository = tripRepository,
      credentialsManager = credentialsManager,
      sensorRepository = sensorRepository, // M-8
      recordCache = recordCache,
      onStateChange = { updateNotification() },
      onStop = {
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
      },
    )

    // C-6: state is restored inside processActions coroutine, not here on the main thread
    // Start with IDLE notification; processActions will restore the real state before first action
    startForeground(ONGOING_NOTIFICATION_ID, buildNotification(IDLE))

    // C-1: lifecycleScope — cancelled automatically when the service is destroyed
    lifecycleScope.launch { logic.processActions() }
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    super.onStartCommand(intent, flags, startId)
    Logger.debug(applicationContext, TAG, "onStartCommand action=${intent?.action}")
    // M-2: Send the intent action string directly to the channel — TrackerAction sealed type deleted
    val action = intent?.action?.takeIf { it in KNOWN_ACTIONS }
    if (action != null) logic.actions.trySend(action)
    return START_REDELIVER_INTENT
  }

  override fun onDestroy() {
    super.onDestroy()
    logic.actions.close()
    Logger.debug(applicationContext, TAG, "onDestroy()")
  }

  private fun updateNotification() {
    getSystemService(NotificationManager::class.java)
      .notify(ONGOING_NOTIFICATION_ID, buildNotification(logic.state))
  }

  private fun buildNotification(currentState: Tracker.State): Notification {
    val builder = NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_bike)
      .setContentTitle(getString(R.string.tracking_notification_title_text))
      .setContentText(getString(R.string.tracking_notification_content_text))
      .setOngoing(true)
      .setPriority(NotificationCompat.PRIORITY_LOW)

    when (currentState) {
      ONGOING -> {
        builder.addAction(
          notificationAction(
            ACTION_PAUSE,
            R.string.tracking_notification_action_pause,
            REQUEST_PAUSE
          )
        )
        builder.addAction(
          notificationAction(
            ACTION_STOP,
            R.string.tracking_notification_action_stop,
            REQUEST_STOP
          )
        )
      }

      PAUSE -> {
        builder.addAction(
          notificationAction(
            ACTION_RESUME,
            R.string.tracking_notification_action_resume,
            REQUEST_RESUME
          )
        )
        builder.addAction(
          notificationAction(
            ACTION_STOP,
            R.string.tracking_notification_action_stop,
            REQUEST_STOP
          )
        )
      }

      IDLE -> Unit
    }

    return builder.build()
  }

  private fun notificationAction(
    action: String,
    labelRes: Int,
    requestCode: Int
  ): NotificationCompat.Action {
    val intent = Intent(this, TrackerService::class.java).apply { this.action = action }
    val pendingIntent = PendingIntent.getService(
      this, requestCode, intent,
      PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )
    // L-3: icon 0 is intentional — no icon shown for notification actions (system uses text only)
    return NotificationCompat.Action(0, getString(labelRes), pendingIntent)
  }

  private fun createNotificationChannel() {
    val channel = NotificationChannel(
      CHANNEL_ID,
      getString(R.string.tracking_notification_channel_name),
      NotificationManager.IMPORTANCE_LOW
    )
    getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
  }

  companion object {
    private const val TAG = "TrackerService"
    private const val CHANNEL_ID = "tracker_channel"
    private const val REQUEST_PAUSE = 1
    private const val REQUEST_RESUME = 2
    private const val REQUEST_STOP = 3

    const val ACTION_START = "tracker.action.START"
    const val ACTION_PAUSE = "tracker.action.PAUSE"
    const val ACTION_RESUME = "tracker.action.RESUME"
    const val ACTION_STOP = "tracker.action.STOP"

    // M-2: set of valid action strings used to guard trySend in onStartCommand
    private val KNOWN_ACTIONS = setOf(ACTION_START, ACTION_PAUSE, ACTION_RESUME, ACTION_STOP)

    fun intent(context: Context, action: String): Intent =
      Intent(context, TrackerService::class.java).apply { this.action = action }
  }
}
