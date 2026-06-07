package com.stilbon.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.stilbon.app.ui.screens.CompressScreen
import com.stilbon.app.ui.screens.HomeScreen
import com.stilbon.app.ui.screens.ImageToPdfScreen
import com.stilbon.app.ui.screens.MergeScreen
import com.stilbon.app.ui.screens.PdfToImageScreen
import com.stilbon.app.ui.screens.SplitScreen
import com.stilbon.app.ui.theme.StilbonTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            StilbonTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()
                    NavHost(
                        navController = navController, 
                        startDestination = "home"
                    ) {
                        composable("home") {
                            HomeScreen(
                                onNavigateToCompress = { navController.navigate("compress") },
                                onNavigateToImageToPdf = { navController.navigate("image_to_pdf") },
                                onNavigateToPdfToImage = { navController.navigate("pdf_to_image") },
                                onNavigateToMerge = { navController.navigate("merge") },
                                onNavigateToSplit = { navController.navigate("split") }
                            )
                        }
                        composable("compress") {
                            CompressScreen(onBack = { navController.popBackStack() })
                        }
                        composable("image_to_pdf") {
                            ImageToPdfScreen(onBack = { navController.popBackStack() })
                        }
                        composable("pdf_to_image") {
                            PdfToImageScreen(onBack = { navController.popBackStack() })
                        }
                        composable("merge") {
                            MergeScreen(onBack = { navController.popBackStack() })
                        }
                        composable("split") {
                            SplitScreen(onBack = { navController.popBackStack() })
                        }
                    }
                }
            }
        }
    }
}
