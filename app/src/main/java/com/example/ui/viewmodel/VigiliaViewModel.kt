package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.OperationType
import com.example.data.firebase.VigiliaFirestoreRepository
import com.example.data.firebase.VigiliaStorageRepository
import com.example.data.firebase.addPostComment
import com.example.data.firebase.deleteAllUserData
import com.example.data.firebase.deleteGroup as deleteCloudGroup
import com.example.data.firebase.deleteGroupMessage as deleteCloudGroupMessage
import com.example.data.firebase.deletePostComment
import com.example.data.firebase.editGroupMessage as editCloudGroupMessage
import com.example.data.firebase.generateCloudId
import com.example.data.firebase.handleFirestoreError
import com.example.data.firebase.observeBlockedUsers as observeCloudBlockedUsers
import com.example.data.firebase.observeGroupMembers as observeCloudGroupMembers
import com.example.data.firebase.observeGroupMessages as observeCloudGroupMessages
import com.example.data.firebase.observeGroups as observeCloudGroups
import com.example.data.firebase.observePostComments as observeCloudPostComments
import com.example.data.firebase.observePostLikes as observeCloudPostLikes
import com.example.data.firebase.registerFcmToken
import com.example.data.firebase.removeGroupMember
import com.example.data.firebase.saveGroup
import com.example.data.firebase.sendGroupMessage as sendCloudGroupMessage
import com.example.data.firebase.setBlockedUser
import com.example.data.firebase.setPostLiked
import com.example.data.firebase.unregisterFcmToken
import com.example.data.firebase.unwrapFirestoreError
import com.example.data.firebase.upsertGroupMember
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesStore
import com.example.data.local.ScheduledMessageEntity
import com.example.data.media.ImageHelper
import com.example.domain.model.ScheduledMessageItem
import com.example.workers.MessageScheduler
import java.util.UUID
import com.example.data.remote.PasswordResetRepository
import com.example.data.remote.PasswordResetValidator
import com.example.data.remote.RemotePasswordResetRepository
import com.example.data.remote.ResetConfirmResult
import com.example.data.remote.ResetRequestResult
import com.example.data.repository.CommunityRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.tasks.await
import com.example.domain.lunar.LunarCalculator
import com.example.domain.lunar.LunarStatus
import com.example.domain.model.AppNotificationItem
import com.example.domain.model.BlockedUserItem
import com.example.domain.model.DirectConversationItem
import com.example.domain.model.DirectMessageItem
import com.example.domain.model.GroupItem
import com.example.domain.model.GroupMemberItem
import com.example.domain.model.GroupMessageItem
import com.example.domain.model.Hemisphere
import com.example.domain.model.MembershipStatus
import com.example.domain.model.ModerationReportItem
import com.example.domain.model.NotificationPreferences
import com.example.domain.model.PostCategory
import com.example.domain.model.PostCommentItem
import com.example.domain.model.PostItem
import com.example.domain.model.ReportReason
import com.example.domain.model.ReportStatus
import com.example.domain.model.RitualRequestItem
import com.example.domain.model.RitualRequestStatus
import com.example.domain.model.RitualServiceItem
import com.example.domain.model.RitualSortOption
import com.example.domain.model.RitualType
import com.example.domain.model.UserProfile
import com.example.domain.model.UserRole
import com.example.domain.tarot.DailyCardState
import com.example.domain.tarot.DailyTarotDeck
import com.example.notifications.VigiliaNotifier
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface PublicUserState {
    data object Loading : PublicUserState
    data class Loaded(val user: UserProfile) : PublicUserState
    data object NotFound : PublicUserState
}

enum class PasswordRecoveryStep {
    EMAIL,
    CODE
}

data class PasswordRecoveryUiState(
    val step: PasswordRecoveryStep = PasswordRecoveryStep.EMAIL,
    val email: String = "",
    val neutralNotice: String? = null,
    val cooldownSeconds: Int = 0,
    val expiresInSeconds: Int = RemotePasswordResetRepository.DEFAULT_EXPIRES_IN_SECONDS,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val isNotConfigured: Boolean = false
)

data class FeedFilterState(
    val searchQuery: String = "",
    val selectedCategory: PostCategory? = null,
    val selectedAuthorAlias: String? = null
)

data class RitualFilterState(
    val searchQuery: String = "",
    val selectedType: RitualType? = null,
    val sortOption: RitualSortOption = RitualSortOption.RECENT,
    val onlyVerified: Boolean = false
)

