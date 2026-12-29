package com.example.authorhistory.client

import com.example.authorhistory.client.dto.Article
import com.example.authorhistory.client.dto.ArticleUser
import com.example.authorhistory.client.dto.PagedResponse
import com.example.authorhistory.exception.ArticlesApiException
import com.example.authorhistory.exception.ArticlesApiInvalidResponseException
import com.example.authorhistory.exception.ArticlesApiStatusException
import com.example.authorhistory.exception.ArticlesApiTimeoutException
import com.example.authorhistory.exception.ArticlesApiUnavailableException
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientException
import org.springframework.web.client.RestClientResponseException
import org.springframework.web.client.body
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.http.HttpTimeoutException

@Component
class ArticlesApiClient(
	builder: RestClient.Builder,
	@Value("\${articles.api.base-url}") baseUrl: String,
) {
	private val restClient = builder.baseUrl(baseUrl).build()

	fun findUser(username: String): ArticleUser? =
		get<PagedResponse<ArticleUser>>("/article_users?username={username}", username)
			.data
			.firstOrNull()

	fun getArticles(author: String, page: Int): PagedResponse<Article> =
		get("/articles?author={author}&page={page}", author, page)

	private inline fun <reified T : Any> get(uri: String, vararg variables: Any): T {
		val body = try {
			restClient.get().uri(uri, *variables).retrieve().body<T>()
		} catch (ex: RestClientException) {
			throw translate(ex)
		}
		return body ?: throw ArticlesApiInvalidResponseException()
	}

	private fun translate(ex: RestClientException): ArticlesApiException {
		// Failures while reading the body are wrapped several times, so check the whole cause chain.
		val causes = generateSequence<Throwable>(ex) { it.cause }
		return when {
			ex is RestClientResponseException -> ArticlesApiStatusException(ex.statusCode.value(), ex)
			causes.any { it is HttpTimeoutException || it is SocketTimeoutException } -> ArticlesApiTimeoutException(ex)
			causes.any { it is IOException } -> ArticlesApiUnavailableException(ex)
			else -> ArticlesApiInvalidResponseException(ex)
		}
	}
}
