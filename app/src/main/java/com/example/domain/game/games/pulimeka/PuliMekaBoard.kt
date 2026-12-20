package com.example.domain.game.games.pulimeka

import kotlinx.serialization.Serializable

@Serializable
data class BoardNode(
    val id: String,
    val normalizedX: Float,
    val normalizedY: Float,
    val connectedNodeIds: List<String>,
    val rowLabel: String = ""
)

@Serializable
data class BoardEdge(
    val fromNodeId: String,
    val toNodeId: String
)

@Serializable
data class JumpTriple(
    val startNodeId: String,
    val intermediateNodeId: String,
    val landingNodeId: String
)

@Serializable
data class PuliMekaBoardTopology(
    val topologyId: String,
    val displayName: String,
    val nodes: List<BoardNode>,
    val edges: List<BoardEdge>,
    val jumpTriples: List<JumpTriple>
) {
    private val nodeMap: Map<String, BoardNode> = nodes.associateBy { it.id }
    private val jumpsByStart: Map<String, List<JumpTriple>> = jumpTriples.groupBy { it.startNodeId }

    init {
        validateTopology()
    }

    fun getNode(nodeId: String): BoardNode? = nodeMap[nodeId]

    fun areAdjacent(a: String, b: String): Boolean =
        nodeMap[a]?.connectedNodeIds?.contains(b) == true

    fun getJumpsFrom(startNodeId: String): List<JumpTriple> =
        jumpsByStart[startNodeId].orEmpty()

    fun findJumpTriple(startNodeId: String, landingNodeId: String): JumpTriple? =
        jumpsByStart[startNodeId]?.firstOrNull { it.landingNodeId == landingNodeId }

    fun validateStartingPositions(tigerPositions: List<String>, goatPositions: List<String>) {
        require(tigerPositions.distinct().size == tigerPositions.size) {
            "Duplicate starting tiger positions are not allowed."
        }
        require(goatPositions.distinct().size == goatPositions.size) {
            "Duplicate starting goat positions are not allowed."
        }
        val overlap = tigerPositions.toSet().intersect(goatPositions.toSet())
        require(overlap.isEmpty()) {
            "Starting tiger and goat positions cannot overlap: $overlap"
        }
        (tigerPositions + goatPositions).forEach { nodeId ->
            val node = nodeMap[nodeId]
            require(node != null) { "Starting position '$nodeId' does not exist on board '$topologyId'." }
            require(node.connectedNodeIds.isNotEmpty()) {
                "Starting position '$nodeId' is unreachable (isolated node)."
            }
        }
    }

    private fun validateTopology() {
        require(nodes.isNotEmpty()) { "Board topology '$topologyId' must have at least one node." }
        val ids = nodes.map { it.id }
        require(ids.distinct().size == ids.size) {
            "Board topology '$topologyId' contains duplicate node IDs."
        }

        val idSet = ids.toSet()
        nodes.forEach { node ->
            require(node.normalizedX in 0f..1f && node.normalizedY in 0f..1f) {
                "Node '${node.id}' coordinates must be normalized in [0, 1]."
            }
            require(node.connectedNodeIds.distinct().size == node.connectedNodeIds.size) {
                "Node '${node.id}' has duplicate connectedNodeIds."
            }
            require(!node.connectedNodeIds.contains(node.id)) {
                "Node '${node.id}' cannot have a self-loop edge."
            }
            node.connectedNodeIds.forEach { neighborId ->
                require(neighborId in idSet) {
                    "Node '${node.id}' references unknown neighbor '$neighborId'."
                }
                val neighbor = nodeMap.getValue(neighborId)
                require(neighbor.connectedNodeIds.contains(node.id)) {
                    "Edge between '${node.id}' and '$neighborId' must be bidirectional."
                }
            }
        }

        // Verify connectivity (BFS from first node ensures no unreachable nodes)
        val visited = mutableSetOf<String>()
        val queue = ArrayDeque<String>()
        queue.add(nodes.first().id)
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            if (visited.add(current)) {
                nodeMap.getValue(current).connectedNodeIds.forEach { next ->
                    if (next !in visited) queue.add(next)
                }
            }
        }
        require(visited.size == nodes.size) {
            "Board topology '$topologyId' contains unreachable nodes: ${idSet - visited}."
        }

        // Validate edges list matches adjacency
        require(edges.isNotEmpty()) { "Board topology '$topologyId' must declare edges." }
        edges.forEach { edge ->
            require(edge.fromNodeId in idSet && edge.toNodeId in idSet) {
                "Invalid edge ${edge.fromNodeId} -> ${edge.toNodeId}."
            }
            require(edge.fromNodeId != edge.toNodeId) {
                "Self-loop edge ${edge.fromNodeId} is invalid."
            }
            require(nodeMap.getValue(edge.fromNodeId).connectedNodeIds.contains(edge.toNodeId)) {
                "Edge ${edge.fromNodeId} -> ${edge.toNodeId} missing from node adjacency."
            }
        }

        // Validate jump triples: distinct nodes and explicit adjacency A-B and B-C
        val seenTriples = mutableSetOf<JumpTriple>()
        jumpTriples.forEach { triple ->
            require(triple.startNodeId in idSet) { "Unknown jump start '${triple.startNodeId}'." }
            require(triple.intermediateNodeId in idSet) {
                "Unknown jump intermediate '${triple.intermediateNodeId}'."
            }
            require(triple.landingNodeId in idSet) {
                "Unknown jump landing '${triple.landingNodeId}'."
            }
            require(
                setOf(triple.startNodeId, triple.intermediateNodeId, triple.landingNodeId).size == 3
            ) {
                "Jump triple $triple must reference 3 distinct nodes."
            }
            require(areAdjacent(triple.startNodeId, triple.intermediateNodeId)) {
                "Jump start '${triple.startNodeId}' must be adjacent to '${triple.intermediateNodeId}'."
            }
            require(areAdjacent(triple.intermediateNodeId, triple.landingNodeId)) {
                "Jump intermediate '${triple.intermediateNodeId}' must be adjacent to '${triple.landingNodeId}'."
            }
            require(seenTriples.add(triple)) {
                "Duplicate jump triple $triple in topology '$topologyId'."
            }
        }
    }
}

