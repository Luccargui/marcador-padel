package es.marcadorpadel.logic

/**
 * Lógica del marcador de pádel. Kotlin puro, sin dependencias de Android,
 * para poder probarla fácilmente.
 */

enum class Team {
    A, B;

    val other: Team get() = if (this == A) B else A
}

data class MatchConfig(
    /** true = punto de oro a 40-40; false = ventaja. */
    val goldenPoint: Boolean = true,
    /** true = si se llega a 1-1 en sets, el tercero es un súper tie-break a 10. */
    val superTieBreak: Boolean = false,
    /** Sets necesarios para ganar (2 = al mejor de 3). */
    val setsToWin: Int = 2,
)

data class SetResult(val a: Int, val b: Int, val superTieBreak: Boolean = false) {
    val winner: Team get() = if (a > b) Team.A else Team.B
}

/** Qué ha provocado el último punto, para la vibración. */
enum class ScoreEvent { POINT, GAME, SET, MATCH }

data class MatchState(
    val config: MatchConfig,
    val sets: List<SetResult> = emptyList(),
    val gamesA: Int = 0,
    val gamesB: Int = 0,
    val pointsA: Int = 0,
    val pointsB: Int = 0,
    val tieBreak: Boolean = false,
    val superTieBreak: Boolean = false,
    /** Quién saca el juego actual (en un tie-break, quién sacó el primer punto). */
    val gameServer: Team = Team.A,
    val winner: Team? = null,
) {
    companion object {
        fun start(config: MatchConfig, firstServer: Team) =
            MatchState(config = config, gameServer = firstServer)
    }

    fun points(t: Team) = if (t == Team.A) pointsA else pointsB
    fun games(t: Team) = if (t == Team.A) gamesA else gamesB
    fun setsWon(t: Team) = sets.count { it.winner == t }

    val isFinished: Boolean get() = winner != null

    /** Quién saca ahora mismo (en tie-break se alterna cada dos puntos). */
    val server: Team
        get() {
            if (!tieBreak) return gameServer
            val n = pointsA + pointsB
            return if (((n + 1) / 2) % 2 == 0) gameServer else gameServer.other
        }

    /** Texto grande de puntos para un equipo: 0, 15, 30, 40, AD o el número en tie-break. */
    fun pointLabel(t: Team): String {
        val mine = points(t)
        val theirs = points(t.other)
        if (tieBreak) return mine.toString()
        if (mine >= 3 && theirs >= 3) return if (mine > theirs) "AD" else "40"
        return listOf("0", "15", "30", "40")[mine.coerceIn(0, 3)]
    }

    /** Aviso corto de situación especial, o null. */
    val statusLabel: String?
        get() = when {
            isFinished -> null
            superTieBreak -> "SÚPER TIE-BREAK"
            tieBreak -> "TIE-BREAK"
            pointsA >= 3 && pointsB >= 3 && pointsA == pointsB ->
                if (config.goldenPoint) "PUNTO DE ORO" else "IGUALES"
            pointsA >= 3 && pointsB >= 3 -> "VENTAJA"
            else -> null
        }

    fun scorePoint(team: Team): Pair<MatchState, ScoreEvent> {
        if (isFinished) return this to ScoreEvent.MATCH

        var pa = pointsA + if (team == Team.A) 1 else 0
        var pb = pointsB + if (team == Team.B) 1 else 0

        if (tieBreak) {
            val target = if (superTieBreak) 10 else 7
            val pw = if (team == Team.A) pa else pb
            val pl = if (team == Team.A) pb else pa
            if (pw < target || pw - pl < 2) {
                return copy(pointsA = pa, pointsB = pb) to ScoreEvent.POINT
            }
            val nextServer = gameServer.other
            return if (superTieBreak) {
                finishSet(SetResult(pa, pb, superTieBreak = true), nextServer)
            } else {
                val ga = gamesA + if (team == Team.A) 1 else 0
                val gb = gamesB + if (team == Team.B) 1 else 0
                finishSet(SetResult(ga, gb), nextServer)
            }
        }

        // Juego normal
        if (!config.goldenPoint && pa >= 4 && pb >= 4) {
            // Vuelta a iguales tras perder la ventaja
            pa -= 1; pb -= 1
        }
        val pw = if (team == Team.A) pa else pb
        val pl = if (team == Team.A) pb else pa
        val gameWon = pw >= 4 && (config.goldenPoint || pw - pl >= 2)
        if (!gameWon) return copy(pointsA = pa, pointsB = pb) to ScoreEvent.POINT

        val ga = gamesA + if (team == Team.A) 1 else 0
        val gb = gamesB + if (team == Team.B) 1 else 0
        val gw = if (team == Team.A) ga else gb
        val gl = if (team == Team.A) gb else ga
        val nextServer = gameServer.other

        if (gw >= 6 && gw - gl >= 2) return finishSet(SetResult(ga, gb), nextServer)
        if (ga == 6 && gb == 6) {
            return copy(
                gamesA = ga, gamesB = gb, pointsA = 0, pointsB = 0,
                tieBreak = true, gameServer = nextServer,
            ) to ScoreEvent.GAME
        }
        return copy(
            gamesA = ga, gamesB = gb, pointsA = 0, pointsB = 0, gameServer = nextServer,
        ) to ScoreEvent.GAME
    }

    private fun finishSet(result: SetResult, nextServer: Team): Pair<MatchState, ScoreEvent> {
        val newSets = sets + result
        val wonA = newSets.count { it.winner == Team.A }
        val wonB = newSets.count { it.winner == Team.B }
        val base = copy(
            sets = newSets, gamesA = 0, gamesB = 0, pointsA = 0, pointsB = 0,
            tieBreak = false, superTieBreak = false, gameServer = nextServer,
        )
        if (wonA >= config.setsToWin) return base.copy(winner = Team.A) to ScoreEvent.MATCH
        if (wonB >= config.setsToWin) return base.copy(winner = Team.B) to ScoreEvent.MATCH
        if (config.superTieBreak && wonA == config.setsToWin - 1 && wonB == config.setsToWin - 1) {
            return base.copy(tieBreak = true, superTieBreak = true) to ScoreEvent.SET
        }
        return base to ScoreEvent.SET
    }
}

