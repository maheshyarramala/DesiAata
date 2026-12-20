package com.example.domain.tutorial

import com.example.core.model.GameId

/**
 * Rules-accurate interactive tutorials for all 8 verified DesiAata game engines.
 * Every node ID, jump path, roll rule, and win condition mirrors the real Kotlin engines.
 */
object TutorialCatalog {

    val all: Map<GameId, GameTutorial> = listOf(
        puliMekaTutorial(),
        chowkaBaraTutorial(),
        ashtaChammaTutorial(),
        navakankariTutorial(),
        pachisiTutorial(),
        snakesAndLaddersTutorial(),
        pagadeTutorial(),
        alquerqueTutorial()
    ).associateBy { it.gameId }

    fun getForGame(gameId: GameId): GameTutorial = all.getValue(gameId)

    private fun puliMekaTutorial() = GameTutorial(
        gameId = GameId.PULI_MEKA,
        title = "Puli Meka Basics",
        subtitle = "3 Tigers vs 15 Goats on the 23-node temple mountain",
        estimatedMinutes = 3,
        rulesetSummary = "Classic South Indian 3 vs 15 (puli_meka_standard_3v15)",
        steps = listOf(
            TutorialStep(
                stepIndex = 0,
                title = "1. Starting Setup",
                instruction = "Three Tigers begin on the mountain peak (N0) and upper ridge (R1_2, R1_3). Goats start off-board with 15 pieces to place.",
                ruleNote = "Tigers win at 5 captures. Goats win by blocking all Tigers from moving.",
                previewPieces = listOf(
                    TutorialPreviewPiece("N0", "T", isPrimary = false),
                    TutorialPreviewPiece("R1_2", "T", isPrimary = false),
                    TutorialPreviewPiece("R1_3", "T", isPrimary = false)
                )
            ),
            TutorialStep(
                stepIndex = 1,
                title = "2. Place Your First Goat",
                instruction = "Tap intersection R2_2 to place a Goat and contest the center ridge safely.",
                ruleNote = "During Goat Placement, Goats place one piece per turn on any empty intersection.",
                requiredAction = TutorialAction.TapNode(
                    expectedNodeId = "R2_2",
                    hintOnWrongTap = "Tap the highlighted golden node R2_2 directly below Tiger R1_2."
                ),
                highlightedNodeIds = setOf("R2_2"),
                previewPieces = listOf(
                    TutorialPreviewPiece("N0", "T", isPrimary = false),
                    TutorialPreviewPiece("R1_2", "T", isPrimary = false),
                    TutorialPreviewPiece("R1_3", "T", isPrimary = false)
                )
            ),
            TutorialStep(
                stepIndex = 2,
                title = "3. Watch Out for Tiger Jumps",
                instruction = "A Tiger captures a Goat by jumping in a straight line over it onto an empty landing node. Here Tiger R1_2 can jump over Goat R2_2 to R3_2.",
                ruleNote = "Tap R3_2 to protect the landing square so the Tiger cannot leap!",
                requiredAction = TutorialAction.TapNode(
                    expectedNodeId = "R3_2",
                    hintOnWrongTap = "Tap node R3_2 to back up the Goat and block the jump path."
                ),
                highlightedNodeIds = setOf("R3_2"),
                previewPieces = listOf(
                    TutorialPreviewPiece("N0", "T", isPrimary = false),
                    TutorialPreviewPiece("R1_2", "T", isPrimary = false, isHighlighted = true),
                    TutorialPreviewPiece("R1_3", "T", isPrimary = false),
                    TutorialPreviewPiece("R2_2", "G", isPrimary = true)
                )
            ),
            TutorialStep(
                stepIndex = 3,
                title = "4. Tiger Movement & Capture",
                instruction = "Once a Tiger finds an unguarded Goat with an open node behind it, the Tiger jumps cleanly and removes that Goat from the board.",
                ruleNote = "Tigers may move and capture immediately even while Goats are still placing.",
                previewPieces = listOf(
                    TutorialPreviewPiece("N0", "T", isPrimary = false),
                    TutorialPreviewPiece("R2_2", "G", isPrimary = true),
                    TutorialPreviewPiece("R3_2", "T", isPrimary = false, isHighlighted = true),
                    TutorialPreviewPiece("R1_3", "T", isPrimary = false)
                )
            ),
            TutorialStep(
                stepIndex = 4,
                title = "5. Goat Movement Phase",
                instruction = "After all 15 Goats are placed, Goats slide one step per turn to adjacent empty nodes to tighten the ring around the Tigers.",
                ruleNote = "Goats can never jump over Tigers. Keep pairs behind vulnerable Goats!",
                previewPieces = listOf(
                    TutorialPreviewPiece("N0", "T", isPrimary = false),
                    TutorialPreviewPiece("R1_1", "G", isPrimary = true),
                    TutorialPreviewPiece("R1_2", "G", isPrimary = true),
                    TutorialPreviewPiece("R1_3", "G", isPrimary = true),
                    TutorialPreviewPiece("R1_4", "G", isPrimary = true)
                )
            ),
            TutorialStep(
                stepIndex = 5,
                title = "6. How to Win",
                instruction = "Corner all 3 Tigers with zero legal moves or jumps to win as Goats, or capture 5 Goats to win as Tigers.",
                ruleNote = "Repetition draws protect against endless shuffling (3 identical states)."
            )
        )
    )

