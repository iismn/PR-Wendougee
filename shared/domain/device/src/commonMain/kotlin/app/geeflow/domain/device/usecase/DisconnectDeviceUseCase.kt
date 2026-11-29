package app.geeflow.domain.device.usecase

import app.geeflow.data.device.DeviceControllerProvider
import org.koin.core.annotation.Factory

@Factory
class DisconnectDeviceUseCase(private val provider: DeviceControllerProvider) {
    suspend operator fun invoke(deviceId: Long) {
        if (provider.currentDeviceId.value != deviceId) provider.getController(deviceId).requireConnected(deviceId)
        provider.disconnect(deviceId)
    }
}
