package com.example.authorhistory

import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get

@SpringBootTest
@AutoConfigureMockMvc
class OpenApiTests(@Autowired private val mockMvc: MockMvc) {

	private val operation = "$.paths['/api/author-history'].get"

	@Test
	fun `documents the required author parameter`() {
		mockMvc.get("/v3/api-docs").andExpect {
			status { isOk() }
			jsonPath("$operation.parameters.length()") { value(1) }
			jsonPath("$operation.parameters[0].name") { value("author") }
			jsonPath("$operation.parameters[0].required") { value(true) }
			jsonPath("$operation.parameters[0].schema.type") { value("string") }
		}
	}

	@Test
	fun `documents the success response as an array of strings`() {
		mockMvc.get("/v3/api-docs").andExpect {
			val schema = "$operation.responses['200'].content['application/json'].schema"
			jsonPath("$schema.type") { value("array") }
			jsonPath("$schema.items.type") { value("string") }
		}
	}

	@Test
	fun `documents every error response as problem details`() {
		mockMvc.get("/v3/api-docs").andExpect {
			jsonPath("$operation.responses.length()") { value(6) }
			for (status in listOf(400, 500, 502, 503, 504)) {
				jsonPath("$operation.responses['$status'].content['application/problem+json'].schema['\$ref']") {
					value("#/components/schemas/ProblemDetail")
				}
			}
			jsonPath("$.components.schemas.ProblemDetail.properties.detail.type") { value("string") }
		}
	}
}
