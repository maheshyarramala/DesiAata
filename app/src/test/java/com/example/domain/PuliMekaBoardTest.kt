package com.example.domain

import com.example.domain.game.games.pulimeka.BoardEdge
import com.example.domain.game.games.pulimeka.BoardNode
import com.example.domain.game.games.pulimeka.JumpTriple
import com.example.domain.game.games.pulimeka.PuliMekaBoardTopology
import com.example.domain.game.games.pulimeka.PuliMekaStandardBoard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PuliMekaBoardTest {

    private val topology = PuliMekaStandardBoard.topology

    @Test
    fun `standard 23 node board has expected nodes normalized coordinates and bidirectional edges`() {
        assertEquals(23, topology.nodes.size)
        assertEquals(23, topology.nodes.map { it.id }.distinct().size)

        topology.nodes.forEach { node ->
            assertTrue(node.normalizedX in 0f..1f)
            assertTrue(node.normalizedY in 0f..1f)
            assertTrue(node.connectedNodeIds.isNotEmpty())
            node.connectedNodeIds.forEach { neighbor ->
                assertTrue(
                    "Bidirectional check failed between ${node.id} and $neighbor",
                    topology.areAdjacent(neighbor, node.id)
                )
            }
        }
    }

    @Test
    fun `standard board jump triples match collinear straight paths`() {
        assertEquals(56, topology.jumpTriples.size)

        // Ray jump from N0 over R1_2 to R2_2
        val apexJump = topology.findJumpTriple("N0", "R2_2")
        assertNotNull(apexJump)
        assertEquals("R1_2", apexJump?.intermediateNodeId)

        // Reverse jump from R2_2 over R1_2 to N0
        val reverseJump = topology.findJumpTriple("R2_2", "N0")
        assertNotNull(reverseJump)
        assertEquals("R1_2", reverseJump?.intermediateNodeId)

        // Horizontal jump across row 2
        val rowJump = topology.findJumpTriple("R2_0", "R2_2")
        assertNotNull(rowJump)
        assertEquals("R2_1", rowJump?.intermediateNodeId)

        // Non-collinear bend from R1_0 -> R1_1 -> N0 must NOT be a jump triple
        assertNull(topology.findJumpTriple("R1_0", "N0"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `topology rejects duplicate node ids`() {
        val nodes = listOf(
            BoardNode("A", 0.2f, 0.2f, listOf("B")),
            BoardNode("A", 0.8f, 0.8f, listOf("B"))
        )
        PuliMekaBoardTopology(
            topologyId = "dup",
            displayName = "Dup",
            nodes = nodes,
            edges = listOf(BoardEdge("A", "B")),
            jumpTriples = emptyList()
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun `topology rejects non bidirectional edge`() {
        val nodes = listOf(
            BoardNode("A", 0.2f, 0.2f, listOf("B")),
            BoardNode("B", 0.8f, 0.8f, emptyList())
        )
        PuliMekaBoardTopology(
            topologyId = "asym",
            displayName = "Asym",
            nodes = nodes,
            edges = listOf(BoardEdge("A", "B")),
            jumpTriples = emptyList()
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun `topology rejects disconnected unreachable node`() {
        val nodes = listOf(
            BoardNode("A", 0.1f, 0.1f, listOf("B")),
            BoardNode("B", 0.3f, 0.3f, listOf("A")),
            BoardNode("ISOLATED", 0.8f, 0.8f, emptyList())
        )
        PuliMekaBoardTopology(
            topologyId = "disconnected",
            displayName = "Disconnected",
            nodes = nodes,
            edges = listOf(BoardEdge("A", "B")),
            jumpTriples = emptyList()
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun `topology rejects invalid jump triple lacking edge connection`() {
        val nodes = listOf(
            BoardNode("A", 0.1f, 0.5f, listOf("B")),
            BoardNode("B", 0.5f, 0.5f, listOf("A")),
            BoardNode("C", 0.9f, 0.5f, listOf("A")) // Not connected to B!
        )
        // Make connected graph A-B and A-C, then declare invalid A-B-C triple
        val fixedNodes = listOf(
            BoardNode("A", 0.1f, 0.5f, listOf("B", "C")),
            BoardNode("B", 0.5f, 0.5f, listOf("A")),
            BoardNode("C", 0.9f, 0.5f, listOf("A"))
        )
        PuliMekaBoardTopology(
            topologyId = "bad_jump",
            displayName = "BadJump",
            nodes = fixedNodes,
            edges = listOf(BoardEdge("A", "B"), BoardEdge("A", "C")),
            jumpTriples = listOf(JumpTriple("A", "B", "C"))
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun `starting position validator rejects overlapping or unknown nodes`() {
        topology.validateStartingPositions(
            tigerPositions = listOf("N0", "R1_2", "UNKNOWN_NODE"),
            goatPositions = emptyList()
        )
    }
}
