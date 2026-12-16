package com.example.treenikalenteri.ui

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument

// Reitit (route) merkkijonoina, kuten kurssin harjoituksissa.
private const val REITTI_PAIVA = "paiva"
private const val REITTI_TREENI = "treeni/{treeniId}"

@Composable
fun TreeniNavigation() {
    val navController = rememberNavController()

    // Yksi ViewModel molemmille näkymille. Se luodaan tässä NavHostin
    // ulkopuolella, joten se kuuluu Activitylle: se säilyy näytön käännön ja
    // näkymien välillä liikkumisen yli, ja tietonäkymä näkee saman ladatun listan.
    val treeniViewModel: TreeniViewModel = viewModel(factory = TreeniViewModel.Factory)

    NavHost(
        navController = navController,
        startDestination = REITTI_PAIVA
    ) {
        composable(REITTI_PAIVA) {
            PaivaScreen(
                viewModel = treeniViewModel,
                onTreeniClick = { treeniId ->
                    // Välitetään vain id, ei koko treeniä. Uri.encode varmuuden vuoksi.
                    navController.navigate("treeni/${Uri.encode(treeniId)}")
                }
            )
        }

        composable(
            route = REITTI_TREENI,
            arguments = listOf(navArgument("treeniId") { type = NavType.StringType })
        ) { backStackEntry ->
            val treeniId = backStackEntry.arguments?.getString("treeniId").orEmpty()
            TreeniDetailScreen(
                treeniId = treeniId,
                viewModel = treeniViewModel,
                onTakaisin = { navController.popBackStack() }
            )
        }
    }
}
