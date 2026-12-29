package com.example.authorhistory.controller

import com.example.authorhistory.exception.ArticlesApiInvalidResponseException
import com.example.authorhistory.exception.ArticlesApiStatusException
import com.example.authorhistory.exception.ArticlesApiTimeoutException
import com.example.authorhistory.exception.ArticlesApiUnavailableException
import com.example.authorhistory.exception.InvalidAuthorException
import com.example.authorhistory.service.AuthorHistoryService
import org.junit.jupiter.api.Test
import org.mockito.BDDMockito.given
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get

@WebMvcTest(AuthorHistoryController::class)
class AuthorHistoryControllerTests(@Autowired private val mockMvc: MockMvc) {

	@MockitoBean
	private lateinit var service: AuthorHistoryService

	@Test
	fun `returns the history as a JSON array`() {
		given(service.getAuthorHistory("bob")).willReturn(listOf("About Bob", "First"))

		mockMvc.get("/api/author-history?author=bob").andExpect {
			status { isOk() }
			content { json("""["About Bob", "First"]""") }
		}
	}

	@Test
	fun `returns 400 when author is missing`() {
		mockMvc.get("/api/author-history").andExpect {
			status { isBadRequest() }
			content { contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON) }
		}
	}

	@Test
	fun `returns 400 when author is invalid`() =
		assertProblem(InvalidAuthorException(), HttpStatus.BAD_REQUEST, "author must not be blank")

	@Test
	fun `returns 503 when the API is unavailable`() =
		assertProblem(
			ArticlesApiUnavailableException(RuntimeException()),
			HttpStatus.SERVICE_UNAVAILABLE,
			"The articles API is unavailable",
		)

	@Test
	fun `returns 504 when the API times out`() =
		assertProblem(
			ArticlesApiTimeoutException(RuntimeException()),
			HttpStatus.GATEWAY_TIMEOUT,
			"The articles API timed out",
		)

	@Test
	fun `returns 502 when the API returns an error status`() =
		assertProblem(
			ArticlesApiStatusException(500, RuntimeException()),
			HttpStatus.BAD_GATEWAY,
			"The articles API returned status 500",
		)

	@Test
	fun `returns 502 when the API returns an invalid response`() =
		assertProblem(
			ArticlesApiInvalidResponseException(),
			HttpStatus.BAD_GATEWAY,
			"The articles API returned an invalid response",
		)

	@Test
	fun `returns 500 without internal details for unexpected errors`() =
		assertProblem(
			IllegalStateException("secret detail"),
			HttpStatus.INTERNAL_SERVER_ERROR,
			"An unexpected error occurred",
		)

	private fun assertProblem(exception: Exception, status: HttpStatus, detail: String) {
		given(service.getAuthorHistory("bob")).willThrow(exception)

		mockMvc.get("/api/author-history?author=bob").andExpect {
			status { isEqualTo(status.value()) }
			content { contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON) }
			jsonPath("$.status") { value(status.value()) }
			jsonPath("$.detail") { value(detail) }
		}
	}
}
