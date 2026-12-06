package dev.own.hooks.api.core

import dev.own.hooks.api.message.SyntheticMessageChanges
import dev.own.hooks.api.message.WeChatMessageStoreApi

/** Only these boundaries are synthetic; returned store is the actual production Store. */
object WeChatApis {
    @JvmField var fixtureStore: WeChatMessageStoreApi? = null
    @JvmField val fixtureChanges = SyntheticMessageChanges()
    @JvmStatic fun messageStore(): WeChatMessageStoreApi? = fixtureStore
    @JvmStatic fun message() = Messages()
    class Messages {
        fun changes() = fixtureChanges
        fun store(): WeChatMessageStoreApi? = fixtureStore
    }
}
