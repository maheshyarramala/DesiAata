package com.example.domain.game.games.pulimeka

import javax.inject.Inject
import javax.inject.Singleton

sealed interface ValidationResult {
    data class Valid(val resolvedCaptureTriple: JumpTriple? = null) : ValidationResult
    data class Invalid(
        val errorCode: ValidationErrorCode,
        val message: String
    ) : ValidationResult
}

@Singleton
class PuliMekaMoveValidator @Inject constructor() {

    fun validatePlacement(
        state: PuliMekaGameState,
        topology: PuliMekaBoardTopology,
        ruleset: PuliMekaRuleset,
        player: PuliMekaPlayer,
        targetNodeId: String,
        expectedMoveNumber: Int = state.moveCount + 1
    ): ValidationResult {
        checkMatchPlayable(state, player, expectedMoveNumber)?.let { return it }

        if (state.phase != PuliMekaPhase.GOAT_PLACEMENT) {
            return ValidationResult.Invalid(
                ValidationErrorCode.INVALID_PHASE_FOR_ACTION,
                "Goat placement is only allowed during the placement phase."
            )
        }
        if (player != PuliMekaPlayer.GOAT) {
            return ValidationResult.Invalid(
                ValidationErrorCode.WRONG_PIECE_OWNERSHIP,
                "Only the Goat player can place goats."
            )
        }
        if (state.remainingGoatsToPlace <= 0) {
            return ValidationResult.Invalid(
                ValidationErrorCode.NO_GOATS_REMAINING_TO_PLACE,
                "All ${ruleset.totalGoats} goats have already been placed."
            )
        }
        if (topology.getNode(targetNodeId) == null) {
            return ValidationResult.Invalid(
                ValidationErrorCode.INVALID_NODE,
                "Node '$targetNodeId' is outside the board."
            )
        }
        if (state.boardOccupancy.containsKey(targetNodeId)) {
            return ValidationResult.Invalid(
                ValidationErrorCode.DESTINATION_OCCUPIED,
                "Intersection $targetNodeId is already occupied."
            )
        }
        return ValidationResult.Valid()
    }

