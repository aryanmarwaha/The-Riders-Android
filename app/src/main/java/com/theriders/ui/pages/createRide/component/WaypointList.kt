package com.theriders.ui.pages.createRide.component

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theriders.R
import com.theriders.domain.model.createride.Place
import com.theriders.domain.model.createride.RideDraft
import com.theriders.ui.pages.createRide.contract.WaypointSlot
import com.theriders.ui.pages.createRide.mapper.CreateRideUiMapper
import com.theriders.ui.theme.contants.CoralRed
import com.theriders.ui.theme.contants.CyberCyan
import com.theriders.ui.theme.contants.GraphiteSlate
import com.theriders.ui.theme.contants.IceWhite
import com.theriders.ui.theme.contants.SpotsGreen
import com.theriders.ui.theme.contants.SteelGray
import androidx.compose.ui.tooling.preview.Preview
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.preview.PreviewSamples

/** START, STOPs, "Add a stop", FINISH. Tapping a row opens the place search for it. */
@Composable
fun WaypointList(
    draft: RideDraft,
    onOpenSearch: (WaypointSlot) -> Unit,
    onRemoveStop: (Int) -> Unit,
    modifier: Modifier = Modifier,
) = WaypointList(draft.start, draft.stops, draft.end, onOpenSearch, onRemoveStop, modifier)

/** Same list for any route (e.g. editing a published ride's route). */
@Composable
fun WaypointList(
    start: Place?,
    stops: List<Place>,
    end: Place?,
    onOpenSearch: (WaypointSlot) -> Unit,
    onRemoveStop: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    CardSurface(modifier) {
        WaypointRow(
            label = stringResource(R.string.create_ride_label_start),
            place = start,
            placeholder = stringResource(R.string.create_ride_start_placeholder),
            dot = SpotsGreen,
            onClick = { onOpenSearch(WaypointSlot.Start) },
        )
        stops.forEachIndexed { index, stop ->
            Divider()
            WaypointRow(
                label = stringResource(R.string.create_ride_label_stop),
                place = stop,
                placeholder = "",
                dot = CyberCyan,
                onClick = { onOpenSearch(WaypointSlot.Stop(index)) },
                onRemove = { onRemoveStop(index) },
                removeDescription = stringResource(R.string.create_ride_remove_stop, index + 1),
            )
        }
        if (stops.size < RideDraft.MAX_STOPS) {
            Divider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clickable(role = Role.Button) { onOpenSearch(WaypointSlot.NewStop) }
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Icon(
                    painterResource(R.drawable.ic_plus),
                    contentDescription = null,
                    tint = CyberCyan,
                    modifier = Modifier.size(14.dp)
                )
                Text(stringResource(R.string.create_ride_add_stop), style = CreateRideText.link)
            }
        }
        Divider()
        WaypointRow(
            label = stringResource(R.string.create_ride_label_finish),
            place = end,
            placeholder = stringResource(R.string.create_ride_finish_placeholder),
            dot = CoralRed,
            onClick = { onOpenSearch(WaypointSlot.End) },
        )
    }
}

@Composable
private fun Divider() = HorizontalDivider(color = GraphiteSlate, thickness = 1.dp)

@Composable
private fun WaypointRow(
    label: String,
    place: Place?,
    placeholder: String,
    dot: Color,
    onClick: () -> Unit,
    onRemove: (() -> Unit)? = null,
    removeDescription: String? = null,
) {
    val resources = LocalContext.current.resources
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick)
            .padding(
                start = 16.dp,
                end = if (onRemove != null) 4.dp else 16.dp,
                top = 10.dp,
                bottom = 10.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier
            .size(12.dp)
            .background(dot, CircleShape))
        Column(Modifier.weight(1f)) {
            Text(label, style = CreateRideText.label.copy(fontSize = 11.sp))
            if (place != null) {
                Text(
                    CreateRideUiMapper.placeName(place, resources),
                    style = CreateRideText.body,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                place.address?.takeIf { it.isNotBlank() && it != place.name }?.let {
                    Text(
                        it,
                        style = CreateRideText.small,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Text(placeholder, style = CreateRideText.body.copy(color = SteelGray))
            }
        }
        if (onRemove != null) {
            IconButton(onClick = onRemove) {
                Icon(
                    painterResource(R.drawable.ic_close),
                    contentDescription = removeDescription,
                    tint = IceWhite,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun WaypointListPreview() {
    TheRidersTheme {
        WaypointList(
            draft = PreviewSamples.fullDraft,
            onOpenSearch = {},
            onRemoveStop = {},
            modifier = Modifier.padding(20.dp)
        )
    }
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun WaypointListEmptyPreview() {
    TheRidersTheme {
        WaypointList(
            draft = PreviewSamples.emptyDraft,
            onOpenSearch = {},
            onRemoveStop = {},
            modifier = Modifier.padding(20.dp)
        )
    }
}
