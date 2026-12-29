package com.example.authorhistory.controller

import com.example.authorhistory.service.AuthorHistoryService
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
class AuthorHistoryController(private val service: AuthorHistoryService) : AuthorHistoryApi {

	@GetMapping("/api/author-history")
	override fun getAuthorHistory(@RequestParam author: String): List<String> =
		service.getAuthorHistory(author)
}
