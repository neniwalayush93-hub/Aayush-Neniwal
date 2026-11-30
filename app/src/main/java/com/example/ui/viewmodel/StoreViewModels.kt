package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AppCategories
import com.example.data.model.AppFormInput
import com.example.data.model.AppReview
import com.example.data.model.AppSizeFilter
import com.example.data.model.AppSort
import com.example.data.model.AppStatus
import com.example.data.model.AppVersion
import com.example.data.model.BookmarkApp
import com.example.data.model.CategoryItem
import com.example.data.model.DeveloperProfile
import com.example.data.model.DownloadEvent
import com.example.data.model.ModerationLog
import com.example.data.model.ReportItem
import com.example.data.model.StoreApp
import com.example.data.model.StoreCategorySpec
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.repository.StoreRepository
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private fun <T> Flow<T>.toUiState(
    scope: kotlinx.coroutines.CoroutineScope,
    tag: String,
    fallbackMsg: String
): StateFlow<UiState<T>> =
    this.map<T, UiState<T>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(tag, fallbackMsg, rootError)
            emit(UiState.Error(rootError.message ?: fallbackMsg))
        }
        .stateIn(
            scope = scope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

data class ExploreFilterState(
    val query: String = "",
    val categorySlug: String? = null,
    val sort: AppSort = AppSort.POPULAR,
    val sizeFilter: AppSizeFilter = AppSizeFilter.ALL,
    val pageLimit: Int = 12
)

class MainStoreViewModel(
    private val repository: StoreRepository,
    val currentUserId: String,
    private val firebaseUser: FirebaseUser
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _filterState = MutableStateFlow(ExploreFilterState())
    val filterState: StateFlow<ExploreFilterState> = _filterState.asStateFlow()

    val userProfile: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .toUiState(viewModelScope, "MainStoreVM", "Failed to load user profile")

    val approvedApps: StateFlow<UiState<List<StoreApp>>> =
        repository.observeApprovedApps()
            .toUiState(viewModelScope, "MainStoreVM", "Failed to load marketplace apps")

    val firestoreCategories: StateFlow<List<CategoryItem>> =
        repository.observeCategories()
            .catch { error ->
                if (error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activeCategories: StateFlow<List<StoreCategorySpec>> =
        firestoreCategories.map { custom ->
            if (custom.isEmpty()) {
                AppCategories.DEFAULT_CATEGORIES
            } else {
                val activeCustom = custom.filter { it.active }
                    .map { StoreCategorySpec(it.slug, it.nameEn, it.nameHi) }
                if (activeCustom.isEmpty()) AppCategories.DEFAULT_CATEGORIES else activeCustom
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppCategories.DEFAULT_CATEGORIES)

    val favorites: StateFlow<List<BookmarkApp>> =
        repository.observeFavorites(currentUserId)
            .catch { error -> if (error is CancellationException) throw error; emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val recentViews: StateFlow<List<BookmarkApp>> =
        repository.observeRecentViews(currentUserId)
            .catch { error -> if (error is CancellationException) throw error; emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val developerProfile: StateFlow<UiState<DeveloperProfile?>> =
        repository.observeDeveloperProfile(currentUserId)
            .toUiState(viewModelScope, "MainStoreVM", "Failed to load developer profile")

    val developerApps: StateFlow<UiState<List<StoreApp>>> =
        repository.observeDeveloperApps(currentUserId)
            .toUiState(viewModelScope, "MainStoreVM", "Failed to load developer apps")

    val userReports: StateFlow<List<ReportItem>> =
        repository.observeUserReports(currentUserId)
            .catch { error -> if (error is CancellationException) throw error; emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val userDownloads: StateFlow<List<DownloadEvent>> =
        repository.observeUserDownloads(currentUserId)
            .catch { error -> if (error is CancellationException) throw error; emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val filteredExploreApps: StateFlow<List<StoreApp>> =
        combine(approvedApps, _filterState) { appsState, filter ->
            val list = (appsState as? UiState.Success)?.data ?: emptyList()
            val q = filter.query.trim().lowercase()
            list.filter { app ->
                val matchesQuery = q.isBlank() ||
                    app.name.lowercase().contains(q) ||
                    app.shortDescription.lowercase().contains(q) ||
                    app.description.lowercase().contains(q) ||
                    app.developerName.lowercase().contains(q) ||
                    app.category.lowercase().contains(q)
                val matchesCat = filter.categorySlug == null ||
                    app.category.equals(filter.categorySlug, ignoreCase = true)
                val matchesSize = when (filter.sizeFilter) {
                    AppSizeFilter.ALL -> true
                    AppSizeFilter.SMALL -> app.apkSizeMb < 15.0
                    AppSizeFilter.MEDIUM -> app.apkSizeMb in 15.0..50.0
                    AppSizeFilter.LARGE -> app.apkSizeMb > 50.0
                }
                matchesQuery && matchesCat && matchesSize
            }.let { filtered ->
                when (filter.sort) {
                    AppSort.POPULAR -> filtered.sortedByDescending { it.downloadCount }
                    AppSort.LATEST -> filtered.sortedByDescending { it.updatedAt?.seconds ?: 0L }
                    AppSort.RATING -> filtered.sortedWith(
                        compareByDescending<StoreApp> { it.averageRating }.thenByDescending { it.reviewCount }
                    )
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(firebaseUser)
            _isAdmin.value = repository.checkIsAdmin(firebaseUser)
        }
    }

    fun showToast(message: String) {
        _toastMessage.value = message
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun setSearchQuery(query: String) {
        _filterState.value = _filterState.value.copy(query = query, pageLimit = 12)
    }

    fun setCategoryFilter(slug: String?) {
        _filterState.value = _filterState.value.copy(categorySlug = slug, pageLimit = 12)
    }

    fun setSort(sort: AppSort) {
        _filterState.value = _filterState.value.copy(sort = sort)
    }

    fun setSizeFilter(size: AppSizeFilter) {
        _filterState.value = _filterState.value.copy(sizeFilter = size, pageLimit = 12)
    }

    fun loadMoreExplore() {
        _filterState.value = _filterState.value.copy(pageLimit = _filterState.value.pageLimit + 12)
    }

    fun updateUserProfile(
        username: String,
        displayName: String,
        bio: String,
        languagePref: String,
        themePref: String,
        onComplete: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.updateUserProfile(currentUserId, username, displayName, bio, languagePref, themePref)
            onComplete(res)
        }
    }

    fun deleteAccount(onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            repository.deleteUserAccountData(currentUserId)
                .onSuccess { onSuccess() }
                .onFailure { onError(it.message ?: "Failed to delete account") }
        }
    }

    fun registerDeveloper(
        studioName: String,
        tagline: String,
        description: String,
        websiteUrl: String,
        contactEmail: String,
        onComplete: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.registerDeveloper(
                currentUserId, studioName, tagline, description, websiteUrl, contactEmail
            )
            onComplete(res)
        }
    }

    fun updateDeveloperProfile(
        studioName: String,
        tagline: String,
        description: String,
        websiteUrl: String,
        contactEmail: String,
        onComplete: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.updateDeveloperProfile(
                currentUserId, studioName, tagline, description, websiteUrl, contactEmail
            )
            onComplete(res)
        }
    }

    fun submitNewApp(devProfile: DeveloperProfile, form: AppFormInput, onComplete: (Result<String>) -> Unit) {
        viewModelScope.launch {
            onComplete(repository.submitNewApp(currentUserId, devProfile, form))
        }
    }

    fun updateAppListing(
        appId: String,
        devProfile: DeveloperProfile,
        form: AppFormInput,
        addNewVersion: Boolean,
        onComplete: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            onComplete(repository.updateAppListing(currentUserId, appId, devProfile, form, addNewVersion))
        }
    }

    fun archiveApp(appId: String, onComplete: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onComplete(repository.archiveApp(currentUserId, appId))
        }
    }

    fun deleteApp(appId: String, onComplete: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onComplete(repository.deleteApp(currentUserId, appId))
        }
    }

    fun toggleFavorite(app: StoreApp, currentlyFavorite: Boolean) {
        viewModelScope.launch {
            repository.toggleFavorite(currentUserId, app, currentlyFavorite)
                .onFailure { _toastMessage.value = it.message }
        }
    }

    fun submitContactOrReport(
        reporterName: String,
        targetType: String,
        targetId: String,
        targetTitle: String,
        reason: String,
        details: String,
        onComplete: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            onComplete(
                repository.submitReport(currentUserId, reporterName, targetType, targetId, targetTitle, reason, details)
            )
        }
    }
}

class AppDetailViewModel(
    private val repository: StoreRepository,
    val appId: String,
    val currentUserId: String
) : ViewModel() {

    val appState: StateFlow<UiState<StoreApp?>> =
        repository.observeApp(appId)
            .toUiState(viewModelScope, "AppDetailVM", "Failed to load app details")

    val reviews: StateFlow<List<AppReview>> =
        repository.observeAppReviews(appId)
            .catch { error -> if (error is CancellationException) throw error; emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val versions: StateFlow<List<AppVersion>> =
        repository.observeAppVersions(appId)
            .catch { error -> if (error is CancellationException) throw error; emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private var recordedRecent = false

    fun onAppLoadedForRecentView(app: StoreApp) {
        if (!recordedRecent && app.status == AppStatus.APPROVED.value) {
            recordedRecent = true
            viewModelScope.launch {
                repository.recordRecentView(currentUserId, app)
            }
        }
    }

    fun recordDownloadAndOpen(app: StoreApp, onReadyToOpen: (String) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            repository.recordDownloadClick(currentUserId, app)
                .onSuccess { onReadyToOpen(app.downloadUrl) }
                .onFailure { onError(it.message ?: "Failed to record download") }
        }
    }

    fun submitReview(
        user: UserProfile?,
        app: StoreApp,
        rating: Int,
        comment: String,
        onComplete: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            onComplete(repository.submitOrUpdateReview(currentUserId, user, app, rating, comment))
        }
    }

    fun deleteMyReview(onComplete: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onComplete(repository.deleteReview(currentUserId, appId))
        }
    }

    fun reportReview(reviewUserId: String, reporterName: String, reason: String, onComplete: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onComplete(repository.reportReview(appId, reviewUserId, reporterName, reason))
        }
    }
}

