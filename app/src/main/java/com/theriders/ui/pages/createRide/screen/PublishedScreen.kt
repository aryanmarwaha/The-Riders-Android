package com.theriders.ui.pages.createRide.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.foundation.BorderStroke
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theriders.R
import com.theriders.domain.model.createride.ChatChoice
import com.theriders.domain.model.createride.RideDraft
import com.theriders.domain.model.createride.RideVisibility
import com.theriders.ui.pages.createRide.component.CardSurface
import com.theriders.ui.pages.createRide.component.CreateRideText
import com.theriders.ui.pages.createRide.component.PrimaryButton
import com.theriders.ui.pages.createRide.component.SecondaryButton
import com.theriders.ui.pages.createRide.contract.CreateRideIntent
import com.theriders.ui.pages.createRide.contract.PublishState
import com.theriders.ui.pages.createRide.mapper.CreateRideUiMapper
import com.theriders.ui.theme.contants.CoralRed
import com.theriders.ui.theme.contants.CyberCyan
import com.theriders.ui.theme.contants.ElectricCyan
import com.theriders.ui.theme.contants.GraphiteSlate
import com.theriders.ui.theme.contants.ObsidianBlack
import com.theriders.ui.theme.contants.SpotsGreen
import com.theriders.ui.theme.contants.Teal
import androidx.compose.ui.tooling.preview.Preview
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.preview.PreviewSamples
import com.theriders.ui.pages.createRide.contract.PhotoUpload
import com.theriders.ui.pages.createRide.contract.UploadStatus

@Composable
fun PublishedScreen(publish: PublishState, draft: RideDraft, onIntent: (CreateRideIntent) -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    Column(Modifier
        .fillMaxSize()
        .padding(horizontal = 24.dp)) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(22.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .size(112.dp)
                    .background(Teal, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(72.dp)
                        .background(ElectricCyan, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painterResource(R.drawable.ic_check),
                        contentDescription = null,
                        tint = ObsidianBlack,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    stringResource(R.string.create_ride_live_title),
                    style = CreateRideText.heading.copy(fontSize = 34.sp),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() },
                )
                val whenText = listOfNotNull(
                    draft.date?.let { CreateRideUiMapper.date(it, locale) },
                    draft.time?.let { CreateRideUiMapper.time(it, locale) },
                ).joinToString(" · ")
                Text(
                    stringResource(
                        R.string.create_ride_live_line,
                        draft.title.trim(),
                        whenText
                    ) + "\n" +
                            stringResource(if (draft.visibility == RideVisibility.PUBLIC) R.string.create_ride_live_public else R.string.create_ride_live_private),
                    style = CreateRideText.sub.copy(fontSize = 16.sp),
                    textAlign = TextAlign.Center,
                )
            }
            if (publish.uploads.isNotEmpty()) UploadStatusCard(
                publish,
                onRetry = { onIntent(CreateRideIntent.RetryFailedUploadsClicked) })
        }
        Column(
            Modifier.padding(top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PrimaryButton(
                text = stringResource(R.string.create_ride_back_home),
                onClick = { onIntent(CreateRideIntent.BackToHomeClicked) },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryButton(
                    text = stringResource(R.string.create_ride_share),
                    onClick = { onIntent(CreateRideIntent.ShareClicked) },
                    icon = R.drawable.ic_share,
                    modifier = Modifier.weight(1f),
                )
                // Leaving mid-upload would drop photos, so the ride opens once they're done.
                if (!publish.isUploading && publish.rideId != null) {
                    SecondaryButton(
                        text = stringResource(R.string.create_ride_view_ride),
                        onClick = { onIntent(CreateRideIntent.ViewRideClicked) },
                        icon = R.drawable.ic_arrow_right,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun UploadStatusCard(publish: PublishState, onRetry: () -> Unit) {
    val total = publish.uploads.size
    CardSurface(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when {
                publish.isUploading -> {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            stringResource(R.string.create_ride_uploading),
                            style = CreateRideText.bodyStrong.copy(fontSize = 15.sp)
                        )
                        Text(
                            stringResource(
                                R.string.create_ride_upload_progress,
                                publish.doneCount,
                                total
                            ), style = CreateRideText.small.copy(fontSize = 15.sp)
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (publish.doneCount + publish.failedCount).toFloat() / total },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp),
                        color = CyberCyan,
                        trackColor = GraphiteSlate,
                    )
                    Text(
                        stringResource(R.string.create_ride_upload_keep_open),
                        style = CreateRideText.small
                    )
                }

                publish.failedCount > 0 -> Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        painterResource(R.drawable.ic_alert),
                        contentDescription = null,
                        tint = CoralRed,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            pluralStringResource(
                                R.plurals.create_ride_upload_failed,
                                publish.failedCount,
                                publish.failedCount
                            ),
                            style = CreateRideText.bodyStrong.copy(fontSize = 15.sp),
                        )
                        Text(
                            stringResource(R.string.create_ride_upload_failed_hint),
                            style = CreateRideText.small
                        )
                    }
                    OutlinedButton(
                        onClick = onRetry,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CyberCyan),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberCyan),
                    ) {
                        Text(
                            stringResource(R.string.create_ride_retry),
                            style = CreateRideText.link
                        )
                    }
                }

                else -> Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        painterResource(R.drawable.ic_check),
                        contentDescription = null,
                        tint = SpotsGreen,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        pluralStringResource(
                            R.plurals.create_ride_upload_done,
                            publish.doneCount,
                            publish.doneCount
                        ),
                        style = CreateRideText.bodyStrong.copy(fontSize = 15.sp),
                    )
                }
            }
        }
    }
}

