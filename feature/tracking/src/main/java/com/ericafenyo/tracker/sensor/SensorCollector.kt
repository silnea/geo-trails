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

package com.ericafenyo.tracker.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.ericafenyo.geotrails.repositories.sensor.SensorRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Collects multi-modal sensor data during an active trip and persists it to the database.
 *
 * ## Accelerometer (paper's primary sensor)
 * Uses [Sensor.TYPE_LINEAR_ACCELERATION] (gravity already removed by the OS).
 * Event-driven collection — a reading is saved only when BOTH conditions are met:
 *  - The change in magnitude from the previous sample is ≥ [ACCEL_THRESHOLD_M_S2] (1 m/s²)
 *  - At least [ACCEL_MIN_INTERVAL_MS] (1 000 ms) has elapsed since the last saved reading
 *
 * ## Supplementary sensors (for future research)
 * Gyroscope, barometer, magnetometer, gravity, and rotation vector are collected at a
 * fixed low rate (~1 Hz) using a software time gate of [SUPPLEMENTARY_MIN_INTERVAL_MS].
 * These are not used in the initial Random Forest classifier but are stored for extended
 * model experiments.
 *
 * GPS readings are handled separately by [com.ericafenyo.tracker.location.LocationUpdatesAction]
 * via FusedLocationProviderClient.
 *
 * @param sensorRepository Domain interface — :feature:tracking no longer imports :database (M-8).
 * @param scope The coroutine scope that owns these sensor coroutines. Pass the service's
 *   lifecycleScope so that coroutines are cancelled automatically when the service ends (C-7).
 *   An independent scope would survive if [stop] is skipped (e.g. on a crash), leaking sensors.
 */
class SensorCollector(
  context: Context,
  private val tripId: String,
  // M-8: SensorRepository replaces direct AccelerometerReadingDao + SensorReadingDao imports
  private val sensorRepository: SensorRepository,
  // C-7: caller-provided scope — coroutines are children of the service scope
  private val scope: CoroutineScope,
) {
  private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

  // Accelerometer gate state
  private var lastAccelMagnitude = 0f
  private var lastAccelSavedAt = 0L

  // Supplementary sensor gate: last save time per sensor type
  private val lastSupplementarySavedAt = mutableMapOf<String, Long>()

  private val listener = object : SensorEventListener {
    override fun onSensorChanged(event: SensorEvent) {
      val timestamp = System.currentTimeMillis()
      when (event.sensor.type) {
        Sensor.TYPE_LINEAR_ACCELERATION -> handleAccelerometer(event, timestamp)
        Sensor.TYPE_GYROSCOPE -> handleSupplementary(
          event, timestamp, SensorRepository.TYPE_GYROSCOPE,
          event.values[0], event.values[1], event.values[2], null
        )
        Sensor.TYPE_PRESSURE -> handleSupplementary(
          event, timestamp, SensorRepository.TYPE_PRESSURE,
          event.values[0], null, null, null
        )
        Sensor.TYPE_MAGNETIC_FIELD -> handleSupplementary(
          event, timestamp, SensorRepository.TYPE_MAGNETIC_FIELD,
          event.values[0], event.values[1], event.values[2], null
        )
        Sensor.TYPE_GRAVITY -> handleSupplementary(
          event, timestamp, SensorRepository.TYPE_GRAVITY,
          event.values[0], event.values[1], event.values[2], null
        )
        Sensor.TYPE_ROTATION_VECTOR -> handleSupplementary(
          event, timestamp, SensorRepository.TYPE_ROTATION_VECTOR,
          event.values[0], event.values[1], event.values[2],
          if (event.values.size >= 4) event.values[3] else null
        )
      }
    }

    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
  }

  fun start() {
    registerSensor(Sensor.TYPE_LINEAR_ACCELERATION)
    registerSensor(Sensor.TYPE_GYROSCOPE)
    registerSensor(Sensor.TYPE_PRESSURE)
    registerSensor(Sensor.TYPE_MAGNETIC_FIELD)
    registerSensor(Sensor.TYPE_GRAVITY)
    registerSensor(Sensor.TYPE_ROTATION_VECTOR)
  }

  fun stop() {
    sensorManager.unregisterListener(listener)
  }

  private fun registerSensor(type: Int) {
    val sensor = sensorManager.getDefaultSensor(type) ?: return
    sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL)
  }

  private fun handleAccelerometer(event: SensorEvent, timestamp: Long) {
    val x = event.values[0]
    val y = event.values[1]
    val z = event.values[2]
    val magnitude = sqrt(x * x + y * y + z * z)
    val delta = abs(magnitude - lastAccelMagnitude)
    val elapsed = timestamp - lastAccelSavedAt

    if (delta >= ACCEL_THRESHOLD_M_S2 && elapsed >= ACCEL_MIN_INTERVAL_MS) {
      lastAccelMagnitude = magnitude
      lastAccelSavedAt = timestamp
      scope.launch {
        sensorRepository.insertAccelerometerReading(
          tripId = tripId,
          timestamp = timestamp,
          x = x,
          y = y,
          z = z,
        )
      }
    }
  }

  private fun handleSupplementary(
    event: SensorEvent,
    timestamp: Long,
    sensorType: String,
    x: Float?,
    y: Float?,
    z: Float?,
    w: Float?,
  ) {
    val lastSaved = lastSupplementarySavedAt[sensorType] ?: 0L
    if (timestamp - lastSaved < SUPPLEMENTARY_MIN_INTERVAL_MS) return

    lastSupplementarySavedAt[sensorType] = timestamp
    scope.launch {
      sensorRepository.insertSensorReading(
        tripId = tripId,
        timestamp = timestamp,
        sensorType = sensorType,
        x = x,
        y = y,
        z = z,
        w = w,
      )
    }
  }

  companion object {
    /** Minimum magnitude change (m/s²) to trigger an accelerometer save. */
    private const val ACCEL_THRESHOLD_M_S2 = 1f

    /** Minimum interval between accelerometer saves (ms). */
    private const val ACCEL_MIN_INTERVAL_MS = 1_000L

    /** Minimum interval between supplementary sensor saves — ~1 Hz. */
    private const val SUPPLEMENTARY_MIN_INTERVAL_MS = 1_000L
  }
}
