package com.theriders.ui.preview

import com.theriders.domain.chat.model.ChatCandidate
import com.theriders.domain.chat.model.ChatImage
import com.theriders.domain.chat.model.ChatMember
import com.theriders.domain.chat.model.ChatRide
import com.theriders.domain.chat.model.ChatRole
import com.theriders.domain.chat.model.ChatUserRef
import com.theriders.domain.chat.model.Conversation
import com.theriders.domain.chat.model.ConversationType
import com.theriders.domain.chat.model.Message
import com.theriders.domain.chat.model.MessageContent
import com.theriders.domain.chat.model.MessageStatus
import com.theriders.domain.chat.model.ShareableRide
import com.theriders.domain.chat.model.SharedRide
import com.theriders.domain.chat.model.TypingUser
import com.theriders.domain.model.ride.RideStatus
import java.time.Instant

/** Sample chat data for @Preview only (mirrors the "Crew chat" artboards). */
object ChatPreviewSamples {

    val now: Instant = Instant.parse("2026-11-16T04:30:00Z")
    const val ME = "u-me"
    const val CONVERSATION_ID = "c-nandi"

    private val meera = ChatUserRef("u-meera", "Meera Kapoor")
    private val jay = ChatUserRef("u-jay", "Jay Rao")
    private val aryan = ChatUserRef(ME, "Aryan Marwaha")

    val ride = ChatRide(
        id = "r-nandi",
        title = "Sunday Nandi Hills run",
        startsAt = Instant.parse("2026-11-16T00:00:00Z"),
        status = RideStatus.SCHEDULED,
        coverImageUrl = null,
        participantCount = 9,
        maxParticipants = 15,
    )

    private fun message(
        id: String,
        sender: ChatUserRef?,
        content: MessageContent,
        minutesAgo: Long,
        status: MessageStatus = MessageStatus.SENT,
        replyTo: String? = null,
        edited: Boolean = false,
    ) = Message(
        id = id,
        clientMessageId = "cm-$id",
        conversationId = CONVERSATION_ID,
        sender = sender,
        content = content,
        replyToMessageId = replyTo,
        createdAt = now.minusSeconds(minutesAgo * 60),
        editedAt = if (edited) now.minusSeconds(minutesAgo * 60 - 30) else null,
        status = status,
        isMine = sender?.userId == ME,
    )

    val messages: List<Message> = listOf(
        message("m01", null, MessageContent.System("RIDE_LINKED", aryan, ride), minutesAgo = 600),
        message(
            "m02",
            aryan,
            MessageContent.Ride(ride.id, ride, "Who's in? Breakfast at the top is on me."),
            minutesAgo = 599
        ),
        message(
            "m03",
            meera,
            MessageContent.Text("Leaving Hebbal in 10, fuel up before the climb"),
            minutesAgo = 90
        ),
        message("m04", meera, MessageContent.Text("Anyone need a spare visor?"), minutesAgo = 89),
        message(
            "m05", jay,
            MessageContent.Photos(
                listOf(
                    ChatImage("k1", null, null, 1080, 1440),
                    ChatImage("k2", null, null, 1080, 1440),
                    ChatImage("k3", null, null, 1440, 1080),
                ),
                caption = "Sunrise from the top",
            ),
            minutesAgo = 60,
        ),
        message("m06", jay, MessageContent.Deleted, minutesAgo = 50),
        message(
            "m07",
            aryan,
            MessageContent.Text("Yes please, mine cracked last week"),
            minutesAgo = 40,
            replyTo = "m04",
            edited = true
        ),
        message(
            "local:x",
            aryan,
            MessageContent.Text("See you at the pump in 5"),
            minutesAgo = 1,
            status = MessageStatus.FAILED
        ),
    )

    val members: List<ChatMember> = listOf(
        ChatMember(ME, "Aryan Marwaha", ChatRole.OWNER, now, "m07"),
        ChatMember(meera.userId, "Meera Kapoor", ChatRole.ADMIN, now, "m07"),
        ChatMember(jay.userId, "Jay Rao", ChatRole.MEMBER, now, "m05"),
        ChatMember("u-rohan", "Rohan Iyer", ChatRole.MEMBER, now, null),
        ChatMember("u-sana", "Sana Qureshi", ChatRole.MEMBER, now, null),
    )

    val conversation = Conversation(
        id = CONVERSATION_ID,
        type = ConversationType.GROUP,
        title = "Sunday Nandi Hills run",
        description = "Meet at the Hebbal flyover. Breakfast at the top.",
        pictureUrl = null,
        isArchived = false,
        memberCount = 12,
        myRole = ChatRole.OWNER,
        unreadCount = 3,
        pinnedMessageIds = listOf("m03", "m04"),
        lastMessage = messages[6],
        lastActivityAt = now.minusSeconds(60),
    )

    val conversations: List<Conversation> = listOf(
        conversation,
        conversation.copy(
            id = "c2",
            title = "Night Owls BLR",
            unreadCount = 0,
            lastMessage = messages[6].copy(content = MessageContent.Text("Photos from last night are up")),
            lastActivityAt = now.minusSeconds(3 * 3600)
        ),
        conversation.copy(
            id = "c3",
            title = "Weekend Twisties",
            unreadCount = 12,
            lastMessage = messages[4],
            lastActivityAt = now.minusSeconds(26 * 3600)
        ),
        conversation.copy(
            id = "c4",
            title = "Coorg coffee crew",
            unreadCount = 0,
            lastMessage = messages[0],
            lastActivityAt = now.minusSeconds(4 * 86400)
        ),
        conversation.copy(
            id = "c5",
            title = "Hosur breakfast loop",
            unreadCount = 0,
            isArchived = true,
            lastMessage = messages[5],
            lastActivityAt = now.minusSeconds(20 * 86400)
        ),
    )

    val typing = listOf(TypingUser(meera.userId, meera.displayName, now.plusSeconds(5)))

    val shareableRides = listOf(
        ShareableRide(
            "r1",
            "Sunday Nandi Hills run",
            now.plusSeconds(86400),
            "Asia/Kolkata",
            true,
            9,
            null
        ),
        ShareableRide(
            "r2",
            "Coffee run to Coorg",
            now.plusSeconds(6 * 86400),
            "Asia/Kolkata",
            false,
            4,
            null
        ),
    )

    val candidates = listOf(
        ChatCandidate(
            "u7",
            "Rohan Iyer",
            SharedRide("r9", "Hosur breakfast loop", now, isCompleted = true)
        ),
        ChatCandidate(
            "u8",
            "Sana Qureshi",
            SharedRide("r2", "Coffee run to Coorg", now, isCompleted = false)
        ),
        ChatCandidate("u9", "Kabir Shah", null),
    )
}
