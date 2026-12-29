package com.example.authorhistory.service

import com.example.authorhistory.client.ArticlesApiClient
import com.example.authorhistory.client.dto.Article
import com.example.authorhistory.exception.InvalidAuthorException
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service

@Service
class AuthorHistoryService(private val articlesApi: ArticlesApiClient) {

	private val log = LoggerFactory.getLogger(javaClass)

	fun getAuthorHistory(author: String): List<String> {
		if (author.isBlank()) throw InvalidAuthorException()

		// The author comes from the request, so line breaks could forge log entries.
		val logAuthor = author.replace(CONTROL_CHARACTERS, "_")
		log.info("Fetching history for author '{}'", logAuthor)

		val history = mutableListOf<String>()

		val user = articlesApi.findUser(author)
		if (user == null) log.info("No user found for author '{}'", logAuthor)

		val about = user?.about
		if (!about.isNullOrEmpty()) history.add(about)

		var page = 1
		do {
			val response = articlesApi.getArticles(author, page)
			val titles = response.data.mapNotNull(::selectTitle)
			history.addAll(titles)
			log.debug(
				"Articles page {} of {} for author '{}': {} records, {} without a title",
				page, response.totalPages, logAuthor, response.data.size, response.data.size - titles.size,
			)
			page++
		} while (page <= response.totalPages)

		log.info("Returning {} history items for author '{}'", history.size, logAuthor)
		return history
	}

	/** Prefers title, falls back to storyTitle, or null when neither has a value. */
	private fun selectTitle(article: Article): String? =
		listOf(article.title, article.storyTitle).firstOrNull { !it.isNullOrEmpty() }

	private companion object {
		val CONTROL_CHARACTERS = Regex("\\p{Cntrl}")
	}
}
