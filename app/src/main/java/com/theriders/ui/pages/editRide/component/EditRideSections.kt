package com.theriders.ui.pages.editRide.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.theriders.R
import com.theriders.domain.model.createride.RideDraft
import com.theriders.domain.model.ride.RideImage
import com.theriders.domain.model.ride.RideRouteEdit
import com.theriders.domain.model.ride.VehicleType
import com.theriders.domain.model.ride.toRouteEdit
import com.theriders.ui.pages.createRide.component.CardSurface
import com.theriders.ui.pages.createRide.component.CreateRideText
import com.theriders.ui.pages.createRide.component.PrimaryButton
import com.theriders.ui.pages.createRide.component.RouteMap
import com.theriders.ui.pages.createRide.mapper.CreateRideUiMapper
import com.theriders.ui.pages.editRide.contract.UploadProgress
import com.theriders.ui.pages.routeEditor.screen.routeSummary
import com.theriders.ui.preview.PreviewSamples
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.theme.contants.ChipScrim
import com.theriders.ui.theme.contants.CoralRed
import com.theriders.ui.theme.contants.CyberCyan
import com.theriders.ui.theme.contants.GraphiteSlate
import com.theriders.ui.theme.contants.IceWhite
import com.theriders.ui.theme.contants.KuroiBlack
import com.theriders.ui.theme.contants.ObsidianBlack
import com.theriders.ui.theme.contants.SunAmber

/**
 * Route card on Edit ride: a still map, "Start → Finish · stops", distance and time, and Edit route. Shows an
 * "Edited" pill (with Undo) for an unsaved new route, and a hint when the vehicle changed since it was routed.
 */
@Composable
fun RouteSection(
    route: RideRouteEdit?,
    edited: Boolean,
    showVehicleHint: Boolean,
    vehicle: VehicleType,
    enabled: Boolean,
    onEdit: () -> Unit,
    onUndo: () -> Unit,
    onRecheck: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val resources = LocalContext.current.resources
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.edit_ride_route_label),
                style = CreateRideText.label,
                modifier = Modifier.weight(1f)
            )
            if (edited) {
                Text(
                    stringResource(R.string.edit_ride_route_edited),
                    style = CreateRideText.label.copy(color = ObsidianBlack, fontSize = 11.sp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(SunAmber)
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                )
                TextButton(onClick = onUndo, enabled = enabled) {
                    Text(stringResource(R.string.edit_ride_route_undo), style = CreateRideText.link)
                }
            }
        }
        CardSurface {
            if (route != null) {
                RouteMap(
                    start = route.start,
                    stops = route.stops,
                    end = route.end,
                    route = route.route,
                    onLongPress = {},
                    contentDescription = stringResource(
                        R.string.edit_ride_route_map,
                        CreateRideUiMapper.placeName(route.start, resources),
                        CreateRideUiMapper.placeName(route.end, resources),
                    ),
                    interactive = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                )
            }
            Column(
                Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (route != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            stringResource(
                                R.string.edit_ride_route_from_to,
                                CreateRideUiMapper.placeName(route.start, resources),
                                CreateRideUiMapper.placeName(route.end, resources),
                            ),
                            style = CreateRideText.bodyStrong.copy(fontSize = 16.sp),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val stops = route.stops.size
                        Text(
                            listOfNotNull(
                                if (stops > 0) pluralStringResource(
                                    R.plurals.edit_ride_route_stops,
                                    stops,
                                    stops
                                ) else null,
                                if (route.route.distanceMeters > 0) routeSummary(
                                    route.route,
                                    resources
                                ) else null,
                            ).joinToString(" · "),
                            style = CreateRideText.small,
                        )
                    }
                } else {
                    Text(
                        stringResource(R.string.edit_ride_route_none),
                        style = CreateRideText.small
                    )
                }
                OutlinedButton(
                    onClick = onEdit,
                    enabled = enabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberCyan),
                ) {
                    Icon(
                        painterResource(R.drawable.ic_route),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        stringResource(R.string.edit_ride_route_edit),
                        style = CreateRideText.bodyStrong.copy(fontSize = 15.sp, color = CyberCyan),
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
        }
        if (showVehicleHint) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(SunAmber.copy(alpha = 0.10f))
                    .border(1.dp, SunAmber.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(
                        if (vehicle == VehicleType.BICYCLE) R.string.edit_ride_route_vehicle_hint_bicycle
                        else R.string.edit_ride_route_vehicle_hint_motorcycle
                    ),
                    style = CreateRideText.small.copy(color = IceWhite),
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onRecheck, enabled = enabled) {
                    Text(
                        stringResource(R.string.edit_ride_route_recheck),
                        style = CreateRideText.link
                    )
                }
            }
        }
    }
}

