package com.heyassistant.ai.data.auth

data class AuthSession(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val email: String,
    val expiresAt: Long
) {
    fun isExpired(): Boolean {
        return System.currentTimeMillis() / 1000 >= expiresAt - 60
    }
}