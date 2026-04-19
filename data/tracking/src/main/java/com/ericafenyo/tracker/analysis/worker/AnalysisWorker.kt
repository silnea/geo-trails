/*
 * The MIT License (MIT)
 *
 * Copyright (C) 2022 Eric Afenyo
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

package com.ericafenyo.tracker.analysis.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkRequest
import androidx.work.WorkerParameters
import com.ericafenyo.geotrails.logger.Logger
import com.ericafenyo.geotrails.network.analysis.AnalysisService
import com.ericafenyo.geotrails.network.analysis.AnalyzedTrailRequest
import com.ericafenyo.geotrails.network.analysis.Location
import com.ericafenyo.tracker.analysis.Analyser
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.koin.core.qualifier.named
import timber.log.Timber

class AnalysisWorker(
  private val context: Context,
  params: WorkerParameters,
) : CoroutineWorker(context, params), KoinComponent {
  private val ioDispatcher: CoroutineDispatcher by inject(named("io"))
  private val service: AnalysisService by inject()
  private val analyser: Analyser by inject()

  override suspend fun doWork(): Result = withContext(ioDispatcher) {
    Logger.debug(context, TAG, "doWork()")

    val successful = analyser.startAnalysis()

    if (successful) {
      val data = analyser.getAnalysedTrails()

      val request = data.map { trail ->
        AnalyzedTrailRequest(uuid = trail.uuid,
          calories = trail.calories,
          distance = trail.distance,
          startTime = trail.startTime,
          endTime = trail.endTime,
          duration = trail.duration,
          speed = trail.speed,
          locations = trail.traces.map { trace ->
            Location(
              timezone = trace.timezone,
              writeTime = trace.writeTime,
              latitude = trace.location.latitude,
              longitude = trace.location.longitude,

              altitude = trace.location.altitude,
              time = trace.location.time,
              speed = trace.location.speed,
              accuracy = trace.location.accuracy,
              bearing = trace.location.bearing,
            )
          })
      }
      Timber.d("The graphql request: $request")
      service.synchronize(request)
    }

    Result.success()
  }

  companion object {
    private const val TAG: String = "AnalysisWorker"

    val request: WorkRequest = OneTimeWorkRequestBuilder<AnalysisWorker>().build()
  }
}
