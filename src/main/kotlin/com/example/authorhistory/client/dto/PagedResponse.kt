package com.example.authorhistory.client.dto

import com.fasterxml.jackson.annotation.JsonProperty

data class PagedResponse<T>(
	val page: Int,
	@JsonProperty("total_pages") val totalPages: Int,
	val data: List<T>,
)
