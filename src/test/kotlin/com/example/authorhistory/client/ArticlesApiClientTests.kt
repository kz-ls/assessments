package com.example.authorhistory.client

import com.example.authorhistory.exception.ArticlesApiInvalidResponseException
import com.example.authorhistory.exception.ArticlesApiStatusException
import com.example.authorhistory.exception.ArticlesApiTimeoutException
import com.example.authorhistory.exception.ArticlesApiUnavailableException
import org.junit.jupiter.api.Test
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.mock.http.client.MockClientHttpResponse
import org.springframework.test.web.client.MockRestServiceServer
import org.springframework.test.web.client.ResponseCreator
import org.springframework.test.web.client.match.MockRestRequestMatchers.anything
import org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo
import org.springframework.test.web.client.response.MockRestResponseCreators.withException
import org.springframework.test.web.client.response.MockRestResponseCreators.withStatus
import org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess
import org.springframework.web.client.RestClient
import java.io.IOException
import java.io.InputStream
import java.io.SequenceInputStream
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.http.HttpTimeoutException
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ArticlesApiClientTests {

	private val builder = RestClient.builder()
	private val server = MockRestServiceServer.bindTo(builder).build()
	private val client = ArticlesApiClient(builder, "http://api.test")

	@Test
	fun `encodes special characters in the author`() {
		val emptyPage = withSuccess("""{"page": 1, "total_pages": 0, "data": []}""", APPLICATION_JSON)
		server.expect(requestTo("http://api.test/article_users?username=a%26b%3Dc%20d")).andRespond(emptyPage)
		server.expect(requestTo("http://api.test/articles?author=a%26b%3Dc%20d&page=1")).andRespond(emptyPage)

		client.findUser("a&b=c d")
		client.getArticles("a&b=c d", 1)

		server.verify()
	}

	@Test
	fun `reports a server error status`() {
		respond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR))

		val ex = assertFailsWith<ArticlesApiStatusException> { client.getArticles("bob", 1) }
		assertEquals("The articles API returned status 500", ex.message)
	}

	@Test
	fun `reports a client error status`() {
		respond(withStatus(HttpStatus.TOO_MANY_REQUESTS))

		val ex = assertFailsWith<ArticlesApiStatusException> { client.findUser("bob") }
		assertEquals("The articles API returned status 429", ex.message)
	}

	@Test
	fun `reports an HTTP client timeout`() {
		respond(withException(HttpTimeoutException("request timed out")))

		assertFailsWith<ArticlesApiTimeoutException> { client.getArticles("bob", 1) }
	}

	@Test
	fun `reports a socket timeout`() {
		respond(withException(SocketTimeoutException("read timed out")))

		assertFailsWith<ArticlesApiTimeoutException> { client.getArticles("bob", 1) }
	}

	@Test
	fun `reports a refused connection as unavailable`() {
		respond(withException(ConnectException("refused")))

		assertFailsWith<ArticlesApiUnavailableException> { client.getArticles("bob", 1) }
	}

	@Test
	fun `reports a connection lost while reading the body as unavailable`() {
		val brokenStream = object : InputStream() {
			override fun read(): Int = throw IOException("closed")
		}
		respond {
			MockClientHttpResponse(SequenceInputStream("{".byteInputStream(), brokenStream), HttpStatus.OK)
				.apply { headers.contentType = APPLICATION_JSON }
		}

		assertFailsWith<ArticlesApiUnavailableException> { client.getArticles("bob", 1) }
	}

	@Test
	fun `reports malformed JSON as an invalid response`() {
		respond(withSuccess("not json", APPLICATION_JSON))

		assertFailsWith<ArticlesApiInvalidResponseException> { client.getArticles("bob", 1) }
	}

	@Test
	fun `reports missing fields as an invalid response`() {
		respond(withSuccess("{}", APPLICATION_JSON))

		assertFailsWith<ArticlesApiInvalidResponseException> { client.getArticles("bob", 1) }
	}

	@Test
	fun `reports an empty body as an invalid response`() {
		respond(withSuccess())

		assertFailsWith<ArticlesApiInvalidResponseException> { client.getArticles("bob", 1) }
	}

	private fun respond(response: ResponseCreator) {
		server.expect(anything()).andRespond(response)
	}
}
