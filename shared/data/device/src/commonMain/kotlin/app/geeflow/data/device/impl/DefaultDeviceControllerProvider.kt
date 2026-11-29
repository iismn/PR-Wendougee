@file:Suppress("TooGenericExceptionCaught")

package app.geeflow.data.device.impl

import app.geeflow.data.device.DeviceController
import app.geeflow.data.device.DeviceControllerFactory
import app.geeflow.data.device.DeviceControllerProvider
import app.geeflow.data.device.DeviceRepository
import app.geeflow.data.device.model.Device
import app.geeflow.data.device.model.DeviceState.ConnectionStatus
import app.geeflow.data.device.model.supportedDevice
import co.touchlab.kermit.Logger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.koin.core.annotation.Single
import kotlin.time.Duration.Companion.seconds

@Single(binds = [DeviceControllerProvider::class])
class DefaultDeviceControllerProvider(
    private val deviceRepository: DeviceRepository,
    private val factory: DeviceControllerFactory,
    private val scope: CoroutineScope,
) : DeviceControllerProvider {
    private val mutableCurrentDeviceId = MutableStateFlow<Long?>(null)
    override val currentDeviceId = mutableCurrentDeviceId.asStateFlow()
    private val controllers = mutableMapOf<Long, DeviceController>()
    private val connectionMutex = Mutex()
    private var connecting: Deferred<Unit>? = null
    private var reconnecting: Job? = null

    override fun getController(deviceId: Long): DeviceController = controllers.getOrPut(deviceId) {
        val device = requireNotNull(deviceRepository.getDeviceById(deviceId)) { "Device does not exist" }
        factory.create(requireNotNull(device.supportedDevice) { "Device model must be selected before connecting" })
    }

    override fun observeController(deviceId: Long): Flow<DeviceController> = deviceRepository.devices
        .map { devices -> devices.firstOrNull { it.id == deviceId }?.supportedDevice?.id }
        .distinctUntilChanged()
        .filterNotNull()
        .map { getController(deviceId) }

    override suspend fun connect(deviceId: Long) {
        val operation = connectionMutex.withLock {
            if (currentDeviceId.value == deviceId && (connecting?.isActive == true || reconnecting?.isActive == true)) {
                return
            }
            val device = requireNotNull(deviceRepository.getDeviceById(deviceId)) { "Device does not exist" }
            val controller = getController(deviceId)
            disconnectSelected()
            mutableCurrentDeviceId.value = deviceId
            scope.async {
                try {
                    connectAndRemember(device, controller)
                    reconnecting = scope.launch { reconnectAfterLoss(deviceId, controller) }
                } catch (failure: Throwable) {
                    mutableCurrentDeviceId.value = null
                    throw failure
                }
            }.also { connecting = it }
        }
        try {
            operation.await()
        } catch (failure: Throwable) {
            withContext(NonCancellable) { operation.cancelAndJoin() }
            throw failure
        }
    }

    private suspend fun connectAndRemember(device: Device, controller: DeviceController) {
        val resolved = controller.connection.connect(device)
        if (resolved != device.connection) deviceRepository.updateConnection(device.id, resolved)
    }

    private suspend fun reconnectAfterLoss(deviceId: Long, controller: DeviceController) {
        while (true) {
            controller.deviceState.first { it.connectionStatus == ConnectionStatus.Disconnected }
            var retryDelay = 1.seconds
            while (controller.deviceState.value.connectionStatus == ConnectionStatus.Disconnected) {
                delay(retryDelay)
                if (controller.deviceState.value.connectionStatus != ConnectionStatus.Disconnected) break
                val device = deviceRepository.getDeviceById(deviceId) ?: return
                try {
                    connectAndRemember(device, controller)
                    break
                } catch (failure: Exception) {
                    currentCoroutineContext().ensureActive()
                    Logger.withTag("DeviceConnection").w(failure) { "Automatic reconnect failed" }
                    retryDelay = (retryDelay * 2).coerceAtMost(15.seconds)
                }
            }
        }
    }

    override suspend fun disconnect(deviceId: Long) = connectionMutex.withLock {
        if (currentDeviceId.value == deviceId) disconnectSelected()
        else controllers[deviceId]?.connection?.disconnect()
        Unit
    }

    override suspend fun forgetController(deviceId: Long) = connectionMutex.withLock {
        if (currentDeviceId.value == deviceId) {
            disconnectSelected()
            controllers.remove(deviceId)
        } else {
            controllers.remove(deviceId)?.connection?.disconnect()
        }
        Unit
    }

    override suspend fun disconnectCurrent() = connectionMutex.withLock { disconnectSelected() }

    /** Called with connectionMutex held. Stop retries before closing the link. */
    private suspend fun disconnectSelected() {
        val selected = currentDeviceId.value
        connecting?.cancelAndJoin()
        connecting = null
        reconnecting?.cancelAndJoin()
        reconnecting = null
        selected?.let { controllers[it]?.connection?.disconnect() }
        mutableCurrentDeviceId.value = null
    }
}