/**
 * Authentic 23-node South Indian Puli Meka (Aadu Puli Aattam) board graph:
 * - 1 mountain apex (N0)
 * - 3 horizontal rows of 6 nodes each (R1_0..R1_5, R2_0..R2_5, R3_0..R3_5)
 * - 1 base row of 4 nodes (R4_1..R4_4)
 * - 4 collinear slant rays from N0 through columns 1..4
 * - 2 vertical wing columns (col 0 and col 5) across rows 1..3
 * - 56 directional jump triples (28 bidirectional straight-line capture paths)
 */
object PuliMekaStandardBoard {

    const val TOPOLOGY_ID = "puli_meka_23_node_classic"

    val topology: PuliMekaBoardTopology by lazy { buildStandard23NodeTopology() }

    private fun buildStandard23NodeTopology(): PuliMekaBoardTopology {
        val adj = linkedMapOf<String, MutableSet<String>>()
        val coords = linkedMapOf<String, Triple<Float, Float, String>>()

        fun addNode(id: String, x: Float, y: Float, label: String) {
            coords[id] = Triple(x, y, label)
            adj.putIfAbsent(id, linkedSetOf())
        }

        fun connect(a: String, b: String) {
            adj.getValue(a).add(b)
            adj.getValue(b).add(a)
        }

        val y0 = 0.08f
        val y1 = 0.44f
        val y2 = 0.59f
        val y3 = 0.74f
        val y4 = 0.89f
        val bottomX = listOf(0.16f, 0.3867f, 0.6133f, 0.84f)

        fun rayX(colIndex: Int, y: Float): Float {
            val t = (y - y0) / (y4 - y0)
            return 0.50f + t * (bottomX[colIndex - 1] - 0.50f)
        }

        addNode("N0", 0.50f, y0, "Apex")

        val rowYs = mapOf(1 to y1, 2 to y2, 3 to y3)
        for (r in 1..3) {
            val y = rowYs.getValue(r)
            addNode("R${r}_0", 0.06f, y, "Row $r Left")
            for (c in 1..4) {
                addNode("R${r}_$c", rayX(c, y), y, "Row $r Col $c")
            }
            addNode("R${r}_5", 0.94f, y, "Row $r Right")
        }

        for (c in 1..4) {
            addNode("R4_$c", bottomX[c - 1], y4, "Base Col $c")
        }

        // 4 rays from Apex N0 down to Row 4
        for (c in 1..4) {
            connect("N0", "R1_$c")
            connect("R1_$c", "R2_$c")
            connect("R2_$c", "R3_$c")
            connect("R3_$c", "R4_$c")
        }

        // Horizontal connections
        for (r in 1..3) {
            for (c in 0..4) {
                connect("R${r}_$c", "R${r}_${c + 1}")
            }
        }
        for (c in 1..3) {
            connect("R4_$c", "R4_${c + 1}")
        }

        // Vertical left & right wing edges
        connect("R1_0", "R2_0")
        connect("R2_0", "R3_0")
        connect("R1_5", "R2_5")
        connect("R2_5", "R3_5")

        val nodes = coords.map { (id, info) ->
            BoardNode(
                id = id,
                normalizedX = info.first,
                normalizedY = info.second,
                connectedNodeIds = adj.getValue(id).toList(),
                rowLabel = info.third
            )
        }

        val edges = mutableListOf<BoardEdge>()
        val seenEdges = mutableSetOf<Pair<String, String>>()
        adj.forEach { (from, neighbors) ->
            neighbors.forEach { to ->
                val canonical = if (from < to) from to to else to to from
                if (seenEdges.add(canonical)) {
                    edges.add(BoardEdge(canonical.first, canonical.second))
                }
            }
        }

        val jumpTriples = mutableListOf<JumpTriple>()
        fun addBidirectionalLine(line: List<String>) {
            for (i in 0..line.size - 3) {
                val a = line[i]
                val b = line[i + 1]
                val c = line[i + 2]
                jumpTriples.add(JumpTriple(a, b, c))
                jumpTriples.add(JumpTriple(c, b, a))
            }
        }

        // Ray lines
        for (c in 1..4) {
            addBidirectionalLine(listOf("N0", "R1_$c", "R2_$c", "R3_$c", "R4_$c"))
        }
        // Horizontal lines
        for (r in 1..3) {
            addBidirectionalLine((0..5).map { c -> "R${r}_$c" })
        }
        addBidirectionalLine((1..4).map { c -> "R4_$c" })
        // Vertical wing lines
        addBidirectionalLine(listOf("R1_0", "R2_0", "R3_0"))
        addBidirectionalLine(listOf("R1_5", "R2_5", "R3_5"))

        return PuliMekaBoardTopology(
            topologyId = TOPOLOGY_ID,
            displayName = "Classic 23-Node Aadu Puli Aattam",
            nodes = nodes,
            edges = edges,
            jumpTriples = jumpTriples
        )
    }
}
