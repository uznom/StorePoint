package com.example.ui

import android.app.Application
import androidx.annotation.Keep
import androidx.lifecycle.SavedStateHandle

/**
 * Legacy compatibility bridge for reflective ViewModel instantiation targeting
 * `com.example.ui.StorePointViewModel`.
 *
 * Exposes both `(Application)` and `(Application, SavedStateHandle)` public constructors
 * annotated with [@Keep] so `AndroidViewModelFactory` and `SavedStateViewModelFactory`
 * always instantiate this class reliably across debug and minified builds.
 */
@Keep
class StorePointViewModel @Keep constructor(
    application: Application
) : com.munzo.storepoint.ui.StorePointViewModel(application) {

    @Keep
    constructor(
        application: Application,
        @Suppress("UNUSED_PARAMETER") savedStateHandle: SavedStateHandle
    ) : this(application)
}
