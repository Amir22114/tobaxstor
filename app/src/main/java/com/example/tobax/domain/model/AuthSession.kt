package com.example.tobax.domain.model

data class AuthSession(
    val accessToken: String,
    val refreshToken: String,
    val userName: String,
    val phone: String
)