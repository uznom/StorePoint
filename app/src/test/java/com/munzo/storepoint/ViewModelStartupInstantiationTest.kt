package com.munzo.storepoint

import android.os.Looper
import androidx.lifecycle.SavedStateViewModelFactory
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import com.munzo.storepoint.ui.StorePointViewModel
import org.junit.After
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ViewModelStartupInstantiationTest {

    @Before
    fun setUp() {
        StorePointRobolectricHarness.resetAppState()
    }

    @After
    fun tearDown() {
        StorePointRobolectricHarness.resetAppState()
    }

    @Test
    fun legacyExampleStorePointViewModel_instantiatesViaAndroidAndSavedStateFactories() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()

        val defaultVm = ViewModelProvider(activity)[com.example.ui.StorePointViewModel::class.java]
        assertNotNull(defaultVm)

        val androidFactoryVm = ViewModelProvider.AndroidViewModelFactory
            .getInstance(activity.application)
            .create(com.example.ui.StorePointViewModel::class.java)
        assertNotNull(androidFactoryVm)

        val savedStateVm = ViewModelProvider(
            ViewModelStore(),
            SavedStateViewModelFactory(activity.application, activity)
        )[com.example.ui.StorePointViewModel::class.java]
        assertNotNull(savedStateVm)

        controller.pause().stop().destroy()
    }

    @Test
    fun primaryStorePointViewModel_instantiatesViaAndroidAndSavedStateFactories() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()

        val androidFactoryVm = ViewModelProvider.AndroidViewModelFactory
            .getInstance(activity.application)
            .create(StorePointViewModel::class.java)
        assertNotNull(androidFactoryVm)

        val savedStateVm = ViewModelProvider(
            ViewModelStore(),
            SavedStateViewModelFactory(activity.application, activity)
        )[StorePointViewModel::class.java]
        assertNotNull(savedStateVm)

        StorePointRobolectricHarness.waitUntilCondition(label = "Primary VM database ready") {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            savedStateVm.isDatabaseReady.value
        }
        controller.pause().stop().destroy()
    }

    @Test
    fun mainActivity_coldLaunchCompletesPreflightAndReachesReadyState() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        StorePointRobolectricHarness.waitUntilCondition(timeoutMs = 10_000L, label = "MainActivity preflight completes") {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            val vm = ViewModelProvider(activity)[StorePointViewModel::class.java]
            vm.isDatabaseReady.value
        }
        controller.pause().stop().destroy()
    }
}
