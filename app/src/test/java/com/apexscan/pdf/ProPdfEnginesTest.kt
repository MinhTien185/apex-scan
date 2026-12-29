package com.apexscan.pdf

import com.apexscan.pdf.pdf.PagePlanEngine
import com.apexscan.pdf.pdf.UndoRedoStack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProPdfEnginesTest {

    @Test
    fun pagePlanMoveRotateDuplicateRemove() {
        val initial = PagePlanEngine.initialPlan(3)
        assertEquals(listOf(0, 1, 2), initial.map { it.sourceIndex })

        val moved = PagePlanEngine.move(initial, 0, 2)
        assertEquals(listOf(1, 2, 0), moved.map { it.sourceIndex })

        val rotated = PagePlanEngine.rotate(moved, 1, 270)
        assertEquals(270, rotated[1].rotationDegrees)
        val wrapped = PagePlanEngine.rotate(rotated, 1, 180)
        assertEquals(90, wrapped[1].rotationDegrees)

        val dup = PagePlanEngine.duplicate(wrapped, 0)
        assertEquals(4, dup.size)
        assertEquals(dup[0].sourceIndex, dup[1].sourceIndex)

        val removed = PagePlanEngine.remove(dup, 1)
        assertEquals(3, removed.size)
    }

    @Test
    fun pagePlanRefusesToDeleteLastRemainingPage() {
        val single = PagePlanEngine.initialPlan(1)
        val after = PagePlanEngine.remove(single, 0)
        assertEquals(1, after.size)
    }

    @Test
    fun undoRedoStackLifecycleAndBranchDiscard() {
        val stack = UndoRedoStack("v0", maxDepth = 3)
        assertFalse(stack.canUndo)
        assertFalse(stack.canRedo)

        stack.push("v1")
        stack.push("v2")
        assertTrue(stack.canUndo)
        assertEquals("v1", stack.undo())
        assertTrue(stack.canRedo)

        // Pushing a new state discards redo branch
        stack.push("v2b")
        assertFalse(stack.canRedo)
        assertEquals("v2b", stack.current)
        assertNull(stack.redo())
    }

    @Test
    fun undoRedoStackEnforcesMaxDepth() {
        val stack = UndoRedoStack(0, maxDepth = 2)
        stack.push(1)
        stack.push(2)
        stack.push(3)
        assertEquals(2, stack.undoCount)
        assertEquals(2, stack.undo())
        assertEquals(1, stack.undo())
        assertNull(stack.undo())
    }
}
