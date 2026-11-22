package com.theriders.ui.pages.editRide.mapper

import android.content.res.Resources
import androidx.annotation.StringRes
import com.theriders.R
import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.model.ride.RideEditIssue

object EditRideUiMapper {

    @StringRes
    fun issueText(issue: RideEditIssue): Int = when (issue) {
        RideEditIssue.TITLE_TOO_SHORT -> R.string.create_ride_issue_title_short
        RideEditIssue.TITLE_TOO_LONG -> R.string.create_ride_issue_title_long
        RideEditIssue.DESCRIPTION_TOO_LONG -> R.string.create_ride_issue_description_long
        RideEditIssue.START_TOO_SOON -> R.string.create_ride_issue_too_soon
        RideEditIssue.DURATION_INVALID -> R.string.create_ride_issue_duration
        RideEditIssue.GROUP_SIZE_INVALID -> R.string.create_ride_issue_group_size
        RideEditIssue.GROUP_BELOW_RIDERS -> R.string.edit_ride_issue_below_riders
    }

    fun errorText(error: RemoteError, resources: Resources): String = when (error) {
        RemoteError.Network -> resources.getString(R.string.ride_details_error_network)
        RemoteError.NotFound -> resources.getString(R.string.ride_details_not_found)
        is RemoteError.Unknown -> when (error.code) {
            "RIDE_INVALID_STATE", "CONCURRENT_MODIFICATION" -> resources.getString(R.string.edit_ride_error_state)
            "NOT_RIDE_ORGANIZER" -> resources.getString(R.string.edit_ride_not_editable)
            else -> error.message?.takeIf { it.isNotBlank() }
                ?: resources.getString(R.string.ride_details_error_generic)
        }

        else -> resources.getString(R.string.ride_details_error_generic)
    }
}
