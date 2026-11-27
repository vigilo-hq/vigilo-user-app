package com.vigilo.passenger.ui.main

import junit.framework.TestCase.assertEquals
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test

class MainScreenViewModelTest {
    @Test
    fun defaultTab_isRadar() = runTest {
        val viewModel = MainScreenViewModel()
        assertEquals(0, viewModel.selectedTab.first())
    }

    @Test
    fun setTab_updatesSelectedTab() = runTest {
        val viewModel = MainScreenViewModel()
        viewModel.setTab(2)
        assertEquals(2, viewModel.selectedTab.first())
    }
}
