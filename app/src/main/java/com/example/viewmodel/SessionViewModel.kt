package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.UserProfile
import com.example.data.VoucherRepository
import com.example.data.friendlyErrorMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ProfileState {
    data object Loading : ProfileState
    data class Ready(val profile: UserProfile) : ProfileState
    data class Error(val message: String) : ProfileState
}

class SessionViewModel(
    private val repository: VoucherRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _bootstrapError = MutableStateFlow<String?>(null)
    val bootstrapError: StateFlow<String?> = _bootstrapError.asStateFlow()

    private val _bootstrapped = MutableStateFlow(false)

    val profileState: StateFlow<ProfileState> = repository.observeOwnProfile(currentUserId)
        .map<UserProfile?, ProfileState> { profile ->
            if (profile != null) {
                ProfileState.Ready(profile)
            } else {
                ProfileState.Loading
            }
        }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            emit(ProfileState.Error(friendlyErrorMessage(root, "Unable to load account profile.")))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = ProfileState.Loading
        )

    init {
        bootstrap()
    }

    fun bootstrap() {
        if (_bootstrapped.value) return
        viewModelScope.launch {
            _bootstrapError.value = null
            val res = repository.ensureUserProfile()
            res.onSuccess {
                _bootstrapped.value = true
            }.onFailure { err ->
                _bootstrapError.value = friendlyErrorMessage(err, "Failed to initialize user profile.")
            }
        }
    }

    fun retryBootstrap() {
        _bootstrapped.value = false
        bootstrap()
    }
}