    private fun chowkaBaraTutorial() = GameTutorial(
        gameId = GameId.CHOWKA_BARA,
        title = "Chowka Bara Guide",
        subtitle = "4-cowrie spiral race to the Center Mane",
        estimatedMinutes = 3,
        rulesetSummary = "Classic 5×5 Chowka Bara (chowka_bara_5x5_classic)",
        steps = listOf(
            TutorialStep(
                stepIndex = 0,
                title = "1. The 5×5 Crossed Board",
                instruction = "Four home sanctuaries sit on the middle edges, marked with X crosses. Every player starts on their own sanctuary and spirals inward to the center Mane.",
                ruleNote = "Crossed squares are Safe Houses — opponents cannot capture you there.",
                highlightedNodeIds = setOf("2,0", "0,2", "4,2", "2,4", "2,2")
            ),
            TutorialStep(
                stepIndex = 1,
                title = "2. Cast the 4 Cowrie Shells",
                instruction = "Tap Cast Cowries to toss four shells. Mouths-up count gives 1, 2, 3, 4 (Chowka), or 8 (Bara — zero mouths up).",
                ruleNote = "Rolling 4 or 8 grants an extra turn immediately!",
                requiredAction = TutorialAction.RollAction("Cast 4 Cowries", "Cowrie Roll: 4 (Chowka • Bonus Turn!)")
            ),
            TutorialStep(
                stepIndex = 2,
                title = "3. Advance & Unlock Inner Ring",
                instruction = "You move along the outer rim counter-clockwise. To enter the inner spiral toward the center Mane, you must first capture at least one opponent pawn.",
                ruleNote = "Classic rules lock the inner gate until your first capture (configurable in Rulesets).",
                highlightedNodeIds = setOf("2,4", "2,2"),
                previewPieces = listOf(
                    TutorialPreviewPiece("2,4", "P1", isPrimary = true, isHighlighted = true),
                    TutorialPreviewPiece("2,0", "P2", isPrimary = false)
                )
            ),
            TutorialStep(
                stepIndex = 3,
                title = "4. Capturing an Opponent",
                instruction = "Landing exactly on an opponent's pawn on a non-safe cell sends it back to their home sanctuary and unlocks your inner path.",
                ruleNote = "You also receive a bonus throw after capturing an opponent!",
                highlightedNodeIds = setOf("3,3"),
                previewPieces = listOf(
                    TutorialPreviewPiece("3,3", "P1", isPrimary = true, isHighlighted = true)
                )
            ),
            TutorialStep(
                stepIndex = 4,
                title = "5. Reach the Center Mane",
                instruction = "Bring all 4 of your pawns into the center square (2,2) by exact count to win Chowka Bara.",
                ruleNote = "If a pawn needs 2 steps to finish and you roll 3, you must move another pawn if possible.",
                highlightedNodeIds = setOf("2,2")
            )
        )
    )

