package com.example.authorhistory.service

import com.example.authorhistory.client.ArticlesApiClient
import com.example.authorhistory.exception.ArticlesApiStatusException
import com.example.authorhistory.exception.InvalidAuthorException
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.test.web.client.MockRestServiceServer
import org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo
import org.springframework.test.web.client.response.MockRestResponseCreators.withServerError
import org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess
import org.springframework.web.client.RestClient
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class AuthorHistoryServiceTests {

	private val builder = RestClient.builder()
	private val server = MockRestServiceServer.bindTo(builder).build()
	private val service = AuthorHistoryService(ArticlesApiClient(builder, "http://api.test"))

	@Test
	fun `returns about followed by article titles`() {
		stubUser("""{"username": "bob", "about": "About Bob"}""")
		stubArticles("""{"title": "First", "story_title": "Unused"}, {"title": "Second", "story_title": null}""")

		assertEquals(listOf("About Bob", "First", "Second"), service.getAuthorHistory("bob"))
	}

	@Test
	fun `skips about when it is empty`() {
		stubUser("""{"username": "bob", "about": ""}""")
		stubArticles("""{"title": "First", "story_title": null}""")

		assertEquals(listOf("First"), service.getAuthorHistory("bob"))
	}

	@Test
	fun `skips about when it is null`() {
		stubUser("""{"username": "bob", "about": null}""")
		stubArticles("""{"title": "First", "story_title": null}""")

		assertEquals(listOf("First"), service.getAuthorHistory("bob"))
	}

	@Test
	fun `falls back to story title when title is null or empty`() {
		stubUser("""{"username": "bob", "about": "About Bob"}""")
		stubArticles("""{"title": null, "story_title": "Story A"}, {"title": "", "story_title": "Story B"}""")

		assertEquals(listOf("About Bob", "Story A", "Story B"), service.getAuthorHistory("bob"))
	}

	@Test
	fun `ignores articles without title and story title`() {
		stubUser("""{"username": "bob", "about": "About Bob"}""")
		stubArticles("""{"title": null, "story_title": null}, {"title": "", "story_title": ""}""")

		assertEquals(listOf("About Bob"), service.getAuthorHistory("bob"))
	}

	@Test
	fun `collects articles from every page in order`() {
		stubUser("""{"username": "bob", "about": "About Bob"}""")
		stubArticles("""{"title": "First", "story_title": null}""", page = 1, totalPages = 2)
		stubArticles("""{"title": "Second", "story_title": null}""", page = 2, totalPages = 2)

		assertEquals(listOf("About Bob", "First", "Second"), service.getAuthorHistory("bob"))
		server.verify()
	}

	@Test
	fun `returns an empty history when the author is not found`() {
		stub("/article_users?username=bob", data = "", page = 1, totalPages = 0)
		stub("/articles?author=bob&page=1", data = "", page = 1, totalPages = 0)

		assertEquals(emptyList(), service.getAuthorHistory("bob"))
		server.verify()
	}

	@Test
	fun `returns titles when the author has articles but no user record`() {
		stub("/article_users?username=bob", data = "", page = 1, totalPages = 0)
		stubArticles("""{"title": "First", "story_title": null}""")

		assertEquals(listOf("First"), service.getAuthorHistory("bob"))
	}

	@Test
	fun `keeps values that contain only spaces`() {
		stubUser("""{"username": "bob", "about": " "}""")
		stubArticles("""{"title": " ", "story_title": "Unused"}""")

		assertEquals(listOf(" ", " "), service.getAuthorHistory("bob"))
	}

	@Test
	fun `fails instead of returning a partial history when a later page fails`() {
		stubUser("""{"username": "bob", "about": "About Bob"}""")
		stubArticles("""{"title": "First", "story_title": null}""", page = 1, totalPages = 2)
		server.expect(requestTo("http://api.test/articles?author=bob&page=2")).andRespond(withServerError())

		assertFailsWith<ArticlesApiStatusException> { service.getAuthorHistory("bob") }
	}

	@Test
	fun `rejects a blank author without calling the API`() {
		assertFailsWith<InvalidAuthorException> { service.getAuthorHistory(" ") }
	}

	private fun stubUser(user: String) =
		stub("/article_users?username=bob", user, page = 1, totalPages = 1)

	private fun stubArticles(articles: String, page: Int = 1, totalPages: Int = 1) =
		stub("/articles?author=bob&page=$page", articles, page, totalPages)

	private fun stub(path: String, data: String, page: Int, totalPages: Int) {
		server.expect(requestTo("http://api.test$path"))
			.andRespond(withSuccess("""{"page": $page, "total_pages": $totalPages, "data": [$data]}""", APPLICATION_JSON))
	}
}
