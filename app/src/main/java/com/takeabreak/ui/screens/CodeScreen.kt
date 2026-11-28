package com.takeabreak.ui.screens

import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.QRCodeWriter
import com.takeabreak.R
import com.takeabreak.domain.model.Redemption
import com.takeabreak.domain.model.RedemptionStatus
import com.takeabreak.domain.model.Reward
import com.takeabreak.presentation.code.CodeViewModel
import com.takeabreak.ui.components.CircleIconButton
import com.takeabreak.ui.components.DesignIcon
import com.takeabreak.ui.components.StateContent
import com.takeabreak.ui.theme.Palette
import com.takeabreak.ui.theme.PillShape
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay

// Un canje ya hecho, abierto desde Mis canjes con "Mostrar"
@Composable
fun CodeScreen(
    onDeliver: (String) -> Unit,
    onDone: () -> Unit,
    viewModel: CodeViewModel = viewModel(factory = CodeViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    StateContent(state, emptyText = stringResource(R.string.reward_not_found)) { code ->
        if (code == null) return@StateContent
        CodeView(code.redemption, code.reward, onDeliver = { onDeliver(code.redemption.id) }, onDone = onDone)
    }
}

// Frame 20: fondo verde, QR y código grande en lima. La hora con segundos y el punto que late
// le muestran al cajero que es la pantalla real y no una captura. El brillo sube mientras se ve
@Composable
fun CodeView(redemption: Redemption, reward: Reward?, onDeliver: () -> Unit, onDone: () -> Unit) {
    val now by produceState(Instant.now()) {
        while (true) {
            delay(1_000)
            value = Instant.now()
        }
    }
    val active = redemption.statusAt(now) == RedemptionStatus.ACTIVE
    val code = redemption.code.orEmpty()
    if (active) FullBrightness()

    Box(Modifier.fillMaxSize().background(Palette.Forest)) {
        Box(Modifier.size(360.dp).offset(x = (-180).dp, y = (-140).dp).clip(CircleShape).background(Palette.Green.copy(alpha = 0.55f)))
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(Modifier.fillMaxWidth()) {
                CircleIconButton(R.drawable.ic_close, stringResource(R.string.close), onDone, background = Palette.Forest, tint = Palette.Paper)
            }
            Text(
                stringResource(R.string.code_title),
                color = Palette.Paper,
                style = MaterialTheme.typography.headlineLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            if (active && code.isNotEmpty()) QrCode(code)
            Text(
                formatCode(code),
                color = if (active) Palette.Lime else Palette.Paper.copy(alpha = 0.5f),
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 44.sp,
                letterSpacing = 6.sp,
                modifier = Modifier.semantics { contentDescription = code.toList().joinToString(" ") },
            )
            reward?.let {
                Text("${it.title} · ${it.business.name}", color = Palette.Paper.copy(alpha = 0.8f), textAlign = TextAlign.Center)
            }
            if (active) {
                val left = Duration.between(now, redemption.expiresAt ?: now).seconds.coerceAtLeast(0)
                Row(
                    Modifier.border(1.5.dp, Palette.Lime, PillShape).padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DesignIcon(R.drawable.ic_clock, tint = Palette.Lime, size = 20.dp)
                    Text(
                        stringResource(R.string.code_expires_in, (left / 60).toInt(), (left % 60).toInt()),
                        color = Palette.Lime,
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                LiveClock(now)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DesignIcon(R.drawable.ic_sun, tint = Palette.Paper.copy(alpha = 0.8f), size = 20.dp)
                    Text(stringResource(R.string.code_brightness), color = Palette.Paper.copy(alpha = 0.8f), style = MaterialTheme.typography.bodyMedium)
                }
            } else {
                Text(stringResource(statusText(redemption.statusAt(now))), color = Palette.Paper, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.size(8.dp))
            // El cajero confirma la entrega con el PIN del local; "Listo" cierra sin tocar el canje
            if (active) {
                OutlinedButton(
                    onClick = onDeliver,
                    shape = PillShape,
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, Palette.Paper.copy(alpha = 0.6f)),
                    modifier = Modifier.widthIn(max = 320.dp).fillMaxWidth().heightIn(min = 56.dp),
                ) { Text(stringResource(R.string.redemptions_deliver), color = Palette.Paper) }
            }
            Button(
                onClick = onDone,
                shape = PillShape,
                colors = ButtonDefaults.buttonColors(containerColor = Palette.Lime, contentColor = Palette.Forest),
                modifier = Modifier.widthIn(max = 320.dp).fillMaxWidth().heightIn(min = 56.dp),
            ) { Text(stringResource(R.string.done), fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
private fun LiveClock(now: Instant) {
    val pulse = rememberInfiniteTransition(label = "pulse")
    val alpha by pulse.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "alpha",
    )
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(12.dp).clip(CircleShape).background(Palette.Lime.copy(alpha = alpha)))
        Text(stringResource(R.string.redeem_now, now.atZone(ZoneId.systemDefault()).format(CLOCK)), color = Palette.Paper)
    }
}

// QR del código, en verde oscuro sobre blanco para que lo lea cualquier lector
@Composable
private fun QrCode(code: String) {
    val matrix = remember(code) { encodeQr(code) }
    val description = stringResource(R.string.code_qr_description, code)
    Box(
        Modifier
            .size(220.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(Palette.Paper)
            .padding(20.dp)
            .semantics { contentDescription = description },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val cell = size.width / matrix.width
            for (y in 0 until matrix.height) for (x in 0 until matrix.width) {
                if (matrix[x, y]) drawRect(Palette.Forest, Offset(x * cell, y * cell), Size(cell + 0.5f, cell + 0.5f))
            }
        }
    }
}

private fun encodeQr(text: String): BitMatrix =
    QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 0, 0, mapOf(EncodeHintType.MARGIN to 0))

// Brillo al máximo y pantalla prendida mientras el código está a la vista; al salir vuelve a lo que tenía
@Composable
private fun FullBrightness() {
    val activity = LocalActivity.current ?: return
    DisposableEffect(activity) {
        val window = activity.window
        val previous = window.attributes.screenBrightness
        window.setBrightness(WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window.setBrightness(previous)
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
}

private fun android.view.Window.setBrightness(value: Float) {
    attributes = attributes.apply { screenBrightness = value }
}

// "K7QM2X" se lee mejor dictado de a tres: "K7Q·M2X"
internal fun formatCode(code: String): String =
    if (code.length == 6) "${code.take(3)}·${code.drop(3)}" else code

private fun statusText(status: RedemptionStatus): Int = when (status) {
    RedemptionStatus.USED -> R.string.redemptions_used
    RedemptionStatus.REFUNDED -> R.string.redemptions_refunded
    else -> R.string.redemptions_expired
}

private val CLOCK: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")
