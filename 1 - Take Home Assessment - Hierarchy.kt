import org.testng.Assert.assertThrows
import org.testng.Assert.assertEquals
import org.testng.annotations.Test

// The task:
// 1. Read and understand the Hierarchy data structure described in this file.
// 2. Implement filter() function.
// 3. Implement more test cases.
//
// The task should take 30-90 minutes.
//
// When assessing the submission, we will pay attention to:
// - correctness, efficiency, and clarity of the code;
// - the test cases.

/**
 * A `Hierarchy` stores an arbitrary _forest_ (an ordered collection of ordered trees)
 * as an array of node IDs in the order of DFS traversal, combined with a parallel array of node depths.
 *
 * Parent-child relationships are identified by the position in the array and the associated depth.
 * Each tree root has depth 0, its children have depth 1 and follow it in the array, their children have depth 2 and follow them, etc.
 *
 * Example:
 * ```
 * nodeIds: 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11
 * depths:  0, 1, 2, 3, 1, 0, 1, 0, 1, 1, 2
 * ```
 *
 * the forest can be visualized as follows:
 * ```
 * 1
 * - 2
 * - - 3
 * - - - 4
 * - 5
 * 6
 * - 7
 * 8
 * - 9
 * - 10
 * - - 11
 *```
 * 1 is a parent of 2 and 5, 2 is a parent of 3, etc. Note that depth is equal to the number of hyphens for each node.
 *
 * Invariants on the depths array:
 *  * Depth of the first element is 0.
 *  * If the depth of a node is `D`, the depth of the next node in the array can be:
 *      * `D + 1` if the next node is a child of this node;
 *      * `D` if the next node is a sibling of this node;
 *      * `d < D` - in this case the next node is not related to this node.
 */
interface Hierarchy {
    /** The number of nodes in the hierarchy. */
    val size: Int

    /**
     * Returns the unique ID of the node identified by the hierarchy index. The depth for this node will be `depth(index)`.
     * @param index must be non-negative and less than [size]
     * */
    fun nodeId(index: Int): Int

    /**
     * Returns the depth of the node identified by the hierarchy index. The unique ID for this node will be `nodeId(index)`.
     * @param index must be non-negative and less than [size]
     * */
    fun depth(index: Int): Int

    fun formatString(): String {
        return (0 until size).joinToString(
            separator = ", ",
            prefix = "[",
            postfix = "]"
        ) { i -> "${nodeId(i)}:${depth(i)}" }
    }
}

/**
 * A node is present in the filtered hierarchy if its node ID passes the predicate and all of its ancestors pass it as well.
 */
fun Hierarchy.filter(nodeIdPredicate: (Int) -> Boolean): Hierarchy {
    val n = size
    val keep = BooleanArray(n)

    for (i in 0 until n) {
        val id = nodeId(i)
        if (!nodeIdPredicate(id)) {
            keep[i] = false
            continue
        }

        //Determine parent index
        val currDepth = depth(i)
        val parentIndex = if (currDepth == 0) Integer.MIN_VALUE
        else {
            var p = i - 1
            while (p >= 0 && depth(p) != currDepth - 1) {
                p--
            }
            p
        }
        //Keep this node if it's a root or its parent is kept
        keep[i] = parentIndex == Integer.MIN_VALUE || keep[parentIndex]
    }

    val count = keep.count { it }
    val newIds = IntArray(count)
    val newDepths = IntArray(count)

    var i = 0
    keep.forEachIndexed { index, value ->
        if (value) {
            newIds[i] = nodeId(index)
            newDepths[i] = depth(index)
            i++
        }
    }
    return ArrayBasedHierarchy(newIds, newDepths)
}

class ArrayBasedHierarchy(
    private val myNodeIds: IntArray,
    private val myDepths: IntArray,
) : Hierarchy {
    override val size: Int = myDepths.size

    override fun nodeId(index: Int): Int = myNodeIds[index]

    override fun depth(index: Int): Int = myDepths[index]
}

