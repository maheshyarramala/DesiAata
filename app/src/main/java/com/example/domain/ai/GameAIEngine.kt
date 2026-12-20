package com.example.domain.ai

import com.example.domain.game.engine.GameMove
import com.example.domain.game.games.alquerque.ai.AlquerqueAI
import com.example.domain.game.games.ashtachamma.ai.AshtaChammaAI
import com.example.domain.game.games.chowkabara.ai.ChowkaBaraAI
import com.example.domain.game.games.navakankari.ai.NavakankariAI
import com.example.domain.game.games.pachisi.ai.PachisiAI
import com.example.domain.game.games.pagade.ai.PagadeAI
import com.example.domain.game.games.pulimeka.PuliMekaBoardTopology
import com.example.domain.game.games.pulimeka.PuliMekaGameState
import com.example.domain.game.games.pulimeka.PuliMekaMove
import com.example.domain.game.games.pulimeka.PuliMekaRuleset
import com.example.domain.game.games.pulimeka.ai.PuliMekaAIAdapter
import com.example.domain.game.games.snakesandladders.ai.SnakesAndLaddersAI
import com.example.feature.traditional.TraditionalEngineStateHolder
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Central offline AI dispatcher coordinating Puli Meka and all 7 traditional game engines.
 */
@Singleton
class GameAIEngine @Inject constructor(
    val puliMekaAI: PuliMekaAIAdapter,
    val navakankariAI: NavakankariAI,
    val alquerqueAI: AlquerqueAI,
    val chowkaBaraAI: ChowkaBaraAI,
    val ashtaChammaAI: AshtaChammaAI,
    val pachisiAI: PachisiAI,
    val pagadeAI: PagadeAI,
    val snakesAndLaddersAI: SnakesAndLaddersAI
) {

    suspend fun selectPuliMekaAction(
        state: PuliMekaGameState,
        ruleset: PuliMekaRuleset,
        topology: PuliMekaBoardTopology,
        configuration: AIConfiguration
    ): AISearchResult<PuliMekaMove> =
        puliMekaAI.selectAction(state, ruleset, configuration, topology)

    suspend fun selectTraditionalAction(
        holder: TraditionalEngineStateHolder,
        configuration: AIConfiguration
    ): AISearchResult<GameMove> = when (holder) {
        is TraditionalEngineStateHolder.Navakankari ->
            navakankariAI.selectAction(holder.state, holder.ruleset, configuration)
        is TraditionalEngineStateHolder.Alquerque ->
            alquerqueAI.selectAction(holder.state, holder.ruleset, configuration)
        is TraditionalEngineStateHolder.ChowkaBara ->
            chowkaBaraAI.selectAction(holder.state, holder.ruleset, configuration)
        is TraditionalEngineStateHolder.AshtaChamma ->
            ashtaChammaAI.selectAction(holder.state, holder.ruleset, configuration)
        is TraditionalEngineStateHolder.Pachisi ->
            pachisiAI.selectAction(holder.state, holder.ruleset, configuration)
        is TraditionalEngineStateHolder.Pagade ->
            pagadeAI.selectAction(holder.state, holder.ruleset, configuration)
        is TraditionalEngineStateHolder.SnakesAndLadders ->
            snakesAndLaddersAI.selectAction(holder.state, holder.ruleset, configuration)
    }
}
