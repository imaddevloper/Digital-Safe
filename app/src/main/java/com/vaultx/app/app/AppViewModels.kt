package com.vaultx.app.app

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory

@Composable
inline fun <reified VM : ViewModel> appViewModel(crossinline create: (VaultXApplication) -> VM): VM {
    val app = LocalContext.current.applicationContext as VaultXApplication
    return viewModel(factory = viewModelFactory { initializer { create(app) } })
}