class DeveloperProfileViewModel(
    private val repository: StoreRepository,
    val developerId: String
) : ViewModel() {

    val developerState: StateFlow<UiState<DeveloperProfile?>> =
        repository.observeDeveloperProfile(developerId)
            .toUiState(viewModelScope, "DevProfileVM", "Failed to load developer profile")
}

class AdminViewModel(
    private val repository: StoreRepository,
    val adminUid: String,
    val adminEmail: String
) : ViewModel() {

    val allApps: StateFlow<UiState<List<StoreApp>>> =
        repository.observeAllAppsAdmin()
            .toUiState(viewModelScope, "AdminVM", "Failed to load admin apps")

    val allReports: StateFlow<List<ReportItem>> =
        repository.observeAllReportsAdmin()
            .catch { error -> if (error is CancellationException) throw error; emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allUsers: StateFlow<List<UserProfile>> =
        repository.observeAllUsersAdmin()
            .catch { error -> if (error is CancellationException) throw error; emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allDevelopers: StateFlow<List<DeveloperProfile>> =
        repository.observeAllDevelopersAdmin()
            .catch { error -> if (error is CancellationException) throw error; emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allDownloads: StateFlow<List<DownloadEvent>> =
        repository.observeAllDownloadsAdmin()
            .catch { error -> if (error is CancellationException) throw error; emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val moderationLogs: StateFlow<List<ModerationLog>> =
        repository.observeModerationLogsAdmin()
            .catch { error -> if (error is CancellationException) throw error; emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun moderateApp(app: StoreApp, newStatus: AppStatus, reason: String, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onDone(repository.moderateApp(adminUid, adminEmail, app, newStatus, reason))
        }
    }

    fun toggleHighlights(app: StoreApp, featured: Boolean, trending: Boolean, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onDone(repository.toggleAppFlags(adminUid, adminEmail, app, featured, trending))
        }
    }

    fun toggleUserSuspended(user: UserProfile, suspended: Boolean, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onDone(repository.toggleUserSuspended(adminUid, adminEmail, user, suspended))
        }
    }

    fun toggleDeveloperVerified(dev: DeveloperProfile, verified: Boolean, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onDone(repository.toggleDeveloperVerified(adminUid, adminEmail, dev, verified))
        }
    }

    fun updateReport(report: ReportItem, status: String, note: String, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onDone(repository.updateReportStatus(adminUid, adminEmail, report, status, note))
        }
    }

    fun saveCategory(slug: String, nameEn: String, nameHi: String, sortOrder: Int, active: Boolean, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onDone(repository.saveCategory(adminUid, adminEmail, slug, nameEn, nameHi, sortOrder, active))
        }
    }

    fun hideReportedReview(appId: String, reviewUserId: String, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onDone(repository.hideReportedReview(adminUid, adminEmail, appId, reviewUserId))
        }
    }
}
