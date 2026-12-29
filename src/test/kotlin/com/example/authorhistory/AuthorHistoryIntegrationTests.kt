package com.example.authorhistory

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import kotlin.test.assertContains
import kotlin.test.assertEquals

/** Runs the whole app over real HTTP, against a local server that stands in for the HackerRank API. */
@SpringBootTest(webEnvironment = RANDOM_PORT)
class AuthorHistoryIntegrationTests(@LocalServerPort private val port: Int) {

	@Test
	fun `returns the about text and the titles from every page`() {
		val response = getHistory("bob")

		assertEquals(200, response.statusCode())
		assertEquals("""["About Bob","First","Second"]""", response.body())
	}

	@Test
	fun `returns 502 when the API returns an error status`() =
		assertProblem(getHistory("error"), 502, "The articles API returned status 500")

	@Test
	fun `returns 504 when the API does not respond in time`() =
		assertProblem(getHistory("slow"), 504, "The articles API timed out")

	@Test
	fun `returns 503 when the API stalls partway through a response`() =
		assertProblem(getHistory("stalled"), 503, "The articles API is unavailable")

	private fun getHistory(author: String): HttpResponse<String> {
		val request = HttpRequest.newBuilder(URI("http://localhost:$port/api/author-history?author=$author")).build()
		return HttpClient.newHttpClient().use { it.send(request, HttpResponse.BodyHandlers.ofString()) }
	}

	private fun assertProblem(response: HttpResponse<String>, status: Int, detail: String) {
		assertEquals(status, response.statusCode())
		assertContains(response.body(), detail)
	}

	companion object {

		private val testsFinished = CountDownLatch(1)

		private val api = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0).apply {
			executor = Executors.newVirtualThreadPerTaskExecutor()
			createContext("/") { exchange -> exchange.use(::respond) }
			start()
		}

		@JvmStatic
		@DynamicPropertySource
		fun properties(registry: DynamicPropertyRegistry) {
			registry.add("articles.api.base-url") { "http://${api.address.hostString}:${api.address.port}" }
			registry.add("spring.http.clients.read-timeout") { "1s" }
		}

		@JvmStatic
		@AfterAll
		fun stopApi() {
			testsFinished.countDown()
			api.stop(0)
		}

		private fun respond(exchange: HttpExchange) {
			when (val request = exchange.requestURI.toString()) {
				"/article_users?username=bob" -> exchange.send(200, page(1, 1, """{"username": "bob", "about": "About Bob"}"""))
				"/articles?author=bob&page=1" -> exchange.send(200, page(1, 2, """{"title": "First", "story_title": null}"""))
				"/articles?author=bob&page=2" -> exchange.send(200, page(2, 2, """{"title": null, "story_title": "Second"}"""))
				"/article_users?username=error" -> exchange.send(500, "")
				"/article_users?username=slow" -> testsFinished.await()
				"/article_users?username=stalled" -> {
					exchange.sendJsonHeaders(200, length = 100)
					exchange.responseBody.write("{".toByteArray())
					exchange.responseBody.flush()
					testsFinished.await()
				}
				else -> error("Unexpected request: $request")
			}
		}

		private fun page(page: Int, totalPages: Int, record: String) =
			"""{"page": $page, "total_pages": $totalPages, "data": [$record]}"""

		private fun HttpExchange.send(status: Int, body: String) {
			val bytes = body.toByteArray()
			sendJsonHeaders(status, if (bytes.isEmpty()) -1 else bytes.size.toLong())
			if (bytes.isNotEmpty()) responseBody.write(bytes)
		}

		private fun HttpExchange.sendJsonHeaders(status: Int, length: Long) {
			responseHeaders.add("Content-Type", "application/json")
			sendResponseHeaders(status, length)
		}
	}
}
