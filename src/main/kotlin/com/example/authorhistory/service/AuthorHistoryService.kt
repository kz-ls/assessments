package com.example.authorhistory.service

import com.example.authorhistory.client.ArticlesApiClient
import com.example.authorhistory.client.dto.Article
import org.springframework.stereotype.Service

@Service
class AuthorHistoryService(private val articlesApi: ArticlesApiClient) {

	fun getAuthorHistory(author: String): List<String> {
		val history = mutableListOf<String>()

		val about = articlesApi.findUser(author)?.about
		if (!about.isNullOrEmpty()) history.add(about)

		var page = 1
		do {
			val response = articlesApi.getArticles(author, page)
			history.addAll(response.data.mapNotNull(::selectTitle))
			page++
		} while (page <= response.totalPages)

		return history
	}

	/** Prefers title, falls back to storyTitle, or null when neither has a value. */
	private fun selectTitle(article: Article): String? =
		listOf(article.title, article.storyTitle).firstOrNull { !it.isNullOrEmpty() }
}
