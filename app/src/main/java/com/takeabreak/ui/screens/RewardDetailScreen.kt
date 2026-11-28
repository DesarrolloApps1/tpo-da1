package com.takeabreak.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.takeabreak.R
import com.takeabreak.domain.model.Reward
import com.takeabreak.presentation.reward.RewardDetailViewModel
import com.takeabreak.ui.components.CircleIconButton
import com.takeabreak.ui.components.Chip
import com.takeabreak.ui.components.DesignIcon
import com.takeabreak.ui.components.PillButton
import com.takeabreak.ui.components.PointsChip
import com.takeabreak.ui.components.StateContent
import com.takeabreak.ui.components.style
import com.takeabreak.ui.theme.Palette

// Frames 17 y 18: cabecera con el ícono del comercio, los datos para ir y, abajo al alcance del pulgar,
// cuánto queda después de canjear y el botón. Con saldo insuficiente se dice cuánto falta en tiempo
@Composable
fun RewardDetailScreen(
    onRedeem: (String) -> Unit,
    onBack: () -> Unit = {},
    viewModel: RewardDetailViewModel = viewModel(factory = RewardDetailViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val balance by viewModel.balance.collectAsStateWithLifecycle()
    val isGoal by viewModel.isGoal.collectAsStateWithLifecycle()

    StateContent(state, emptyText = stringResource(R.string.reward_not_found)) { reward ->
        if (reward == null) return@StateContent
        val missing = reward.points - balance
        Column(Modifier.fillMaxSize()) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Header(reward, isGoal, onBack, onSetGoal = viewModel::setAsGoal)
                Body(reward, missing)
            }
            Footer(reward, balance, missing, offline = state.isOffline, onRedeem = { onRedeem(reward.id) })
        }
    }
}

@Composable
private fun Header(reward: Reward, isGoal: Boolean, onBack: () -> Unit, onSetGoal: () -> Unit) {
    val style = reward.business.category.style()
    Box(Modifier.fillMaxWidth().height(280.dp).background(style.background)) {
        Box(Modifier.size(300.dp).align(Alignment.TopEnd).offset(x = 110.dp, y = (-130).dp).clip(CircleShape).background(Palette.Paper.copy(alpha = 0.35f)))
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircleIconButton(R.drawable.ic_back, stringResource(R.string.back), onBack)
            Spacer(Modifier.weight(1f))
            // Fijar como meta: arriba, porque se usa menos que canjear (Fitts)
            CircleIconButton(
                R.drawable.ic_flag,
                stringResource(if (isGoal) R.string.reward_goal_set else R.string.set_goal),
                onSetGoal,
                background = if (isGoal) Palette.Forest else Palette.Paper,
                tint = if (isGoal) Palette.Lime else Palette.Ink,
            )
        }
        Box(
            Modifier.size(128.dp).align(Alignment.Center).offset(y = 20.dp).clip(CircleShape).background(Palette.Paper),
            contentAlignment = Alignment.Center,
        ) {
            DesignIcon(style.icon, tint = style.ink, size = 56.dp)
        }
    }
}

@Composable
private fun Body(reward: Reward, missing: Int) {
    val context = LocalContext.current
    val business = reward.business
    Column(Modifier.padding(horizontal = 20.dp, vertical = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(business.name, color = Palette.Muted, style = MaterialTheme.typography.titleMedium)
        Text(reward.title, style = MaterialTheme.typography.headlineLarge, modifier = Modifier.semantics { heading() })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PointsChip(reward.points)
            if (missing <= 0) {
                Chip(stringResource(R.string.reward_affordable), background = Palette.Mint, content = Palette.Green, icon = R.drawable.ic_check)
            } else {
                Chip(stringResource(R.string.reward_missing_chip, missing), background = Palette.AmberBg, content = Palette.SandInk)
            }
        }
        if (missing > 0) {
            Text(stringResource(R.string.reward_missing_time, durationLabel(missing)), color = Palette.Muted)
        }
        Spacer(Modifier.height(4.dp))
        InfoRow(R.drawable.ic_pin, "${business.neighborhood} · ${business.address}") {
            TextButton(onClick = { context.openMap(business.location.lat, business.location.lng, business.name) }) {
                Text(stringResource(R.string.reward_see_on_map), color = Palette.Green, fontWeight = FontWeight.Bold)
            }
        }
        InfoRow(R.drawable.ic_clock, business.openingHours)
        InfoRow(R.drawable.ic_ticket, stringResource(R.string.reward_in_person))
        InfoRow(R.drawable.ic_store, stringResource(R.string.reward_daily_stock, reward.dailyStock), divider = false)
    }
}

@Composable
private fun InfoRow(@DrawableRes icon: Int, text: String, divider: Boolean = true, trailing: @Composable (() -> Unit)? = null) {
    Column {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 52.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            DesignIcon(icon, tint = Palette.Green)
            Text(text, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            trailing?.invoke()
        }
        if (divider) HorizontalDivider(Modifier.padding(start = 40.dp), color = Palette.Line)
    }
}

@Composable
private fun Footer(reward: Reward, balance: Int, missing: Int, offline: Boolean, onRedeem: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(Palette.Paper).padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // El código lo genera el servidor: sin conexión se explica y no se descuenta nada
        val note = when {
            offline -> stringResource(R.string.redeem_needs_connection)
            missing <= 0 -> stringResource(R.string.reward_left_after, balance - reward.points)
            else -> null
        }
        note?.let { Text(it, color = Palette.Muted, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center) }
        PillButton(
            stringResource(R.string.reward_redeem_for, reward.points),
            onClick = onRedeem,
            enabled = missing <= 0 && !offline,
        )
    }
}

// Abre la app de mapas en el comercio; si no hay ninguna instalada no hace nada
private fun Context.openMap(lat: Double, lng: Double, label: String) {
    val uri = Uri.parse("geo:$lat,$lng?q=$lat,$lng(${Uri.encode(label)})")
    try {
        startActivity(Intent(Intent.ACTION_VIEW, uri))
    } catch (_: ActivityNotFoundException) {
    }
}
