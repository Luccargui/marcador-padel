package es.marcadorpadel

import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.Switch
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.ToggleChip
import es.marcadorpadel.logic.MatchState
import es.marcadorpadel.logic.ScoreEvent
import es.marcadorpadel.logic.Team

private val Ball = Color(0xFFD7F205)          // amarillo pelota de pádel
private val TeamAColor = Color(0xFF123A7A)     // nosotros: azul
private val TeamBColor = Color(0xFF7A1F1F)     // ellos: rojo
private val Muted = Color(0xFFB0B0B0)

private fun teamName(t: Team) = if (t == Team.A) "NOSOTROS" else "ELLOS"

class MainActivity : ComponentActivity() {

    private val vm: MatchViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Scaffold {
                    val state = vm.current
                    when {
                        state == null -> SetupScreen(vm)
                        state.isFinished -> FinishedScreen(vm, state)
                        else -> MatchScreen(
                            state = state,
                            canUndo = vm.canUndo,
                            onPoint = { team -> vm.point(team)?.let { vibrate(it) } },
                            onUndo = { vm.undo(); vibrate(ScoreEvent.POINT) },
                            onEnd = { vm.endMatch() },
                        )
                    }
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun vibrate(event: ScoreEvent) {
        val vibrator = getSystemService(Vibrator::class.java) ?: return
        val effect = when (event) {
            ScoreEvent.POINT -> VibrationEffect.createOneShot(40, VibrationEffect.DEFAULT_AMPLITUDE)
            ScoreEvent.GAME -> VibrationEffect.createOneShot(180, VibrationEffect.DEFAULT_AMPLITUDE)
            ScoreEvent.SET -> VibrationEffect.createWaveform(longArrayOf(0, 180, 120, 180), -1)
            ScoreEvent.MATCH -> VibrationEffect.createWaveform(longArrayOf(0, 300, 150, 300, 150, 300), -1)
        }
        vibrator.vibrate(effect)
    }
}

/* ---------------- Pantalla de ajustes ---------------- */

@Composable
private fun SetupScreen(vm: MatchViewModel) {
    val listState = rememberScalingLazyListState()
    ScalingLazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Text(
                "Marcador de pádel",
                color = Ball,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
        }
        item {
            ToggleChip(
                modifier = Modifier.fillMaxWidth(),
                checked = vm.config.goldenPoint,
                onCheckedChange = { vm.setGoldenPoint(it) },
                label = { Text("Punto de oro") },
                secondaryLabel = { Text(if (vm.config.goldenPoint) "Sí" else "No, con ventaja") },
                toggleControl = { Switch(checked = vm.config.goldenPoint) },
            )
        }
        item {
            ToggleChip(
                modifier = Modifier.fillMaxWidth(),
                checked = vm.config.superTieBreak,
                onCheckedChange = { vm.setSuperTieBreak(it) },
                label = { Text("Súper tie-break") },
                secondaryLabel = { Text("3er set a 10 puntos") },
                toggleControl = { Switch(checked = vm.config.superTieBreak) },
            )
        }
        item {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                onClick = { vm.toggleFirstServer() },
                label = { Text("Saca primero") },
                secondaryLabel = { Text(teamName(vm.firstServer)) },
                colors = ChipDefaults.secondaryChipColors(),
            )
        }
        item {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                onClick = { vm.startMatch() },
                label = { Text("Empezar partido", fontWeight = FontWeight.Bold) },
                colors = ChipDefaults.chipColors(backgroundColor = Ball, contentColor = Color.Black),
            )
        }
        item {
            Text(
                "Durante el partido, mantén pulsado ↶ para terminarlo",
                color = Muted,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

/* ---------------- Pantalla del partido ---------------- */

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MatchScreen(
    state: MatchState,
    canUndo: Boolean,
    onPoint: (Team) -> Unit,
    onUndo: () -> Unit,
    onEnd: () -> Unit,
) {
    // Pantalla siempre encendida mientras se juega
    val view = LocalView.current
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    var showMenu by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxSize()) {
            TeamHalf(state, Team.A, TeamAColor, Modifier.weight(1f)) { onPoint(Team.A) }
            Box(Modifier.width(2.dp).fillMaxHeight().background(Color.Black))
            TeamHalf(state, Team.B, TeamBColor, Modifier.weight(1f)) { onPoint(Team.B) }
        }

        // Arriba: sets terminados y aviso especial
        Column(
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (state.sets.isNotEmpty()) {
                Text(
                    state.sets.joinToString("  ") { "${it.a}-${it.b}" },
                    fontSize = 13.sp,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                )
            }
            state.statusLabel?.let {
                Text(it, fontSize = 11.sp, color = Ball, fontWeight = FontWeight.Bold)
            }
        }

        // Abajo: deshacer (pulsación larga = menú)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp)
                .size(40.dp)
                .clip(CircleShape)
                .background(Color(0xCC000000))
                .combinedClickable(
                    onClick = { if (canUndo) onUndo() },
                    onLongClick = { showMenu = true },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text("↶", fontSize = 22.sp, color = if (canUndo) Color.White else Color.DarkGray)
        }

        if (showMenu) {
            EndMenu(
                onContinue = { showMenu = false },
                onEnd = { showMenu = false; onEnd() },
            )
        }
    }
}

@Composable
private fun TeamHalf(
    state: MatchState,
    team: Team,
    color: Color,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(color)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (state.server == team) {
                Box(Modifier.size(9.dp).clip(CircleShape).background(Ball))
                Spacer(Modifier.width(4.dp))
            }
            Text(teamName(team), fontSize = 11.sp, color = Muted, fontWeight = FontWeight.Bold)
        }
        Text(
            state.pointLabel(team),
            fontSize = 50.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
        )
        Text(
            "${state.games(team)}",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Ball,
        )
        Text("juegos", fontSize = 10.sp, color = Muted)
        Spacer(Modifier.height(30.dp))
    }
}

@Composable
private fun EndMenu(onContinue: () -> Unit, onEnd: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF0000000))
            .clickable(onClick = onContinue),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("¿Terminar el partido?", textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Chip(
            onClick = onContinue,
            label = { Text("Seguir jugando") },
            colors = ChipDefaults.secondaryChipColors(),
        )
        Spacer(Modifier.height(4.dp))
        Chip(
            onClick = onEnd,
            label = { Text("Terminar") },
            colors = ChipDefaults.chipColors(backgroundColor = TeamBColor),
        )
    }
}

/* ---------------- Fin del partido ---------------- */

@Composable
private fun FinishedScreen(vm: MatchViewModel, state: MatchState) {
    val listState = rememberScalingLazyListState()
    ScalingLazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Text(
                if (state.winner == Team.A) "¡GANAMOS!" else "GANAN ELLOS",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = Ball,
            )
        }
        item {
            Text(
                state.sets.joinToString("   ") {
                    if (it.superTieBreak) "[${it.a}-${it.b}]" else "${it.a}-${it.b}"
                },
                fontSize = 18.sp,
                color = Color.White,
            )
        }
        item {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                onClick = { vm.endMatch() },
                label = { Text("Nuevo partido", fontWeight = FontWeight.Bold) },
                colors = ChipDefaults.chipColors(backgroundColor = Ball, contentColor = Color.Black),
            )
        }
        item {
            Chip(
                modifier = Modifier.fillMaxWidth(),
                onClick = { vm.undo() },
                label = { Text("Deshacer último punto") },
                colors = ChipDefaults.secondaryChipColors(),
            )
        }
    }
}
