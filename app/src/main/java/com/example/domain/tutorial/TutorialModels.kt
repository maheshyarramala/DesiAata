package com.example.domain.tutorial

import com.example.core.model.GameId

enum class TutorialStatus {
    NOT_STARTED,
    IN_PROGRESS,
    COMPLETED;

    companion object {
        fun fromStorage(raw: String?): TutorialStatus =
            entries.firstOrNull { it.name == raw } ?: NOT_STARTED
    }
}

sealed interface TutorialAction {
    data object ReadAndContinue : TutorialAction
    data class TapNode(
        val expectedNodeId: String,
        val hintOnWrongTap: String
    ) : TutorialAction
    data class RollAction(
        val buttonLabel: String,
        val simulatedRollLabel: String
    ) : TutorialAction
}

data class TutorialPreviewPiece(
    val nodeId: String,
    val label: String,
    val isPrimary: Boolean,
    val isHighlighted: Boolean = false
)

data class TutorialStep(
    val stepIndex: Int,
    val title: String,
    val instruction: String,
    val ruleNote: String,
    val requiredAction: TutorialAction = TutorialAction.ReadAndContinue,
    val highlightedNodeIds: Set<String> = emptySet(),
    val previewPieces: List<TutorialPreviewPiece> = emptyList(),
    val previewRollResult: String? = null
)

data class GameTutorial(
    val gameId: GameId,
    val title: String,
    val subtitle: String,
    val estimatedMinutes: Int,
    val rulesetSummary: String,
    val steps: List<TutorialStep>
)

data class TutorialProgress(
    val gameId: GameId,
    val status: TutorialStatus = TutorialStatus.NOT_STARTED,
    val lastCompletedStep: Int = 0
) {
    fun encode(): String = "${status.name}:$lastCompletedStep"

    companion object {
        fun decode(gameId: GameId, encoded: String?): TutorialProgress {
            if (encoded.isNullOrBlank()) return TutorialProgress(gameId)
            val parts = encoded.split(":")
            val status = TutorialStatus.fromStorage(parts.getOrNull(0))
            val step = parts.getOrNull(1)?.toIntOrNull() ?: 0
            return TutorialProgress(gameId, status, step)
        }
    }
}
