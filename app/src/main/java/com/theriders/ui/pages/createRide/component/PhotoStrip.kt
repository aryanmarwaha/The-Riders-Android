package com.theriders.ui.pages.createRide.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.theriders.R
import com.theriders.domain.model.createride.DraftPhoto
import com.theriders.domain.model.createride.RideDraft
import com.theriders.ui.theme.contants.ChipScrim
import com.theriders.ui.theme.contants.CyberCyan
import com.theriders.ui.theme.contants.GraphiteSlate
import com.theriders.ui.theme.contants.IceWhite
import com.theriders.ui.theme.contants.KuroiBlack
import java.io.File
import androidx.compose.ui.tooling.preview.Preview
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.preview.PreviewSamples

/** Draft photos (first = cover). Tap a photo to make it the cover; × removes it. */
@Composable
fun PhotoStrip(
    photos: List<DraftPhoto>,
    isImporting: Boolean,
    onAdd: () -> Unit,
    onRemove: (Int) -> Unit,
    onMakeCover: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tileShape = RoundedCornerShape(18.dp)
    LazyRow(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        itemsIndexed(photos, key = { _, photo -> photo.localPath }) { index, photo ->
            val isCover = index == 0
            val makeCoverLabel = stringResource(R.string.create_ride_photo_make_cover, index + 1)
            val description = stringResource(R.string.create_ride_photo_description, index + 1)
            Box(
                modifier = Modifier
                    .size(width = if (isCover) 150.dp else 112.dp, height = 112.dp)
                    .clip(tileShape)
                    .border(1.dp, GraphiteSlate, tileShape)
                    .then(
                        if (isCover) Modifier
                        else Modifier.clickable(
                            role = Role.Button,
                            onClickLabel = makeCoverLabel
                        ) { onMakeCover(index) }
                    )
                    .semantics { contentDescription = description },
            ) {
                AsyncImage(
                    model = File(photo.localPath),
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
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(44.dp)
                        .clickable(role = Role.Button) { onRemove(index) },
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
        if (photos.size < RideDraft.MAX_PHOTOS || isImporting) {
            item(key = "add") {
                Column(
                    modifier = Modifier
                        .size(width = 100.dp, height = 112.dp)
                        .clip(tileShape)
                        .background(KuroiBlack)
                        .border(BorderStroke(1.5.dp, GraphiteSlate), tileShape)
                        .clickable(role = Role.Button, enabled = !isImporting, onClick = onAdd),
                    verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (isImporting) {
                        CircularProgressIndicator(
                            color = CyberCyan,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(22.dp)
                        )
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
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun PhotoStripPreview() {
    TheRidersTheme {
        PhotoStrip(
            photos = PreviewSamples.photos,
            isImporting = false,
            onAdd = {},
            onRemove = {},
            onMakeCover = {},
            modifier = Modifier.padding(20.dp),
        )
    }
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun PhotoStripImportingPreview() {
    TheRidersTheme {
        PhotoStrip(
            photos = emptyList(),
            isImporting = true,
            onAdd = {},
            onRemove = {},
            onMakeCover = {},
            modifier = Modifier.padding(20.dp)
        )
    }
}
