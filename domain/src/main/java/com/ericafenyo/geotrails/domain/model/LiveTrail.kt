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

package com.ericafenyo.geotrails.domain.model

import java.time.Instant

/**
 * A trip is a single recording session from start to stop.
 * Raw sensor data (GPS, accelerometer, extended sensors) is attached to a trip.
 * After the trip ends the user labels it with a [TransportMode].
 */
data class LiveTrail(
    val id: String,
    val userId: String,
    val status: TripStatus,
    val transportMode: TransportMode?,
    val startTime: Instant,
    val endTime: Instant?,
)

enum class TripStatus {
    /** Sensors are actively recording. */
    RECORDING,
    /** Recording stopped, waiting for user label. */
    COMPLETED,
    /** Sensor data uploaded to server. */
    SYNCED,
    /** Server has processed and classified the trip. */
    ANALYZED,
}
