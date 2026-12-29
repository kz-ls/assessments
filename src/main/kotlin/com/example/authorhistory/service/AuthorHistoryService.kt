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

		log.info("Fetching history for author '{}'", author.forLog())
		val history = listOfNotNull(fetchAbout(author)) + fetchTitles(author)
		log.info("Returning {} history items for author '{}'", history.size, author.forLog())

		return history
	}

	/** The author's about text, or null when it is empty or the author is not found. */
	private fun fetchAbout(author: String): String? {
		val user = articlesApi.findUser(author)
		if (user == null) log.info("No user found for author '{}'", author.forLog())
		return user?.about?.ifEmpty { null }
	}

	/** The titles from every page of the author's articles, in order. */
	private fun fetchTitles(author: String): List<String> {
		val titles = mutableListOf<String>()
		var page = 1
		do {
			val response = articlesApi.getArticles(author, page)
			val pageTitles = response.data.mapNotNull(::selectTitle)
			titles.addAll(pageTitles)
			log.debug(
				"Articles page {} of {} for author '{}': {} records, {} without a title",
				page, response.totalPages, author.forLog(), response.data.size, response.data.size - pageTitles.size,
			)
			page++
		} while (page <= response.totalPages)
		return titles
	}

	/** Prefers title, falls back to storyTitle, or null when neither has a value. */
	private fun selectTitle(article: Article): String? =
		listOf(article.title, article.storyTitle).firstOrNull { !it.isNullOrEmpty() }

	/** The author comes from the request, so line breaks could forge log entries. */
	private fun String.forLog(): String = replace(CONTROL_CHARACTERS, "_")

	private companion object {
		val CONTROL_CHARACTERS = Regex("\\p{Cntrl}")
	}
}
