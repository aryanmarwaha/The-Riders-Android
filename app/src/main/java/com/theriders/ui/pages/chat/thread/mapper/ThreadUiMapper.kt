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
     * @param meta time (+ "edited") shown inside every bubble, bottom-end.
     * @param status ticks for the viewer's own messages (null for others' and deleted messages).
     * @param seenBy "Seen by N" line, only under the viewer's newest sent message in a group chat.
     */
    data class Bubble(
        override val key: String,
        val message: Message,
        val showName: Boolean,
        val showAvatar: Boolean,
        val isFirstInGroup: Boolean,
        val isLastInGroup: Boolean,
        val reply: ReplyPreview?,
        val meta: BubbleMeta,
        val status: BubbleStatus?,
        val seenBy: Int? = null,
    ) : ThreadItem
}

data class ReplyPreview(val messageId: String, val author: String, val text: String)

/** What sits in the bubble's bottom-end corner. */
data class BubbleMeta(val time: String, val edited: Boolean)

/** Delivery state of one of the viewer's own messages, drawn as an icon next to the time. */
enum class BubbleStatus { Sending, Failed, Sent, Seen }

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
                meta = BubbleMeta(
                    time = ChatFormat.clock(message.createdAt, locale, zone),
                    edited = message.editedAt != null && !message.isDeleted,
                ),
                status = status(message, members),
                seenBy = seenBy(message, myNewestSent, members, conversationType),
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

    private fun status(message: Message, members: List<ChatMember>): BubbleStatus? {
        if (!message.isMine || message.isDeleted) return null
        return when (message.status) {
            MessageStatus.SENDING -> BubbleStatus.Sending
            MessageStatus.FAILED -> BubbleStatus.Failed
            MessageStatus.SENT ->
                if (seenCount(message, members) > 0) BubbleStatus.Seen else BubbleStatus.Sent
        }
    }

    private fun seenBy(
        message: Message,
        myNewestSent: String?,
        members: List<ChatMember>,
        type: ConversationType?,
    ): Int? {
        if (message.id != myNewestSent || type == ConversationType.DIRECT) return null
        return seenCount(message, members).takeIf { it > 0 }
    }

    /** Message ids are time-ordered, so a read marker at or after this id means it was seen. */
    private fun seenCount(message: Message, members: List<ChatMember>): Int {
        val myId = message.sender?.userId
        return members.count { it.userId != myId && (it.lastReadMessageId ?: "") >= message.id }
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
