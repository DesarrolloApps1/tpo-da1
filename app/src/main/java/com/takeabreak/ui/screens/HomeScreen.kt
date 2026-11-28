package com.takeabreak.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.takeabreak.R
import com.takeabreak.domain.model.HomeSummary
import com.takeabreak.domain.model.Reward
import com.takeabreak.presentation.home.HomeViewModel
import com.takeabreak.ui.components.AppCard
import com.takeabreak.ui.components.CategoryTile
import com.takeabreak.ui.components.DesignIcon
import com.takeabreak.ui.components.PillButton
import com.takeabreak.ui.components.RewardRow
import com.takeabreak.ui.components.StateContent
import com.takeabreak.ui.theme.Palette

// Frames 08 a 12: saldo, avance del día, meta y lo que ya alcanza. El avatar va en la barra de AppNavHost
@Composable
fun HomeScreen(
    onRewardClick: (String) -> Unit,
    onSeeAll: () -> Unit = {},
    viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    StateContent(state, emptyText = stringResource(R.string.home_empty)) { summary ->
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { PointsHero(summary) }
            // Lo ganado que el servidor todavía no confirmó se ve aparte: todavía no se puede gastar
            if (summary.pendingPoints > 0) {
                item { Text(stringResource(R.string.home_pending, summary.pendingPoints), color = Palette.Muted, style = MaterialTheme.typography.bodyMedium) }
            }
            summary.goal?.let { goal ->
                item { GoalCard(goal, summary.spendable, summary.goalSuggested, onRewardClick) }
            }
            item { StatsRow(summary) }
            if (summary.affordable.isNotEmpty()) {
                item {
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(R.string.home_affordable),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f).semantics { heading() },
                        )
                        TextButton(onClick = onSeeAll) { Text(stringResource(R.string.home_see_all), color = Palette.Green) }
                    }
                }
                items(summary.affordable.take(MAX_AFFORDABLE), key = { it.id }) { reward ->
                    RewardRow(reward.title, reward.business.name, reward.business.category, reward.points, onClick = { onRewardClick(reward.id) })
                }
            }
        }
    }
}

// Tarjeta verde: el saldo en grande, su equivalente en tiempo y un anillo con el avance del día
@Composable
private fun PointsHero(summary: HomeSummary) {
    val description = stringResource(R.string.home_hero_description, summary.balance, summary.pointsToday, summary.dailyGoal)
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Palette.Forest)
            // Círculo decorativo de Figma, arriba a la derecha; se dibuja detrás y no ocupa lugar
            .drawBehind { drawCircle(Palette.Green, radius = 130.dp.toPx(), center = Offset(size.width - 20.dp.toPx(), 50.dp.toPx())) }
            .clearAndSetSemantics { contentDescription = description },
    ) {
        Row(Modifier.fillMaxWidth().padding(22.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.home_your_points), color = Palette.Lime, style = MaterialTheme.typography.titleMedium)
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        summary.balance.toString(),
                        color = Palette.Lime,
                        style = MaterialTheme.typography.displayLarge,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = if (summary.balance >= 10_000) 48.sp else 64.sp,
                    )
                    Text(
                        " " + stringResource(R.string.home_pts_unit),
                        color = Palette.Paper,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                }
                Text(
                    stringResource(R.string.home_away, durationLabel(summary.balance)),
                    color = Palette.Paper.copy(alpha = 0.8f),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            TodayRing(summary.pointsToday, summary.dailyGoal)
        }
    }
}

@Composable
private fun TodayRing(pointsToday: Int, dailyGoal: Int) {
    val progress = (pointsToday.toFloat() / dailyGoal.coerceAtLeast(1)).coerceIn(0f, 1f)
    Box(Modifier.size(104.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 10.dp.toPx()
            val inset = stroke / 2
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(Palette.Lime.copy(alpha = 0.22f), 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
            drawArc(Palette.Lime, -90f, 360f * progress, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(durationLabel(pointsToday), color = Palette.Paper, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
            Text(stringResource(R.string.home_today_ring), color = Palette.Paper.copy(alpha = 0.75f), style = MaterialTheme.typography.labelMedium)
        }
    }
}

// Cuánto falta para la meta, en puntos y en tiempo (1 punto = 1 minuto sin uso).
// Se compara con el saldo que se puede gastar, el mismo que valida el servidor al canjear
@Composable
private fun GoalCard(goal: Reward, balance: Int, suggested: Boolean, onRewardClick: (String) -> Unit) {
    val missing = goal.points - balance
    AppCard(onClick = { onRewardClick(goal.id) }) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                CategoryTile(goal.business.category)
                Column {
                    Text(
                        stringResource(if (suggested) R.string.home_goal_suggested else R.string.home_goal_label),
                        color = Palette.Muted,
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Text("${goal.title} · ${goal.business.name}", style = MaterialTheme.typography.titleMedium)
                }
            }
            LinearProgressIndicator(
                progress = { (balance.toFloat() / goal.points.coerceAtLeast(1)).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(10.dp),
                color = Palette.Green,
                trackColor = Palette.Line,
                strokeCap = StrokeCap.Round,
                gapSize = 0.dp,
                drawStopIndicator = {},
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(R.string.home_goal_progress, balance.coerceAtMost(goal.points), goal.points),
                    color = Palette.Muted,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    if (missing > 0) stringResource(R.string.home_goal_left, missing, durationLabel(missing)) else stringResource(R.string.home_goal_ready),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.End,
                    color = Palette.Green,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
            if (missing <= 0) PillButton(stringResource(R.string.redeem), onClick = { onRewardClick(goal.id) })
        }
    }
}

@Composable
private fun StatsRow(summary: HomeSummary) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        StatCard(
            R.drawable.ic_flame, Palette.Red, stringResource(R.string.home_streak_label),
            pluralStringResource(R.plurals.days, summary.streakDays, summary.streakDays), Modifier.weight(1f),
        )
        StatCard(
            R.drawable.ic_clock, Palette.Green, stringResource(R.string.home_week_label),
            durationLabel(summary.weekMinutes), Modifier.weight(1f),
        )
    }
}

@Composable
private fun StatCard(icon: Int, tint: androidx.compose.ui.graphics.Color, label: String, value: String, modifier: Modifier) {
    AppCard(modifier.semantics(mergeDescendants = true) {}) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DesignIcon(icon, tint = tint, size = 20.dp)
                Text(label, color = Palette.Muted, style = MaterialTheme.typography.labelLarge)
            }
            Text(value, style = MaterialTheme.typography.headlineSmall)
        }
    }
}

// Duración legible a partir de minutos: "45 min", "2 h" o "2 h 15 min"
@Composable
fun durationLabel(minutes: Int): String {
    val hours = minutes / 60
    val rest = minutes % 60
    return when {
        hours == 0 -> stringResource(R.string.minutes, rest)
        rest == 0 -> stringResource(R.string.hours, hours)
        else -> stringResource(R.string.hours_minutes, hours, rest)
    }
}

// Inicio muestra unos pocos; "Ver todo" lleva a Explorar con el resto
private const val MAX_AFFORDABLE = 3