    private fun ashtaChammaTutorial() = GameTutorial(
        gameId = GameId.ASHTA_CHAMMA,
        title = "Ashta Chamma Guide",
        subtitle = "South Indian cowrie-queue spiral race",
        estimatedMinutes = 3,
        rulesetSummary = "Classic 5×5 Ashta Chamma (ashta_chamma_5x5)",
        steps = listOf(
            TutorialStep(
                stepIndex = 0,
                title = "1. Board Geometry",
                instruction = "Like Chowka Bara, Ashta Chamma is played on a crossed 5×5 grid with safe houses on the midpoints and a golden destination at the center.",
                ruleNote = "7×7 boards are also supported in Match Setup for extended races.",
                highlightedNodeIds = setOf("2,0", "0,2", "4,2", "2,4", "2,2")
            ),
            TutorialStep(
                stepIndex = 1,
                title = "2. Roll Queue (Ashta & Chamma)",
                instruction = "Throw the 4 cowries! Rolling 4 (Chamma) or 8 (Ashta) lets you throw again and stacks every throw into your turn queue before moving.",
                ruleNote = "You choose which pawn uses each queued roll for deep tactical play.",
                requiredAction = TutorialAction.RollAction("Throw 4 Cowries", "Queued: [4, 2] — Move Pawns!")
            ),
            TutorialStep(
                stepIndex = 2,
                title = "3. Enter & Protect Pawns",
                instruction = "Your pawns enter on your home safe square and travel outward-to-inward. Keep pawns resting on crossed safe squares whenever danger approaches.",
                ruleNote = "Multiple friendly pawns may share a safe square.",
                highlightedNodeIds = setOf("2,4"),
                previewPieces = listOf(
                    TutorialPreviewPiece("2,4", "P1", isPrimary = true, isHighlighted = true)
                )
            ),
            TutorialStep(
                stepIndex = 3,
                title = "4. Captures & Bonus Throws",
                instruction = "Land on an opponent outside a safe square to knock them home and earn a bonus cowrie throw.",
                ruleNote = "Capturing unlocks your inner ring gate under standard classic rules."
            ),
            TutorialStep(
                stepIndex = 4,
                title = "5. Exact Finish",
                instruction = "Spiral all 4 pawns to the center sanctuary by exact roll count to win.",
                ruleNote = "Use Practice Mode to experiment with queued 4/8 rolls safely."
            )
        )
    )

