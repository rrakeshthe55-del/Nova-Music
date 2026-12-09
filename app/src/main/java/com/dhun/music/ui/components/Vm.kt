package com.dhun.music.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dhun.music.DhunApplication

/** Builds a ViewModel with the app graph, without a DI library. */
@Composable
inline fun <reified VM : ViewModel> rememberVm(crossinline create: (DhunApplication) -> VM): VM {
    val app = LocalContext.current.applicationContext as DhunApplication
    return viewModel(
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = create(app) as T
        }
    )
}
