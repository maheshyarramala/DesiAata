package com.example.domain.game.games.alquerque

data class AlquerqueNode(
    val id: String,
    val row: Int,
    val col: Int,
    val normalizedX: Float,
    val normalizedY: Float,
    val connectedNodeIds: Set<String>
)

data class AlquerqueJumpTriple(
    val fromNodeId: String,
    val overNodeId: String,
    val landingNodeId: String
)

object AlquerqueBoard {
    const val CENTER_NODE_ID = "R2C2"
    val nodes: List<AlquerqueNode>
    val nodesById: Map<String, AlquerqueNode>
    val edges: List<Pair<String, String>>
    val jumpTriples: List<AlquerqueJumpTriple>
    private val jumpsByFrom: Map<String, List<AlquerqueJumpTriple>>
    val initialSeat0Nodes: Set<String>
    val initialSeat1Nodes: Set<String>

    init {
        fun nodeId(r: Int, c: Int) = "R${r}C${c}"
        val edgeSet = linkedSetOf<Pair<String, String>>()
        val adjMap = mutableMapOf<String, MutableSet<String>>()
        for (r in 0..4) {
            for (c in 0..4) {
                adjMap[nodeId(r, c)] = linkedSetOf()
            }
        }
        fun addEdge(a: String, b: String) {
            val ordered = if (a < b) a to b else b to a
            edgeSet += ordered
            adjMap.getValue(a).add(b)
            adjMap.getValue(b).add(a)
        }

        val deltas = listOf(-1, 0, 1)
        for (r in 0..4) {
            for (c in 0..4) {
                for (dr in deltas) {
                    for (dc in deltas) {
                        if (dr == 0 && dc == 0) continue
                        val nr = r + dr
                        val nc = c + dc
                        if (nr !in 0..4 || nc !in 0..4) continue
                        val isDiagonal = dr != 0 && dc != 0
                        if (!isDiagonal || (r + c) % 2 == 0) {
                            addEdge(nodeId(r, c), nodeId(nr, nc))
                        }
                    }
                }
            }
        }

        val builtNodes = mutableListOf<AlquerqueNode>()
        for (r in 0..4) {
            for (c in 0..4) {
                val id = nodeId(r, c)
                builtNodes += AlquerqueNode(
                    id = id,
                    row = r,
                    col = c,
                    normalizedX = 0.08f + c * 0.21f,
                    normalizedY = 0.08f + r * 0.21f,
                    connectedNodeIds = adjMap.getValue(id).toSet()
                )
            }
        }
        nodes = builtNodes
        nodesById = nodes.associateBy { it.id }
        edges = edgeSet.toList()

        val triples = mutableListOf<AlquerqueJumpTriple>()
        for (r in 0..4) {
            for (c in 0..4) {
                val fromId = nodeId(r, c)
                for (dr in deltas) {
                    for (dc in deltas) {
                        if (dr == 0 && dc == 0) continue
                        val midR = r + dr
                        val midC = c + dc
                        val landR = r + 2 * dr
                        val landC = c + 2 * dc
                        if (midR in 0..4 && midC in 0..4 && landR in 0..4 && landC in 0..4) {
                            val overId = nodeId(midR, midC)
                            val landId = nodeId(landR, landC)
                            val firstConnected = nodesById.getValue(fromId).connectedNodeIds.contains(overId)
                            val secondConnected = nodesById.getValue(overId).connectedNodeIds.contains(landId)
                            if (firstConnected && secondConnected) {
                                triples += AlquerqueJumpTriple(fromId, overId, landId)
                            }
                        }
                    }
                }
            }
        }
        jumpTriples = triples
        jumpsByFrom = triples.groupBy { it.fromNodeId }

        val s1 = linkedSetOf<String>()
        for (r in 0..1) for (c in 0..4) s1 += nodeId(r, c)
        s1 += nodeId(2, 0)
        s1 += nodeId(2, 1)
        initialSeat1Nodes = s1

        val s0 = linkedSetOf<String>()
        for (r in 3..4) for (c in 0..4) s0 += nodeId(r, c)
        s0 += nodeId(2, 3)
        s0 += nodeId(2, 4)
        initialSeat0Nodes = s0

        require(nodes.size == 25) { "Alquerque requires 25 nodes." }
        require(initialSeat0Nodes.size == 12 && initialSeat1Nodes.size == 12) { "Each side starts with 12 stones." }
        require((initialSeat0Nodes intersect initialSeat1Nodes).isEmpty()) { "Starting sets cannot overlap." }
    }

    fun getJumpsFrom(nodeId: String): List<AlquerqueJumpTriple> =
        jumpsByFrom[nodeId].orEmpty()

    fun findJump(fromNodeId: String, toNodeId: String): AlquerqueJumpTriple? =
        jumpsByFrom[fromNodeId]?.firstOrNull { it.landingNodeId == toNodeId }
}