class VigiliaViewModel @JvmOverloads constructor(
    application: Application,
    private val firestoreRepo: VigiliaFirestoreRepository? = null,
    private val storageRepo: VigiliaStorageRepository? = null
) : AndroidViewModel(application) {
    private val db = AppDatabase.getInstance(application)
    private val prefs = PreferencesStore(application)
    private val repository = CommunityRepository(db.vigiliaDao(), prefs)
    private val passwordResetRepository: PasswordResetRepository = RemotePasswordResetRepository()
    private var lastFcmToken: String? = null

    private val _firebaseUid = MutableStateFlow<String?>(null)
    val isCloudSession: StateFlow<Boolean> = _firebaseUid
        .map { !it.isNullOrBlank() && firestoreRepo != null }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    @OptIn(ExperimentalCoroutinesApi::class)
    val isAdmin: StateFlow<Boolean> = _firebaseUid
        .flatMapLatest { uid ->
            if (uid.isNullOrBlank() || firestoreRepo == null) {
                flowOf(true) // En modo local sin nube, conserva el panel para pruebas locales
            } else {
                firestoreRepo.observeIsAdmin(uid)
                    .catch { error ->
                        val fe = unwrapFirestoreError(error)
                        if (fe == null && error is CancellationException) throw error
                        emit(false)
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val cloudProfiles: StateFlow<List<UserProfile>> = _firebaseUid
        .flatMapLatest { uid ->
            if (uid.isNullOrBlank() || firestoreRepo == null) flowOf(emptyList())
            else firestoreRepo.observePublicProfiles()
                .catch { error ->
                    val fe = unwrapFirestoreError(error)
                    if (fe == null && error is CancellationException) throw error
                    emit(emptyList())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    private val cloudPosts: StateFlow<List<PostItem>> = _firebaseUid
        .flatMapLatest { uid ->
            if (uid.isNullOrBlank() || firestoreRepo == null) flowOf(emptyList())
            else firestoreRepo.observePosts()
                .catch { error ->
                    val fe = unwrapFirestoreError(error)
                    if (fe == null && error is CancellationException) throw error
                    emit(emptyList())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    private val cloudServices: StateFlow<List<RitualServiceItem>> = combine(
        _firebaseUid,
        cloudProfiles
    ) { uid, profiles -> uid to profiles }
        .flatMapLatest { (uid, profiles) ->
            if (uid.isNullOrBlank() || firestoreRepo == null) flowOf(emptyList())
            else firestoreRepo.observeRitualServices(profiles.associateBy { it.id })
                .catch { error ->
                    val fe = unwrapFirestoreError(error)
                    if (fe == null && error is CancellationException) throw error
                    emit(emptyList())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    private val cloudRequests: StateFlow<List<RitualRequestItem>> = _firebaseUid
        .flatMapLatest { uid ->
            if (uid.isNullOrBlank() || firestoreRepo == null) flowOf(emptyList())
            else firestoreRepo.observeRitualRequestsForUser(uid)
                .catch { error ->
                    val fe = unwrapFirestoreError(error)
                    if (fe == null && error is CancellationException) throw error
                    emit(emptyList())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    private val cloudDirectMessages: StateFlow<List<DirectMessageItem>> = _firebaseUid
        .flatMapLatest { uid ->
            if (uid.isNullOrBlank() || firestoreRepo == null) flowOf(emptyList())
            else firestoreRepo.observeDirectMessagesForUser(uid)
                .catch { error ->
                    val fe = unwrapFirestoreError(error)
                    if (fe == null && error is CancellationException) throw error
                    emit(emptyList())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    private val cloudReports: StateFlow<List<ModerationReportItem>> = combine(
        _firebaseUid,
        isAdmin
    ) { uid, admin -> uid to admin }
        .flatMapLatest { (uid, admin) ->
            if (uid.isNullOrBlank() || !admin || firestoreRepo == null) flowOf(emptyList())
            else firestoreRepo.observeReportsAsAdmin()
                .catch { error ->
                    val fe = unwrapFirestoreError(error)
                    if (fe == null && error is CancellationException) throw error
                    emit(emptyList())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    private val cloudVerifications: StateFlow<List<UserProfile>> = combine(
        _firebaseUid,
        isAdmin
    ) { uid, admin -> uid to admin }
        .flatMapLatest { (uid, admin) ->
            if (uid.isNullOrBlank() || !admin || firestoreRepo == null) flowOf(emptyList())
            else firestoreRepo.observeVerificationsAsAdmin()
                .catch { error ->
                    val fe = unwrapFirestoreError(error)
                    if (fe == null && error is CancellationException) throw error
                    emit(emptyList())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    private val cloudGroups: StateFlow<List<GroupItem>> = _firebaseUid
        .flatMapLatest { uid ->
            if (uid.isNullOrBlank() || firestoreRepo == null) flowOf(emptyList())
            else firestoreRepo.observeCloudGroups(uid)
                .catch { error ->
                    val fe = unwrapFirestoreError(error)
                    if (fe == null && error is CancellationException) throw error
                    emit(emptyList())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    private val cloudBlockedUsers: StateFlow<List<BlockedUserItem>> = _firebaseUid
        .flatMapLatest { uid ->
            if (uid.isNullOrBlank() || firestoreRepo == null) flowOf(emptyList())
            else firestoreRepo.observeCloudBlockedUsers(uid)
                .catch { error ->
                    val fe = unwrapFirestoreError(error)
                    if (fe == null && error is CancellationException) throw error
                    emit(emptyList())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

    private val _filterState = MutableStateFlow(FeedFilterState())
    val filterState: StateFlow<FeedFilterState> = _filterState.asStateFlow()

    private val _ritualFilterState = MutableStateFlow(RitualFilterState())
    val ritualFilterState: StateFlow<RitualFilterState> = _ritualFilterState.asStateFlow()

    private val _authLoading = MutableStateFlow(false)
    val authLoading: StateFlow<Boolean> = _authLoading.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _passwordRecoveryState = MutableStateFlow(PasswordRecoveryUiState())
    val passwordRecoveryState: StateFlow<PasswordRecoveryUiState> = _passwordRecoveryState.asStateFlow()

    private var recoveryCooldownJob: Job? = null

    private val _tickerMillis = MutableStateFlow(System.currentTimeMillis())

    val themeMode: StateFlow<AppThemeMode> = repository.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppThemeMode.OBSIDIANA_OLED)

    val hemisphere: StateFlow<Hemisphere> = repository.hemisphere
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Hemisphere.NORTH)

    val onboardingDismissed: StateFlow<Boolean?> = repository.onboardingDismissed
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val currentUser: StateFlow<UserProfile?> = repository.currentUser
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val sessionUserId: StateFlow<String?> = repository.sessionUserId
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val draftText: StateFlow<String> = repository.draftText
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val draftCategory: StateFlow<PostCategory> = repository.draftCategory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PostCategory.GENERAL)

    val dailyCardState: StateFlow<DailyCardState> = combine(
        repository.dailyCardState,
        _tickerMillis
    ) { state, now ->
        state.copy(todayKey = DailyTarotDeck.todayKey(now))
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        DailyCardState(todayKey = DailyTarotDeck.todayKey(), lockedDateKey = null, lockedCardIndex = null)
    )

    val lunarStatus: StateFlow<LunarStatus> = combine(hemisphere, _tickerMillis) { hemi, now ->
        LunarCalculator.calculate(nowMillis = now, hemisphere = hemi)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        LunarCalculator.calculate()
    )

    val blockedUsers: StateFlow<List<BlockedUserItem>> = combine(
        repository.blockedUsers,
        cloudBlockedUsers
    ) { local, cloud ->
        (cloud + local)
            .distinctBy { it.userId }
            .sortedByDescending { it.blockedAt }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPosts: StateFlow<List<PostItem>> = combine(
        repository.feedPosts,
        cloudPosts,
        blockedUsers
    ) { local, cloud, blocked ->
        val blockedIds = blocked.map { it.userId }.toSet()
        (cloud + local)
            .distinctBy { it.id }
            .filter { it.authorId !in blockedIds }
            .sortedByDescending { it.createdAt }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredFeedPosts: StateFlow<List<PostItem>> = combine(allPosts, _filterState) { posts, filter ->
        val query = filter.searchQuery.trim()
        posts.filter { post ->
            val categoryMatch = filter.selectedCategory == null || post.category == filter.selectedCategory
            val authorMatch = filter.selectedAuthorAlias == null ||
                post.authorAlias.equals(filter.selectedAuthorAlias, ignoreCase = true) ||
                post.originalAuthorAlias.equals(filter.selectedAuthorAlias, ignoreCase = true)
            val queryMatch = query.isBlank() ||
                post.content.contains(query, ignoreCase = true) ||
                post.authorAlias.contains(query, ignoreCase = true) ||
                post.authorPractice.contains(query, ignoreCase = true) ||
                (post.originalAuthorAlias?.contains(query, ignoreCase = true) == true) ||
                (post.quoteComment?.contains(query, ignoreCase = true) == true) ||
                post.category.label.contains(query, ignoreCase = true)
            categoryMatch && authorMatch && queryMatch
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedPosts: StateFlow<List<PostItem>> = allPosts
        .map { posts -> posts.filter { it.isSaved } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val groups: StateFlow<List<GroupItem>> = combine(
        repository.groups,
        cloudGroups
    ) { local, cloud ->
        val localById = local.associateBy { it.id }
        val mergedCloud = cloud.map { remote ->
            val existingLocal = localById[remote.id]
            if (existingLocal != null) {
                remote.copy(
                    memberCount = maxOf(remote.memberCount, existingLocal.memberCount),
                    pendingCount = existingLocal.pendingCount,
                    membershipStatus = if (remote.isAdmin) MembershipStatus.ACTIVE else existingLocal.membershipStatus
                )
            } else {
                remote
            }
        }
        (mergedCloud + local)
            .distinctBy { it.id }
            .sortedByDescending { it.createdAt }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allRitualServices: StateFlow<List<RitualServiceItem>> = combine(
        repository.ritualServices,
        cloudServices,
        blockedUsers
    ) { local, cloud, blocked ->
        val blockedIds = blocked.map { it.userId }.toSet()
        (cloud + local)
            .distinctBy { it.id }
            .filter { it.practitionerId !in blockedIds }
            .sortedByDescending { it.updatedAt ?: it.createdAt }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredRitualServices: StateFlow<List<RitualServiceItem>> = combine(
        allRitualServices,
        _ritualFilterState
    ) { services, filter ->
        val query = filter.searchQuery.trim()
        val matched = services.filter { service ->
            val typeMatch = filter.selectedType == null || service.ritualType == filter.selectedType
            val verifiedMatch = !filter.onlyVerified || service.isVerifiedPractitioner
            val queryMatch = query.isBlank() ||
                service.title.contains(query, ignoreCase = true) ||
                service.description.contains(query, ignoreCase = true) ||
                service.practitionerAlias.contains(query, ignoreCase = true) ||
                service.practitionerPractice.contains(query, ignoreCase = true) ||
                service.ritualType.label.contains(query, ignoreCase = true) ||
                service.modality.contains(query, ignoreCase = true)
            typeMatch && verifiedMatch && queryMatch
        }
        when (filter.sortOption) {
            RitualSortOption.RECENT -> matched.sortedByDescending { it.updatedAt ?: it.createdAt }
            RitualSortOption.PRICE_ASC -> matched.sortedBy { it.priceClp }
            RitualSortOption.PRICE_DESC -> matched.sortedByDescending { it.priceClp }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val ritualRequests: StateFlow<List<RitualRequestItem>> = combine(
        repository.ritualRequests,
        cloudRequests,
        blockedUsers
    ) { local, cloud, blocked ->
        val blockedIds = blocked.map { it.userId }.toSet()
        (cloud + local)
            .distinctBy { it.id }
            .filter { it.clientId !in blockedIds && it.practitionerId !in blockedIds }
            .sortedByDescending { it.createdAt }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allUsers: StateFlow<List<UserProfile>> = combine(
        repository.allUsers,
        cloudProfiles,
        blockedUsers
    ) { local, cloud, blocked ->
        val blockedIds = blocked.map { it.userId }.toSet()
        (cloud + local)
            .distinctBy { it.id }
            .filter { it.id !in blockedIds }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val directConversations: StateFlow<List<DirectConversationItem>> = combine(
        repository.directConversations,
        blockedUsers
    ) { conversations, blocked ->
        val blockedIds = blocked.map { it.userId }.toSet()
        conversations.filter { it.otherUserId !in blockedIds }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unreadDirectCount: StateFlow<Int> = repository.unreadDirectCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val notifications: StateFlow<List<AppNotificationItem>> = repository.notifications
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unreadNotificationCount: StateFlow<Int> = repository.unreadNotificationCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val notificationPreferences: StateFlow<NotificationPreferences> = repository.notificationPreferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), NotificationPreferences())

    val moderationReports: StateFlow<List<ModerationReportItem>> = combine(
        isCloudSession,
        isAdmin,
        repository.moderationReports,
        cloudReports
    ) { cloud, admin, local, remote ->
        when {
            cloud && !admin -> emptyList()
            cloud && admin -> (remote + local).distinctBy { it.id }.sortedByDescending { it.createdAt }
            else -> local
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingReportsCount: StateFlow<Int> = moderationReports
        .map { list -> list.count { it.status == ReportStatus.PENDING } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val verificationRequests: StateFlow<List<UserProfile>> = combine(
        isCloudSession,
        isAdmin,
        repository.verificationRequests,
        cloudVerifications
    ) { cloud, admin, local, remote ->
        when {
            cloud && !admin -> emptyList()
            cloud && admin -> (remote + local).distinctBy { it.id }
            else -> local
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingVerificationCount: StateFlow<Int> = verificationRequests
        .map { list -> list.count { it.verificationStatus == com.example.domain.model.VerificationStatus.PENDING } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    init {
        VigiliaNotifier.ensureChannels(application)
        viewModelScope.launch {
            repository.initSeedIfNeeded()
        }
        viewModelScope.launch {
            combine(
                repository.sessionUserId,
                repository.notifications,
                repository.notificationPreferences,
                repository.lastNotifiedAt
            ) { uid, items, notifPrefs, lastNotified ->
                NotificationDispatchSnapshot(uid, items, notifPrefs, lastNotified)
            }.collect { snap ->
                val uid = snap.userId ?: return@collect
                val unreadNew = snap.items
                    .filter { !it.isRead && it.createdAt > snap.lastNotifiedAt }
                    .sortedBy { it.createdAt }
                if (unreadNew.isNotEmpty()) {
                    var maxSeen = snap.lastNotifiedAt
                    unreadNew.forEach { item ->
                        VigiliaNotifier.showForAppNotification(application, item, snap.prefs)
                        if (item.createdAt > maxSeen) maxSeen = item.createdAt
                    }
                    repository.setLastNotifiedAt(uid, maxSeen)
                }
            }
        }
        viewModelScope.launch {
            while (true) {
                delay(60_000L)
                _tickerMillis.value = System.currentTimeMillis()
            }
        }
    }

    private data class NotificationDispatchSnapshot(
        val userId: String?,
        val items: List<AppNotificationItem>,
        val prefs: NotificationPreferences,
        val lastNotifiedAt: Long
    )

    fun emitMessage(message: String) {
        _snackbarMessages.tryEmit(message)
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            repository.setThemeMode(mode)
            emitMessage("Tema aplicado: ${mode.displayName}")
        }
    }

    fun setHemisphere(hemisphere: Hemisphere) {
        viewModelScope.launch {
            repository.setHemisphere(hemisphere)
            _tickerMillis.value = System.currentTimeMillis()
        }
    }

    fun setOnboardingDismissed(dismissed: Boolean) {
        viewModelScope.launch {
            repository.setOnboardingDismissed(dismissed)
        }
    }

    fun updateSearchQuery(query: String) {
        _filterState.value = _filterState.value.copy(searchQuery = query)
    }

    fun toggleCategoryFilter(category: PostCategory?) {
        val current = _filterState.value.selectedCategory
        _filterState.value = _filterState.value.copy(
            selectedCategory = if (current == category) null else category
        )
    }

    fun filterByAuthorAlias(alias: String?) {
        _filterState.value = _filterState.value.copy(selectedAuthorAlias = alias)
    }

    fun clearFilters() {
        _filterState.value = FeedFilterState()
    }

    fun clearAuthError() {
        _authError.value = null
        _passwordRecoveryState.value = _passwordRecoveryState.value.copy(errorMessage = null)
    }

    fun resetPasswordRecoveryFlow() {
        recoveryCooldownJob?.cancel()
        recoveryCooldownJob = null
        _passwordRecoveryState.value = PasswordRecoveryUiState()
        _authError.value = null
    }

    private fun startRecoveryCooldown(seconds: Int) {
        recoveryCooldownJob?.cancel()
        if (seconds <= 0) {
            _passwordRecoveryState.value = _passwordRecoveryState.value.copy(cooldownSeconds = 0)
            return
        }
        _passwordRecoveryState.value = _passwordRecoveryState.value.copy(cooldownSeconds = seconds)
        recoveryCooldownJob = viewModelScope.launch {
            var remaining = seconds
            while (remaining > 0) {
                delay(1000L)
                remaining -= 1
                _passwordRecoveryState.value = _passwordRecoveryState.value.copy(cooldownSeconds = remaining)
            }
        }
    }

    fun signInWithFirebaseUser(firebaseUser: FirebaseUser) {
        viewModelScope.launch {
            _authLoading.value = true
            _authError.value = null
            val profile = repository.ensureFirebaseUserSession(
                uid = firebaseUser.uid,
                email = firebaseUser.email,
                displayName = firebaseUser.displayName,
                photoUrl = firebaseUser.photoUrl?.toString()
            )
            _firebaseUid.value = firebaseUser.uid
            firestoreRepo?.ensureUserDocuments(firebaseUser, profile.alias)?.onFailure { err ->
                handleFirestoreError(err, OperationType.WRITE, "users/${firebaseUser.uid}")
            }
            _authLoading.value = false
        }
    }

    fun signInDemo() {
        viewModelScope.launch {
            _authLoading.value = true
            _authError.value = null
            _firebaseUid.value = null
            repository.signInDemo().onFailure {
                _authError.value = it.message ?: "No se pudo iniciar la sesión de prueba."
            }
            _authLoading.value = false
        }
    }

    fun login(email: String, password: String) {
        viewModelScope.launch {
            _authLoading.value = true
            _authError.value = null
            repository.login(email, password).onFailure {
                _authError.value = it.message ?: "Error al iniciar sesión."
            }
            _authLoading.value = false
        }
    }

    fun register(
        email: String,
        password: String,
        alias: String,
        bio: String,
        practice: String,
        role: UserRole,
        avatarUri: String?
    ) {
        viewModelScope.launch {
            _authLoading.value = true
            _authError.value = null
            repository.register(email, password, alias, bio, practice, role, avatarUri).onFailure {
                _authError.value = it.message ?: "No se pudo crear la cuenta."
            }
            _authLoading.value = false
        }
    }

    fun requestPasswordRecovery(email: String, isResend: Boolean = false) {
        val current = _passwordRecoveryState.value
        if (current.isSubmitting) return
        if (isResend && current.cooldownSeconds > 0) return

        val normalizedEmail = PasswordResetValidator.normalizeEmail(email)
        if (!PasswordResetValidator.isValidEmail(normalizedEmail)) {
            _passwordRecoveryState.value = current.copy(
                errorMessage = "Ingresa un correo electrónico válido.",
                isNotConfigured = false
            )
            return
        }

        viewModelScope.launch {
            _passwordRecoveryState.value = current.copy(
                email = normalizedEmail,
                isSubmitting = true,
                errorMessage = null,
                isNotConfigured = false
            )
            when (val result = passwordResetRepository.requestReset(normalizedEmail)) {
                is ResetRequestResult.Success -> {
                    _passwordRecoveryState.value = _passwordRecoveryState.value.copy(
                        step = PasswordRecoveryStep.CODE,
                        email = normalizedEmail,
                        neutralNotice = result.message,
                        expiresInSeconds = result.expiresInSeconds,
                        isSubmitting = false,
                        errorMessage = null,
                        isNotConfigured = false
                    )
                    startRecoveryCooldown(result.cooldownSeconds)
                    if (isResend) {
                        emitMessage("Si el correo está registrado, enviamos un nuevo código.")
                    }
                }
                is ResetRequestResult.RateLimited -> {
                    _passwordRecoveryState.value = _passwordRecoveryState.value.copy(
                        isSubmitting = false,
                        errorMessage = result.message,
                        isNotConfigured = false
                    )
                    startRecoveryCooldown(result.retryAfterSeconds)
                }
                is ResetRequestResult.NotConfigured -> {
                    _passwordRecoveryState.value = _passwordRecoveryState.value.copy(
                        isSubmitting = false,
                        errorMessage = result.message,
                        isNotConfigured = true
                    )
                }
                is ResetRequestResult.Error -> {
                    _passwordRecoveryState.value = _passwordRecoveryState.value.copy(
                        isSubmitting = false,
                        errorMessage = result.message,
                        isNotConfigured = false
                    )
                }
            }
        }
    }

    fun completePasswordRecovery(
        email: String,
        enteredCode: String,
        newPassword: String,
        confirmPassword: String,
        onSuccess: () -> Unit
    ) {
        val current = _passwordRecoveryState.value
        if (current.isSubmitting) return

        val normalizedEmail = PasswordResetValidator.normalizeEmail(email.ifBlank { current.email })
        val cleanCode = enteredCode.trim()

        if (!PasswordResetValidator.isValidOtpCode(cleanCode)) {
            _passwordRecoveryState.value = current.copy(
                errorMessage = "Ingresa el código exacto de 6 dígitos que llegó a tu correo."
            )
            return
        }
        if (newPassword.length < 6) {
            _passwordRecoveryState.value = current.copy(
                errorMessage = "La nueva contraseña debe tener al menos 6 caracteres."
            )
            return
        }
        if (newPassword != confirmPassword) {
            _passwordRecoveryState.value = current.copy(
                errorMessage = "Las contraseñas no coinciden."
            )
            return
        }

        viewModelScope.launch {
            _passwordRecoveryState.value = current.copy(
                isSubmitting = true,
                errorMessage = null,
                isNotConfigured = false
            )
            when (val result = passwordResetRepository.confirmReset(normalizedEmail, cleanCode, newPassword)) {
                is ResetConfirmResult.Success -> {
                    // Sincroniza el hash local si la cuenta también existe en este dispositivo.
                    repository.syncLocalPasswordIfPresent(normalizedEmail, newPassword)
                    resetPasswordRecoveryFlow()
                    emitMessage(result.message)
                    onSuccess()
                }
                is ResetConfirmResult.InvalidOrExpiredCode -> {
                    _passwordRecoveryState.value = _passwordRecoveryState.value.copy(
                        isSubmitting = false,
                        errorMessage = result.message
                    )
                }
                is ResetConfirmResult.TooManyAttempts -> {
                    _passwordRecoveryState.value = _passwordRecoveryState.value.copy(
                        isSubmitting = false,
                        errorMessage = result.message
                    )
                }
                is ResetConfirmResult.NotConfigured -> {
                    _passwordRecoveryState.value = _passwordRecoveryState.value.copy(
                        isSubmitting = false,
                        errorMessage = result.message,
                        isNotConfigured = true
                    )
                }
                is ResetConfirmResult.Error -> {
                    _passwordRecoveryState.value = _passwordRecoveryState.value.copy(
                        isSubmitting = false,
                        errorMessage = result.message
                    )
                }
            }
        }
    }

    fun registerCurrentFcmToken(token: String) {
        if (token.isBlank()) return
        lastFcmToken = token
        viewModelScope.launch {
            if (isCloudSession.value) {
                firestoreRepo?.registerFcmToken(token)
            }
        }
    }

    fun unregisterCurrentFcmToken(token: String? = null) {
        val target = token ?: lastFcmToken ?: return
        viewModelScope.launch {
            if (firestoreRepo != null && !target.isBlank()) {
                firestoreRepo.unregisterFcmToken(target)
            }
        }
    }

    fun isGoogleSignedIn(): Boolean {
        val firebaseUser = Firebase.auth.currentUser ?: return false
        return firebaseUser.providerData.any { it.providerId == GoogleAuthProvider.PROVIDER_ID }
    }

    fun verifyPasswordAndDeleteAccount(
        password: String,
        onError: (String) -> Unit,
        onDone: () -> Unit
    ) {
        val uid = currentUser.value?.id ?: run {
            onError("No hay sesión activa.")
            return
        }
        viewModelScope.launch {
            val check = repository.verifyUserPassword(uid, password)
            if (check.isFailure) {
                onError(check.exceptionOrNull()?.message ?: "La contraseña no es correcta.")
                return@launch
            }
            deleteAccount(onDone = onDone, onError = onError)
        }
    }

    fun deleteAccount(
        onDone: () -> Unit,
        onError: ((String) -> Unit)? = null
    ) {
        val uid = currentUser.value?.id ?: run {
            onError?.invoke("No hay sesión activa.")
            return
        }
        viewModelScope.launch {
            val firebaseUser = Firebase.auth.currentUser
            if (firebaseUser != null) {
                lastFcmToken?.let { token ->
                    runCatching { firestoreRepo?.unregisterFcmToken(token) }
                }
                runCatching { storageRepo?.deleteUserMediaPrefix(firebaseUser.uid) }
                runCatching { firestoreRepo?.deleteAllUserData(firebaseUser.uid) }
                try {
                    firebaseUser.delete().await()
                } catch (e: FirebaseAuthRecentLoginRequiredException) {
                    val msg = "Por seguridad, vuelve a verificar tu cuenta de Google para continuar."
                    onError?.invoke(msg) ?: emitMessage(msg)
                    return@launch
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    val msg = "No se pudo eliminar tu cuenta de Firebase: ${e.message ?: "error desconocido"}"
                    onError?.invoke(msg) ?: emitMessage(msg)
                    return@launch
                }
            }
            repository.deleteLocalAccountData(uid)
            _firebaseUid.value = null
            lastFcmToken = null
            clearFilters()
            clearRitualFilters()
            resetPasswordRecoveryFlow()
            emitMessage("Cuenta y datos eliminados permanentemente")
            onDone()
        }
    }

    fun logout() {
        viewModelScope.launch {
            lastFcmToken?.let { token ->
                runCatching { firestoreRepo?.unregisterFcmToken(token) }
            }
            _firebaseUid.value = null
            repository.logout()
            clearFilters()
            clearRitualFilters()
            resetPasswordRecoveryFlow()
        }
    }

    fun updateProfile(
        alias: String,
        bio: String,
        practice: String,
        role: UserRole,
        avatarUri: String?,
        coverUri: String?,
        links: List<String>,
        onDone: () -> Unit
    ) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch {
            val uploadedAvatar = if (isCloudSession.value && storageRepo != null) {
                storageRepo.uploadImageIfLocal(avatarUri, "profile")
            } else {
                avatarUri
            }
            val uploadedCover = if (isCloudSession.value && storageRepo != null) {
                storageRepo.uploadImageIfLocal(coverUri, "profile")
            } else {
                coverUri
            }
            repository.updateProfile(uid, alias, bio, practice, role, uploadedAvatar, uploadedCover, links)
                .onSuccess {
                    if (isCloudSession.value) {
                        firestoreRepo?.updateProfile(alias, bio, practice, role, uploadedAvatar, uploadedCover)
                    }
                    emitMessage("Perfil actualizado")
                    onDone()
                }
                .onFailure { emitMessage(it.message ?: "No se pudo actualizar el perfil.") }
        }
    }

    fun updateProviderAvailability(
        availability: com.example.domain.model.ProviderAvailability,
        onSaved: () -> Unit = {}
    ) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch {
            repository.updateProviderAvailability(uid, availability)
                .onSuccess { sanitized ->
                    if (isCloudSession.value) {
                        firestoreRepo?.updateProviderAvailability(sanitized)
                            ?.onFailure {
                                emitMessage("Guardado en el dispositivo; no se pudo sincronizar horario en la nube.")
                            }
                    }
                    emitMessage("Disponibilidad actualizada")
                    onSaved()
                }
                .onFailure { emitMessage(it.message ?: "No se pudo guardar la disponibilidad.") }
        }
    }

    fun saveDraft(text: String, category: PostCategory) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch {
            repository.saveDraft(uid, text, category)
        }
    }

    fun clearDraft() {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch {
            repository.clearDraft(uid)
        }
    }

    fun publishPost(
        editPostId: String?,
        category: PostCategory,
        content: String,
        imageUris: List<String>,
        onSuccess: () -> Unit
    ) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            val uploadedImages = if (isCloudSession.value && storageRepo != null && imageUris.isNotEmpty()) {
                storageRepo.uploadImagesIfLocal(imageUris, "posts")
            } else {
                imageUris
            }
            repository.createOrUpdatePost(user.id, editPostId, category, content, uploadedImages)
                .onSuccess {
                    if (isCloudSession.value && (content.isNotBlank() || uploadedImages.isNotEmpty())) {
                        firestoreRepo?.savePost(
                            postId = editPostId ?: generateCloudId("post"),
                            authorAlias = user.alias,
                            authorPractice = user.practice,
                            authorAvatarUri = user.avatarUri,
                            category = category,
                            content = content,
                            imageUris = uploadedImages,
                            isEdit = editPostId != null
                        )
                    }
                    emitMessage(if (editPostId == null) "Apunte publicado" else "Apunte actualizado")
                    onSuccess()
                }
                .onFailure {
                    emitMessage(it.message ?: "No se pudo guardar la publicación.")
                }
        }
    }

    fun deletePost(postId: String) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch {
            repository.deletePost(uid, postId)
                .onSuccess {
                    if (isCloudSession.value) firestoreRepo?.deletePost(postId)
                    emitMessage("Apunte eliminado")
                }
                .onFailure { emitMessage(it.message ?: "No se pudo eliminar.") }
        }
    }

    fun toggleSavePost(postId: String) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch {
            val saved = repository.toggleSavePost(uid, postId)
            emitMessage(if (saved) "Apunte guardado en tu archivo" else "Quitado de guardados")
        }
    }

    fun toggleLikePost(postId: String) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch {
            val liked = repository.toggleLikePost(uid, postId)
            if (isCloudSession.value) {
                firestoreRepo?.setPostLiked(postId, liked)
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observePostLikes(postId: String): Flow<Set<String>> = _firebaseUid
        .flatMapLatest { uid ->
            if (uid.isNullOrBlank() || firestoreRepo == null) flowOf(emptySet())
            else firestoreRepo.observeCloudPostLikes(postId)
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeCommentsForPost(postId: String): Flow<List<PostCommentItem>> =
        combine(
            _firebaseUid,
            repository.observeCommentsForPost(postId),
            blockedUsers
        ) { uid, local, blocked -> Triple(uid, local, blocked) }
            .flatMapLatest { (uid, local, blocked) ->
                val blockedIds = blocked.map { it.userId }.toSet()
                if (uid.isNullOrBlank() || firestoreRepo == null) {
                    flowOf(local.filter { it.authorId !in blockedIds })
                } else {
                    firestoreRepo.observeCloudPostComments(postId).map { cloud ->
                        (cloud + local)
                            .distinctBy { it.id }
                            .filter { it.authorId !in blockedIds }
                            .sortedBy { it.createdAt }
                    }
                }
            }

    fun addComment(postId: String, content: String, onAdded: () -> Unit) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            repository.addComment(user.id, postId, content)
                .onSuccess {
                    if (isCloudSession.value) {
                        firestoreRepo?.addPostComment(
                            commentId = generateCloudId("cmt"),
                            postId = postId,
                            authorAlias = user.alias,
                            authorAvatarUri = user.avatarUri,
                            content = content
                        )
                    }
                    onAdded()
                }
                .onFailure { emitMessage(it.message ?: "No se pudo publicar el comentario.") }
        }
    }

    fun deleteComment(commentId: String, postId: String? = null) {
        viewModelScope.launch {
            repository.deleteComment(commentId)
            if (isCloudSession.value && !postId.isNullOrBlank()) {
                firestoreRepo?.deletePostComment(postId, commentId)
            }
        }
    }

    fun repost(sourcePost: PostItem, quoteComment: String, targetGroupId: String?) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch {
            repository.repost(uid, sourcePost, quoteComment, targetGroupId)
                .onSuccess {
                    val dest = if (targetGroupId == null) "en tu perfil" else "en el grupo"
                    emitMessage("Reposteado $dest con crédito a @${sourcePost.originalAuthorAlias ?: sourcePost.authorAlias}")
                }
                .onFailure {
                    emitMessage(it.message ?: "No se pudo repostear.")
                }
        }
    }

    fun createGroup(
        name: String,
        description: String,
        focus: String,
        isApprovalRequired: Boolean,
        onCreated: (String) -> Unit
    ) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            repository.createGroup(user.id, name, description, focus, isApprovalRequired)
                .onSuccess { groupId ->
                    if (isCloudSession.value) {
                        firestoreRepo?.saveGroup(
                            groupId = groupId,
                            name = name,
                            description = description,
                            focus = focus,
                            isApprovalRequired = isApprovalRequired,
                            adminAlias = user.alias,
                            adminPractice = user.practice,
                            adminAvatarUri = user.avatarUri,
                            isEdit = false
                        )
                    }
                    emitMessage("Grupo creado")
                    onCreated(groupId)
                }
                .onFailure { emitMessage(it.message ?: "No se pudo crear el grupo.") }
        }
    }

    fun editGroup(
        groupId: String,
        name: String,
        description: String,
        focus: String,
        isApprovalRequired: Boolean,
        onUpdated: () -> Unit = {}
    ) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            repository.editGroup(user.id, groupId, name, description, focus, isApprovalRequired)
                .onSuccess {
                    if (isCloudSession.value) {
                        firestoreRepo?.saveGroup(
                            groupId = groupId,
                            name = name,
                            description = description,
                            focus = focus,
                            isApprovalRequired = isApprovalRequired,
                            adminAlias = user.alias,
                            adminPractice = user.practice,
                            adminAvatarUri = user.avatarUri,
                            isEdit = true
                        )
                    }
                    emitMessage("Grupo actualizado")
                    onUpdated()
                }
                .onFailure { emitMessage(it.message ?: "No se pudo actualizar el grupo.") }
        }
    }

    fun deleteGroup(groupId: String, onDeleted: () -> Unit = {}) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch {
            repository.deleteGroup(uid, groupId)
                .onSuccess {
                    if (isCloudSession.value) firestoreRepo?.deleteCloudGroup(groupId)
                    emitMessage("Grupo eliminado")
                    onDeleted()
                }
                .onFailure { emitMessage(it.message ?: "No se pudo eliminar el grupo.") }
        }
    }

    fun joinOrRequestGroup(group: GroupItem) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            val status = repository.joinOrRequestGroup(user.id, group)
            if (isCloudSession.value) {
                firestoreRepo?.upsertGroupMember(
                    groupId = group.id,
                    memberUid = user.id,
                    alias = user.alias,
                    practice = user.practice,
                    avatarUri = user.avatarUri,
                    role = "member",
                    status = status
                )
            }
            emitMessage(
                if (status == MembershipStatus.ACTIVE) "Te uniste a ${group.name}"
                else "Solicitud enviada a ${group.name}"
            )
        }
    }

    fun cancelJoinRequest(group: GroupItem) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch {
            repository.cancelJoinRequest(uid, group.id)
            if (isCloudSession.value) firestoreRepo?.removeGroupMember(group.id, uid)
            emitMessage("Solicitud cancelada")
        }
    }

    fun leaveGroup(groupId: String, onLeft: () -> Unit = {}) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch {
            repository.leaveGroup(uid, groupId)
            if (isCloudSession.value) firestoreRepo?.removeGroupMember(groupId, uid)
            emitMessage("Saliste del grupo")
            onLeft()
        }
    }

    fun approveMember(groupId: String, memberUserId: String) {
        viewModelScope.launch {
            repository.approveMember(groupId, memberUserId)
            if (isCloudSession.value) {
                val memberProfile = allUsers.value.firstOrNull { it.id == memberUserId }
                firestoreRepo?.upsertGroupMember(
                    groupId = groupId,
                    memberUid = memberUserId,
                    alias = memberProfile?.alias ?: "vigilia",
                    practice = memberProfile?.practice.orEmpty(),
                    avatarUri = memberProfile?.avatarUri,
                    role = "member",
                    status = MembershipStatus.ACTIVE
                )
            }
            emitMessage("Integrante aprobado")
        }
    }

    fun rejectOrRemoveMember(groupId: String, memberUserId: String) {
        viewModelScope.launch {
            repository.rejectOrRemoveMember(groupId, memberUserId)
            if (isCloudSession.value) firestoreRepo?.removeGroupMember(groupId, memberUserId)
            emitMessage("Miembro actualizado")
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeGroupMembers(groupId: String): Flow<List<GroupMemberItem>> =
        combine(
            _firebaseUid,
            repository.observeGroupMembers(groupId),
            blockedUsers
        ) { uid, local, blocked -> Triple(uid, local, blocked) }
            .flatMapLatest { (uid, local, blocked) ->
                val blockedIds = blocked.map { it.userId }.toSet()
                if (uid.isNullOrBlank() || firestoreRepo == null) {
                    flowOf(local.filter { it.userId !in blockedIds })
                } else {
                    firestoreRepo.observeCloudGroupMembers(groupId).map { cloud ->
                        (cloud + local)
                            .distinctBy { it.userId }
                            .filter { it.userId !in blockedIds }
                            .sortedBy { it.joinedAt }
                    }
                }
            }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeGroupMessages(groupId: String): Flow<List<GroupMessageItem>> =
        combine(
            _firebaseUid,
            repository.observeGroupMessages(groupId),
            blockedUsers
        ) { uid, local, blocked -> Triple(uid, local, blocked) }
            .flatMapLatest { (uid, local, blocked) ->
                val blockedIds = blocked.map { it.userId }.toSet()
                if (uid.isNullOrBlank() || firestoreRepo == null) {
                    flowOf(local.filter { it.senderId !in blockedIds })
                } else {
                    firestoreRepo.observeCloudGroupMessages(groupId).map { cloud ->
                        (cloud + local)
                            .distinctBy { it.id }
                            .filter { it.senderId !in blockedIds }
                            .sortedBy { it.createdAt }
                    }
                }
            }

    fun sendGroupMessage(
        groupId: String,
        content: String,
        imageUri: String?,
        replyTo: GroupMessageItem? = null,
        audioUri: String? = null,
        audioDurationMs: Long = 0L,
        onSent: () -> Unit
    ) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            val uploadedImage = if (isCloudSession.value && storageRepo != null && !imageUri.isNullOrBlank()) {
                storageRepo.uploadImageIfLocal(imageUri, "groups")
            } else {
                imageUri
            }
            val uploadedAudio = if (isCloudSession.value && storageRepo != null && !audioUri.isNullOrBlank()) {
                storageRepo.uploadAudioIfLocal(audioUri)
            } else {
                audioUri
            }
            val sharedId = if (isCloudSession.value) generateCloudId("gmsg") else "msg_${UUID.randomUUID()}"
            repository.sendGroupMessage(
                groupId = groupId,
                senderId = user.id,
                content = content,
                imageUri = uploadedImage,
                replyTo = replyTo,
                audioUri = uploadedAudio,
                audioDurationMs = audioDurationMs,
                customMessageId = sharedId
            )
                .onSuccess { msgId ->
                    if (isCloudSession.value) {
                        firestoreRepo?.sendCloudGroupMessage(
                            groupId = groupId,
                            messageId = msgId,
                            senderAlias = user.alias,
                            senderAvatarUri = user.avatarUri,
                            content = content,
                            imageUri = uploadedImage,
                            replyTo = replyTo,
                            audioUri = uploadedAudio,
                            audioDurationMs = audioDurationMs
                        )
                    }
                    onSent()
                }
                .onFailure { emitMessage(it.message ?: "No se pudo enviar el mensaje.") }
        }
    }

    fun toggleGroupMessageReaction(messageId: String, emoji: String) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch {
            repository.toggleGroupMessageReaction(uid, messageId, emoji)
        }
    }

    fun togglePinMessage(messageId: String, currentlyPinned: Boolean) {
        viewModelScope.launch {
            repository.togglePinMessage(messageId, currentlyPinned)
            emitMessage(if (!currentlyPinned) "Fijado en apuntes del grupo" else "Desfijado de apuntes")
        }
    }

    fun editGroupMessage(
        messageId: String,
        newContent: String,
        groupId: String? = null,
        onDone: () -> Unit
    ) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch {
            repository.editGroupMessage(uid, messageId, newContent)
                .onSuccess {
                    if (isCloudSession.value && !groupId.isNullOrBlank()) {
                        firestoreRepo?.editCloudGroupMessage(groupId, messageId, newContent)
                    }
                    onDone()
                    emitMessage("Mensaje actualizado")
                }
                .onFailure { emitMessage(it.message ?: "No se pudo editar el mensaje.") }
        }
    }

    fun deleteGroupMessage(messageId: String, groupId: String? = null) {
        viewModelScope.launch {
            repository.deleteGroupMessage(messageId)
            if (isCloudSession.value && !groupId.isNullOrBlank()) {
                firestoreRepo?.deleteCloudGroupMessage(groupId, messageId)
            }
            emitMessage("Mensaje eliminado")
        }
    }

    fun blockUser(targetUserId: String, alias: String) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch {
            repository.blockUser(uid, targetUserId)
            if (isCloudSession.value) {
                firestoreRepo?.setBlockedUser(targetUserId, alias, blocked = true)
            }
            emitMessage("Bloqueaste a @$alias")
        }
    }

    fun unblockUser(targetUserId: String, alias: String) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch {
            repository.unblockUser(uid, targetUserId)
            if (isCloudSession.value) {
                firestoreRepo?.setBlockedUser(targetUserId, alias, blocked = false)
            }
            emitMessage("Desbloqueaste a @$alias")
        }
    }

    fun submitReport(targetType: String, targetId: String, reason: ReportReason, details: String) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            repository.submitReport(user.id, targetType, targetId, reason, details)
            if (isCloudSession.value) {
                firestoreRepo?.submitReport(
                    reportId = "rep_${java.util.UUID.randomUUID().toString().replace("-", "").take(16)}",
                    reporterAlias = user.alias,
                    targetType = targetType,
                    targetId = targetId,
                    reason = reason,
                    details = details
                )
            }
            emitMessage("Reporte registrado. Gracias por cuidar el espacio.")
        }
    }

    suspend fun compressUri(uri: Uri): Result<String> {
        return ImageHelper.compressAndSave(getApplication(), uri)
    }

    fun saveImageToDevice(source: String) {
        viewModelScope.launch {
            ImageHelper.saveToDeviceGallery(getApplication(), source)
                .onSuccess { emitMessage(it) }
                .onFailure { emitMessage(it.message ?: "No se pudo guardar la imagen.") }
        }
    }

    fun shareImage(source: String, caption: String) {
        viewModelScope.launch {
            ImageHelper.shareImage(getApplication(), source, caption)
                .onFailure { emitMessage(it.message ?: "No se pudo compartir la imagen.") }
        }
    }

    fun updateRitualSearchQuery(query: String) {
        _ritualFilterState.value = _ritualFilterState.value.copy(searchQuery = query)
    }

    fun toggleRitualTypeFilter(type: RitualType?) {
        val current = _ritualFilterState.value.selectedType
        _ritualFilterState.value = _ritualFilterState.value.copy(
            selectedType = if (current == type) null else type
        )
    }

    fun toggleVerifiedOnlyFilter() {
        _ritualFilterState.value = _ritualFilterState.value.copy(
            onlyVerified = !_ritualFilterState.value.onlyVerified
        )
    }

    fun setRitualSortOption(sortOption: RitualSortOption) {
        _ritualFilterState.value = _ritualFilterState.value.copy(sortOption = sortOption)
    }

    fun clearRitualFilters() {
        _ritualFilterState.value = RitualFilterState()
    }

    fun saveRitualService(
        editServiceId: String?,
        title: String,
        ritualType: RitualType,
        description: String,
        priceClp: Int,
        durationMinutes: Int = 0,
        modality: String = "Online",
        onSaved: () -> Unit
    ) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            repository.createOrUpdateRitualService(
                userId = user.id,
                editServiceId = editServiceId,
                title = title,
                ritualType = ritualType,
                description = description,
                priceClp = priceClp,
                durationMinutes = durationMinutes,
                modality = modality
            )
                .onSuccess {
                    if (isCloudSession.value) {
                        firestoreRepo?.saveRitualService(
                            serviceId = editServiceId ?: "svc_${java.util.UUID.randomUUID().toString().replace("-", "").take(16)}",
                            practitionerAlias = user.alias,
                            practitionerPractice = user.practice,
                            practitionerAvatarUri = user.avatarUri,
                            title = title,
                            ritualType = ritualType,
                            description = description,
                            priceClp = priceClp,
                            durationMinutes = durationMinutes,
                            modality = modality,
                            isEdit = editServiceId != null
                        )
                    }
                    emitMessage(if (editServiceId == null) "Servicio publicado" else "Servicio actualizado")
                    onSaved()
                }
                .onFailure { emitMessage(it.message ?: "No se pudo guardar el servicio.") }
        }
    }

    fun deleteRitualService(serviceId: String) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch {
            repository.deleteRitualService(uid, serviceId)
                .onSuccess {
                    if (isCloudSession.value) firestoreRepo?.deleteRitualService(serviceId)
                    emitMessage("Servicio eliminado")
                }
                .onFailure { emitMessage(it.message ?: "No se pudo eliminar el servicio.") }
        }
    }

    fun requestRitualService(service: RitualServiceItem, note: String, onSent: () -> Unit) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            repository.requestRitualService(user.id, service, note)
                .onSuccess {
                    if (isCloudSession.value) {
                        firestoreRepo?.createRitualRequest(
                            requestId = "req_${java.util.UUID.randomUUID().toString().replace("-", "").take(16)}",
                            service = service,
                            clientAlias = user.alias,
                            note = note
                        )
                    }
                    emitMessage("Contratación enviada a @${service.practitionerAlias}")
                    onSent()
                }
                .onFailure { emitMessage(it.message ?: "No se pudo enviar la contratación.") }
        }
    }

    fun submitVerificationRequest(specialty: String, credentialsNote: String, onSubmitted: () -> Unit) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            repository.submitVerificationRequest(user.id, specialty, credentialsNote)
                .onSuccess {
                    if (isCloudSession.value) {
                        firestoreRepo?.submitVerificationRequest(
                            alias = user.alias,
                            specialty = specialty,
                            credentialsNote = credentialsNote
                        )
                    }
                    emitMessage("Solicitud de verificación enviada para revisión")
                    onSubmitted()
                }
                .onFailure { emitMessage(it.message ?: "No se pudo enviar la solicitud.") }
        }
    }

    fun reviewVerification(targetUserId: String, approve: Boolean, note: String) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch {
            if (isCloudSession.value && !isAdmin.value) {
                emitMessage("Solo un administrador verificado puede revisar verificaciones.")
                return@launch
            }
            repository.reviewVerification(uid, targetUserId, approve, note)
                .onSuccess {
                    if (isCloudSession.value) {
                        firestoreRepo?.reviewVerification(targetUserId, approve, note)
                    }
                    emitMessage(if (approve) "Prestador verificado" else "Solicitud rechazada")
                }
                .onFailure { emitMessage(it.message ?: "No se pudo actualizar la verificación.") }
        }
    }

    fun updateRitualRequestStatus(requestId: String, status: RitualRequestStatus) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch {
            repository.updateRitualRequestStatus(uid, requestId, status)
                .onSuccess {
                    if (isCloudSession.value) firestoreRepo?.updateRitualRequestStatus(requestId, status)
                    emitMessage("Estado actualizado: ${status.label}")
                }
                .onFailure { emitMessage(it.message ?: "No se pudo actualizar la solicitud.") }
        }
    }

    fun revealDailyCardToday() {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch {
            repository.revealDailyCardToday(uid)
        }
    }

    fun observePublicUser(userId: String): Flow<UserProfile?> =
        repository.observePublicUser(userId)

    fun observePublicUserState(userId: String): Flow<PublicUserState> =
        repository.observePublicUser(userId).map { user ->
            if (user != null) PublicUserState.Loaded(user) else PublicUserState.NotFound
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeDirectMessages(otherUserId: String): Flow<List<DirectMessageItem>> =
        combine(
            repository.sessionUserId,
            cloudDirectMessages
        ) { uid, cloudMsgs -> uid to cloudMsgs }.flatMapLatest { (uid, cloudMsgs) ->
            if (uid.isNullOrBlank()) flowOf(emptyList())
            else repository.observeDirectMessages(uid, otherUserId).map { local ->
                val convKey = com.example.domain.model.directConversationKey(uid, otherUserId)
                val matchingCloud = cloudMsgs.filter { it.conversationKey == convKey }
                (matchingCloud + local).distinctBy { it.id }.sortedBy { it.createdAt }
            }
        }

    fun sendDirectMessage(
        recipientId: String,
        content: String,
        imageUri: String?,
        replyTo: DirectMessageItem?,
        audioUri: String? = null,
        audioDurationMs: Long = 0L,
        onSent: () -> Unit
    ) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            val uploadedImage = if (isCloudSession.value && storageRepo != null && !imageUri.isNullOrBlank()) {
                storageRepo.uploadImageIfLocal(imageUri, "dms")
            } else {
                imageUri
            }
            val uploadedAudio = if (isCloudSession.value && storageRepo != null && !audioUri.isNullOrBlank()) {
                storageRepo.uploadAudioIfLocal(audioUri)
            } else {
                audioUri
            }
            val sharedId = if (isCloudSession.value) generateCloudId("dm") else "dm_${UUID.randomUUID()}"
            repository.sendDirectMessage(
                senderId = user.id,
                recipientId = recipientId,
                content = content,
                imageUri = uploadedImage,
                replyTo = replyTo,
                audioUri = uploadedAudio,
                audioDurationMs = audioDurationMs,
                customMessageId = sharedId
            )
                .onSuccess { msgId ->
                    if (isCloudSession.value) {
                        firestoreRepo?.sendDirectMessage(
                            messageId = msgId,
                            recipientId = recipientId,
                            senderAlias = user.alias,
                            senderAvatarUri = user.avatarUri,
                            content = content,
                            imageUri = uploadedImage,
                            replyTo = replyTo,
                            audioUri = uploadedAudio,
                            audioDurationMs = audioDurationMs
                        )
                    }
                    onSent()
                }
                .onFailure { emitMessage(it.message ?: "No se pudo enviar el mensaje.") }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeScheduledForTarget(
        targetType: String,
        targetId: String
    ): Flow<List<ScheduledMessageItem>> =
        repository.sessionUserId.flatMapLatest { uid ->
            if (uid.isNullOrBlank()) flowOf(emptyList())
            else repository.observeScheduledForTarget(uid, targetType, targetId)
        }

    fun scheduleMessage(
        targetType: String,
        targetId: String,
        targetAlias: String,
        content: String,
        imageUri: String?,
        audioUri: String?,
        audioDurationMs: Long,
        replyToMessageId: String?,
        replyToSenderAlias: String?,
        replyToPreview: String?,
        scheduledAtMillis: Long,
        onScheduled: () -> Unit
    ) {
        val user = currentUser.value ?: return
        val clean = content.trim()
        if (clean.isBlank() && imageUri.isNullOrBlank() && audioUri.isNullOrBlank()) {
            emitMessage("Escribe un mensaje, adjunta una foto o graba un audio.")
            return
        }
        if (scheduledAtMillis <= System.currentTimeMillis() + 30_000L) {
            emitMessage("Elige una hora futura para programar el envío.")
            return
        }
        viewModelScope.launch {
            val id = "sched_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val workId = MessageScheduler.enqueue(
                context = getApplication(),
                scheduledId = id,
                scheduledAtMillis = scheduledAtMillis,
                requiresNetwork = isCloudSession.value
            )
            repository.insertScheduledMessage(
                ScheduledMessageEntity(
                    id = id,
                    ownerUserId = user.id,
                    targetType = targetType,
                    targetId = targetId,
                    targetAlias = targetAlias,
                    content = clean,
                    imageUri = imageUri,
                    audioUri = audioUri,
                    audioDurationMs = audioDurationMs.coerceIn(0L, 180_000L),
                    replyToMessageId = replyToMessageId,
                    replyToSenderAlias = replyToSenderAlias,
                    replyToPreview = replyToPreview,
                    scheduledAtMillis = scheduledAtMillis,
                    status = "pending",
                    workId = workId,
                    errorMessage = null,
                    createdAt = System.currentTimeMillis()
                )
            )
            onScheduled()
            emitMessage("Envío programado")
        }
    }

    fun rescheduleMessage(scheduledId: String, newScheduledAtMillis: Long) {
        if (newScheduledAtMillis <= System.currentTimeMillis() + 30_000L) {
            emitMessage("Elige una hora futura.")
            return
        }
        viewModelScope.launch {
            val item = repository.getScheduledById(scheduledId) ?: return@launch
            val newWorkId = MessageScheduler.reschedule(
                context = getApplication(),
                scheduledId = item.id,
                oldWorkId = item.workId,
                newScheduledAtMillis = newScheduledAtMillis,
                requiresNetwork = isCloudSession.value
            )
            repository.rescheduleMessage(item.id, newScheduledAtMillis, newWorkId)
            emitMessage("Envío reprogramado")
        }
    }

    fun sendScheduledNow(scheduledId: String) {
        viewModelScope.launch {
            val item = repository.getScheduledById(scheduledId) ?: return@launch
            MessageScheduler.cancel(getApplication(), item.workId)
            repository.updateScheduledStatus(item.id, "sending", null)

            if (item.targetType == "dm") {
                sendDirectMessage(
                    recipientId = item.targetId,
                    content = item.content,
                    imageUri = item.imageUri,
                    replyTo = null,
                    audioUri = item.audioUri,
                    audioDurationMs = item.audioDurationMs,
                    onSent = {
                        viewModelScope.launch {
                            repository.updateScheduledStatus(item.id, "sent", null)
                            emitMessage("Mensaje enviado")
                        }
                    }
                )
            } else {
                sendGroupMessage(
                    groupId = item.targetId,
                    content = item.content,
                    imageUri = item.imageUri,
                    replyTo = null,
                    audioUri = item.audioUri,
                    audioDurationMs = item.audioDurationMs,
                    onSent = {
                        viewModelScope.launch {
                            repository.updateScheduledStatus(item.id, "sent", null)
                            emitMessage("Mensaje enviado")
                        }
                    }
                )
            }
        }
    }

    fun cancelScheduledMessage(scheduledId: String) {
        viewModelScope.launch {
            val item = repository.getScheduledById(scheduledId) ?: return@launch
            MessageScheduler.cancel(getApplication(), item.workId)
            repository.deleteScheduledById(item.id)
            emitMessage("Programación cancelada")
        }
    }

    fun markDirectConversationRead(otherUserId: String) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch {
            repository.markDirectConversationRead(uid, otherUserId)
        }
    }

    fun editDirectMessage(messageId: String, newContent: String, onDone: () -> Unit) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch {
            repository.editDirectMessage(uid, messageId, newContent)
                .onSuccess {
                    if (isCloudSession.value) firestoreRepo?.editDirectMessage(messageId, newContent)
                    onDone()
                    emitMessage("Mensaje actualizado")
                }
                .onFailure { emitMessage(it.message ?: "No se pudo editar el mensaje.") }
        }
    }

    fun deleteDirectMessage(messageId: String) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch {
            repository.deleteDirectMessage(uid, messageId)
                .onSuccess {
                    if (isCloudSession.value) firestoreRepo?.deleteDirectMessage(messageId)
                    emitMessage("Mensaje eliminado")
                }
                .onFailure { emitMessage(it.message ?: "No se pudo eliminar el mensaje.") }
        }
    }

    fun updateNotificationPreferences(
        dmEnabled: Boolean,
        groupsEnabled: Boolean,
        ritualsEnabled: Boolean
    ) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch {
            repository.setNotificationPreferences(uid, dmEnabled, groupsEnabled, ritualsEnabled)
        }
    }

    fun sendTestNotification() {
        val shown = VigiliaNotifier.sendTestNotification(getApplication())
        emitMessage(
            if (shown) "Notificación de prueba enviada"
            else "Activa el permiso de notificaciones en ajustes de Android."
        )
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(notificationId)
        }
    }

    fun markAllNotificationsRead() {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch {
            repository.markAllNotificationsRead(uid)
            emitMessage("Todas las notificaciones marcadas como leídas")
        }
    }

    fun clearNotifications() {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch {
            repository.clearNotifications(uid)
            emitMessage("Notificaciones eliminadas")
        }
    }

    fun resolveReport(reportId: String, status: ReportStatus, note: String) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch {
            if (isCloudSession.value && !isAdmin.value) {
                emitMessage("Solo un administrador verificado puede moderar reportes.")
                return@launch
            }
            repository.resolveReport(uid, reportId, status, note)
                .onSuccess {
                    if (isCloudSession.value) firestoreRepo?.resolveReport(reportId, status, note)
                    emitMessage("Reporte actualizado: ${status.label}")
                }
                .onFailure { emitMessage(it.message ?: "No se pudo actualizar el reporte.") }
        }
    }

    fun applyReportAction(
        reportId: String,
        removeContent: Boolean,
        blockAuthor: Boolean,
        note: String
    ) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch {
            repository.takeReportActionAndResolve(uid, reportId, removeContent, blockAuthor, note)
                .onSuccess {
                    emitMessage(
                        if (removeContent || blockAuthor) "Acción de moderación aplicada"
                        else "Reporte marcado como revisado"
                    )
                }
                .onFailure { emitMessage(it.message ?: "No se pudo aplicar la acción.") }
        }
    }
}
