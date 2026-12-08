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
import kotlinx.coroutines.tasks.await

sealed interface AppState {
    /** google-services.json ainda não foi adicionado. */
    data object SetupMissing : AppState
    data object Loading : AppState
    data class SignedOut(val busy: Boolean = false, val error: String? = null) : AppState
    data class SignedIn(
        val uid: String,
        val name: String,
        val photoUrl: String,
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

    private var demo = false

    /**
     * Só no build de debug (ver MainActivity): abre o app como um usuário, sem
     * login, para conferir as telas no emulador. Lê apenas dados públicos.
     */
    fun demo(uid: String, roles: List<String>) {
        if (!BuildConfig.DEBUG) return
        demo = true
        viewModelScope.launch {
            val perfil = runCatching {
                com.google.firebase.firestore.FirebaseFirestore.getInstance().document("users/$uid").get().await()
            }.getOrNull()
            _state.value = AppState.SignedIn(
                uid = uid,
                name = perfil?.getString("name") ?: "Demo",
                photoUrl = perfil?.getString("photoURL").orEmpty(),
                email = "demonstração (debug)",
                member = Member(roles, "ativo", listOf("adulto-m"), emptyList()),
                categories = org.activeCategories(),
            )
        }
    }

    fun refresh() {
        if (demo) return
        if (!auth.isConfigured) {
            _state.value = AppState.SetupMissing
            return
        }
        val user = auth.currentUser
        if (user == null) {
            _state.value = AppState.SignedOut()
            return
        }
        // Já logado (ex.: puxar para atualizar): mantém a tela e só troca os dados
        if (_state.value !is AppState.SignedIn) _state.value = AppState.Loading
        viewModelScope.launch {
            val member = runCatching { org.member(user.uid) }.getOrNull()
            _state.value = AppState.SignedIn(
                uid = user.uid,
                name = user.displayName ?: "Atleta",
                photoUrl = user.photoUrl?.toString().orEmpty(),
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
            com.basqueteac.app.data.Avisos.remover()
            auth.signOut()
            refresh()
        }
    }
}
