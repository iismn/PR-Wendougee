package app.geeflow.domain.user.usecase

import app.geeflow.data.user.UserRepository
import app.geeflow.data.user.UserSettingsRepository
import app.geeflow.data.user.model.ScreensaverClockStyle
import app.geeflow.data.user.model.ScreensaverWeatherCity
import kotlinx.coroutines.flow.first
import org.koin.core.annotation.Factory

@Factory
class SetScreensaverDisplayUseCase(
    private val repository: UserSettingsRepository,
    private val users: UserRepository,
) {
    suspend fun setClockStyle(style: ScreensaverClockStyle) {
        val userId = users.selectedUser.first()?.id ?: return
        repository.setScreensaverClockStyle(userId, style)
    }

    suspend fun setShowMachine(show: Boolean) {
        val userId = users.selectedUser.first()?.id ?: return
        repository.setScreensaverShowMachine(userId, show)
    }

    suspend fun setWeatherCity(city: ScreensaverWeatherCity) {
        val userId = users.selectedUser.first()?.id ?: return
        repository.setScreensaverWeatherCity(userId, city)
    }
}
