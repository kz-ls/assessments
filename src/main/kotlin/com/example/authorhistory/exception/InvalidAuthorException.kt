package com.example.authorhistory.exception

/** The caller supplied an author that cannot be looked up. */
class InvalidAuthorException : RuntimeException("author must not be blank")
