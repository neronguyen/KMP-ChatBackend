package io.github.neronguyenvn.nerochat.api.security

import com.zaxxer.hikari.HikariDataSource
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.redisson.api.RedissonClient
import org.springframework.amqp.rabbit.core.RabbitTemplate
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.mail.javamail.JavaMailSender
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.TestPropertySource
import org.springframework.test.context.bean.override.mockito.MockitoBean
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import javax.sql.DataSource

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("prod")
@TestPropertySource(
    properties = [
        "POSTGRES_URL=jdbc:h2:mem:prodhardening;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;INIT=CREATE SCHEMA IF NOT EXISTS user_service\\;CREATE SCHEMA IF NOT EXISTS chat_service",
        "POSTGRES_USERNAME=sa",
        "POSTGRES_PASSWORD=",
        "JPA_DDL_AUTO=create-drop",
        "JPA_CREATE_NAMESPACES=true",
        "REDIS_HOST=localhost",
        "REDIS_PORT=6379",
        "REDIS_PASSWORD=test-redis-password",
        "RABBITMQ_HOST=localhost",
        "RABBITMQ_PORT=5672",
        "RABBITMQ_USERNAME=guest",
        "RABBITMQ_VHOST=/",
        "RABBITMQ_PASSWORD=guest",
        "RABBITMQ_SSL_ENABLED=false",
        "spring.rabbitmq.listener.simple.auto-startup=false",
        "SMTP_HOST=localhost",
        "SMTP_PORT=1025",
        "SMTP_USERNAME=test",
        "SMTP_PASSWORD=test",
        "SMTP_SENDER=noreply@example.com",
        "OTP_PEPPER=test-otp-pepper",
    ]
)
class ProdProfileHardeningTest {

    @LocalServerPort
    private var port: Int = 0

    @Autowired
    private lateinit var dataSource: DataSource

    @MockitoBean
    private lateinit var redissonClient: RedissonClient

    @MockitoBean
    private lateinit var rabbitTemplate: RabbitTemplate

    @MockitoBean
    private lateinit var javaMailSender: JavaMailSender

    private val httpClient: HttpClient = HttpClient.newHttpClient()

    @Test
    fun `liveness probe returns 200 UP with X-Real-IP under prod profile`() {
        val response = get("/actuator/health/liveness")

        assertEquals(200, response.statusCode())
        assertTrue(response.body().contains("\"status\":\"UP\""), "Unexpected body: ${response.body()}")
    }

    @Test
    fun `springdoc endpoints return 404 under prod profile`() {
        val apiDocs = get("/v3/api-docs")
        val swaggerUi = get("/swagger-ui/index.html")

        assertEquals(404, apiDocs.statusCode())
        assertEquals(404, swaggerUi.statusCode())
    }

    @Test
    fun `hikari pool drains idle connections for Neon scale-to-zero under prod profile`() {
        val hikari = dataSource.unwrap(HikariDataSource::class.java)

        assertEquals(0, hikari.minimumIdle)
        assertEquals(4, hikari.maximumPoolSize)
        assertEquals(20_000L, hikari.connectionTimeout)
        assertEquals("false", hikari.dataSourceProperties.getProperty("tcpKeepAlive"))
    }

    private fun get(path: String): HttpResponse<String> {
        val request = HttpRequest.newBuilder()
            .uri(URI.create("http://127.0.0.1:$port$path"))
            .header("X-Real-IP", "1.2.3.4")
            .GET()
            .build()
        return httpClient.send(request, HttpResponse.BodyHandlers.ofString())
    }
}
