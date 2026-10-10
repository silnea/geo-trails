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
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface AdventureApi {

  @POST("v1/adventures")
  suspend fun createAdventures(
    @Body adventures: List<AdventureRequest>,
  ): ApiResource<BatchResultResponse>

  @GET("v1/adventures")
  suspend fun getAdventures(
    @Query("page") page: Int = 1,
    @Query("limit") limit: Int = 20,
  ): PaginatedAdventureResponse

  @GET("v1/adventures/{id}")
  suspend fun getAdventure(
    @Path("id") id: String,
  ): ApiResource<AdventureDetailResponse>

  @PATCH("v1/adventures/{id}")
  suspend fun updateAdventure(
    @Path("id") id: String,
    @Body body: UpdateAdventureRequest,
  ): ApiResource<AdventureDetailResponse>
}
