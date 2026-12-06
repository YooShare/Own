package dev.own.hooks.items.keywordnotify
import android.content.Context
import dev.own.hooks.api.model.WeChatParsedMessage
object KeywordNotificationRuntime {
    fun shouldAllowBlockedMessageIntoDatabase(context: Context, message: WeChatParsedMessage): Boolean = false
}