/**
 * The ride's published photos (first = cover). Changes apply right away: tap a photo to make it the cover, × to
 * remove it (confirmed first), + to add more.
 */
@Composable
fun RidePhotosEditor(
    images: List<RideImage>,
    busy: Boolean,
    uploadProgress: UploadProgress?,
    onAdd: () -> Unit,
    onRemove: (String) -> Unit,
    onMakeCover: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var confirmRemove by remember { mutableStateOf<String?>(null) }
    val tileShape = RoundedCornerShape(18.dp)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.create_ride_photos),
                style = CreateRideText.label,
                modifier = Modifier.weight(1f)
            )
            Text(
                stringResource(R.string.create_ride_photos_count, images.size),
                style = CreateRideText.small
            )
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            itemsIndexed(images, key = { _, image -> image.id ?: image.mediaKey }) { index, image ->
                val id = image.id
                val isCover = index == 0
                val description = stringResource(R.string.create_ride_photo_description, index + 1)
                val makeCoverLabel =
                    stringResource(R.string.create_ride_photo_make_cover, index + 1)
                Box(
                    modifier = Modifier
                        .size(width = if (isCover) 150.dp else 112.dp, height = 112.dp)
                        .clip(tileShape)
                        .border(1.dp, GraphiteSlate, tileShape)
                        .background(KuroiBlack)
                        .then(
                            if (isCover || id == null) Modifier
                            else Modifier.clickable(
                                role = Role.Button,
                                enabled = !busy,
                                onClickLabel = makeCoverLabel,
                            ) { onMakeCover(id) }
                        )
                        .semantics { contentDescription = description },
                ) {
                    AsyncImage(
                        // Presigned URLs change every hour: cache by the stable media key.
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(image.url)
                            .memoryCacheKey(image.mediaKey)
                            .diskCacheKey(image.mediaKey)
                            .build(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize(),
                    )
                    if (isCover) {
                        Text(
                            stringResource(R.string.create_ride_photo_cover),
                            style = CreateRideText.label.copy(
                                color = IceWhite,
                                fontSize = 12.sp,
                                letterSpacing = 0.8.sp
                            ),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(10.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(ChipScrim)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    if (id != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(44.dp)
                                .clickable(role = Role.Button, enabled = !busy) {
                                    confirmRemove = id
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(ChipScrim),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painterResource(R.drawable.ic_close),
                                    contentDescription = stringResource(
                                        R.string.create_ride_photo_remove,
                                        index + 1
                                    ),
                                    tint = IceWhite,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                }
            }
            if (images.size < RideDraft.MAX_PHOTOS || uploadProgress != null) {
                item(key = "add") {
                    Column(
                        modifier = Modifier
                            .size(width = 100.dp, height = 112.dp)
                            .clip(tileShape)
                            .background(KuroiBlack)
                            .border(BorderStroke(1.5.dp, GraphiteSlate), tileShape)
                            .clickable(role = Role.Button, enabled = !busy, onClick = onAdd)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                        verticalArrangement = Arrangement.spacedBy(
                            6.dp,
                            Alignment.CenterVertically
                        ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (busy) {
                            CircularProgressIndicator(
                                color = CyberCyan,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(22.dp)
                            )
                            if (uploadProgress != null) {
                                Text(
                                    stringResource(
                                        R.string.edit_ride_photos_uploading,
                                        uploadProgress.done,
                                        uploadProgress.total
                                    ),
                                    style = CreateRideText.small,
                                )
                            }
                        } else {
                            Icon(
                                painterResource(R.drawable.ic_image_plus),
                                contentDescription = null,
                                tint = CyberCyan,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                stringResource(R.string.create_ride_photos_add),
                                style = CreateRideText.link.copy(fontSize = 14.sp)
                            )
                        }
                    }
                }
            }
        }
        Text(stringResource(R.string.edit_ride_photos_note), style = CreateRideText.small)
    }

    confirmRemove?.let { id ->
        AlertDialog(
            onDismissRequest = { confirmRemove = null },
            containerColor = KuroiBlack,
            title = {
                Text(
                    stringResource(R.string.edit_ride_photo_remove_title),
                    style = CreateRideText.bodyStrong.copy(fontSize = CreateRideText.button.fontSize)
                )
            },
            text = {
                Text(
                    stringResource(R.string.edit_ride_photo_remove_body),
                    style = CreateRideText.sub.copy(color = IceWhite)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmRemove = null
                    onRemove(id)
                }) {
                    Text(
                        stringResource(R.string.edit_ride_photo_remove_yes),
                        style = CreateRideText.link.copy(color = CoralRed)
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmRemove = null }) {
                    Text(stringResource(R.string.edit_ride_discard_no), style = CreateRideText.link)
                }
            },
        )
    }
}

/** Before saving a new meet-up time or place while other riders are going. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RidersWarningSheet(
    others: Int,
    timeChanged: Boolean,
    placeChanged: Boolean,
    hasChat: Boolean,
    onSave: (tellCrew: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = KuroiBlack
    ) {
        RidersWarningContent(others, timeChanged, placeChanged, hasChat, onSave, onDismiss)
    }
}

@Composable
fun RidersWarningContent(
    others: Int,
    timeChanged: Boolean,
    placeChanged: Boolean,
    hasChat: Boolean,
    onSave: (tellCrew: Boolean) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val what = stringResource(
        when {
            timeChanged && placeChanged -> R.string.edit_ride_warning_both
            timeChanged -> R.string.edit_ride_warning_time
            else -> R.string.edit_ride_warning_place
        }
    )
    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                pluralStringResource(R.plurals.edit_ride_warning_title, others, others),
                style = CreateRideText.bodyStrong.copy(fontSize = 22.sp),
                modifier = Modifier.semantics { heading() },
            )
            Text(
                stringResource(R.string.edit_ride_warning_body, what) +
                        if (hasChat) " " + stringResource(R.string.edit_ride_warning_chat) else "",
                style = CreateRideText.body.copy(color = Color(0xFFB9C2CE), lineHeight = 22.sp),
            )
        }
        if (hasChat) {
            PrimaryButton(
                text = stringResource(R.string.edit_ride_warning_save_tell),
                onClick = { onSave(true) },
                icon = R.drawable.ic_message,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        OutlinedButton(
            onClick = { onSave(false) },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, GraphiteSlate),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = IceWhite),
        ) { Text(stringResource(R.string.edit_ride_warning_save), style = CreateRideText.button) }
        TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text(stringResource(R.string.edit_ride_discard_no), style = CreateRideText.link)
        }
    }
}

// ---------------------------------------------------------------- previews

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun RouteSectionPreview() {
    TheRidersTheme {
        RouteSection(
            route = PreviewSamples.rideDetailsOrganizer.toRouteEdit(),
            edited = true,
            showVehicleHint = true,
            vehicle = VehicleType.BICYCLE,
            enabled = true,
            onEdit = {}, onUndo = {}, onRecheck = {},
            modifier = Modifier.padding(20.dp),
        )
    }
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun RidePhotosEditorPreview() {
    TheRidersTheme {
        RidePhotosEditor(
            images = listOf(
                RideImage("k1", null, 1600, 900, id = "i1"),
                RideImage("k2", null, 1600, 900, id = "i2"),
            ),
            busy = true,
            uploadProgress = UploadProgress(1, 3),
            onAdd = {}, onRemove = {}, onMakeCover = {},
            modifier = Modifier.padding(20.dp),
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF101418, widthDp = 390)
@Composable
private fun RidersWarningContentPreview() {
    TheRidersTheme {
        RidersWarningContent(
            others = 8, timeChanged = true, placeChanged = true, hasChat = true,
            onSave = {}, onDismiss = {}, modifier = Modifier.padding(top = 16.dp),
        )
    }
}
