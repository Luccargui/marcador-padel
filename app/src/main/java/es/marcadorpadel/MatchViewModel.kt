package es.marcadorpadel

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import es.marcadorpadel.logic.MatchCodec
import es.marcadorpadel.logic.MatchConfig
import es.marcadorpadel.logic.MatchState
import es.marcadorpadel.logic.ScoreEvent
import es.marcadorpadel.logic.Team

class MatchViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = app.getSharedPreferences("marcador", Context.MODE_PRIVATE)

    /** Historial de estados: el último es el actual. Permite deshacer. */
    var history by mutableStateOf<List<MatchState>>(emptyList())
        private set

    /** Ajustes que se usarán al empezar un partido nuevo. */
    var config by mutableStateOf(
        MatchConfig(
            goldenPoint = prefs.getBoolean("golden", true),
            superTieBreak = prefs.getBoolean("stb", false),
        )
    )
        private set

    var firstServer by mutableStateOf(Team.A)
        private set

    val current: MatchState? get() = history.lastOrNull()
    val canUndo: Boolean get() = history.size > 1

    init {
        val saved = prefs.getString("history", null)
        if (!saved.isNullOrEmpty()) {
            history = saved.split("\n").mapNotNull { MatchCodec.decode(it) }
        }
    }

    fun setGoldenPoint(v: Boolean) {
        config = config.copy(goldenPoint = v)
        prefs.edit().putBoolean("golden", v).apply()
    }

    fun setSuperTieBreak(v: Boolean) {
        config = config.copy(superTieBreak = v)
        prefs.edit().putBoolean("stb", v).apply()
    }

    fun toggleFirstServer() {
        firstServer = firstServer.other
    }

    fun startMatch() {
        history = listOf(MatchState.start(config, firstServer))
        save()
    }

    /** Suma un punto y devuelve qué ha pasado (para vibrar), o null si no hay partido. */
    fun point(team: Team): ScoreEvent? {
        val state = current ?: return null
        if (state.isFinished) return null
        val (next, event) = state.scorePoint(team)
        history = (history + next).takeLast(MAX_HISTORY)
        save()
        return event
    }

    fun undo() {
        if (!canUndo) return
        history = history.dropLast(1)
        save()
    }

    fun endMatch() {
        history = emptyList()
        save()
    }

    private fun save() {
        prefs.edit()
            .putString("history", history.joinToString("\n") { MatchCodec.encode(it) })
            .apply()
    }

    private companion object {
        const val MAX_HISTORY = 500
    }
}