    fun validateMove(
        state: PuliMekaGameState,
        topology: PuliMekaBoardTopology,
        ruleset: PuliMekaRuleset,
        move: PuliMekaMove
    ): ValidationResult {
        if (move.moveType == PuliMekaMoveType.PLACE_GOAT) {
            return validatePlacement(
                state = state,
                topology = topology,
                ruleset = ruleset,
                player = move.player,
                targetNodeId = move.toNodeId,
                expectedMoveNumber = move.moveNumber
            )
        }

        checkMatchPlayable(state, move.player, move.moveNumber)?.let { return it }

        if (state.capturedGoatCount >= ruleset.captureThreshold) {
            return ValidationResult.Invalid(
                ValidationErrorCode.MATCH_ALREADY_COMPLETED,
                "Capture threshold (${ruleset.captureThreshold}) has already been reached."
            )
        }

        // Phase rules
        when (move.player) {
            PuliMekaPlayer.GOAT -> {
                if (state.phase == PuliMekaPhase.GOAT_PLACEMENT && !ruleset.goatsMoveBeforePlacementComplete) {
                    return ValidationResult.Invalid(
                        ValidationErrorCode.INVALID_PHASE_FOR_ACTION,
                        "Goats cannot move until all ${ruleset.totalGoats} goats are placed."
                    )
                }
            }
            PuliMekaPlayer.TIGER -> {
                if (state.phase == PuliMekaPhase.GOAT_PLACEMENT && !ruleset.tigersMoveDuringPlacement) {
                    return ValidationResult.Invalid(
                        ValidationErrorCode.INVALID_PHASE_FOR_ACTION,
                        "Tigers cannot move during the placement phase in this ruleset."
                    )
                }
            }
        }

        val fromNodeId = move.fromNodeId
        if (fromNodeId == null || topology.getNode(fromNodeId) == null) {
            return ValidationResult.Invalid(
                ValidationErrorCode.INVALID_NODE,
                "Invalid starting intersection."
            )
        }
        if (topology.getNode(move.toNodeId) == null) {
            return ValidationResult.Invalid(
                ValidationErrorCode.INVALID_NODE,
                "Destination intersection '${move.toNodeId}' is outside the board."
            )
        }

        val pieceAtSource = state.boardOccupancy[fromNodeId]
            ?: return ValidationResult.Invalid(
                ValidationErrorCode.NO_PIECE_AT_SOURCE,
                "There is no piece at $fromNodeId."
            )

        val expectedPieceType = if (move.player == PuliMekaPlayer.TIGER) {
            PuliMekaPieceType.TIGER
        } else {
            PuliMekaPieceType.GOAT
        }
        if (pieceAtSource != expectedPieceType || move.pieceType != expectedPieceType) {
            return ValidationResult.Invalid(
                ValidationErrorCode.WRONG_PIECE_OWNERSHIP,
                "You can only move your own ${expectedPieceType.name.lowercase()} pieces."
            )
        }

        if (state.boardOccupancy.containsKey(move.toNodeId)) {
            return ValidationResult.Invalid(
                ValidationErrorCode.DESTINATION_OCCUPIED,
                "Destination intersection ${move.toNodeId} is already occupied."
            )
        }

        return when (move.moveType) {
            PuliMekaMoveType.MOVE -> {
                if (!topology.areAdjacent(fromNodeId, move.toNodeId)) {
                    ValidationResult.Invalid(
                        ValidationErrorCode.NODES_NOT_CONNECTED,
                        "$fromNodeId and ${move.toNodeId} are not connected by a single board edge."
                    )
                } else {
                    ValidationResult.Valid()
                }
            }
            PuliMekaMoveType.CAPTURE -> {
                if (move.player == PuliMekaPlayer.GOAT && !ruleset.goatsCanJump) {
                    return ValidationResult.Invalid(
                        ValidationErrorCode.INVALID_CAPTURE_TRIPLE,
                        "Goats cannot jump over tigers in this ruleset."
                    )
                }
                if (move.player == PuliMekaPlayer.TIGER &&
                    state.phase == PuliMekaPhase.GOAT_PLACEMENT &&
                    !ruleset.tigersCaptureDuringPlacement
                ) {
                    return ValidationResult.Invalid(
                        ValidationErrorCode.CAPTURE_NOT_ALLOWED_IN_PHASE,
                        "Tigers cannot capture during goat placement in this ruleset."
                    )
                }
                val triple = topology.findJumpTriple(fromNodeId, move.toNodeId)
                    ?: return ValidationResult.Invalid(
                        ValidationErrorCode.INVALID_CAPTURE_TRIPLE,
                        "No legal jump path exists from $fromNodeId to ${move.toNodeId}."
                    )
                if (move.capturedNodeId != null && move.capturedNodeId != triple.intermediateNodeId) {
                    return ValidationResult.Invalid(
                        ValidationErrorCode.INVALID_CAPTURE_TRIPLE,
                        "Captured node does not match the jump intermediate intersection."
                    )
                }
                val middlePiece = state.boardOccupancy[triple.intermediateNodeId]
                val targetVictim = if (move.player == PuliMekaPlayer.TIGER) {
                    PuliMekaPieceType.GOAT
                } else {
                    PuliMekaPieceType.TIGER
                }
                if (middlePiece != targetVictim) {
                    return ValidationResult.Invalid(
                        ValidationErrorCode.NO_OPPONENT_TO_CAPTURE,
                        "Jump requires an opponent piece at ${triple.intermediateNodeId}."
                    )
                }
                ValidationResult.Valid(resolvedCaptureTriple = triple)
            }
            PuliMekaMoveType.PLACE_GOAT -> ValidationResult.Valid()
        }
    }

    private fun checkMatchPlayable(
        state: PuliMekaGameState,
        player: PuliMekaPlayer,
        expectedMoveNumber: Int
    ): ValidationResult.Invalid? {
        if (state.matchStatus == PuliMekaMatchStatus.COMPLETED || state.phase == PuliMekaPhase.COMPLETED) {
            return ValidationResult.Invalid(
                ValidationErrorCode.MATCH_ALREADY_COMPLETED,
                "This match is already completed."
            )
        }
        if (state.matchStatus != PuliMekaMatchStatus.IN_PROGRESS) {
            return ValidationResult.Invalid(
                ValidationErrorCode.MATCH_NOT_ACTIVE,
                "Match is currently ${state.matchStatus.name.lowercase()}."
            )
        }
        if (player != state.currentPlayer) {
            return ValidationResult.Invalid(
                ValidationErrorCode.WRONG_PLAYER_TURN,
                "It is ${state.currentPlayer.displayName}' turn."
            )
        }
        val duplicate = state.moveHistory.any { it.moveNumber == expectedMoveNumber }
        if (duplicate) {
            return ValidationResult.Invalid(
                ValidationErrorCode.DUPLICATE_MOVE,
                "Move #$expectedMoveNumber has already been applied."
            )
        }
        if (expectedMoveNumber != state.moveCount + 1) {
            return ValidationResult.Invalid(
                ValidationErrorCode.STALE_MOVE_NUMBER,
                "Expected move #${state.moveCount + 1}, received #$expectedMoveNumber."
            )
        }
        return null
    }
}
