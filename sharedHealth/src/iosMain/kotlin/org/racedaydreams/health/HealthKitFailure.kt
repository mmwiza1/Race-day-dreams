package org.racedaydreams.health

import platform.HealthKit.HKErrorAuthorizationNotDetermined
import platform.HealthKit.HKErrorDatabaseInaccessible

/**
 * What a failed HealthKit read means for the person. Only these two causes are disclosed; refused
 * read access is not one of them, because Apple returns an empty result instead.
 */
internal fun healthReadFailure(code: Long): HealthReadFailure =
    when (code) {
        HKErrorDatabaseInaccessible ->
            HealthReadFailure(
                HealthSyncFailure.PROVIDER_UNAVAILABLE,
                "Apple Health is closed while the iPhone is locked. Unlock it and try again. Nothing already imported was changed.",
            )
        HKErrorAuthorizationNotDetermined ->
            HealthReadFailure(
                HealthSyncFailure.PROVIDER_ERROR,
                "Apple Health access has not been requested yet. Use Request access and import. Nothing already imported was changed.",
            )
        else ->
            HealthReadFailure(
                HealthSyncFailure.PROVIDER_ERROR,
                "Apple Health did not complete the read. Try again. Nothing already imported was changed.",
            )
    }
