package com.droidosgram.app.demo

import com.droidosgram.app.core.data.TelegramRepository
import kotlinx.coroutines.CoroutineScope

object DemoSupport {
    const val available: Boolean = true

    fun create(scope: CoroutineScope): TelegramRepository = DemoTelegramRepository(scope)
}