    private fun navakankariTutorial() = GameTutorial(
        gameId = GameId.NAVAKANKARI,
        title = "Navakankari Guide",
        subtitle = "Nine Men's Morris alignment & mill mastery",
        estimatedMinutes = 3,
        rulesetSummary = "Classic 9 Stones (navakankari_9_stones)",
        steps = listOf(
            TutorialStep(
                stepIndex = 0,
                title = "1. Three Concentric Rings",
                instruction = "Navakankari has 24 intersections across Outer (O), Middle (M), and Inner (I) rings connected at the four midpoints.",
                ruleNote = "Each player begins with 9 stones to place. Reduce your opponent to 2 stones or block all their moves to win.",
                highlightedNodeIds = setOf("O0", "O1", "O2")
            ),
            TutorialStep(
                stepIndex = 1,
                title = "2. Form Your First Mill",
                instruction = "A mill is 3 stones of your color in a straight line. Tap O2 to complete the top outer mill (O0–O1–O2)!",
                ruleNote = "Every time you form a mill, you immediately remove one opponent stone.",
                requiredAction = TutorialAction.TapNode(
                    expectedNodeId = "O2",
                    hintOnWrongTap = "Tap node O2 at the top-right corner of the outer ring."
                ),
                highlightedNodeIds = setOf("O2"),
                previewPieces = listOf(
                    TutorialPreviewPiece("O0", "P1", isPrimary = true),
                    TutorialPreviewPiece("O1", "P1", isPrimary = true),
                    TutorialPreviewPiece("M4", "P2", isPrimary = false)
                )
            ),
            TutorialStep(
                stepIndex = 2,
                title = "3. Capture an Opponent Stone",
                instruction = "Mill formed! Now tap the unguarded opponent stone at M4 to remove it from the board.",
                ruleNote = "You cannot capture stones inside an opponent's mill unless ALL of their stones are in mills.",
                requiredAction = TutorialAction.TapNode(
                    expectedNodeId = "M4",
                    hintOnWrongTap = "Tap opponent stone M4 on the middle ring."
                ),
                highlightedNodeIds = setOf("M4"),
                previewPieces = listOf(
                    TutorialPreviewPiece("O0", "P1", isPrimary = true),
                    TutorialPreviewPiece("O1", "P1", isPrimary = true),
                    TutorialPreviewPiece("O2", "P1", isPrimary = true),
                    TutorialPreviewPiece("M4", "P2", isPrimary = false, isHighlighted = true)
                )
            ),
            TutorialStep(
                stepIndex = 3,
                title = "4. Sliding Movement Phase",
                instruction = "Once all 18 stones are placed, players slide one stone per turn to an adjacent empty intersection to open and close mills.",
                ruleNote = "A double-mill lets you slide one stone back and forth to capture every single turn!"
            ),
            TutorialStep(
                stepIndex = 4,
                title = "5. Flying Phase (3 Stones)",
                instruction = "When a player drops to exactly 3 stones, their stones may fly to ANY empty intersection on the board for dramatic late-game comebacks.",
                ruleNote = "Flying is controlled by the selected ruleset."
            )
        )
    )

    private fun pachisiTutorial() = GameTutorial(
        gameId = GameId.PACHISI,
        title = "Pachisi Guide",
        subtitle = "Royal cross-shaped race with 6 cowries",
        estimatedMinutes = 3,
        rulesetSummary = "Classic Royal Cross (pachisi_royal_cross)",
        steps = listOf(
            TutorialStep(
                stepIndex = 0,
                title = "1. The Royal Cross Board",
                instruction = "Four arms radiate from the central Charkoni court. Each arm has 3 lanes and safe castle squares marked clearly with crosses.",
                ruleNote = "Supports 2-player duels and classic 2v2 team partnerships.",
                highlightedNodeIds = setOf("2,2")
            ),
            TutorialStep(
                stepIndex = 1,
                title = "2. Cast the 6 Cowries",
                instruction = "Tap Cast 6 Cowries! Rolls award 2, 3, 4, 5, 6, 10, or the mighty 25 (Pachisi).",
                ruleNote = "Rolling 6, 10, or 25 grants an extra throw and lets pawns enter the track.",
                requiredAction = TutorialAction.RollAction("Cast 6 Cowries", "Cowrie Roll: 10 (Bonus Turn!)")
            ),
            TutorialStep(
                stepIndex = 2,
                title = "3. Token Entry & Pathing",
                instruction = "Your 4 beehives start inside the Charkoni center, exit down your home lane, travel counter-clockwise around the cross, and return up your center lane.",
                ruleNote = "Castle squares protect your pawns from being captured."
            ),
            TutorialStep(
                stepIndex = 3,
                title = "4. Captures & Voluntary Pass",
                instruction = "Land on an unprotected opponent pawn to send it back to Charkoni. If every move looks dangerous, Pachisi also allows a strategic pass.",
                ruleNote = "Passing forfeits moving that roll while keeping your pawns safe."
            ),
            TutorialStep(
                stepIndex = 4,
                title = "5. Homecoming to Charkoni",
                instruction = "Your protected home lane cannot be entered by enemies. Bring all 4 pawns to the center court by exact count to claim victory!",
                ruleNote = "In 2v2 mode, you win when both partners finish all 8 pawns."
            )
        )
    )

