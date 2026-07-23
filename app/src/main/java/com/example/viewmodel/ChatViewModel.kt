package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.model.Message
import com.example.model.User
import com.google.firebase.auth.auth
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestore
import com.google.firebase.Firebase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class ChatViewModel : ViewModel() {
    private val db = Firebase.firestore
    private val auth = Firebase.auth

    private val _messages = MutableStateFlow<List<Message>>(emptyList())
    val messages: StateFlow<List<Message>> = _messages.asStateFlow()

    private val _users = MutableStateFlow<List<User>>(emptyList())
    val users: StateFlow<List<User>> = _users.asStateFlow()

    init {
        loadUsers()
    }

    private fun loadUsers() {
        // Only load users if authenticated
        auth.addAuthStateListener { firebaseAuth ->
            val user = firebaseAuth.currentUser
            if (user != null) {
                db.collection("users").addSnapshotListener { snapshot, e ->
                    if (e != null) {
                        Log.w("ChatViewModel", "Listen failed.", e)
                        return@addSnapshotListener
                    }
                    if (snapshot != null) {
                        val usersList = snapshot.documents.mapNotNull {
                            it.toObject(User::class.java)?.copy(id = it.id)
                        }
                        _users.value = usersList.filter { it.id != user.uid }
                    }
                }
            } else {
                _users.value = emptyList()
            }
        }
    }

    fun loadMessages(otherUserId: String) {
        val currentUserId = auth.currentUser?.uid ?: return
        val chatId = if (currentUserId < otherUserId) "${currentUserId}_${otherUserId}" else "${otherUserId}_${currentUserId}"

        db.collection("chats").document(chatId).collection("messages")
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    Log.w("ChatViewModel", "Listen messages failed.", e)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val messagesList = snapshot.documents.mapNotNull {
                        it.toObject(Message::class.java)?.copy(id = it.id)
                    }
                    _messages.value = messagesList
                }
            }
    }

    fun sendMessage(otherUserId: String, text: String) {
        val currentUserId = auth.currentUser?.uid ?: return
        if (text.isBlank()) return

        val chatId = if (currentUserId < otherUserId) "${currentUserId}_${otherUserId}" else "${otherUserId}_${currentUserId}"
        
        val message = Message(
            senderId = currentUserId,
            receiverId = otherUserId,
            text = text,
            timestamp = System.currentTimeMillis()
        )

        viewModelScope.launch {
            try {
                db.collection("chats").document(chatId).collection("messages")
                    .add(message).await()
            } catch (e: Exception) {
                Log.e("ChatViewModel", "Failed to send message", e)
            }
        }
    }
    
    fun registerCurrentUser() {
        val user = auth.currentUser ?: return
        val userObj = User(
            id = user.uid,
            username = user.displayName ?: "User",
            email = user.email ?: "",
            photoUrl = user.photoUrl?.toString() ?: ""
        )
        viewModelScope.launch {
            try {
                db.collection("users").document(user.uid).set(userObj).await()
            } catch (e: Exception) {
                Log.e("ChatViewModel", "Failed to register user", e)
            }
        }
    }
}
