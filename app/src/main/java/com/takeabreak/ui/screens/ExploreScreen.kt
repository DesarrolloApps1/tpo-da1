package com.takeabreak.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.MarkerComposable
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import com.takeabreak.BuildConfig
import com.takeabreak.R
import com.takeabreak.domain.model.BusinessCategory
import com.takeabreak.domain.model.Coordinates
import com.takeabreak.domain.usecase.RewardListItem
import com.takeabreak.presentation.explore.ExploreListing
import com.takeabreak.presentation.explore.ExploreViewModel
import com.takeabreak.ui.components.CircleIconButton
import com.takeabreak.ui.components.DesignIcon
import com.takeabreak.ui.components.RewardRow
import com.takeabreak.ui.components.StateContent
import com.takeabreak.ui.components.style
import com.takeabreak.ui.theme.Palette
import com.takeabreak.ui.theme.PillShape
import java.time.Duration
import java.time.Instant
import java.util.Locale

@Composable
private fun updatedAgo(synced: Instant): String {
    val minutes = Duration.between(synced, Instant.now()).toMinutes()
    return when {
        minutes < 1 -> stringResource(R.string.explore_updated_now)
        minutes < 60 -> stringResource(R.string.explore_updated_ago, stringResource(R.string.minutes, minutes.toInt()))
        else -> stringResource(R.string.explore_updated_ago, stringResource(R.string.hours, (minutes / 60).toInt()))
    }
}

// Frames 13 a 16: buscador y chips arriba, el mapa orienta y la lista, en la hoja de abajo al alcance
// del pulgar, es la que se toca. Sin la API key de Maps queda la misma pantalla sin el mapa
@Composable
fun ExploreScreen(
    onRewardClick: (String) -> Unit,
    viewModel: ExploreViewModel = viewModel(factory = ExploreViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val listing by viewModel.listing.collectAsStateWithLifecycle()
    val lastSync by viewModel.lastSync.collectAsStateWithLifecycle()

    // Se pide bajo demanda, con el botón de ubicación; si lo rechaza, la lista sigue de la A a la Z sin insistir
    val askLocation = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
        if (granted.values.any { it }) viewModel.locate()
    }
    val onLocate = { askLocation.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)) }

    val filters = @Composable { modifier: Modifier ->
        Filters(
            listing,
            onQuery = viewModel::search,
            onAll = viewModel::clearFilters,
            onAffordable = viewModel::toggleAffordable,
            onCategory = viewModel::selectCategory,
            modifier = modifier,
        )
    }
    val list: LazyListScope.() -> Unit = {
        item { ListHeader(listing, lastSync, onLocate) }
        rewardItems(listing, onRewardClick)
    }

    StateContent(state, emptyText = stringResource(R.string.explore_empty), onRetry = viewModel::refresh) {
        if (BuildConfig.MAPS_API_KEY.isNotBlank()) {
            MapLayout(listing, filters, list, onLocate)
        } else {
            Column(Modifier.fillMaxSize()) {
                filters(Modifier.padding(top = 8.dp))
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp), content = list)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MapLayout(
    listing: ExploreListing,
    filters: @Composable (Modifier) -> Unit,
    list: LazyListScope.() -> Unit,
    onLocate: () -> Unit,
) {
    BottomSheetScaffold(
        sheetPeekHeight = 300.dp,
        sheetContainerColor = Palette.Paper,
        containerColor = Palette.Cream,
        sheetContent = { LazyColumn(Modifier.fillMaxWidth().heightIn(max = 640.dp), content = list) },
    ) { padding ->
        Box(Modifier.fillMaxSize()) {
            RewardsMap(listing, Modifier.fillMaxSize())
            filters(Modifier.align(Alignment.TopCenter).padding(top = 8.dp))
            CircleIconButton(
                R.drawable.ic_locate,
                stringResource(R.string.explore_my_location),
                onLocate,
                tint = Palette.Blue,
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = padding.calculateBottomPadding() + 16.dp),
            )
        }
    }
}

// Buscador y chips: Todo, Te alcanza y un chip por tipo de comercio del catálogo
@Composable
private fun Filters(
    listing: ExploreListing,
    onQuery: (String) -> Unit,
    onAll: () -> Unit,
    onAffordable: () -> Unit,
    onCategory: (BusinessCategory) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        TextField(
            value = listing.query,
            onValueChange = onQuery,
            placeholder = { Text(stringResource(R.string.explore_search_hint)) },
            leadingIcon = { DesignIcon(R.drawable.ic_search, tint = Palette.Muted) },
            trailingIcon = if (listing.query.isNotEmpty()) {
                { CircleIconButton(R.drawable.ic_close, stringResource(R.string.explore_clear_search), { onQuery("") }, background = Color.Transparent, tint = Palette.Muted) }
            } else null,
            singleLine = true,
            shape = PillShape,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Palette.Paper,
                unfocusedContainerColor = Palette.Paper,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
            ),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).border(1.dp, Palette.Line, PillShape),
        )
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item { FilterPill(stringResource(R.string.explore_all), selected = !listing.onlyAffordable && listing.category == null, onClick = onAll) }
            item { FilterPill(stringResource(R.string.reward_affordable), selected = listing.onlyAffordable, onClick = onAffordable) }
            items(listing.categories, key = { it.name }) { category ->
                FilterPill(stringResource(category.style().label), selected = listing.category == category, onClick = { onCategory(category) })
            }
        }
    }
}