    private fun snakesAndLaddersTutorial() = GameTutorial(
        gameId = GameId.SNAKES_AND_LADDERS,
        title = "Paramapada Sopanam Guide",
        subtitle = "Fair 1–6 dice ascent to square 100",
        estimatedMinutes = 2,
        rulesetSummary = "Traditional 100-square board (snakes_classic_100)",
        steps = listOf(
            TutorialStep(
                stepIndex = 0,
                title = "1. The 100-Square Ascent",
                instruction = "Move from square 1 at the bottom-left up the winding boustrophedon rows toward square 100 at the top-left.",
                ruleNote = "Auto Bot uses the exact same unbiased 1–6 die with zero rigged rolls."
            ),
            TutorialStep(
                stepIndex = 1,
                title = "2. Roll the 6-Sided Die",
                instruction = "Tap Roll Die to advance your token. Rolling a 6 awards a bonus turn — but 3 consecutive sixes forfeit your turn!",
                ruleNote = "Traditional rules also support requiring a 1 to enter the board.",
                requiredAction = TutorialAction.RollAction("Roll 6-Sided Die", "Rolled: 4 — Climb Ladder!")
            ),
            TutorialStep(
                stepIndex = 2,
                title = "3. Climb Ladders (Virtues)",
                instruction = "Landing at the base of a ladder carries you briskly upward toward higher squares.",
                ruleNote = "In classic Paramapada Sopanam, ladders symbolize good deeds."
            ),
            TutorialStep(
                stepIndex = 3,
                title = "4. Avoid Snakes (Setbacks)",
                instruction = "Landing on a snake's head slides your token down to its tail — keep climbing back!",
                ruleNote = "The longest snakes near the top create thrilling late-game twists."
            ),
            TutorialStep(
                stepIndex = 4,
                title = "5. Reach Square 100",
                instruction = "Hit square 100 by exact roll (or bounce back depending on ruleset) to complete the ascent.",
                ruleNote = "Play with 2–4 local players or against the Fair Auto Bot."
            )
        )
    )

    private fun pagadeTutorial() = GameTutorial(
        gameId = GameId.PAGADE,
        title = "Pagade Guide",
        subtitle = "Long stick-dice & Jodi shield tactics",
        estimatedMinutes = 3,
        rulesetSummary = "Classic Pagade stick-dice ruleset (pagade_classic_standard)",
        steps = listOf(
            TutorialStep(
                stepIndex = 0,
                title = "1. Board & Two Long Stick Dice",
                instruction = "Pagade is Karnataka's regal cross-board race played with two 4-sided rectangular stick dice (faces 1, 2, 3, 4).",
                ruleNote = "You can spend each die separately on different pawns or combine them on one pawn."
            ),
            TutorialStep(
                stepIndex = 1,
                title = "2. Roll the Stick Dice",
                instruction = "Tap Roll Stick Dice! Doubles and captures grant bonus rolls so a skilled turn can chain moves.",
                ruleNote = "Both dice values are clearly shown inside the Roll Tray during gameplay.",
                requiredAction = TutorialAction.RollAction("Roll Stick Dice", "Rolled: [1, 3] — Split or Combine!")
            ),
            TutorialStep(
                stepIndex = 2,
                title = "3. Form Jodi Shields",
                instruction = "Two of your own pawns sharing a square form a Jodi — a protective shield that blocks opponents from capturing them!",
                ruleNote = "Avoid breaking an exposed Jodi unless the move safely advances both pawns."
            ),
            TutorialStep(
                stepIndex = 3,
                title = "4. Safe Flower Squares & Captures",
                instruction = "Land on flower squares for guaranteed sanctuary, or strike an unshielded single opponent pawn to send it home and earn a bonus roll.",
                ruleNote = "Offline AI actively prioritizes forming Jodis and protecting exposed singles."
            ),
            TutorialStep(
                stepIndex = 4,
                title = "5. Exact Finish Home",
                instruction = "Enter your protected home column and bring all 4 pawns to the center by exact die value to win Pagade.",
                ruleNote = "Use Practice Mode to try splitting vs combining stick dice."
            )
        )
    )

