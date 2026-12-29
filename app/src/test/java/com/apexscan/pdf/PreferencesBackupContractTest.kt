package com.apexscan.pdf

import com.apexscan.pdf.data.preferences.PreferencesContract
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PreferencesBackupContractTest {

    private fun resolveResXml(name: String): File {
        val candidates = listOf(
            File("src/main/res/xml/$name"),
            File("app/src/main/res/xml/$name")
        )
        return candidates.first { it.exists() }
    }

    @Test
    fun contractMatchesXmlFilename() {
        assertEquals("apexscan_settings_v2.xml", PreferencesContract.SETTINGS_PREF_XML)
    }

    @Test
    fun backupRulesMatchPreferencesContract() {
        val backupXml = resolveResXml("backup_rules.xml").readText()
        assertTrue(backupXml.contains("path=\"${PreferencesContract.SETTINGS_PREF_XML}\""))
        assertFalse(backupXml.contains("domain=\"cache\""))
    }

    @Test
    fun dataExtractionRulesMatchPreferencesContract() {
        val rulesXml = resolveResXml("data_extraction_rules.xml").readText()
        assertTrue(rulesXml.contains("path=\"${PreferencesContract.SETTINGS_PREF_XML}\""))
        assertFalse(rulesXml.contains("domain=\"cache\""))
    }
}
