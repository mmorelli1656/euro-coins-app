package com.michele.eurocoins.ui.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.michele.eurocoins.data.CollectionStats
import com.michele.eurocoins.data.Goal
import com.michele.eurocoins.data.GoalStore
import com.michele.eurocoins.data.StatsLayout
import com.michele.eurocoins.data.newlyDoneGoals
import com.michele.eurocoins.ui.settings.UserSettings
import java.time.LocalDate
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Statistics e "Duplicates": i numeri, la disposizione delle card e gli obiettivi personali.
 */
class StatisticsViewModel(
    /** Condiviso con tutta l'app: è già pronto quando la pagina si apre dalla Home. */
    val stats: StateFlow<CollectionStats?>,
    private val userSettings: UserSettings,
    private val goalStore: GoalStore,
) : ViewModel() {

    /** Ordine e card nascoste di Statistics: una preferenza del telefono, vedi [StatsLayout]. */
    val layout: StateFlow<StatsLayout> = userSettings.statsLayout

    fun setLayout(layout: StatsLayout) = userSettings.setStatsLayout(layout)

    /** Gli obiettivi personali di Milestones (vedi [Goal]). */
    val goals: StateFlow<List<Goal>> = goalStore.goals

    fun addGoal(goal: Goal) = goalStore.add(goal)

    fun removeGoal(id: String) = goalStore.remove(id)

    init {
        // Un obiettivo raggiunto si segna UNA VOLTA con la data e resta raggiunto: se poi il catalogo cresce (una nuova
        // commemorativa italiana) o si tolgono monete, non si "riapre". Si guarda mentre la pagina è osservata.
        viewModelScope.launch {
            combine(stats, goalStore.goals) { s, g -> s to g }.collect { (s, g) ->
                if (s != null) {
                    val done = newlyDoneGoals(g, s)
                    if (done.isNotEmpty()) goalStore.markDone(done, LocalDate.now().toEpochDay())
                }
            }
        }
    }
}
