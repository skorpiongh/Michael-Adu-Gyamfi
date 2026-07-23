package com.nextalk.model

data class User(
    val id: String = "",
    val username: String = "",
    val email: String = "",
    val photoUrl: String = ""
)

data class Message(
    val id: String = "",
    val senderId: String = "",
    val receiverId: String = "",
    val text: String = "",
    val timestamp: Long = 0L
)
