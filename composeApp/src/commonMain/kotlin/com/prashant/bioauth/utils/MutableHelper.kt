package com.prashant.bioauth.utils

import kotlinx.coroutines.flow.MutableStateFlow

object MutableHelper {
    inline fun <T> MutableStateFlow<T>.update(transform: (T) -> T) {
        value = transform(value)
    }
}