/** Guarda/lee el estado como texto simple para SharedPreferences. */
object MatchCodec {
    fun encode(s: MatchState): String = listOf(
        "v1",
        if (s.config.goldenPoint) "1" else "0",
        if (s.config.superTieBreak) "1" else "0",
        s.config.setsToWin.toString(),
        s.sets.joinToString(",") { "${it.a}-${it.b}-${if (it.superTieBreak) 1 else 0}" },
        s.gamesA, s.gamesB, s.pointsA, s.pointsB,
        if (s.tieBreak) "1" else "0",
        if (s.superTieBreak) "1" else "0",
        s.gameServer.name,
        s.winner?.name ?: "-",
    ).joinToString("|")

    fun decode(text: String): MatchState? = try {
        val p = text.split("|")
        require(p[0] == "v1" && p.size == 13)
        val sets = if (p[4].isEmpty()) emptyList() else p[4].split(",").map {
            val q = it.split("-")
            SetResult(q[0].toInt(), q[1].toInt(), q[2] == "1")
        }
        MatchState(
            config = MatchConfig(p[1] == "1", p[2] == "1", p[3].toInt()),
            sets = sets,
            gamesA = p[5].toInt(), gamesB = p[6].toInt(),
            pointsA = p[7].toInt(), pointsB = p[8].toInt(),
            tieBreak = p[9] == "1", superTieBreak = p[10] == "1",
            gameServer = Team.valueOf(p[11]),
            winner = if (p[12] == "-") null else Team.valueOf(p[12]),
        )
    } catch (e: Exception) {
        null
    }
}
