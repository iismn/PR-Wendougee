package app.geeflow.domain.device.usecase

import app.geeflow.data.device.DeviceController
import app.geeflow.data.device.DeviceControllerProvider
import app.geeflow.data.device.model.DeviceState
import app.geeflow.domain.exception.DeviceNotConnectedException
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertTrue

class DisconnectDeviceUseCaseTest {
    private val provider = mockk<DeviceControllerProvider>(relaxUnitFun = true)
    private val controller = mockk<DeviceController>(relaxed = true)
    private val selectedDeviceId = MutableStateFlow<Long?>(null)
    private val state = MutableStateFlow(DeviceState(connectionStatus = DeviceState.ConnectionStatus.Connected))

    init {
        every { provider.currentDeviceId } returns selectedDeviceId
        every { provider.getController(9) } returns controller
        every { controller.deviceState } returns state
    }

    @Test
    fun `when device is connected then sends requested command`() = runTest {
        val useCase = DisconnectDeviceUseCase(provider)

        useCase(9)

        coVerify(exactly = 1) { provider.disconnect(9) }
    }

    @Test
    fun `when device is disconnected then rejects command`() = runTest {
        val useCase = DisconnectDeviceUseCase(provider)
        state.value = state.value.copy(connectionStatus = DeviceState.ConnectionStatus.Disconnected)

        val result = runCatching { useCase(9) }

        assertTrue(result.exceptionOrNull() is DeviceNotConnectedException)
        coVerify(exactly = 0) { provider.disconnect(9) }
    }

    @Test
    fun `if the selected link dropped then still cancels reconnection`() = runTest {
        selectedDeviceId.value = 9
        state.value = state.value.copy(connectionStatus = DeviceState.ConnectionStatus.Disconnected)

        DisconnectDeviceUseCase(provider)(9)

        coVerify(exactly = 1) { provider.disconnect(9) }
    }
}
