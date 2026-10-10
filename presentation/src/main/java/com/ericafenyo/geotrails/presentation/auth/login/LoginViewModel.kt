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

package com.ericafenyo.geotrails.presentation.auth.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ericafenyo.geotrails.presentation.R
import com.ericafenyo.geotrails.domain.interactor.account.AuthenticateInteractor
import com.ericafenyo.geotrails.flux.ActionDispatcher
import com.ericafenyo.geotrails.domain.model.Credentials
import com.ericafenyo.geotrails.domain.model.HttpException
import com.ericafenyo.geotrails.presentation.shared.ui.UIState
import com.ericafenyo.geotrails.domain.model.isNotFound
import com.ericafenyo.geotrails.domain.model.isUnauthorized
import com.ericafenyo.geotrails.presentation.shared.ui.components.dialog.AlertMessage
import com.ericafenyo.geotrails.presentation.auth.login.LoginAction.Authenticate
import com.ericafenyo.geotrails.util.NetworkUtils
import com.ericafenyo.geotrails.domain.base.Result
import com.ericafenyo.geotrails.domain.base.getOrElse
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import timber.log.Timber

class LoginViewModel constructor(
  private val networkUtils: NetworkUtils,
  private val authenticateInteractor: AuthenticateInteractor,
  private val credentialsManager: com.ericafenyo.geotrails.domain.model.CredentialsManager
) : ViewModel(), ActionDispatcher<LoginAction> {
  // Messages
  private val _message = MutableStateFlow<AlertMessage?>(null)
  val message: StateFlow<AlertMessage?> get() = _message

  // States
  private val _state = MutableStateFlow(UIState())
  val state: StateFlow<UIState> = _state.asStateFlow()

  override fun dispatch(action: LoginAction) {
    when (action) {
      is Authenticate -> authenticate(email = action.email, password = action.password)
    }
  }

  private fun authenticate(email: String, password: String) {
    Timber.tag("DEBUGGING_LOG").i("This is authenticate: $email, $password")
    viewModelScope.launch {
      // Check for internet connectivity
      if (!networkUtils.hasNetworkConnection()) {
        _message.value = AlertMessage(
          titleId = R.string.msg_no_connection_title,
          messageId = R.string.msg_no_connection_message
        )
        return@launch
      }

      // Start with a loading state
      _state.value = UIState(loading = true)
      authenticateInteractor.invoke(email to password).also { result ->
        when (result) {
          is Result.Success -> {
            credentialsManager.saveCredentials(result.getOrElse { Credentials() })
            _state.value = UIState(success = true)
          }
          is Result.Error -> {
            _state.value = UIState(error = true)
            handleLoginErrors(result.exception)
          }
        }
      }
    }
  }

  private fun handleLoginErrors(exception: Exception) {
    if (exception is HttpException) {
      when {
        exception.isUnauthorized() || exception.isNotFound() -> {
          _message.value = AlertMessage(
            titleId = R.string.label_oops,
            messageId = R.string.error_wrong_login_credentials
          )
        }
      }
    } else {
      _message.value = AlertMessage(
        titleId = R.string.msg_no_connection_title,
        messageId = R.string.msg_no_connection_message
      )
    }
  }
}