class FilterTest {
    @Test
    fun testFilter() {
        val unfiltered: Hierarchy = ArrayBasedHierarchy(
            intArrayOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11),
            intArrayOf(0, 1, 2, 3, 1, 0, 1, 0, 1, 1, 2)
        )
        val filteredActual: Hierarchy = unfiltered.filter { nodeId -> nodeId % 3 != 0 }
        val filteredExpected: Hierarchy = ArrayBasedHierarchy(
            intArrayOf(1, 2, 5, 8, 10, 11),
            intArrayOf(0, 1, 1, 0, 1, 2)
        )
        assertEquals(filteredExpected.formatString(), filteredActual.formatString())
    }

    @Test
    fun testEmptyHierarchy() {
        val empty: Hierarchy = ArrayBasedHierarchy(intArrayOf(), intArrayOf())
        val filtered = empty.filter { true }
        assertEquals(0, filtered.size)
    }

    @Test
    fun testSingleNode() {
        val single: Hierarchy = ArrayBasedHierarchy(intArrayOf(42), intArrayOf(0))
        val keep = single.filter { it == 42 }
        val remove = single.filter { it != 42 }
        assertEquals(1, keep.size)
        assertEquals(0, remove.size)
    }

    @Test
    fun testRemoveRoot() {
        val hierarchy: Hierarchy = ArrayBasedHierarchy(
            intArrayOf(1, 2, 3),
            intArrayOf(0, 1, 2)
        )
        val filtered = hierarchy.filter { it != 1 }
        assertEquals(0, filtered.size)
    }

    @Test
    fun testRemoveIntermediateNode() {
        val hierarchy: Hierarchy = ArrayBasedHierarchy(
            intArrayOf(1, 2, 3, 4),
            intArrayOf(0, 1, 2, 1)
        )
        val filtered = hierarchy.filter { it != 2 }
        val expected: Hierarchy = ArrayBasedHierarchy(
            intArrayOf(1, 4),
            intArrayOf(0, 1)
        )
        assertEquals(expected.formatString(), filtered.formatString())
    }

    @Test
    fun testKeepLeavesOnly() {
        val hierarchy: Hierarchy = ArrayBasedHierarchy(
            intArrayOf(1, 2, 3, 4, 5),
            intArrayOf(0, 1, 2, 1, 0)
        )
        val filtered = hierarchy.filter { it >= 3 }
        val expected: Hierarchy = ArrayBasedHierarchy(
            intArrayOf(5),
            intArrayOf(0)
        )
        assertEquals(expected.formatString(), filtered.formatString())
    }

    @Test
    fun testNonDFSOrder() {
        val hierarchy: Hierarchy = ArrayBasedHierarchy(
            intArrayOf(0, 1, 3, 2, 4),
            intArrayOf(0, 1, 2, 1, 2)
        )
        val filtered = hierarchy.filter { it % 2 == 0 }
        val expected: Hierarchy = ArrayBasedHierarchy(
            intArrayOf(0, 2, 4),
            intArrayOf(0, 1, 2)
        )
        assertEquals(expected.formatString(), filtered.formatString())
    }

    @Test
    fun testAllRemoved() {
        val hierarchy: Hierarchy = ArrayBasedHierarchy(
            intArrayOf(1, 2, 3),
            intArrayOf(0, 1, 2)
        )
        val filtered = hierarchy.filter { false }
        assertEquals(0, filtered.size)
    }

    @Test
    fun testAllKept() {
        val hierarchy: Hierarchy = ArrayBasedHierarchy(
            intArrayOf(1, 2, 3, 4),
            intArrayOf(0, 1, 2, 1)
        )
        val filtered = hierarchy.filter { true }
        assertEquals(hierarchy.formatString(), filtered.formatString())
    }

    @Test
    fun shouldFailWhenDepthJumpGreaterThanOne() {
        val nodeId = intArrayOf(1, 2, 3)
        val depth = intArrayOf(0, 3, 4)

        assertThrows(RuntimeException::class.java) {
            ArrayBasedHierarchy(nodeId, depth).filter { true }
        }
    }
}