package com.example.domain.game.games.navakankari

data class NavakankariNode(
    val id: String,
    val ringIndex: Int,
    val ringLabel: String,
    val normalizedX: Float,
    val normalizedY: Float,
    val adjacentNodeIds: Set<String>
)

data class NavakankariMillLine(
    val id: String,
    val nodeIds: Triple<String, String, String>
) {
    val nodeSet: Set<String> = setOf(nodeIds.first, nodeIds.second, nodeIds.third)
}

object NavakankariBoard {
    val nodes: List<NavakankariNode>
    val nodesById: Map<String, NavakankariNode>
    val edges: List<Pair<String, String>>
    val mills: List<NavakankariMillLine>

    init {
        val ringPrefixes = listOf("O" to 0.09f, "M" to 0.23f, "I" to 0.37f)
        val rawNodes = mutableListOf<Triple<String, Int, Pair<Float, Float>>>()
        ringPrefixes.forEachIndexed { ringIdx, (prefix, inset) ->
            val min = inset
            val max = 1f - inset
            val mid = 0.5f
            val coords = listOf(
                min to min, // 0 TL
                mid to min, // 1 TM
                max to min, // 2 TR
                max to mid, // 3 MR
                max to max, // 4 BR
                mid to max, // 5 BM
                min to max, // 6 BL
                min to mid  // 7 ML
            )
            coords.forEachIndexed { posIdx, (x, y) ->
                rawNodes += Triple("${prefix}$posIdx", ringIdx, x to y)
            }
        }

        val edgeSet = linkedSetOf<Pair<String, String>>()
        fun addEdge(a: String, b: String) {
            val ordered = if (a < b) a to b else b to a
            edgeSet += ordered
        }

        listOf("O", "M", "I").forEach { p ->
            for (i in 0 until 8) {
                addEdge("$p$i", "$p${(i + 1) % 8}")
            }
        }
        listOf(1, 3, 5, 7).forEach { midIdx ->
            addEdge("O$midIdx", "M$midIdx")
            addEdge("M$midIdx", "I$midIdx")
        }

        val adj = mutableMapOf<String, MutableSet<String>>()
        rawNodes.forEach { adj[it.first] = linkedSetOf() }
        edgeSet.forEach { (a, b) ->
            adj.getValue(a).add(b)
            adj.getValue(b).add(a)
        }

        nodes = rawNodes.map { (id, ringIdx, pos) ->
            val ringName = when (ringIdx) {
                0 -> "Outer"
                1 -> "Middle"
                else -> "Inner"
            }
            NavakankariNode(
                id = id,
                ringIndex = ringIdx,
                ringLabel = ringName,
                normalizedX = pos.first,
                normalizedY = pos.second,
                adjacentNodeIds = adj.getValue(id).toSet()
            )
        }
        nodesById = nodes.associateBy { it.id }
        edges = edgeSet.toList()

        val millList = mutableListOf<NavakankariMillLine>()
        listOf("O", "M", "I").forEach { p ->
            millList += NavakankariMillLine("${p}_TOP", Triple("${p}0", "${p}1", "${p}2"))
            millList += NavakankariMillLine("${p}_RIGHT", Triple("${p}2", "${p}3", "${p}4"))
            millList += NavakankariMillLine("${p}_BOTTOM", Triple("${p}4", "${p}5", "${p}6"))
            millList += NavakankariMillLine("${p}_LEFT", Triple("${p}6", "${p}7", "${p}0"))
        }
        listOf(1 to "RADIAL_TOP", 3 to "RADIAL_RIGHT", 5 to "RADIAL_BOTTOM", 7 to "RADIAL_LEFT")
            .forEach { (idx, label) ->
                millList += NavakankariMillLine(label, Triple("O$idx", "M$idx", "I$idx"))
            }
        mills = millList

        require(nodes.size == 24) { "Navakankari board must have exactly 24 nodes." }
        require(edges.size == 32) { "Navakankari board must have exactly 32 edges." }
        require(mills.size == 16) { "Navakankari board must have exactly 16 mill lines." }
        mills.forEach { mill ->
            val (a, b, c) = mill.nodeIds
            require(nodesById[a]?.adjacentNodeIds?.contains(b) == true) { "Invalid mill edge $a-$b" }
            require(nodesById[b]?.adjacentNodeIds?.contains(c) == true) { "Invalid mill edge $b-$c" }
        }
    }

    fun getMillsContaining(nodeId: String): List<NavakankariMillLine> =
        mills.filter { nodeId in it.nodeSet }
}
