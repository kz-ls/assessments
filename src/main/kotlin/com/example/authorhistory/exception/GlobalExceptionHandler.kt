package com.example.authorhistory.exception

import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler

/** Maps exceptions to problem details. The base class covers Spring's own, such as a missing parameter. */
@RestControllerAdvice
class GlobalExceptionHandler : ResponseEntityExceptionHandler() {

	private val log = LoggerFactory.getLogger(javaClass)

	@ExceptionHandler
	fun handleInvalidAuthor(ex: InvalidAuthorException): ProblemDetail =
		problem(HttpStatus.BAD_REQUEST, ex.message)

	@ExceptionHandler
	fun handleArticlesApi(ex: ArticlesApiException): ProblemDetail {
		log.warn("Articles API call failed", ex)
		val status = when (ex) {
			is ArticlesApiUnavailableException -> HttpStatus.SERVICE_UNAVAILABLE
			is ArticlesApiTimeoutException -> HttpStatus.GATEWAY_TIMEOUT
			is ArticlesApiStatusException -> HttpStatus.BAD_GATEWAY
			is ArticlesApiInvalidResponseException -> HttpStatus.BAD_GATEWAY
		}
		return problem(status, ex.message)
	}

	/** Logs the cause but keeps internal details out of the response. */
	@ExceptionHandler
	fun handleUnexpected(ex: Exception): ProblemDetail {
		log.error("Unexpected error", ex)
		return problem(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred")
	}

	private fun problem(status: HttpStatus, detail: String?): ProblemDetail =
		ProblemDetail.forStatusAndDetail(status, detail)
}
