package com.example.authorhistory.client

import com.example.authorhistory.client.dto.Article
import com.example.authorhistory.client.dto.ArticleUser
import com.example.authorhistory.client.dto.PagedResponse
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import org.springframework.web.client.requiredBody

@Component
class ArticlesApiClient(
	builder: RestClient.Builder,
	@Value("\${articles.api.base-url}") baseUrl: String,
) {
	private val restClient = builder.baseUrl(baseUrl).build()

	fun findUser(username: String): ArticleUser? =
		restClient.get()
			.uri("/article_users?username={username}", username)
			.retrieve()
			.requiredBody<PagedResponse<ArticleUser>>()
			.data
			.firstOrNull()

	fun getArticles(author: String, page: Int): PagedResponse<Article> =
		restClient.get()
			.uri("/articles?author={author}&page={page}", author, page)
			.retrieve()
			.requiredBody<PagedResponse<Article>>()
}
