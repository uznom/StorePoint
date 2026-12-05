package com.munzo.storepoint.util

import com.munzo.storepoint.BuildConfig

/**
 * Single source of truth for the app version shown in the UI and used by the in-app
 * update flow (H5). Synchronized dynamically from `versionName` in app/build.gradle.kts.
 */
val APP_VERSION: String
    get() = BuildConfig.VERSION_NAME.trim().removePrefix("v").removePrefix("V")

/** Canonical v-prefixed version tag (e.g., "v1.0.2.6"). */
val APP_VERSION_TAG: String
    get() = "v$APP_VERSION"

/** Canonical human-readable version display label (e.g., "Version v1.0.2.6"). */
val APP_VERSION_DISPLAY: String
    get() = "Version $APP_VERSION_TAG"