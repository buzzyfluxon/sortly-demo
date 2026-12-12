package com.sortly.app.data

import com.sortly.app.core.Category

data class Conversation(
    val threadId: Long,
    val address: String,
    val name: String,
    val snippet: String,
    val date: Long,
    val unread: Int,
    val category: Category,
)

data class Message(
    /** SMS rows use their own id; MMS rows use the negated MMS id so the two never collide. */
    val id: Long,
    val body: String,
    val date: Long,
    val outgoing: Boolean,
    val attachments: List<Attachment> = emptyList(),
    val sending: Boolean = false,
    val failed: Boolean = false,
)

enum class TodayKind { BILL, DELIVERY, TRAVEL }

data class TodayItem(
    val id: String,
    val kind: TodayKind,
    val title: String,
    val headline: String,
    val detail: String,
)

data class InboxMessage(
    val id: Long,
    val address: String,
    val body: String,
    val date: Long,
)

data class ThreadRef(
    val threadId: Long,
    val address: String,
    val name: String,
)

data class Attachment(
    val partId: Long,
    val mime: String,
    val uri: android.net.Uri,
) {
    val isImage get() = mime.startsWith("image/")
}
