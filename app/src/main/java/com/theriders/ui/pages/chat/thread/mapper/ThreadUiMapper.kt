package com.theriders.ui.pages.chat.thread.mapper

import android.content.res.Resources
import com.theriders.R
import com.theriders.domain.chat.model.ChatMember
import com.theriders.domain.chat.model.ConversationType
import com.theriders.domain.chat.model.Message
import com.theriders.domain.chat.model.MessageContent
import com.theriders.domain.chat.model.MessageStatus
import com.theriders.domain.chat.model.TypingUser
import com.theriders.ui.pages.chat.common.ChatFormat
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

/** One row of the message list. */
sealed interface ThreadItem {
    val key: String

    data class Day(override val key: String, val label: String) : ThreadItem

    data class System(override val key: String, val message: Message, val text: String) : ThreadItem

    /**
     * @param showName first bubble of someone else's group.
     * @param showAvatar last bubble of someone else's group (the avatar sits at the bottom).
     * @param footer time (+ "edited") under the last bubble of a group.
     */
    data class Bubble(
        override val key: String,
        val message: Message,
        val showName: Boolean,
        val showAvatar: Boolean,
        val isFirstInGroup: Boolean,
        val isLastInGroup: Boolean,
        val reply: ReplyPreview?,
        val footer: String?,
        val status: BubbleStatus?,
    ) : ThreadItem
}

data class ReplyPreview(val messageId: String, val author: String, val text: String)

sealed interface BubbleStatus {
    data object Sending : BubbleStatus
    data object Failed : BubbleStatus
    data object Sent : BubbleStatus
    data object Seen : BubbleStatus
    data class SeenBy(val count: Int) : BubbleStatus
}

object ThreadUiMapper {

    private val GROUP_GAP: Duration = Duration.ofMinutes(5)

    /** Oldest first, as displayed top → bottom. */
    fun items(
        messages: List<Message>,
        members: List<ChatMember>,
        conversationType: ConversationType?,
        resources: Resources,
        locale: Locale,
        now: Instant = Instant.now(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<ThreadItem> {
        val today = now.atZone(zone).toLocalDate()
        val byId = messages.associateBy { it.id }
        val myNewestSent =
            messages.lastOrNull { it.isMine && it.status == MessageStatus.SENT && !it.isDeleted }?.id
        val items = ArrayList<ThreadItem>(messages.size + 8)
        var previousDay: java.time.LocalDate? = null
        messages.forEachIndexed { index, message ->
            val day = message.createdAt.atZone(zone).toLocalDate()
            if (day != previousDay) {
                items += ThreadItem.Day(
                    "day-$day",
                    ChatFormat.dayLabel(day, today, resources, locale)
                )
                previousDay = day
            }
            val content = message.content
            if (content is MessageContent.System) {
                items += ThreadItem.System(
                    message.id,
                    message,
                    ChatFormat.systemLine(content, resources)
                )
                return@forEachIndexed
            }
            val previous = messages.getOrNull(index - 1)
            val next = messages.getOrNull(index + 1)
            val first = !sameGroup(previous, message, zone)
            val last = !sameGroup(message, next, zone)
            items += ThreadItem.Bubble(
                key = message.clientMessageId ?: message.id,
                message = message,
                showName = first && !message.isMine && conversationType != ConversationType.DIRECT,
                showAvatar = last && !message.isMine,
                isFirstInGroup = first,
                isLastInGroup = last,
                reply = message.replyToMessageId?.let { replyId ->
                    reply(
                        replyId,
                        byId[replyId],
                        resources
                    )
                },
                footer = if (last || message.status != MessageStatus.SENT) footer(
                    message,
                    resources,
                    locale,
                    zone
                ) else null,
                status = status(message, myNewestSent, members, conversationType),
            )
        }
        return items
    }

    private fun sameGroup(a: Message?, b: Message?, zone: ZoneId): Boolean {
        if (a == null || b == null) return false
        if (a.content is MessageContent.System || b.content is MessageContent.System) return false
        if (a.sender?.userId != b.sender?.userId) return false
        if (a.createdAt.atZone(zone).toLocalDate() != b.createdAt.atZone(zone)
                .toLocalDate()
        ) return false
        return Duration.between(a.createdAt, b.createdAt) < GROUP_GAP
    }

    private fun reply(replyId: String, original: Message?, resources: Resources): ReplyPreview =
        if (original == null) {
            ReplyPreview(replyId, "", resources.getString(R.string.chat_original_unavailable))
        } else {
            ReplyPreview(
                replyId,
                ChatFormat.name(original, resources),
                ChatFormat.preview(original, resources, withSender = false)
            )
        }

    private fun footer(
        message: Message,
        resources: Resources,
        locale: Locale,
        zone: ZoneId
    ): String {
        val time = ChatFormat.clock(message.createdAt, locale, zone)
        return if (message.editedAt != null && !message.isDeleted) "${resources.getString(R.string.chat_edited)} · $time" else time
    }

    private fun status(
        message: Message,
        myNewestSent: String?,
        members: List<ChatMember>,
        type: ConversationType?,
    ): BubbleStatus? {
        if (!message.isMine) return null
        return when (message.status) {
            MessageStatus.SENDING -> BubbleStatus.Sending
            MessageStatus.FAILED -> BubbleStatus.Failed
            MessageStatus.SENT -> if (message.id != myNewestSent) null else {
                val myId = message.sender?.userId
                // Message ids are time-ordered, so a read marker at or after this id means it was seen.
                val seenBy = members.count {
                    it.userId != myId && (it.lastReadMessageId ?: "") >= message.id
                }
                when {
                    seenBy == 0 -> BubbleStatus.Sent
                    type == ConversationType.DIRECT -> BubbleStatus.Seen
                    else -> BubbleStatus.SeenBy(seenBy)
                }
            }
        }
    }

    /** "Meera is typing…", "Meera and Jay are typing…", "Several riders are typing…". */
    fun typingText(typing: List<TypingUser>, resources: Resources): String? {
        val names = typing.map {
            it.displayName?.substringBefore(' ')?.takeIf(String::isNotBlank) ?: resources.getString(
                R.string.chat_someone
            )
        }
        return when (names.size) {
            0 -> null
            1 -> resources.getString(R.string.chat_typing_one, names[0])
            2 -> resources.getString(R.string.chat_typing_two, names[0], names[1])
            else -> resources.getString(R.string.chat_typing_many)
        }
    }
}
