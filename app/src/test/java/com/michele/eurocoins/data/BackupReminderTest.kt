package com.michele.eurocoins.data

import com.michele.eurocoins.data.backup.needsBackupReminder
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Quando la Home mostra il promemoria di backup. Con backup e ripristini veri: `BackupLostResponseTest`. */
class BackupReminderTest {

    private fun reminds(coins: Int = 20, everSaved: Boolean = false, dismissed: Boolean = false, available: Boolean = true) =
        needsBackupReminder(coins, everSaved, dismissed, available)

    @Test
    fun startsAtTwentyCoins() {
        assertFalse(reminds(coins = 0))
        assertFalse(reminds(coins = 19))
        assertTrue(reminds(coins = 20))
        assertTrue(reminds(coins = 900))
    }

    @Test
    fun neverForWhoClosedItOrHasABackupOrCannotMakeOne() {
        assertFalse(reminds(dismissed = true))
        assertFalse(reminds(everSaved = true))
        assertFalse(reminds(available = false))
    }
}
