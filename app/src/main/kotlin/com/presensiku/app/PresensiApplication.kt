package com.presensiku.app

import android.app.Application
import com.presensiku.app.data.AppContainer

/** Aplikasi Android; container dependensi dipasang di sini. */
class PresensiApplication : Application() {
    val container: AppContainer by lazy(LazyThreadSafetyMode.NONE) {
        AppContainer(this)
    }
}
