package com.theriders.domain.model.createride

/** Steps of the create-ride flow, in order. */
enum class CreateRideStep { ROUTE, DETAILS, SCHEDULE, CHAT }

/** Why a step can't be left yet. Mirrors the backend's validation so publishing rarely fails on input. */
enum class DraftIssue(val step: CreateRideStep) {
    START_MISSING(CreateRideStep.ROUTE),
    END_MISSING(CreateRideStep.ROUTE),
    ROUTE_MISSING(CreateRideStep.ROUTE),
    TITLE_TOO_SHORT(CreateRideStep.DETAILS),
    TITLE_TOO_LONG(CreateRideStep.DETAILS),
    DESCRIPTION_TOO_LONG(CreateRideStep.DETAILS),
    DATE_MISSING(CreateRideStep.SCHEDULE),
    TIME_MISSING(CreateRideStep.SCHEDULE),
    START_TOO_SOON(CreateRideStep.SCHEDULE),
    DURATION_INVALID(CreateRideStep.SCHEDULE),
    GROUP_SIZE_INVALID(CreateRideStep.SCHEDULE),

    /** "Use one of my chats" chosen but no chat picked (raised by the UI, which owns that choice). */
    CHAT_NOT_PICKED(CreateRideStep.CHAT),
}