@Composable
private fun FilterPill(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .heightIn(min = 48.dp)
            .clip(PillShape)
            .background(if (selected) Palette.Forest else Palette.Paper)
            .border(1.dp, if (selected) Palette.Forest else Palette.Line, PillShape)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = if (selected) Palette.Paper else Palette.Ink, style = MaterialTheme.typography.titleSmall)
    }
}

@Composable
private fun ListHeader(listing: ExploreListing, lastSync: Instant?, onLocate: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                pluralStringResource(R.plurals.explore_count, listing.items.size, listing.items.size),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                stringResource(if (listing.here != null) R.string.explore_sorted_distance else R.string.explore_sorted_name),
                color = Palette.Muted,
                style = MaterialTheme.typography.bodyMedium,
            )
            lastSync?.let { Text(updatedAgo(it), color = Palette.Muted, style = MaterialTheme.typography.labelMedium) }
        }
        // Sin mapa, el botón de ubicación va acá; con mapa está sobre el mapa
        if (listing.here == null && BuildConfig.MAPS_API_KEY.isBlank()) {
            CircleIconButton(R.drawable.ic_locate, stringResource(R.string.explore_use_location), onLocate, background = Palette.Cream, tint = Palette.Green)
        }
    }
}

private fun LazyListScope.rewardItems(listing: ExploreListing, onRewardClick: (String) -> Unit) {
    if (listing.items.isEmpty()) {
        item {
            val onlyAffordableHidesAll = listing.onlyAffordable && listing.query.isBlank() && listing.category == null
            val text = if (onlyAffordableHidesAll) R.string.explore_none_affordable else R.string.explore_no_results
            Text(stringResource(text), Modifier.padding(20.dp), color = Palette.Muted)
        }
    }
    items(listing.items, key = { it.reward.id }) { item -> ExploreRow(item, onRewardClick) }
}

@Composable
private fun ExploreRow(item: RewardListItem, onRewardClick: (String) -> Unit) {
    val business = item.reward.business.name
    RewardRow(
        title = item.reward.title,
        subtitle = item.distanceMeters?.let { stringResource(R.string.explore_business_distance, business, distanceLabel(it)) } ?: business,
        category = item.reward.business.category,
        points = item.reward.points,
        affordable = item.affordable,
        bordered = false,
        onClick = { onRewardClick(item.reward.id) },
        modifier = Modifier.padding(horizontal = 8.dp),
    )
}

// Un marcador por comercio con el ícono de su tipo. Se centra en el usuario si hay ubicación; si no, en el primer comercio
@Composable
private fun RewardsMap(listing: ExploreListing, modifier: Modifier) {
    val businesses = listing.items.map { it.reward.business }.distinctBy { it.id }
    val center = listing.here ?: businesses.firstOrNull()?.location ?: BuenosAires
    val camera = rememberCameraPositionState { position = CameraPosition.fromLatLngZoom(center.toLatLng(), 13f) }
    LaunchedEffect(listing.here) {
        listing.here?.let { camera.position = CameraPosition.fromLatLngZoom(it.toLatLng(), 14f) }
    }
    GoogleMap(
        modifier = modifier,
        cameraPositionState = camera,
        properties = MapProperties(isMyLocationEnabled = listing.here != null),
        uiSettings = MapUiSettings(zoomControlsEnabled = false, myLocationButtonEnabled = false),
    ) {
        businesses.forEach { business ->
            val markerState = remember(business.id) { MarkerState(business.location.toLatLng()) }
            val style = business.category.style()
            MarkerComposable(business.id, state = markerState, title = business.name, snippet = business.address) {
                Box(
                    Modifier.size(40.dp).clip(CircleShape).background(Palette.Forest).border(3.dp, Palette.Paper, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    DesignIcon(style.icon, tint = Palette.Lime, size = 20.dp)
                }
            }
        }
    }
}

@Composable
private fun distanceLabel(meters: Int): String =
    if (meters < 1000) stringResource(R.string.explore_distance_m, meters)
    else stringResource(R.string.explore_distance_km, String.format(Locale.forLanguageTag("es"), "%.1f", meters / 1000.0))

private fun Coordinates.toLatLng() = LatLng(lat, lng)

private val BuenosAires = Coordinates(-34.6037, -58.3816)
