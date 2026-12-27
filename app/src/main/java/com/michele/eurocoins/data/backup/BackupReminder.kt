package com.michele.eurocoins.data.backup

/** Da quante monete diverse (commemorative e ordinarie insieme, mai le copie) la Home ricorda di fare un backup. */
const val BACKUP_REMINDER_COINS = 20

/**
 * Promemoria di backup nella Home (2026-12-27): solo a chi ha abbastanza monete da rimpiangerle e non le ha mai messe su
 * Drive ([everSaved]). Chi lo chiude ([dismissed]) non lo rivede; chi tocca "Salva" e si ferma a metà sì, perché le monete
 * sono ancora solo sul telefono. Senza accesso Google configurato ([available] falso) il backup non si può fare.
 */
fun needsBackupReminder(coins: Int, everSaved: Boolean, dismissed: Boolean, available: Boolean): Boolean =
    available && !dismissed && !everSaved && coins >= BACKUP_REMINDER_COINS
