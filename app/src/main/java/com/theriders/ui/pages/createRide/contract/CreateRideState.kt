package com.theriders.ui.pages.createRide.contract

import com.theriders.domain.model.common.RemoteError
import com.theriders.domain.model.createride.AdminConversation
import com.theriders.domain.model.createride.CreateRideError
import com.theriders.domain.model.createride.CreateRideStep
import com.theriders.domain.model.createride.DraftIssue
import com.theriders.domain.model.createride.DraftPhoto
import com.theriders.domain.model.createride.PlaceSuggestion
import com.theriders.domain.model.createride.RideDraft
import com.theriders.domain.model.createride.RideDraftSummary
import com.theriders.domain.model.ride.Rider

/** Screens of the flow: the four editing steps, then Review, then "Your ride is live". */
enum class CreateRideScreen {
    ROUTE, DETAILS, SCHEDULE, CHAT, REVIEW, PUBLISHED;

    val step: CreateRideStep?
        get() = when (this) {
            ROUTE -> CreateRideStep.ROUTE
            DETAILS -> CreateRideStep.DETAILS
            SCHEDULE -> CreateRideStep.SCHEDULE
            CHAT -> CreateRideStep.CHAT
            REVIEW, PUBLISHED -> null
        }

    companion object {
        fun of(step: CreateRideStep): CreateRideScreen = when (step) {
            CreateRideStep.ROUTE -> ROUTE
            CreateRideStep.DETAILS -> DETAILS
            CreateRideStep.SCHEDULE -> SCHEDULE
            CreateRideStep.CHAT -> CHAT
        }
    }
}

/**
 * Whole create-ride state. [draft] is null only while the initial draft is loading.
 *
 * @param issues blocking problems of the current step, shown after Continue was pressed.
 * @param returnToReview the user came from Review via "Edit": Continue goes straight back there.
 */
data class CreateRideState(
    val draft: RideDraft? = null,
    val screen: CreateRideScreen = CreateRideScreen.ROUTE,
    val issues: List<DraftIssue> = emptyList(),
    val returnToReview: Boolean = false,
    val draftPicker: List<RideDraftSummary>? = null,
    val search: PlaceSearchState? = null,
    val route: RouteStatus = RouteStatus.Idle,
    val isLocating: Boolean = false,
    val isImportingPhotos: Boolean = false,
    val chatOption: ChatOption = ChatOption.CREATE,
    val adminChats: AdminChatsState = AdminChatsState.Idle,
    val publish: PublishState = PublishState(),
    val dialog: CreateRideDialog? = null,
    /** Shown as the organizer on the Review card. */
    val organizer: Rider? = null,
)

/** Which row of the route the place search fills. */
sealed interface WaypointSlot {
    data object Start : WaypointSlot
    data object End : WaypointSlot

    /** Replace the stop at [index]. */
    data class Stop(val index: Int) : WaypointSlot

    /** Append a new stop before the finish. */
    data object NewStop : WaypointSlot
}

data class PlaceSearchState(
    val slot: WaypointSlot,
    val query: String = "",
    val suggestions: List<PlaceSuggestion> = emptyList(),
    val isSearching: Boolean = false,
    /** A suggestion is being resolved to coordinates. */
    val isResolving: Boolean = false,
    val error: CreateRideError? = null,
)

sealed interface RouteStatus {
    data object Idle : RouteStatus

    /** [key] identifies the waypoints + vehicle being routed; stale results are dropped. */
    data class Computing(val key: String) : RouteStatus
    data class Failed(val key: String, val error: CreateRideError) : RouteStatus
}

/** The chat card the user picked; [ChatOption.ATTACH] needs a chat chosen before the draft becomes `Attach`. */
enum class ChatOption { CREATE, ATTACH, NONE }

sealed interface AdminChatsState {
    data object Idle : AdminChatsState
    data object Loading : AdminChatsState
    data class Loaded(val chats: List<AdminConversation>) : AdminChatsState
    data class Failed(val error: RemoteError) : AdminChatsState
}

/**
 * Publishing: the ride is created once ([rideId] then stays set, so retries only re-upload photos), then each photo
 * is uploaded in order.
 */
data class PublishState(
    val isCreating: Boolean = false,
    val rideId: String? = null,
    val uploads: List<PhotoUpload> = emptyList(),
) {
    val pendingCount: Int get() = uploads.count { it.status == UploadStatus.PENDING || it.status == UploadStatus.UPLOADING }
    val doneCount: Int get() = uploads.count { it.status == UploadStatus.DONE }
    val failedCount: Int get() = uploads.count { it.status == UploadStatus.FAILED }
    val isUploading: Boolean get() = pendingCount > 0
}

data class PhotoUpload(val photo: DraftPhoto, val status: UploadStatus)

enum class UploadStatus { PENDING, UPLOADING, DONE, FAILED }

sealed interface CreateRideDialog {
    /** Leaving an unpublished draft: discard it or keep it for later. */
    data object LeaveDraft : CreateRideDialog

    /** Leaving "Your ride is live" while photos are still uploading. */
    data object LeaveWhileUploading : CreateRideDialog

    data object DatePicker : CreateRideDialog
    data object TimePicker : CreateRideDialog
}
