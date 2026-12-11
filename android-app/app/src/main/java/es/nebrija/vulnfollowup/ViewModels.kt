package es.nebrija.vulnfollowup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import es.nebrija.vulnfollowup.data.Refresh
import es.nebrija.vulnfollowup.domain.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class VmFactory(private val c: AppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when (modelClass) {
        AuthViewModel::class.java -> AuthViewModel(c)
        ListViewModel::class.java -> ListViewModel(c)
        DetailViewModel::class.java -> DetailViewModel(c)
        else -> error("ViewModel desconocido")
    } as T
}

class AuthViewModel(private val c: AppContainer) : ViewModel() {
    val session = MutableStateFlow<Session?>(null); val restored = MutableStateFlow(false)
    val loading = MutableStateFlow(false); val error = MutableStateFlow<String?>(null)
    init { viewModelScope.launch { c.auth.restore()?.let { c.session = it; session.value = it }; restored.value = true } }

    fun login(user: String, pass: String) = viewModelScope.launch {
        loading.value = true; error.value = null
        c.auth.login(user, pass).onSuccess { c.session = it; session.value = it }.onFailure { error.value = it.message }
        loading.value = false
    }
    fun logout() = viewModelScope.launch { c.auth.logout(); c.vulns.clearLocal(); c.session = null; session.value = null }
}

data class ListUi(val loading: Boolean = true, val message: String? = null, val offline: Boolean = false, val total: Int = 0, val lastSync: Long = 0)

@OptIn(ExperimentalCoroutinesApi::class)
class ListViewModel(private val c: AppContainer) : ViewModel() {
    private val repo = c.vulns
    val filters = MutableStateFlow(Filters())
    val ui = MutableStateFlow(ListUi())
    val items: StateFlow<List<Vulnerability>> = filters.flatMapLatest { repo.list(it) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val assets: StateFlow<List<Asset>> = repo.assets().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    private var page = 0

    init { viewModelScope.launch { repo.refreshAssets() }; viewModelScope.launch { filters.collect { page = 0; refresh() } } }

    fun setFilters(f: Filters) { filters.value = f }
    fun refresh(force: Boolean = false) = viewModelScope.launch {
        ui.update { it.copy(loading = true, message = null) }
        when (val r = repo.refresh(filters.value, page, force)) {
            is Refresh.Updated -> ui.update { it.copy(loading = false, offline = false, total = r.total, lastSync = repo.lastSync) }
            Refresh.Skipped -> ui.update { it.copy(loading = false, offline = false, lastSync = repo.lastSync) }
            is Refresh.Failed -> ui.update { it.copy(loading = false, offline = r.offline, message = r.message) }
        }
    }
    fun loadMore() { page++; refresh() }
}

data class DetailUi(val saving: Boolean = false, val error: String? = null, val message: String? = null, val offline: Boolean = false)

@OptIn(ExperimentalCoroutinesApi::class)
class DetailViewModel(private val c: AppContainer) : ViewModel() {
    private val id = MutableStateFlow<Long?>(null)
    val ui = MutableStateFlow(DetailUi())
    val vuln: StateFlow<Vulnerability?> = id.filterNotNull().flatMapLatest { c.vulns.one(it) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val assets: StateFlow<List<Asset>> = c.vulns.assets().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun open(vulnId: Long) { if (id.value == vulnId) return; id.value = vulnId
        viewModelScope.launch { val r = c.vulns.refreshOne(vulnId); if (r is Refresh.Failed) ui.update { it.copy(offline = r.offline, message = r.message) } } }

    fun changeStatus(status: VulnStatus, evidence: String, owner: String?, done: () -> Unit) = viewModelScope.launch {
        ui.update { it.copy(saving = true, error = null) }
        c.vulns.changeStatus(id.value ?: return@launch, status, evidence, owner)
            .onSuccess { ui.update { it.copy(saving = false) }; done() }
            .onFailure { e -> ui.update { it.copy(saving = false, error = e.message) } }
    }
    fun clearError() = ui.update { it.copy(error = null) }
}
