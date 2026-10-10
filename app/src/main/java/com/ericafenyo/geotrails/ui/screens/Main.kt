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

package com.ericafenyo.geotrails.ui.screens

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FabPosition
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.ericafenyo.geotrails.domain.model.CredentialsManager
import com.ericafenyo.geotrails.ui.navigation.BottomNavigation
import com.ericafenyo.geotrails.ui.navigation.BottomNavigationBar
import com.ericafenyo.geotrails.ui.navigation.NavigationHost
import com.ericafenyo.geotrails.presentation.auth.login.LoginNavigation
import com.ericafenyo.geotrails.presentation.dashboard.DashboardNavigation
import org.koin.compose.koinInject

@Composable
fun MainContent() {
  val credentialsManager: CredentialsManager = koinInject()
  val startDestination by produceState<String?>(initialValue = null) {
    value = if (credentialsManager.hasValidCredentials()) {
      DashboardNavigation.ROUTE
    } else {
      LoginNavigation.ROUTE
    }
  }

  if (startDestination == null) return

  val navController = rememberNavController()
  val bottomNavigation = remember(navController) {
    BottomNavigation(navController)
  }
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentDestination = navBackStackEntry?.destination
  val isLoginScreen = currentDestination?.route == LoginNavigation.ROUTE
  Scaffold(
    floatingActionButtonPosition = FabPosition.Center,
    bottomBar = {
      if (!isLoginScreen) {
        BottomNavigationBar(currentDestination = currentDestination, onItemClicked = { destination ->
          bottomNavigation.navigateTo(destination)
        })
      }
    }
  ) { padding ->

    /*
     * This is where all the screens  are inflated.
     */
    NavigationHost(
      navController = navController,
      startDestination = startDestination!!,
      modifier = Modifier.padding(padding)
    )
  }
}
