package com.example.authorhistory.config

import io.swagger.v3.oas.models.OpenAPI
import io.swagger.v3.oas.models.info.Info
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class OpenApiConfig {

	@Bean
	fun openApi(): OpenAPI = OpenAPI().info(
		Info()
			.title("Author History API")
			.version("v1")
			.description("Returns an author's about text and article titles, taken from the HackerRank mock API."),
	)
}
