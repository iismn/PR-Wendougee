package app.geeflow.data.device.model

import kotlin.concurrent.Volatile
import kotlin.time.Clock

/** Opt-in device timing evidence. Enabled only for a diagnostic launch. */
object BrewTimingTrace {
    @Volatile
    var enabled: Boolean = false

    inline fun record(stage: String, details: () -> String) {
        if (enabled) println("WENDOUGEE_TIMING ${Clock.System.now().toEpochMilliseconds()} $stage ${details()}")
    }
}
