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

package com.ericafenyo.geotrails.infrastructure.adventure.remote

import com.ericafenyo.geotrails.infrastructure.shared.network.ApiResource
import com.ericafenyo.geotrails.infrastructure.shared.network.ApiResourceData
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// --- Request DTOs ---

@Serializable
data class AdventureRequest(
  val uuid: String,
  val title: String,
  val description: String,
  val altitude: Double,
  val calories: Int,
  val distance: Double,
  val duration: Long,
  @SerialName("start_time") val startTime: String,
  @SerialName("end_time") val endTime: String,
  val speed: Double,
  @SerialName("transport_mode") val transportMode: String,
  val polyline: String,
  val image: String,
  val locations: List<LocationRequest>,
)

@Serializable
data class LocationRequest(
  val latitude: Double,
  val longitude: Double,
  val altitude: Double,
  val time: Long,
  val speed: Double,
  val accuracy: Double,
  val bearing: Double,
  val timezone: String,
  @SerialName("write_time") val writeTime: Double,
)

@Serializable
data class UpdateAdventureRequest(
  val title: String? = null,
  val description: String? = null,
  val image: String? = null,
  @SerialName("transport_mode") val transportMode: String? = null,
)

// --- Response DTOs ---

@Serializable
data class BatchResultResponse(
  val created: Int,
  val duplicates: Int,
)

@Serializable
data class AdventureSummaryResponse(
  val uuid: String,
  val title: String,
  val description: String,
  val altitude: Double,
  val calories: Int,
  val distance: Double,
  val duration: Long,
  val speed: Double,
  @SerialName("transport_mode") val transportMode: String,
  val polyline: String,
  val image: String,
  @SerialName("start_time") val startTime: String,
  @SerialName("end_time") val endTime: String,
  @SerialName("created_at") val createdAt: String,
)

@Serializable
data class AdventureDetailResponse(
  val uuid: String,
  val title: String,
  val description: String,
  val altitude: Double,
  val calories: Int,
  val distance: Double,
  val duration: Long,
  val speed: Double,
  @SerialName("transport_mode") val transportMode: String,
  val polyline: String,
  val image: String,
  @SerialName("start_time") val startTime: String,
  @SerialName("end_time") val endTime: String,
  @SerialName("created_at") val createdAt: String,
  @SerialName("updated_at") val updatedAt: String = "",
  val locations: List<LocationResponse> = emptyList(),
)

@Serializable
data class LocationResponse(
  val latitude: Double,
  val longitude: Double,
  val altitude: Double,
  val time: Long,
  val speed: Double,
  val accuracy: Double,
  val bearing: Double,
)

@Serializable
data class PaginationMeta(
  val total: Int,
  val page: Int,
  val limit: Int,
)

@Serializable
data class PaginatedAdventureResponse(
  val data: List<ApiResourceData<AdventureSummaryResponse>>,
  val meta: PaginationMeta,
)
