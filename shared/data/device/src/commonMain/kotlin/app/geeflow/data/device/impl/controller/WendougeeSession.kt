package app.geeflow.data.device.impl.controller

import app.geeflow.data.device.ble.modbus.ModbusNotifications
import app.geeflow.data.device.ble.modbus.ModbusSession
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

internal class WendougeeSession(
    val link: WendougeeBleConnection,
    val modbus: ModbusSession,
    val responses: MutableSharedFlow<ByteArray>,
    val controlResponses: MutableSharedFlow<ByteArray> = MutableSharedFlow(),
    val frames: ModbusNotifications = ModbusNotifications(),
    val controlFrames: WendougeeControlFrames = WendougeeControlFrames(),
) {
    private val validReplies = MutableStateFlow(0L)
    val replyCount = validReplies.asStateFlow()

    fun onModbusReply() {
        validReplies.update { it + 1 }
    }

    var profileFormat: WendougeeProfileFormat = WendougeeProfileFormat.Legacy
}
