package com.apexscan.pdf.pdf

/**
 * Normalized rectangle for true pixel-level PDF redaction (0f..1f of page width/height).
 */
data class RedactionRect(
    val pageIndex: Int,
    val xNorm: Float,
    val yNorm: Float,
    val widthNorm: Float,
    val heightNorm: Float,
    val fillColorArgb: Int = 0xFF000000.toInt()
)

/**
 * Immutable bounded undo/redo stack for page organization, annotations, and redactions.
 */
class UndoRedoStack<T>(
    initialState: T,
    private val maxDepth: Int = 50
) {
    private val past = ArrayDeque<T>()
    private val future = ArrayDeque<T>()

    var current: T = initialState
        private set

    val canUndo: Boolean get() = past.isNotEmpty()
    val canRedo: Boolean get() = future.isNotEmpty()
    val undoCount: Int get() = past.size
    val redoCount: Int get() = future.size

    fun push(newState: T) {
        if (newState == current) return
        past.addLast(current)
        while (past.size > maxDepth.coerceAtLeast(1)) {
            past.removeFirst()
        }
        future.clear()
        current = newState
    }

    fun undo(): T? {
        if (past.isEmpty()) return null
        future.addLast(current)
        current = past.removeLast()
        return current
    }

    fun redo(): T? {
        if (future.isEmpty()) return null
        past.addLast(current)
        current = future.removeLast()
        return current
    }

    fun clear(newInitialState: T = current) {
        past.clear()
        future.clear()
        current = newInitialState
    }
}
