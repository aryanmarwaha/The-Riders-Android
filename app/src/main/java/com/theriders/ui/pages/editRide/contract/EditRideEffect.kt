package com.theriders.ui.pages.editRide.contract

import com.theriders.domain.model.common.RemoteError
import com.theriders.ui.pages.routeEditor.contract.RouteEditorEffect

sealed interface EditRideEffect {
    /** Leave without saving the form; [changed] = something was already saved (photos, route) → details reload. */
    data class Close(val changed: Boolean) : EditRideEffect

    /** Saved: ride details reload; [openChatId] = the organizer chose to tell the crew. */
    data class Saved(val openChatId: String?) : EditRideEffect

    /** The ride can't be edited (not the organizer, or it already started / ended / was cancelled). */
    data object NotEditable : EditRideEffect

    data object OpenLogin : EditRideEffect
    data class ShowError(val error: RemoteError) : EditRideEffect

    /** The route was saved but the other changes weren't. */
    data class RouteSavedOnly(val error: RemoteError) : EditRideEffect

    data class Route(val effect: RouteEditorEffect) : EditRideEffect
    data class LaunchPhotoPicker(val remaining: Int) : EditRideEffect
    data class PhotosFailed(val count: Int) : EditRideEffect
}
