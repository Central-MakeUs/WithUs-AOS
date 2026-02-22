package com.widthus.app.utils

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

// 1. 전역 상태 관리 객체
object LoadingManager {
    var isLoading by mutableStateOf(false)
        private set

    fun show() {
        isLoading = true
    }

    fun hide() {
        isLoading = false
    }
}
