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

package com.ericafenyo.geotrails.domain

import com.ericafenyo.geotrails.domain.account.AuthenticateInteractor
import com.ericafenyo.geotrails.domain.account.AuthenticatedUserInteractor
import com.ericafenyo.geotrails.domain.trail.GetTrailStatsInteractor
import com.ericafenyo.geotrails.domain.trail.SaveTrailInteractor
import com.ericafenyo.geotrails.domain.trail.TrailInteractor
import com.ericafenyo.geotrails.domain.trail.TrailsInteractor
import com.ericafenyo.geotrails.domain.trail.LoadTrailsInteractor
import com.ericafenyo.geotrails.domain.trail.UpdateTrailsInteractor
import com.ericafenyo.geotrails.domain.authentication.UserAuthenticationStatusImpl
import com.ericafenyo.geotrails.domain.photo.SavePhotoInteractor
import com.ericafenyo.geotrails.domain.settings.ObserveSettingsInteractor
import com.ericafenyo.geotrails.domain.settings.UpdateSettingsInteractor
import com.ericafenyo.geotrails.domain.tracking.GetTripSummaryInteractor
import com.ericafenyo.geotrails.domain.tracking.LabelTripInteractor
import com.ericafenyo.geotrails.domain.tracking.ObserveActiveTripInteractor
import com.ericafenyo.geotrails.domain.tracking.ObserveElapsedTimeInteractor
import com.ericafenyo.geotrails.domain.tracking.StartTripInteractor
import com.ericafenyo.geotrails.domain.tracking.StopTripInteractor
import com.ericafenyo.geotrails.domain.user.AddUserInteractor
import com.ericafenyo.geotrails.model.Credentials
import com.ericafenyo.geotrails.model.UserAuthenticationStatus
import org.koin.core.qualifier.named
import org.koin.dsl.module

val domainModule = module {
  single<UserAuthenticationStatus> { UserAuthenticationStatusImpl(get(), get(named("io"))) }
  single { AuthenticateInteractor(get(), get()) }
  single { AuthenticatedUserInteractor(get(), Credentials(), get()) }
  factory { TrailInteractor(get(), get(named("io"))) }
  factory { TrailsInteractor(get(), get(named("io"))) }
  factory { GetTrailStatsInteractor(get(), get(named("io"))) }
  factory { SaveTrailInteractor(get(), get(named("io"))) }
  factory { GetTripSummaryInteractor(get(), get(named("io"))) }
  factory { LoadTrailsInteractor(get(), get(named("io"))) }
  factory { UpdateTrailsInteractor(get(), get(named("io"))) }
  factory { SavePhotoInteractor(get(), get(named("io"))) }
  single { ObserveSettingsInteractor(get(named("io")), get()) }
  single { UpdateSettingsInteractor(get(named("io")), get()) }
  single { AddUserInteractor(get(), get()) }
  factory { StartTripInteractor(get(), get(named("io"))) }
  factory { StopTripInteractor(get(), get(named("io"))) }
  factory { LabelTripInteractor(get(), get(named("io"))) }
  single { ObserveActiveTripInteractor(get(), get(named("io"))) }
  single { ObserveElapsedTimeInteractor(get(), get(named("io"))) }
}