    private fun alquerqueTutorial() = GameTutorial(
        gameId = GameId.ALQUERQUE,
        title = "Alquerque Guide",
        subtitle = "5×5 diagonal capture & multi-jump chains",
        estimatedMinutes = 3,
        rulesetSummary = "Classic Mandatory Multi-Jump (alquerque_classic_mandatory)",
        steps = listOf(
            TutorialStep(
                stepIndex = 0,
                title = "1. The 25-Node Grid",
                instruction = "Twelve stones per player face each other across a 5×5 grid with only the center node R2C2 left empty at the start.",
                ruleNote = "Diagonal moves exist only where diagonal lines are drawn (even row+col intersections).",
                highlightedNodeIds = setOf("R2C2"),
                previewPieces = listOf(
                    TutorialPreviewPiece("R2C1", "P1", isPrimary = true),
                    TutorialPreviewPiece("R2C3", "P2", isPrimary = false)
                )
            ),
            TutorialStep(
                stepIndex = 1,
                title = "2. Step Into the Open Center",
                instruction = "On the opening turn, tap R2C2 to slide a stone into the strategic center.",
                ruleNote = "Controlling R2C2 opens diagonal lines across all four quadrants.",
                requiredAction = TutorialAction.TapNode(
                    expectedNodeId = "R2C2",
                    hintOnWrongTap = "Tap the glowing center intersection R2C2."
                ),
                highlightedNodeIds = setOf("R2C2"),
                previewPieces = listOf(
                    TutorialPreviewPiece("R2C1", "P1", isPrimary = true, isHighlighted = true),
                    TutorialPreviewPiece("R2C3", "P2", isPrimary = false)
                )
            ),
            TutorialStep(
                stepIndex = 2,
                title = "3. Mandatory Jump Captures",
                instruction = "If a jump capture is available, you MUST take it instead of a normal step. Tap R0C2 to jump over the enemy stone at R1C2!",
                ruleNote = "Captures are forced under the classic ruleset (toggleable via alternative rulesets).",
                requiredAction = TutorialAction.TapNode(
                    expectedNodeId = "R0C2",
                    hintOnWrongTap = "Tap landing node R0C2 directly beyond opponent R1C2."
                ),
                highlightedNodeIds = setOf("R0C2"),
                previewPieces = listOf(
                    TutorialPreviewPiece("R2C2", "P1", isPrimary = true, isHighlighted = true),
                    TutorialPreviewPiece("R1C2", "P2", isPrimary = false)
                )
            ),
            TutorialStep(
                stepIndex = 3,
                title = "4. Multi-Jump Chains",
                instruction = "When your stone lands from a jump and can immediately jump another opponent, it stays selected so you continue chaining captures in a single turn!",
                ruleNote = "Plan chains carefully — our offline Hard/Expert AI searches full multi-jump sequences."
            ),
            TutorialStep(
                stepIndex = 4,
                title = "5. Win Condition",
                instruction = "Capture all 12 opponent stones or leave your opponent with zero legal moves to claim victory.",
                ruleNote = "If a draw limit is reached without captures, the match ends respectfully as a draw."
            )
        )
    )
}
