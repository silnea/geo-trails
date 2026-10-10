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

package com.ericafenyo.geotrails.app.navigation

import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.ericafenyo.geotrails.R
import com.ericafenyo.geotrails.presentation.trail.TrailsNavigation
import com.ericafenyo.geotrails.presentation.trail.trailsGraph
import com.ericafenyo.geotrails.presentation.trail.details.TrailDetailsNavigation
import com.ericafenyo.geotrails.presentation.trail.details.trailDetailsGraph
import com.ericafenyo.geotrails.presentation.auth.login.LoginNavigation
import com.ericafenyo.geotrails.presentation.auth.login.loginGraph
import com.ericafenyo.geotrails.presentation.dashboard.DashboardNavigation
import com.ericafenyo.geotrails.presentation.dashboard.dashboardGraph
import com.ericafenyo.geotrails.presentation.diary.EditTrailNavigation
import com.ericafenyo.geotrails.presentation.diary.editTrailGraph
import com.ericafenyo.geotrails.presentation.explore.ExploreNavigation
import com.ericafenyo.geotrails.presentation.explore.exploreGraph
import com.ericafenyo.geotrails.presentation.tracking.MapNavigation
import com.ericafenyo.geotrails.presentation.tracking.mapGraph
import com.ericafenyo.geotrails.presentation.profile.ProfileNavigation
import com.ericafenyo.geotrails.presentation.profile.profileGraph

@Composable
fun NavigationHost(
  modifier: Modifier = Modifier,
  navController: NavHostController = rememberNavController(),
  startDestination: String = DashboardNavigation.ROUTE
) {
  NavHost(
    navController = navController,
    startDestination = startDestination,
    modifier = modifier
  ) {
    dashboardGraph()
    trailsGraph(
      navigateToDetails = { trailId ->
        navController.navigate(TrailDetailsNavigation.createRoute(trailId))
      }
    )
    trailDetailsGraph(onBackPressed = { navController.popBackStack() })
    profileGraph(
      navigateToSettings = {

      },
      navigateToLogin = {
        navController.navigate(LoginNavigation.ROUTE)
      },
      onLogout = {
        navController.navigate(LoginNavigation.ROUTE) {
          popUpTo(navController.graph.id) { inclusive = true }
        }
      }
    )
    loginGraph(onLoginSuccess = {
      navController.navigate(DashboardNavigation.ROUTE) {
        popUpTo(LoginNavigation.ROUTE) { inclusive = true }
      }
    })
    mapGraph(
      onNavigateToEditTrail = { tripId ->
        navController.navigate(EditTrailNavigation.createRoute(tripId))
      }
    )
    editTrailGraph(
      onSaveComplete = {
        navController.navigate(TrailsNavigation.ROUTE) {
          popUpTo(MapNavigation.ROUTE) { inclusive = true }
        }
      },
      onBackPressed = { navController.popBackStack() },
    )
    exploreGraph { navController.navigate(MapNavigation.ROUTE) }
  }
}

val bottomNavigationItems = listOf(
  NavigationDestination(
    route = DashboardNavigation.ROUTE,
    activeIcon = R.drawable.ic_chart_pie,
    inactiveIcon = R.drawable.ic_chart_pie,
    label = R.string.title_dashboard
  ),

  NavigationDestination(
    route = ExploreNavigation.ROUTE,
    activeIcon = R.drawable.ic_explore,
    inactiveIcon = R.drawable.ic_explore,
    label = R.string.title_explore
  ),

  NavigationDestination(
    route = TrailsNavigation.ROUTE,
    activeIcon = R.drawable.ic_feed,
    inactiveIcon = R.drawable.ic_feed,
    label = R.string.title_diary
  ),

  NavigationDestination(
    route = ProfileNavigation.ROUTE,
    activeIcon = R.drawable.ic_user,
    inactiveIcon = R.drawable.ic_user,
    label = R.string.title_profile
  )
)

data class NavigationDestination(
  val route: String,
  val activeIcon: Int,
  val inactiveIcon: Int,
  val label: Int
)

class BottomNavigation(private val navController: NavHostController) {
  fun navigateTo(destination: NavigationDestination) {
    navController.navigate(destination.route) {

      popUpTo(navController.graph.findStartDestination().id) {
        saveState = true
      }

      launchSingleTop = true

      restoreState = true
    }
  }
}

@Composable
fun BottomNavigationBar(
  modifier: Modifier = Modifier,
  currentDestination: NavDestination?,
  onItemClicked: (NavigationDestination) -> Unit,
) {

  NavigationBar(
    modifier = modifier,
    containerColor = MaterialTheme.colorScheme.background,
  ) {

    bottomNavigationItems.forEach { item ->
      val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true

      NavigationBarItem(
        selected = false,
        icon = {
          Icon(
            painter = if (selected) {
              painterResource(id = item.activeIcon)
            } else {
              painterResource(id = item.inactiveIcon)
            },
            contentDescription = null
          )
        },
        onClick = { onItemClicked(item) }
      )
    }
  }
}

//@Preview
//@Composable
//fun BottomNavigationBarPreview() {
//  BottomNavigationBar(onItemClicked = {}, currentDestination = null)
//}
