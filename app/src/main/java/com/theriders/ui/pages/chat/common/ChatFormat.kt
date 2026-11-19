package com.theriders.ui.pages.chat.common

import android.content.res.Resources
import com.theriders.R
import com.theriders.domain.chat.model.Message
import com.theriders.domain.chat.model.MessageContent
import com.theriders.domain.model.common.RemoteError
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** Wording shared by the chat screens and notifications. Pure functions over [Resources]. */
object ChatFormat {

    /** Inbox time: "9:41", "Yesterday", "Mon", "Oct 28". */
    fun inboxTime(
        at: Instant,
        now: Instant,
        resources: Resources,
        locale: Locale,
        zone: ZoneId = ZoneId.systemDefault()
    ): String {
        val day = at.atZone(zone).toLocalDate()
        val today = now.atZone(zone).toLocalDate()
        val days = ChronoUnit.DAYS.between(day, today)
        return when {
            days <= 0L -> DateTimeFormatter.ofPattern("h:mm", locale).format(at.atZone(zone))
            days == 1L -> resources.getString(R.string.chat_yesterday)
            days < 7L -> DateTimeFormatter.ofPattern("EEE", locale).format(at.atZone(zone))
            else -> DateTimeFormatter.ofPattern("MMM d", locale).format(at.atZone(zone))
        }
    }

    /** Day separator in a thread: "Today", "Yesterday", "Sun, Nov 16", "Nov 16, 2025". */
    fun dayLabel(day: LocalDate, today: LocalDate, resources: Resources, locale: Locale): String =
        when {
            day == today -> resources.getString(R.string.chat_today)
            day == today.minusDays(1) -> resources.getString(R.string.chat_yesterday)
            day.year == today.year -> DateTimeFormatter.ofPattern("EEE, MMM d", locale).format(day)
            else -> DateTimeFormatter.ofPattern("MMM d, yyyy", locale).format(day)
        }

    fun clock(at: Instant, locale: Locale, zone: ZoneId = ZoneId.systemDefault()): String =
        DateTimeFormatter.ofPattern("h:mm a", locale).format(at.atZone(zone))

    fun name(message: Message, resources: Resources): String = when {
        message.isMine -> resources.getString(R.string.chat_you)
        else -> message.sender?.displayName?.takeIf { it.isNotBlank() }
            ?: resources.getString(R.string.chat_someone)
    }

    /** One line for inbox rows and replies: "Meera: Leaving Hebbal…", "You: …", "Jay sent 4 photos". */
    fun preview(message: Message?, resources: Resources, withSender: Boolean = true): String {
        if (message == null) return resources.getString(R.string.chat_preview_no_messages)
        val who = name(message, resources)
        fun prefixed(text: String) = when {
            !withSender -> text
            message.isMine -> resources.getString(R.string.chat_preview_you, text)
            else -> resources.getString(R.string.chat_preview_named, who, text)
        }
        return when (val content = message.content) {
            is MessageContent.Text -> prefixed(content.text.flatten())
            is MessageContent.Photos -> if (!content.caption.isNullOrBlank()) {
                prefixed(
                    resources.getString(
                        R.string.chat_preview_photo_caption,
                        content.caption!!.flatten()
                    )
                )
            } else {
                resources.getQuantityString(
                    R.plurals.chat_preview_photos,
                    content.images.size,
                    who,
                    content.images.size
                )
            }

            is MessageContent.Ride -> content.ride?.let {
                resources.getString(
                    R.string.chat_preview_ride,
                    who,
                    it.title
                )
            }
                ?: resources.getString(R.string.chat_preview_ride_unavailable, who)

            is MessageContent.System -> systemLine(content, resources)
            MessageContent.Deleted -> prefixed(resources.getString(R.string.chat_preview_deleted))
        }
    }

    fun systemLine(content: MessageContent.System, resources: Resources): String {
        val actor = content.actor?.displayName?.takeIf { it.isNotBlank() }
            ?: resources.getString(R.string.chat_someone)
        return when {
            content.event == "RIDE_LINKED" && content.ride != null ->
                resources.getString(R.string.chat_system_ride_linked, actor, content.ride!!.title)

            else -> resources.getString(R.string.chat_system_generic, actor)
        }
    }

    fun errorText(error: RemoteError, resources: Resources): String = resources.getString(
        when (error) {
            RemoteError.Network -> R.string.chat_error_network
            RemoteError.NotFound -> R.string.chat_error_not_found
            is RemoteError.Unknown -> when (error.code) {
                "NOT_CONVERSATION_ADMIN", "NOT_CONVERSATION_OWNER", "MESSAGE_NOT_EDITABLE", "MESSAGE_DELETE_FORBIDDEN" ->
                    R.string.chat_error_forbidden

                "PIN_LIMIT_REACHED" -> R.string.chat_error_pin_limit
                "MEMBER_LIMIT_REACHED" -> R.string.chat_error_member_limit
                "CONVERSATION_ARCHIVED" -> R.string.chat_error_archived
                else -> R.string.chat_error_generic
            }

            else -> R.string.chat_error_generic
        }
    )

    private fun String.flatten(): String = replace(Regex("\\s+"), " ").trim()
}
