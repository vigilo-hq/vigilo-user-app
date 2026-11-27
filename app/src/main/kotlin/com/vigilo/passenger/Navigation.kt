package com.vigilo.passenger

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import com.vigilo.passenger.ui.main.MainScreen
import com.vigilo.passenger.ui.main.MainScreenViewModel

@Composable
fun MainNavigation(viewModel: MainScreenViewModel = viewModel()) {
    MainScreen(viewModel = viewModel)
}
