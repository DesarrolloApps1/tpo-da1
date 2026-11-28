package com.takeabreak.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.takeabreak.R
import com.takeabreak.domain.model.BusinessCategory
import com.takeabreak.ui.theme.Palette
import com.takeabreak.ui.theme.PillShape

// Ícono y colores de cada tipo de comercio, los mismos de Figma (docs/figma/build.py)
data class CategoryStyle(@DrawableRes val icon: Int, val background: Color, val ink: Color, @StringRes val label: Int)

fun BusinessCategory.style(): CategoryStyle = when (this) {
    BusinessCategory.COFFEE -> CategoryStyle(R.drawable.ic_coffee, Palette.Pink, Palette.PinkInk, R.string.category_coffee)
    BusinessCategory.BOOKS -> CategoryStyle(R.drawable.ic_book, Palette.Sand, Palette.SandInk, R.string.category_books)
    BusinessCategory.ICE_CREAM -> CategoryStyle(R.drawable.ic_icecream, Palette.Sky, Palette.SkyInk, R.string.category_ice_cream)
    BusinessCategory.WELLNESS -> CategoryStyle(R.drawable.ic_leaf, Palette.Mint, Palette.Green, R.string.category_wellness)
    BusinessCategory.BAKERY -> CategoryStyle(R.drawable.ic_bag, Palette.Lilac, Palette.LilacInk, R.string.category_bakery)
    BusinessCategory.GROCERY -> CategoryStyle(R.drawable.ic_store, Palette.Mint, Palette.Green, R.string.category_grocery)
    BusinessCategory.OTHER -> CategoryStyle(R.drawable.ic_ticket, Palette.Sand, Palette.SandInk, R.string.category_other)
}

// Ícono de trazo del sistema de diseño. Sin descripción es decorativo y TalkBack lo saltea
@Composable
fun DesignIcon(
    @DrawableRes icon: Int,
    modifier: Modifier = Modifier,
    tint: Color = Palette.Ink,
    size: Dp = 24.dp,
    contentDescription: String? = null,
) {
    Icon(painterResource(icon), contentDescription = contentDescription, tint = tint, modifier = modifier.size(size))
}

// Cuadrado redondeado con el ícono del tipo de comercio (decorativo: el título ya dice qué es)
@Composable
fun CategoryTile(category: BusinessCategory, modifier: Modifier = Modifier, size: Dp = 48.dp, iconSize: Dp = 24.dp) {
    val style = category.style()
    Box(
        modifier.size(size).clip(RoundedCornerShape(size / 3)).background(style.background),
        contentAlignment = Alignment.Center,
    ) {
        DesignIcon(style.icon, tint = style.ink, size = iconSize)
    }
}

// Píldora de color: puntos en lima, estados en sus colores
@Composable
fun Chip(
    text: String,
    modifier: Modifier = Modifier,
    background: Color = Palette.Lime,
    content: Color = Palette.Forest,
    @DrawableRes icon: Int? = null,
) {
    Row(
        modifier.clip(PillShape).background(background).padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (icon != null) DesignIcon(icon, tint = content, size = 16.dp)
        Text(text, color = content, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

// Los puntos en lima si alcanzan; en gris si todavía no
@Composable
fun PointsChip(points: Int, modifier: Modifier = Modifier, dimmed: Boolean = false) = Chip(
    stringResource(R.string.points, points),
    modifier,
    background = if (dimmed) Palette.Skeleton else Palette.Lime,
    content = if (dimmed) Palette.Muted else Palette.Forest,
)

// Tarjeta blanca con borde suave y sin sombra: el contenedor de Inicio y Explorar
@Composable
fun AppCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Surface(
        shape = shape,
        color = Palette.Paper,
        border = BorderStroke(1.dp, Palette.Line),
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier),
        content = content,
    )
}

// Fila de premio: ícono del comercio, título, comercio (y distancia) y los puntos
@Composable
fun RewardRow(
    title: String,
    subtitle: String,
    category: BusinessCategory,
    points: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    affordable: Boolean = true,
    bordered: Boolean = true,
) {
    val body = @Composable {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            CategoryTile(category)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, color = Palette.Muted, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            PointsChip(points, dimmed = !affordable)
        }
    }
    if (bordered) {
        AppCard(modifier, onClick = onClick) { body() }
    } else {
        Box(modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick)) { body() }
    }
}

// Botón circular de 48 dp sobre las cabeceras de color (volver, fijar meta, cerrar)
@Composable
fun CircleIconButton(
    @DrawableRes icon: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    background: Color = Palette.Paper,
    tint: Color = Palette.Ink,
) {
    Box(
        modifier
            .size(48.dp)
            .clip(PillShape)
            .background(background)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        DesignIcon(icon, tint = tint, contentDescription = contentDescription)
    }
}
