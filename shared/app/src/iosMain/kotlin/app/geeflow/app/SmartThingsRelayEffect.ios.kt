package app.geeflow.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import app.geeflow.data.device.DeviceController
import app.geeflow.data.device.DeviceControllerProvider
import app.geeflow.data.device.DeviceRepository
import app.geeflow.data.device.model.DeviceError
import app.geeflow.data.device.model.DeviceState
import app.geeflow.data.device.model.isDemo
import io.ktor.client.HttpClient
import io.ktor.client.engine.darwin.Darwin
import io.ktor.client.engine.darwin.certificates.CertificatePinner
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.koin.compose.koinInject
import platform.Foundation.NSUserDefaults
import platform.Foundation.NSUUID

private val pairingFormat = Regex("""https://([a-zA-Z0-9.-]+):8772#([a-f0-9]{64}),(sha256/[A-Za-z0-9+/]{43}=)""")
private const val preferenceKey = "smartThingsRelayPairing"
private val relayJson = Json { ignoreUnknownKeys = true }

@Composable
internal actual fun SmartThingsRelayEffect() {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val controllers = koinInject<DeviceControllerProvider>()
    val devices = koinInject<DeviceRepository>()
    LaunchedEffect(lifecycle, controllers, devices) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            val pairing = NSUserDefaults.standardUserDefaults.stringForKey(preferenceKey)
                ?.trim()?.let(pairingFormat::matchEntire) ?: return@repeatOnLifecycle
            val (_, host, token, pin) = pairing.groupValues
            val client = HttpClient(Darwin) {
                followRedirects = false
                install(HttpTimeout) { requestTimeoutMillis = 3000 }
                engine {
                    handleChallenge(CertificatePinner.Builder().add(host.lowercase(), pin).validateTrust(false).build())
                }
            }
            try {
                controllers.currentDeviceId.collectLatest { id ->
                    val device = id?.let(devices::getDeviceById)
                    if (device != null && !device.isDemo) {
                        val controller = controllers.getController(device.id)
                        relayBoilers(client, host, token, controller)
                    }
                }
            } finally {
                client.close()
            }
        }
    }
}

@Serializable
private data class TabletReport(val session: String, val state: BoilerStatus?)

@Serializable
private data class BoilerStatus(
    @SerialName("brew_enabled") val brewEnabled: Boolean,
    @SerialName("steam_enabled") val steamEnabled: Boolean,
    @SerialName("brew_temp") val brewTemp: Float,
    @SerialName("steam_temp") val steamTemp: Float,
    @SerialName("brew_target") val brewTarget: Float,
    @SerialName("steam_target") val steamTarget: Float,
    val water: String,
    val fault: Boolean,
    val idle: Boolean,
)

@Serializable
private data class RelayReceipt(val command: BoilerCommand? = null)

@Serializable
private data class BoilerCommand(
    val operation: String,
    val boiler: String,
    @SerialName("remaining_ms") val remainingMs: Int,
    val enabled: Boolean? = null,
    val temperature: Int? = null,
)

private fun DeviceState.relayStatus(): BoilerStatus? {
    if (connectionStatus != DeviceState.ConnectionStatus.Connected) return null
    val timestamp = telemetryTime ?: return null
    if (Clock.System.now() - timestamp > 8.seconds) return null
    val settings = config ?: return null
    val brew = brewBoilerTemp ?: return null
    val steam = steamBoilerTemp ?: return null
    if (listOf(brew, steam, settings.targetBrewTemp, settings.targetSteamTemp).any { it !in 0f..180f }) return null
    val water = when (error?.type) {
        DeviceError.Type.WaterShortage -> "low"
        DeviceError.Type.WaterLevelAbnormal -> "abnormal"
        else -> if (waterLevelAlarm) "abnormal" else "normal"
    }
    return BoilerStatus(settings.brewBoilerEnabled, settings.steamBoilerEnabled, brew, steam,
        settings.targetBrewTemp, settings.targetSteamTemp, water, hasError, brewStatus == DeviceState.BrewStatus.Idle)
}

private suspend fun relayBoilers(client: HttpClient, host: String, token: String, controller: DeviceController) {
    var generation = controller.connectionGeneration
    var session = NSUUID().UUIDString.lowercase()
    while (currentCoroutineContext().isActive) {
        if (controller.connectionGeneration != generation) {
            generation = controller.connectionGeneration
            session = NSUUID().UUIDString.lowercase()
        }
        val started = TimeSource.Monotonic.markNow()
        try {
            val report = TabletReport(session, controller.deviceState.value.relayStatus())
            val response = client.post("https://$host:8772/v1/tablet") {
                bearerAuth(token)
                contentType(ContentType.Application.Json)
                setBody(relayJson.encodeToString(report))
            }
            if (response.status.isSuccess()) {
                val command = relayJson.decodeFromString<RelayReceipt>(response.bodyAsText()).command
                if (command != null && command.remainingMs in 1..5000 &&
                    started.elapsedNow() < command.remainingMs.milliseconds &&
                    controller.connectionGeneration == generation
                ) applyRelayCommand(controller, command)
            }
            delay(if (response.status.isSuccess()) 1.seconds else 4.seconds)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            delay(4.seconds)
        }
    }
}

private suspend fun applyRelayCommand(controller: DeviceController, command: BoilerCommand) {
    val observed = controller.deviceState.value.relayStatus() ?: return
    val boiler = when (command.boiler) {
        "brew" -> DeviceState.BoilerType.Brew
        "steam" -> DeviceState.BoilerType.Steam
        else -> return
    }
    if (!observed.idle) return
    val turningOff = command.operation == "enabled" && command.enabled == false
    if (!turningOff && (observed.fault || observed.water != "normal")) return
    when (command.operation) {
        "enabled" -> controller.settings.setBoilerState(boiler, command.enabled ?: return)
        "target" -> {
            val celsius = command.temperature ?: return
            when (boiler) {
                DeviceState.BoilerType.Brew -> if (celsius in controller.constraints.brewTempRange) {
                    controller.settings.setBrewTemperature(celsius)
                }
                DeviceState.BoilerType.Steam -> if (celsius in controller.constraints.steamTempRange) {
                    controller.settings.setSteamTemperature(celsius)
                }
            }
        }
    }
}
