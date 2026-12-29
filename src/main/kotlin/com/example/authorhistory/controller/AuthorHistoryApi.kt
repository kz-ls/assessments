package com.example.authorhistory.controller

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.ArraySchema
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import org.springframework.http.MediaType.APPLICATION_JSON_VALUE
import org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON_VALUE
import org.springframework.http.ProblemDetail

/** The OpenAPI documentation for [AuthorHistoryController]. */
interface AuthorHistoryApi {

	@Operation(
		summary = "Get an author's history",
		description = "Returns the author's about text, when there is one, followed by the titles of all their articles.",
	)
	@ApiResponse(
		responseCode = "200",
		description = "The author's history. Empty when the author is not found.",
		content = [
			Content(
				mediaType = APPLICATION_JSON_VALUE,
				array = ArraySchema(
					schema = Schema(type = "string", description = "The about text or an article title", minLength = 1),
				),
			),
		],
	)
	@ApiResponse(
		responseCode = "400",
		description = "The author is missing or blank",
		content = [Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = Schema(implementation = ProblemDetail::class))],
	)
	@ApiResponse(
		responseCode = "500",
		description = "Unexpected error",
		content = [Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = Schema(implementation = ProblemDetail::class))],
	)
	@ApiResponse(
		responseCode = "502",
		description = "The articles API returned an error or an invalid response",
		content = [Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = Schema(implementation = ProblemDetail::class))],
	)
	@ApiResponse(
		responseCode = "503",
		description = "The articles API is unavailable",
		content = [Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = Schema(implementation = ProblemDetail::class))],
	)
	@ApiResponse(
		responseCode = "504",
		description = "The articles API timed out",
		content = [Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = Schema(implementation = ProblemDetail::class))],
	)
	fun getAuthorHistory(
		@Parameter(
			description = "The author's username. Must not be blank.",
			example = "epaga",
			schema = Schema(type = "string", minLength = 1, pattern = "\\S"),
		)
		author: String,
	): List<String>
}
