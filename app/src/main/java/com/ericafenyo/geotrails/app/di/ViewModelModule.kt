/*
 * The MIT License (MIT)
 *
 * Copyright (C) 2020 Eric Afenyo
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

package com.ericafenyo.geotrails.app.di

import com.ericafenyo.geotrails.domain.interactor.settings.GetThemeInteractor
import com.ericafenyo.geotrails.domain.interactor.settings.ObserveThemeInteractor
import com.ericafenyo.geotrails.domain.interactor.settings.SetThemeUseCase
import com.ericafenyo.geotrails.app.MainActivityViewModel
import com.ericafenyo.geotrails.app.SharedViewModel
import com.ericafenyo.geotrails.presentation.auth.AuthenticationViewModel
import com.ericafenyo.geotrails.presentation.auth.verify.VerifyAccountViewModel
import com.ericafenyo.geotrails.presentation.trail.TrailViewModel
import com.ericafenyo.geotrails.presentation.trail.details.TrailDetailsViewModel
import com.ericafenyo.geotrails.presentation.auth.login.LoginViewModel
import com.ericafenyo.geotrails.presentation.dashboard.DashboardViewModel
import com.ericafenyo.geotrails.presentation.diary.DiaryViewModel
import com.ericafenyo.geotrails.presentation.diary.EditTrailViewModel
import com.ericafenyo.geotrails.presentation.tracking.TrackerViewModel
import com.ericafenyo.geotrails.presentation.photo.PhotosViewModel
import com.ericafenyo.geotrails.presentation.profile.ProfileViewModel
import com.ericafenyo.geotrails.util.NetworkUtils
import org.koin.core.qualifier.named
import org.koin.dsl.module
import org.koin.core.module.dsl.viewModel

val viewModelModule = module {
  single { GetThemeInteractor(get(named("default")), get()) }
  single { ObserveThemeInteractor(get(named("default")), get()) }
  factory { SetThemeUseCase(get(), get(named("io"))) }
  single { NetworkUtils(get()) }

  viewModel { MainActivityViewModel(get(), get(), get(), get()) }
  viewModel { SharedViewModel() }
  viewModel { AuthenticationViewModel() }
  viewModel { VerifyAccountViewModel() }
  viewModel { TrailViewModel(get(), get()) }
  viewModel { TrailDetailsViewModel(get(), get()) }
  viewModel { LoginViewModel(get(), get(), get()) }
  viewModel { DashboardViewModel() }
  viewModel { DiaryViewModel(get()) }
  viewModel { EditTrailViewModel(get(), get(), get()) }
  viewModel { TrackerViewModel(get(), get(), get()) }
  viewModel { PhotosViewModel(get(), get()) }
  viewModel { ProfileViewModel(get(), get(), get(), get(), get()) }
}
