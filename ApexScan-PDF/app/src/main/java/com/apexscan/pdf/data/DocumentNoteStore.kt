package com.apexscan.pdf.data

import android.content.Context

object DocumentNoteStore {
    private const val PREFS_NAME = "apexscan_document_notes"

    fun getNote(context: Context, documentId: String): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(documentId, "") ?: ""
    }

    fun saveNote(context: Context, documentId: String, note: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (note.isBlank()) {
            prefs.edit().remove(documentId).apply()
        } else {
            prefs.edit().putString(documentId, note.trim()).apply()
        }
    }

    fun deleteNote(context: Context, documentId: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(documentId)
            .apply()
    }

    fun allNotes(context: Context): Map<String, String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.all.mapNotNull { (k, v) -> (v as? String)?.let { k to it } }.toMap()
    }
}
