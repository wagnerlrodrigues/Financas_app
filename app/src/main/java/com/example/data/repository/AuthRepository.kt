package com.example.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class UserData(
    val userId: String,
    val username: String?,
    val profilePictureUrl: String?,
    val email: String?,
)

class AuthRepository {
    private val auth = FirebaseAuth.getInstance()

    private val _currentUser = MutableStateFlow(getCurrentUserData())
    val currentUser: StateFlow<UserData?> = _currentUser.asStateFlow()

    init {
        auth.addAuthStateListener { firebaseAuth ->
            _currentUser.value = firebaseAuth.currentUser?.toUserData()
        }
    }

    @Suppress("unused")
    fun getSignedInUser(): UserData? = auth.currentUser?.toUserData()

    private fun getCurrentUserData(): UserData? = auth.currentUser?.toUserData()

    @Suppress("unused")
    fun signOut() {
        auth.signOut()
    }

    private fun FirebaseUser.toUserData(): UserData {
        return UserData(
            userId = uid,
            username = displayName,
            profilePictureUrl = photoUrl?.toString(),
            email = email
        )
    }
}
