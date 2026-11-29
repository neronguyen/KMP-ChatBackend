package io.github.neronguyenvn.nerochat.infra.caching

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Test
import java.time.Duration

class RedisConfigTest {

    private val redisConfig = RedisConfig()

    @Test
    fun `messages cache enforces bounded maxSize and 30m TTL for 24MB prod Redis cap`() {
        val messagesConfig = redisConfig.cacheConfigMap()[CacheNames.MESSAGES]

        assertNotNull(messagesConfig, "Expected CacheNames.MESSAGES to be configured")
        assertEquals(200, messagesConfig!!.maxSize)
        assertEquals(Duration.ofMinutes(30).toMillis(), messagesConfig.ttl)
        assertEquals(0L, messagesConfig.maxIdleTime)
    }
}
