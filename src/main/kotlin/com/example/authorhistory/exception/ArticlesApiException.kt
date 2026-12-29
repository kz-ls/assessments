package com.example.authorhistory.exception

/** A call to the articles API failed. Each subclass is a distinct kind of failure. */
sealed class ArticlesApiException(message: String, cause: Throwable?) : RuntimeException(message, cause)

/** The API could not be reached, or the connection was lost before the response was complete. */
class ArticlesApiUnavailableException(cause: Throwable) :
	ArticlesApiException("The articles API is unavailable", cause)

/** The API did not answer in time. */
class ArticlesApiTimeoutException(cause: Throwable) :
	ArticlesApiException("The articles API timed out", cause)

/** The API answered with a 4xx or 5xx status. */
class ArticlesApiStatusException(status: Int, cause: Throwable) :
	ArticlesApiException("The articles API returned status $status", cause)

/** The API answered successfully, but the body was missing or not in the expected format. */
class ArticlesApiInvalidResponseException(cause: Throwable? = null) :
	ArticlesApiException("The articles API returned an invalid response", cause)