private fun previewPublish(vararg statuses: UploadStatus) = PublishState(
    rideId = "r1",
    uploads = statuses.mapIndexed { i, status ->
        PhotoUpload(
            PreviewSamples.photos[i % PreviewSamples.photos.size],
            status
        )
    },
)

@Preview(
    showBackground = true,
    backgroundColor = PreviewSamples.BACKGROUND,
    widthDp = 390,
    heightDp = 844
)
@Composable
private fun PublishedScreenUploadingPreview() {
    TheRidersTheme {
        PublishedScreen(
            previewPublish(UploadStatus.DONE, UploadStatus.UPLOADING),
            PreviewSamples.fullDraft,
            onIntent = {})
    }
}

@Preview(
    showBackground = true,
    backgroundColor = PreviewSamples.BACKGROUND,
    widthDp = 390,
    heightDp = 844
)
@Composable
private fun PublishedScreenFailedPreview() {
    TheRidersTheme {
        PublishedScreen(
            previewPublish(UploadStatus.DONE, UploadStatus.FAILED),
            PreviewSamples.fullDraft,
            onIntent = {})
    }
}

@Preview(
    showBackground = true,
    backgroundColor = PreviewSamples.BACKGROUND,
    widthDp = 390,
    heightDp = 844
)
@Composable
private fun PublishedScreenNoPhotosNoChatPreview() {
    TheRidersTheme {
        PublishedScreen(
            PublishState(rideId = "r1"),
            PreviewSamples.fullDraft.copy(photos = emptyList(), chat = ChatChoice.None),
            onIntent = {})
    }
}

@Preview(showBackground = true, backgroundColor = PreviewSamples.BACKGROUND, widthDp = 390)
@Composable
private fun UploadStatusCardPreview() {
    TheRidersTheme {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            UploadStatusCard(previewPublish(UploadStatus.DONE, UploadStatus.PENDING), onRetry = {})
            UploadStatusCard(previewPublish(UploadStatus.FAILED, UploadStatus.DONE), onRetry = {})
            UploadStatusCard(previewPublish(UploadStatus.DONE, UploadStatus.DONE), onRetry = {})
        }
    }
}
