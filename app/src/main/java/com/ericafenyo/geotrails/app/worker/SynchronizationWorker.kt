/*
 * The MIT License (MIT)
 *
 * Copyright (C) 2021 Eric Afenyo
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

package com.ericafenyo.geotrails.app.worker

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkerParameters
import com.ericafenyo.geotrails.R

class SynchronizationWorker(
  private val context: Context,
  params: WorkerParameters,
) : CoroutineWorker(context, params) {

  override suspend fun doWork(): Result {
   return Result.success()
  }

  override suspend fun getForegroundInfo(): ForegroundInfo = context.getForegroundInfo()

  companion object {
    private val constraints
      get() = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    fun start(): OneTimeWorkRequest = OneTimeWorkRequestBuilder<SynchronizationWorker>()
      .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
      .setConstraints(constraints)
      .build()
  }
}

private const val notificationId = 86536
private const val notificationChannelID = "TRACKER_SYNCHRONIZATION_NOTIFICATION_CHANNEL"

private fun Context.buildNotification(): Notification {
  val channel = NotificationChannel(
    notificationChannelID,
    getString(R.string.synchronization_notification_channel_name),
    NotificationManager.IMPORTANCE_DEFAULT
  ).apply {
    description = getString(R.string.synchronization_notification_channel_description)
  }
  // Register the channel with the system
  val notificationManager: NotificationManager? =
    getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager

  notificationManager?.createNotificationChannel(channel)

  return NotificationCompat.Builder(this, notificationChannelID)
    .setSmallIcon(R.drawable.ic_sync)
    .setContentTitle(getString(R.string.synchronization_notification_title))
    .setPriority(NotificationCompat.PRIORITY_DEFAULT)
    .build()
}

fun Context.getForegroundInfo() = ForegroundInfo(notificationId, buildNotification())



