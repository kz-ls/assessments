package com.example.authorhistory.client.dto

import com.fasterxml.jackson.annotation.JsonProperty

data class Article(
	val title: String?,
	@JsonProperty("story_title") val storyTitle: String?,
)
