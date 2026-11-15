package com.theriders.ui.pages.rideDetails.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theriders.R
import com.theriders.domain.model.ride.RideDetails
import com.theriders.ui.pages.createRide.component.CreateRideText
import com.theriders.ui.pages.rideDetails.contract.ConfirmKind
import com.theriders.ui.pages.rideDetails.mapper.RideDetailsUiMapper
import com.theriders.ui.preview.PreviewSamples
import com.theriders.ui.theme.TheRidersTheme
import com.theriders.ui.theme.contants.CoralRed
import com.theriders.ui.theme.contants.GraphiteSlate
import com.theriders.ui.theme.contants.IceWhite
import com.theriders.ui.theme.contants.KuroiBlack
import com.theriders.ui.theme.contants.ObsidianBlack

/** Bottom-sheet confirmation for cancelling the ride, leaving it, or withdrawing a join request. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfirmSheet(
    kind: ConfirmKind,
    ride: RideDetails,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = KuroiBlack
    ) {
        ConfirmContent(kind = kind, ride = ride, onConfirm = onConfirm, onDismiss = onDismiss)
    }
}

@Composable
fun ConfirmContent(
    kind: ConfirmKind,
    ride: RideDetails,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val resources = LocalContext.current.resources
    val others = (ride.participantCount - 1).coerceAtLeast(0)
    val title: String
    val body: String
    val confirm: String
    val dismiss: String
    when (kind) {
        ConfirmKind.CANCEL_RIDE -> {
            title = stringResource(R.string.ride_details_confirm_cancel_title)
            body = if (others > 0) pluralStringResource(
                R.plurals.ride_details_confirm_cancel_body,
                others,
                others
            )
            else stringResource(R.string.ride_details_confirm_cancel_body_alone)
            confirm = stringResource(R.string.ride_details_confirm_cancel_yes)
            dismiss = stringResource(R.string.ride_details_confirm_cancel_no)
        }

        ConfirmKind.LEAVE_RIDE -> {
            title = stringResource(R.string.ride_details_confirm_leave_title)
            body = stringResource(R.string.ride_details_confirm_leave_body)
            confirm = stringResource(R.string.ride_details_confirm_leave_yes)
            dismiss = stringResource(R.string.ride_details_confirm_leave_no)
        }

        ConfirmKind.CANCEL_REQUEST -> {
            title = stringResource(R.string.ride_details_confirm_request_title)
            body = stringResource(
                R.string.ride_details_confirm_request_body,
                RideDetailsUiMapper.organizerFirstName(ride, resources)
            )
            confirm = stringResource(R.string.ride_details_confirm_request_yes)
            dismiss = stringResource(R.string.ride_details_confirm_request_no)
        }
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                title,
                style = CreateRideText.bodyStrong.copy(fontSize = 24.sp),
                modifier = Modifier.semantics { heading() })
            Text(
                body,
                style = CreateRideText.body.copy(color = Color(0xFFB9C2CE), lineHeight = 22.sp)
            )
        }
        Button(
            onClick = onConfirm,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = CoralRed,
                contentColor = ObsidianBlack
            ),
        ) { Text(confirm, style = CreateRideText.button) }
        OutlinedButton(
            onClick = onDismiss,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, GraphiteSlate),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = IceWhite),
        ) { Text(dismiss, style = CreateRideText.button) }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF141920, widthDp = 390)
@Composable
private fun ConfirmCancelRidePreview() {
    TheRidersTheme {
        ConfirmContent(
            ConfirmKind.CANCEL_RIDE,
            PreviewSamples.rideDetailsOrganizer,
            onConfirm = {},
            onDismiss = {})
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF141920, widthDp = 390)
@Composable
private fun ConfirmLeavePreview() {
    TheRidersTheme {
        ConfirmContent(
            ConfirmKind.LEAVE_RIDE,
            PreviewSamples.rideDetailsJoined,
            onConfirm = {},
            onDismiss = {})
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF141920, widthDp = 390)
@Composable
private fun ConfirmCancelRequestPreview() {
    TheRidersTheme {
        ConfirmContent(
            ConfirmKind.CANCEL_REQUEST,
            PreviewSamples.rideDetails,
            onConfirm = {},
            onDismiss = {})
    }
}
