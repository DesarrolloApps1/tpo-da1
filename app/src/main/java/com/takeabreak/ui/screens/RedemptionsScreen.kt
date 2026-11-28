package com.takeabreak.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.takeabreak.R
import com.takeabreak.domain.model.BusinessCategory
import com.takeabreak.domain.model.RedemptionStatus
import com.takeabreak.presentation.redemptions.RedemptionRow
import com.takeabreak.presentation.redemptions.RedemptionsViewModel
import com.takeabreak.ui.components.CategoryTile
import com.takeabreak.ui.components.Chip
import com.takeabreak.ui.components.CircleIconButton
import com.takeabreak.ui.components.StateContent
import com.takeabreak.ui.theme.Palette
import com.takeabreak.ui.theme.PillShape
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

// Frame 26: los activos arriba en verde con "Mostrar"; los anteriores con su estado en una píldora
@Composable
fun RedemptionsScreen(
    onShowClick: (String) -> Unit = {},
    onBack: () -> Unit = {},
    viewModel: RedemptionsViewModel = viewModel(factory = RedemptionsViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Una sola fuente de hora para las cuentas regresivas de toda la lista
    val now by produceState(Instant.now()) {
        while (true) {
            delay(1_000)
            value = Instant.now()
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            CircleIconButton(R.drawable.ic_back, stringResource(R.string.back), onBack, background = Palette.Cream)
            Text(
                stringResource(R.string.my_redemptions),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(start = 8.dp).semantics { heading() },
            )
        }
        StateContent(state, emptyText = stringResource(R.string.redemptions_empty)) { rows ->
            val (active, previous) = rows.partition { it.redemption.statusAt(now) == RedemptionStatus.ACTIVE }
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (active.isNotEmpty()) {
                    item { SectionLabel(R.string.redemptions_active) }
                    items(active, key = { it.redemption.id }) { row -> ActiveCard(row, now) { onShowClick(row.redemption.id) } }
                }
                if (previous.isNotEmpty()) {
                    item { SectionLabel(R.string.redemptions_previous, Modifier.padding(top = 12.dp)) }
                    items(previous, key = { it.redemption.id }) { row -> PreviousRow(row, now) }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: Int, modifier: Modifier = Modifier) {
    Text(
        stringResource(text).uppercase(Locale.forLanguageTag("es")),
        modifier.semantics { heading() },
        color = Palette.Muted,
        style = MaterialTheme.typography.labelLarge,
        letterSpacing = 1.5.sp,
    )
}

@Composable
private fun ActiveCard(row: RedemptionRow, now: Instant, onShow: () -> Unit) {
    val redemption = row.redemption
    val left = Duration.between(now, redemption.expiresAt ?: now).seconds.coerceAtLeast(0)
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Palette.Forest).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            CategoryTile(row.reward?.business?.category ?: BusinessCategory.OTHER)
            Column {
                Text(rowTitle(row), color = Palette.Paper, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    stringResource(R.string.redemptions_active_subtitle, row.reward?.business?.name.orEmpty(), (left / 60).toInt(), (left % 60).toInt()),
                    color = Palette.Paper.copy(alpha = 0.75f),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                formatCode(redemption.code.orEmpty()),
                Modifier.weight(1f),
                color = Palette.Lime,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
                letterSpacing = 3.sp,
            )
            Button(
                onClick = onShow,
                shape = PillShape,
                colors = ButtonDefaults.buttonColors(containerColor = Palette.Lime, contentColor = Palette.Forest),
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.redemptions_show), fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
private fun PreviousRow(row: RedemptionRow, now: Instant) {
    val status = row.redemption.statusAt(now)
    val date = row.redemption.createdAt.atZone(ZoneId.systemDefault()).format(DAY)
    val (chip, subtitle) = when (status) {
        RedemptionStatus.USED -> R.string.redemptions_chip_used to stringResource(R.string.redemptions_used_on, date)
        RedemptionStatus.REFUNDED -> R.string.redemptions_chip_refunded to stringResource(R.string.redemptions_refunded_on, date)
        else -> R.string.redemptions_chip_expired to stringResource(R.string.redemptions_expired_on, date)
    }
    Column(Modifier.semantics(mergeDescendants = true) {}) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            CategoryTile(row.reward?.business?.category ?: BusinessCategory.OTHER)
            Column(Modifier.weight(1f)) {
                Text(rowTitle(row), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, color = Palette.Muted, style = MaterialTheme.typography.bodyMedium)
            }
            // Usado en gris; devuelto o vencido en verde, porque los puntos volvieron
            if (status == RedemptionStatus.USED) {
                Chip(stringResource(chip), background = Palette.Skeleton, content = Palette.Muted)
            } else {
                Chip(stringResource(chip), background = Palette.Mint, content = Palette.Green)
            }
        }
        HorizontalDivider(Modifier.padding(start = 62.dp), color = Palette.Line)
    }
}

@Composable
private fun rowTitle(row: RedemptionRow): String = row.reward?.title ?: stringResource(R.string.redemptions_unknown_reward)

private val DAY: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.forLanguageTag("es"))
