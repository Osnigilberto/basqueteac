package com.basqueteac.app

import android.app.Activity
import android.app.Application
import android.util.Log
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.basqueteac.app.data.AuthRepository
import com.basqueteac.app.data.Category
import com.basqueteac.app.data.Member
import com.basqueteac.app.data.OrgRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface AppState {
    /** google-services.json ainda não foi adicionado. */
    data object SetupMissing : AppState
    data object Loading : AppState
    data class SignedOut(val busy: Boolean = false, val error: String? = null) : AppState
    data class SignedIn(
        val name: String,
        val email: String,
        /** null = ainda não é membro da associação (precisa do convite). */
        val member: Member?,
        val categories: List<Category>,
    ) : AppState
}

class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val auth = AuthRepository(app)
    private val org = OrgRepository(app)

    private val _state = MutableStateFlow<AppState>(AppState.Loading)
    val state: StateFlow<AppState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        if (!auth.isConfigured) {
            _state.value = AppState.SetupMissing
            return
        }
        val user = auth.currentUser
        if (user == null) {
            _state.value = AppState.SignedOut()
            return
        }
        _state.value = AppState.Loading
        viewModelScope.launch {
            val member = runCatching { org.member(user.uid) }.getOrNull()
            _state.value = AppState.SignedIn(
                name = user.displayName ?: "Atleta",
                email = user.email.orEmpty(),
                member = member,
                categories = org.activeCategories(),
            )
        }
    }

    fun signIn(activity: Activity) {
        _state.value = AppState.SignedOut(busy = true)
        viewModelScope.launch {
            try {
                auth.signInWithGoogle(activity)
                refresh()
            } catch (e: GetCredentialCancellationException) {
                _state.value = AppState.SignedOut()
            } catch (e: Exception) {
                Log.e("Farmers", "Falha no login", e)
                _state.value = AppState.SignedOut(error = "Não foi possível entrar. Tente de novo.")
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            auth.signOut()
            refresh()
        }
    }
}
