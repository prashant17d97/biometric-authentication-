package com.prashant.bioauth

import android.app.Application
import app.biometric.authenticate.utils.ContextProvider.registerBiometricContext

class BioAuthApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        registerBiometricContext()
    }
}
