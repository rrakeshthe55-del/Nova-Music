package com.dhun.music.ui.components

import androidx.compose.runtime.Composable
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel

/** Hilt-backed ViewModel for a screen. */
@Composable
inline fun <reified VM : ViewModel> rememberVm(): VM = hiltViewModel()
