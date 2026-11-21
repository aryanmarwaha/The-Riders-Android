package com.theriders.ui.pages.exploreRides.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theriders.R
import com.theriders.domain.explore.model.DistanceFilter
import com.theriders.domain.explore.model.DurationFilter
import com.theriders.domain.explore.model.NearFilter
import com.theriders.domain.explore.model.RideSearchFilters
import com.theriders.domain.explore.model.WhenFilter
import com.theriders.domain.model.createride.GeoPoint
import com.theriders.domain.model.ride.RideDifficulty
import com.theriders.ui.pages.exploreRides.contract.ExploreRidesIntent
import com.theriders.ui.pages.exploreRides.contract.FilterSection
import com.theriders.ui.pages.exploreRides.contract.FiltersSheetState
import com.theriders.ui.pages.exploreRides.contract.PlacePickerState
import com.theriders.ui.pages.exploreRides.mapper.ExploreRidesUiMapper
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.theme.contants.ElectricCyan
import com.theriders.ui.theme.contants.GraphiteSlate
import com.theriders.ui.theme.contants.KuroiBlack
import com.theriders.ui.theme.contants.ObsidianBlack
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** Explore routes filter sheet: edits [sheet]'s draft; "Show N rides" applies it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FiltersSheet(sheet: FiltersSheetState, onIntent: (ExploreRidesIntent) -> Unit) {
    ModalBottomSheet(
        onDismissRequest = { onIntent(ExploreRidesIntent.SheetDismissed) },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = KuroiBlack,
    ) {
        val picker = sheet.placePicker
        if (picker != null) PlacePicker(picker, onIntent) else FiltersContent(sheet, onIntent)
    }
    if (sheet.pickingDates) DatesDialog(sheet.draft.whenFilter, onIntent)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FiltersContent(sheet: FiltersSheetState, onIntent: (ExploreRidesIntent) -> Unit) {
    val resources = LocalContext.current.resources
    val locale = LocalConfiguration.current.locales[0]
    val draft = sheet.draft
    val listState = rememberLazyListState()
    LaunchedEffect(sheet.focus) {
        sheet.focus?.let { listState.scrollToItem(FilterSection.entries.indexOf(it)) }
    }
    Column(Modifier.fillMaxHeight(0.88f)) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 10.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.explore_filters),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
            )
            TextButton(onClick = { onIntent(ExploreRidesIntent.SheetReset) }) {
                Text(stringResource(R.string.explore_sheet_reset), fontWeight = FontWeight.SemiBold)
            }
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                horizontal = 20.dp,
                vertical = 8.dp
            ),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            item(key = FilterSection.NEAR) {
                Section(R.string.explore_section_near) {
                    val around = draft.near as? NearFilter.Around
                    ExploreChip(
                        label = stringResource(if (sheet.locating) R.string.explore_near_locating else R.string.explore_near_me),
                        selected = around?.isMyLocation == true,
                        onClick = { onIntent(ExploreRidesIntent.NearMeClicked) },
                        role = Role.RadioButton,
                    )
                    if (around != null && !around.isMyLocation) {
                        ExploreChip(
                            label = around.label,
                            selected = true,
                            onClick = {},
                            role = Role.RadioButton
                        )
                    }
                    ExploreChip(
                        label = stringResource(R.string.explore_pick_place),
                        selected = false,
                        onClick = { onIntent(ExploreRidesIntent.PickPlaceClicked) },
                        role = Role.Button,
                    )
                    ExploreChip(
                        label = stringResource(R.string.explore_anywhere),
                        selected = draft.near == NearFilter.Anywhere,
                        onClick = { onIntent(ExploreRidesIntent.NearAnywhereClicked) },
                        role = Role.RadioButton,
                    )
                }
                if (draft.near is NearFilter.Around) {
                    Section(R.string.explore_section_radius, Modifier.padding(top = 14.dp)) {
                        NearFilter.RADII_KM.forEach { km ->
                            ExploreChip(
                                label = stringResource(R.string.explore_radius_km, km),
                                selected = (draft.near as NearFilter.Around).radiusKm == km,
                                onClick = { onIntent(ExploreRidesIntent.NearRadiusSelected(km)) },
                                role = Role.RadioButton,
                            )
                        }
                    }
                }
            }
            item(key = FilterSection.WHEN) {
                Section(R.string.explore_section_when) {
                    listOf(
                        WhenFilter.AnyTime,
                        WhenFilter.Today,
                        WhenFilter.ThisWeekend,
                        WhenFilter.Next7Days
                    ).forEach { option ->
                        ExploreChip(
                            label = ExploreRidesUiMapper.whenLabel(option, resources, locale),
                            selected = draft.whenFilter == option,
                            onClick = { onIntent(ExploreRidesIntent.WhenSelected(option)) },
                            role = Role.RadioButton,
                        )
                    }
                    val picked = draft.whenFilter as? WhenFilter.Between
                    ExploreChip(
                        label = picked?.let {
                            ExploreRidesUiMapper.whenLabel(
                                it,
                                resources,
                                locale
                            )
                        }
                            ?: stringResource(R.string.explore_when_pick),
                        selected = picked != null,
                        onClick = { onIntent(ExploreRidesIntent.PickDatesClicked) },
                        role = Role.Button,
                    )
                }
            }
            item(key = FilterSection.DISTANCE) {
                Section(R.string.explore_section_distance) {
                    DistanceFilter.entries.forEach { option ->
                        ExploreChip(
                            label = stringResource(ExploreRidesUiMapper.distanceLabel(option)),
                            selected = draft.distance == option,
                            onClick = { onIntent(ExploreRidesIntent.DistanceSelected(option)) },
                            role = Role.RadioButton,
                        )
                    }
                }
            }
            item(key = FilterSection.DURATION) {
                Section(R.string.explore_section_duration) {
                    DurationFilter.entries.forEach { option ->
                        ExploreChip(
                            label = stringResource(ExploreRidesUiMapper.durationLabel(option)),
                            selected = draft.duration == option,
                            onClick = { onIntent(ExploreRidesIntent.DurationSelected(option)) },
                            role = Role.RadioButton,
                        )
                    }
                }
            }
            item(key = FilterSection.DIFFICULTY) {
                Section(R.string.explore_section_difficulty) {
                    RideDifficulty.entries.forEach { option ->
                        ExploreChip(
                            label = stringResource(ExploreRidesUiMapper.difficultyLabel(option)),
                            selected = option in draft.difficulties,
                            onClick = { onIntent(ExploreRidesIntent.DifficultyToggled(option)) },
                        )
                    }
                }
            }
            item(key = FilterSection.SPOTS) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SectionTitle(R.string.explore_section_spots)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(role = Role.Switch) {
                                onIntent(ExploreRidesIntent.SpotsOnlyChanged(!draft.hasSpotsOnly))
                            },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            stringResource(R.string.explore_spots_only),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = draft.hasSpotsOnly,
                            onCheckedChange = null,
                            colors = SwitchDefaults.colors(checkedTrackColor = ElectricCyan),
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = GraphiteSlate)
        val count = sheet.count
        Button(
            onClick = { onIntent(ExploreRidesIntent.SheetApplied) },
            colors = ButtonDefaults.buttonColors(
                containerColor = ElectricCyan,
                contentColor = ObsidianBlack
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp)
                .height(52.dp),
        ) {
            Text(
                when {
                    count == null -> stringResource(R.string.explore_show_rides)
                    count.capped -> stringResource(R.string.explore_show_many_rides, count.count)
                    count.count == 0 -> stringResource(R.string.explore_no_matches_button)
                    else -> pluralStringResource(
                        R.plurals.explore_show_n_rides,
                        count.count,
                        count.count
                    )
                },
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Section(title: Int, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SectionTitle(title)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { content() }
    }
}

@Composable
private fun SectionTitle(title: Int) {
    Text(
        stringResource(title),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.2.sp,
        color = MaterialTheme.colorScheme.tertiary,
        modifier = Modifier.semantics { heading() },
    )
}

/** "Pick a place…": Places autocomplete inside the sheet. */
@Composable
private fun PlacePicker(picker: PlacePickerState, onIntent: (ExploreRidesIntent) -> Unit) {
    val focus = androidx.compose.runtime.remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Column(
        Modifier
            .fillMaxHeight(0.88f)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onIntent(ExploreRidesIntent.PlacePickerClosed) }) {
                Icon(
                    painterResource(R.drawable.ic_chevron_left),
                    contentDescription = stringResource(R.string.explore_place_close),
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
            Box(
                Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianBlack)
                    .border(1.dp, ElectricCyan, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (picker.query.isEmpty()) {
                    Text(
                        stringResource(R.string.explore_place_hint),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
                BasicTextField(
                    value = picker.query,
                    onValueChange = { onIntent(ExploreRidesIntent.PlaceQueryChanged(it)) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onBackground),
                    cursorBrush = SolidColor(ElectricCyan),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focus),
                )
            }
        }
        if (picker.isLoading || picker.isResolving) {
            Box(Modifier
                .fillMaxWidth()
                .padding(12.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    color = ElectricCyan,
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp
                )
            }
        }
        LazyColumn {
            items(picker.suggestions, key = { it.placeId }) { suggestion ->
                Column(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = !picker.isResolving) {
                            onIntent(ExploreRidesIntent.PlaceSuggestionClicked(suggestion))
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        suggestion.primaryText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    suggestion.secondaryText?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.tertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/** Date range for "Pick dates…" (today onwards). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DatesDialog(current: WhenFilter, onIntent: (ExploreRidesIntent) -> Unit) {
    val picked = current as? WhenFilter.Between
    fun LocalDate.millis() = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    val todayMillis = LocalDate.now().millis()
    val state = rememberDateRangePickerState(
        initialSelectedStartDateMillis = picked?.first?.millis(),
        initialSelectedEndDateMillis = picked?.last?.millis(),
        selectableDates = object : androidx.compose.material3.SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                utcTimeMillis >= todayMillis
        },
    )

    fun Long.toDate(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()
    DatePickerDialog(
        onDismissRequest = { onIntent(ExploreRidesIntent.DatesDismissed) },
        confirmButton = {
            TextButton(
                enabled = state.selectedStartDateMillis != null,
                onClick = {
                    val start = state.selectedStartDateMillis?.toDate() ?: return@TextButton
                    val end = state.selectedEndDateMillis?.toDate() ?: start
                    onIntent(ExploreRidesIntent.DatesPicked(start, end))
                },
            ) { Text(stringResource(R.string.explore_dates_ok)) }
        },
        dismissButton = {
            TextButton(onClick = { onIntent(ExploreRidesIntent.DatesDismissed) }) {
                Text(stringResource(R.string.explore_dates_cancel))
            }
        },
    ) {
        DateRangePicker(state = state, modifier = Modifier.weight(1f))
    }
}

@Preview(widthDp = 390, heightDp = 800)
@Composable
private fun FiltersContentPreview() {
    TheRidersTheme {
        Box(Modifier.background(KuroiBlack)) {
            FiltersContent(
                FiltersSheetState(
                    draft = RideSearchFilters(
                        near = NearFilter.Around("Bengaluru", GeoPoint(12.97, 77.59)),
                        whenFilter = WhenFilter.ThisWeekend,
                        difficulties = setOf(RideDifficulty.EASY),
                    ),
                    count = com.theriders.domain.explore.model.RideCount(12, capped = false),
                ),
                onIntent = {},
            )
        }
    }
}
