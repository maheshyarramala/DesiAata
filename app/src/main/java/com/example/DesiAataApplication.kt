package com.example

import android.app.Application
import com.example.core.common.IoDispatcher
import com.example.domain.game.GameRepository
import com.example.domain.game.games.pulimeka.PuliMekaMatchRepository
import com.example.domain.player.PlayerRepository
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class DesiAataApplication : Application() {

    @Inject
    lateinit var gameRepository: GameRepository

    @Inject
    lateinit var playerRepository: PlayerRepository

    @Inject
    lateinit var puliMekaMatchRepository: PuliMekaMatchRepository

    @Inject
    @IoDispatcher
    lateinit var ioDispatcher: CoroutineDispatcher

    private val appScope by lazy { CoroutineScope(SupervisorJob() + ioDispatcher) }

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            gameRepository.ensureCatalogSeeded()
            playerRepository.ensureDefaultPlayerExists()
            puliMekaMatchRepository.ensureRulesetsSeeded()
        }
    }
}
