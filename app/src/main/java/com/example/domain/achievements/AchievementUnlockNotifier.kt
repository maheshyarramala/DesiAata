package com.example.domain.achievements

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AchievementUnlockNotifier @Inject constructor() {

    private val _unlockEvents = MutableSharedFlow<List<UnlockedAchievementBanner>>(
        extraBufferCapacity = 16
    )
    val unlockEvents: SharedFlow<List<UnlockedAchievementBanner>> = _unlockEvents.asSharedFlow()

    fun notifyUnlocked(banners: List<UnlockedAchievementBanner>) {
        if (banners.isNotEmpty()) {
            _unlockEvents.tryEmit(banners)
        }
    }
}
