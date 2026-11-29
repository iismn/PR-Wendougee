package app.geeflow.app.screensaver

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.geeflow.data.device.DeviceControllerProvider
import app.geeflow.data.device.DeviceRepository
import app.geeflow.data.device.model.DeviceState
import app.geeflow.data.user.model.TemperatureUnit
import app.geeflow.domain.device.usecase.ObserveDeviceStateUseCase
import app.geeflow.domain.user.usecase.GetBrewingPreferencesUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import org.koin.compose.koinInject
import kotlin.math.roundToInt

internal data class ScreensaverMachine(
    val name: String? = null,
    val connection: DeviceState.ConnectionStatus = DeviceState.ConnectionStatus.Disconnected,
    val status: DeviceState.BrewStatus = DeviceState.BrewStatus.Idle,
    val hasError: Boolean = false,
    val brewBoilerTemp: Int? = null,
    val unit: TemperatureUnit = TemperatureUnit.CELSIUS,
)

@OptIn(ExperimentalCoroutinesApi::class)
@Composable
internal fun rememberScreensaverMachine(): ScreensaverMachine {
    val provider = koinInject<DeviceControllerProvider>()
    val devices = koinInject<DeviceRepository>()
    val observeDeviceState = koinInject<ObserveDeviceStateUseCase>()
    val brewingPreferences = koinInject<GetBrewingPreferencesUseCase>()
    val machine by remember(provider, devices, observeDeviceState, brewingPreferences) {
        combine(provider.currentDeviceId, devices.devices) { current, available ->
            val device = available.firstOrNull { it.id == current } ?: available.firstOrNull { it.isLastUsed }
            current to device
        }.distinctUntilChanged().flatMapLatest { (current, device) ->
            val disconnected = ScreensaverMachine(name = device?.name)
            if (device == null || device.id != current) flowOf(disconnected)
            else observeDeviceState(device.id)
                .map { state ->
                    val connected = state.connectionStatus == DeviceState.ConnectionStatus.Connected
                    ScreensaverMachine(
                        name = device.name,
                        connection = state.connectionStatus,
                        status = state.brewStatus,
                        hasError = connected && state.hasError,
                        brewBoilerTemp = state.brewBoilerTemp?.takeIf { connected && it.isFinite() }?.roundToInt(),
                    )
                }
                .distinctUntilChanged()
                .combine(brewingPreferences()) { status, preferences -> status.copy(unit = preferences.temperatureUnit) }
                .onStart { emit(disconnected) }
        }
    }.collectAsStateWithLifecycle(initialValue = ScreensaverMachine())
    return machine
}
