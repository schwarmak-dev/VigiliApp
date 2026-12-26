package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonOff
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.key
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.firebase.VigiliaFirestoreRepository
import com.example.data.firebase.VigiliaStorageRepository
import com.example.data.firebase.attemptAutoSignIn
import com.example.data.firebase.authStateFlow
import com.example.data.firebase.onGoogleSignInClicked
import com.example.data.firebase.reauthenticateWithGoogle
import com.example.data.firebase.signOutFirebaseAndCredentials
import com.example.ui.theme.VigiliaMotion
import com.example.data.media.ImageHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
import com.example.domain.model.DirectMessageItem
import com.example.domain.model.GroupMessageItem
import com.example.domain.model.PostItem
import com.example.domain.model.RitualRequestStatus
import com.example.domain.model.RitualServiceItem
import com.example.ui.components.CommentsSheet
import com.example.ui.components.GuidelinesSheet
import com.example.ui.components.ImageViewerDialog
import com.example.ui.components.LunarDetailSheet
import com.example.ui.components.LunarHeaderPill
import com.example.ui.components.ReportDialog
import com.example.ui.components.RepostSheet
import com.example.ui.components.ThemePickerSheet
import com.example.notifications.VigiliaNotifier
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DailyCardScreen
import com.example.ui.screens.DirectChatScreen
import com.example.ui.screens.DirectMessagesInboxScreen
import com.example.ui.screens.FeedScreen
import com.example.ui.screens.GroupDetailScreen
import com.example.ui.screens.GroupsScreen
import com.example.ui.screens.LegalScreen
import com.example.ui.screens.ModerationScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RequestRitualSheet
import com.example.ui.screens.RitualsScreen
import com.example.ui.screens.SavedScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TwitterComposerOverlay
import com.example.ui.screens.UserProfileScreen
import com.example.ui.theme.LocalVigiliaPalette
import com.example.ui.theme.VigiliaTheme
import com.example.ui.viewmodel.PublicUserState
import com.example.ui.viewmodel.VigiliaViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private sealed class TopTab(
    val route: String,
    val label: String,
    val order: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    data object Feed : TopTab("feed", "Inicio", 0, Icons.Filled.Home, Icons.Outlined.Home)
    data object Rituals : TopTab("rituals", "Rituales", 1, Icons.Filled.Spa, Icons.Outlined.Spa)
    data object Groups : TopTab("groups", "Grupos", 2, Icons.Filled.Groups, Icons.Outlined.Groups)
    data object Saved : TopTab("saved", "Guardados", 3, Icons.Filled.Bookmark, Icons.Outlined.BookmarkBorder)
    data object Profile : TopTab("profile", "Perfil", 4, Icons.Filled.Person, Icons.Outlined.Person)
}

private data class ImageViewerPayload(val images: List<String>, val index: Int)
private data class ReportTarget(val type: String, val id: String, val label: String)

private const val ROUTE_HOME = "home"
private const val ROUTE_MESSAGES = "messages"
private const val ROUTE_NOTIFICATIONS = "notifications"
private const val ROUTE_MODERATION = "moderation"
private const val ROUTE_PROVIDER_DASHBOARD = "provider_dashboard"
private const val ROUTE_LEGAL = "legal"

class MainActivity : ComponentActivity() {
    private var pendingDeepLinkRoute by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingDeepLinkRoute = intent?.getStringExtra(VigiliaNotifier.EXTRA_NAV_ROUTE)
        setContent {
            VigiliaApp(
                pendingDeepLinkRoute = pendingDeepLinkRoute,
                onConsumeDeepLink = { pendingDeepLinkRoute = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra(VigiliaNotifier.EXTRA_NAV_ROUTE)?.let { route ->
            pendingDeepLinkRoute = route
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VigiliaApp(
    pendingDeepLinkRoute: String? = null,
    onConsumeDeepLink: () -> Unit = {}
) {
    val rootContext = LocalContext.current
    val credentialManager = remember(rootContext) { CredentialManager.create(rootContext) }
    val rootScope = rememberCoroutineScope()
    val firebaseUser by Firebase.auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)
    val firebaseUid = firebaseUser?.uid

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = rootContext,
                credentialManager = credentialManager,
                scope = rootScope,
                onAuthSuccess = { /* AuthStateListener updates firebaseUser automatically */ },
                onUnauthenticated = { /* Stay on AuthScreen with Google Sign-In button */ }
            )
        }
    }

    key(firebaseUid ?: "local") {
        val viewModel: VigiliaViewModel = viewModel(
            key = firebaseUid ?: "local",
            factory = viewModelFactory {
                initializer {
                    val app = checkNotNull(this[APPLICATION_KEY]) {
                        "APPLICATION_KEY missing from CreationExtras"
                    }
                    val databaseId = app.getString(R.string.firestore_database_id)
                    val firestore = FirebaseFirestore.getInstance(databaseId)
                    VigiliaViewModel(
                        application = app,
                        firestoreRepo = VigiliaFirestoreRepository(firestore),
                        storageRepo = VigiliaStorageRepository(app)
                    )
                }
            }
        )

        LaunchedEffect(firebaseUser?.uid) {
            firebaseUser?.let { user ->
                viewModel.signInWithFirebaseUser(user)
                runCatching {
                    FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
                        if (!token.isNullOrBlank()) {
                            viewModel.registerCurrentFcmToken(token)
                        }
                    }
                }
            }
        }

        val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
        val hemisphere by viewModel.hemisphere.collectAsStateWithLifecycle()
        val onboardingDismissed by viewModel.onboardingDismissed.collectAsStateWithLifecycle()
        val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
        val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
        val lunarStatus by viewModel.lunarStatus.collectAsStateWithLifecycle()
        val feedPosts by viewModel.filteredFeedPosts.collectAsStateWithLifecycle()
        val allPosts by viewModel.allPosts.collectAsStateWithLifecycle()
        val savedPosts by viewModel.savedPosts.collectAsStateWithLifecycle()
        val groups by viewModel.groups.collectAsStateWithLifecycle()
        val blockedUsers by viewModel.blockedUsers.collectAsStateWithLifecycle()
        val filterState by viewModel.filterState.collectAsStateWithLifecycle()
        val draftText by viewModel.draftText.collectAsStateWithLifecycle()
        val draftCategory by viewModel.draftCategory.collectAsStateWithLifecycle()
        val allRitualServices by viewModel.allRitualServices.collectAsStateWithLifecycle()
        val ritualServices by viewModel.filteredRitualServices.collectAsStateWithLifecycle()
        val ritualRequests by viewModel.ritualRequests.collectAsStateWithLifecycle()
        val ritualFilterState by viewModel.ritualFilterState.collectAsStateWithLifecycle()
        val dailyCardState by viewModel.dailyCardState.collectAsStateWithLifecycle()
        val authLoading by viewModel.authLoading.collectAsStateWithLifecycle()
        val authError by viewModel.authError.collectAsStateWithLifecycle()
        val passwordRecoveryState by viewModel.passwordRecoveryState.collectAsStateWithLifecycle()
        val allUsers by viewModel.allUsers.collectAsStateWithLifecycle()
        val directConversations by viewModel.directConversations.collectAsStateWithLifecycle()
        val unreadDirectCount by viewModel.unreadDirectCount.collectAsStateWithLifecycle()
        val notifications by viewModel.notifications.collectAsStateWithLifecycle()
        val unreadNotificationCount by viewModel.unreadNotificationCount.collectAsStateWithLifecycle()
        val notificationPreferences by viewModel.notificationPreferences.collectAsStateWithLifecycle()
        val moderationReports by viewModel.moderationReports.collectAsStateWithLifecycle()
        val pendingReportsCount by viewModel.pendingReportsCount.collectAsStateWithLifecycle()
        val verificationRequests by viewModel.verificationRequests.collectAsStateWithLifecycle()
        val pendingVerificationCount by viewModel.pendingVerificationCount.collectAsStateWithLifecycle()

        val snackbarHostState = remember { SnackbarHostState() }
        LaunchedEffect(Unit) {
            viewModel.snackbarMessages.collect { message ->
                snackbarHostState.showSnackbar(message)
            }
        }

    var showLunarSheet by remember { mutableStateOf(false) }
    var showThemeSheet by remember { mutableStateOf(false) }
    var showGuidelinesSheet by remember { mutableStateOf(false) }
    var repostTarget by remember { mutableStateOf<PostItem?>(null) }
    var commentsTarget by remember { mutableStateOf<PostItem?>(null) }
    var reportTarget by remember { mutableStateOf<ReportTarget?>(null) }
    var deleteConfirmPost by remember { mutableStateOf<PostItem?>(null) }
    var imageViewerPayload by remember { mutableStateOf<ImageViewerPayload?>(null) }
    var showComposerOverlay by remember { mutableStateOf(false) }
    var editingPostTarget by remember { mutableStateOf<PostItem?>(null) }
    var profileRequestServiceTarget by remember { mutableStateOf<RitualServiceItem?>(null) }
    var ritualsEditorTrigger by remember { mutableIntStateOf(0) }
    var ritualsRequestsTrigger by remember { mutableIntStateOf(0) }
    var preAuthLegalTab by remember { mutableStateOf<Int?>(null) }
    var onboardingSkippedThisSession by remember { mutableStateOf(false) }
    var showOnboardingReplay by remember { mutableStateOf(false) }

    val activeUserId = currentUser?.id
    LaunchedEffect(activeUserId) {
        showComposerOverlay = false
        editingPostTarget = null
        profileRequestServiceTarget = null
        commentsTarget = null
        repostTarget = null
        reportTarget = null
        deleteConfirmPost = null
        imageViewerPayload = null
        showGuidelinesSheet = false
        showOnboardingReplay = false
    }

    VigiliaTheme(themeMode = themeMode) {
        val palette = LocalVigiliaPalette.current
        val context = LocalContext.current
        val activeUser = currentUser

        if (activeUser == null) {
            val legalTab = preAuthLegalTab
            if (legalTab != null) {
                LegalScreen(
                    initialTab = legalTab,
                    onBack = { preAuthLegalTab = null }
                )
            } else if (onboardingDismissed == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(palette.bg)
                )
            } else if (onboardingDismissed == false && !onboardingSkippedThisSession) {
                OnboardingScreen(
                    isReplay = false,
                    onOpenThemeSheet = { showThemeSheet = true },
                    onFinish = { dontShowAgain ->
                        if (dontShowAgain) {
                            viewModel.setOnboardingDismissed(true)
                        } else {
                            onboardingSkippedThisSession = true
                        }
                    }
                )
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    Scaffold(
                        containerColor = palette.bg,
                        snackbarHost = { SnackbarHost(snackbarHostState) }
                    ) { _ ->
                        AuthScreen(
                            lunarStatus = lunarStatus,
                            isLoading = authLoading,
                            errorMessage = authError,
                            recoveryState = passwordRecoveryState,
                            onOpenLunarSheet = { showLunarSheet = true },
                            onOpenThemeSheet = { showThemeSheet = true },
                            onClearError = { viewModel.clearAuthError() },
                            onLogin = { email, password -> viewModel.login(email, password) },
                            onRegister = { email, pass, alias, bio, practice, role, avatar ->
                                viewModel.register(email, pass, alias, bio, practice, role, avatar)
                            },
                            onRequestRecovery = { email -> viewModel.requestPasswordRecovery(email, isResend = false) },
                            onResendRecovery = { email -> viewModel.requestPasswordRecovery(email, isResend = true) },
                            onCompleteRecovery = { email, code, newPass, confirmPass, onDone ->
                                viewModel.completePasswordRecovery(email, code, newPass, confirmPass, onDone)
                            },
                            onResetRecovery = { viewModel.resetPasswordRecoveryFlow() },
                            onDemoLogin = { viewModel.signInDemo() },
                            onEmitError = { viewModel.emitMessage(it) },
                            onGoogleSignIn = {
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    scope = rootScope,
                                    onAuthSuccess = { user -> viewModel.signInWithFirebaseUser(user) },
                                    onAuthError = { msg -> viewModel.emitMessage(msg) },
                                    onAuthCancelled = { /* Dismissal logged inside helper */ }
                                )
                            },
                            onOpenPrivacyPolicy = { preAuthLegalTab = 0 },
                            onOpenTerms = { preAuthLegalTab = 1 }
                        )
                    }
                }
            }
        } else {
            val navController = rememberNavController()
            val backStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = backStackEntry?.destination?.route ?: ROUTE_HOME

            val topTabs = remember {
                listOf(TopTab.Feed, TopTab.Rituals, TopTab.Groups, TopTab.Saved, TopTab.Profile)
            }
            val pagerState = rememberPagerState(initialPage = 0, pageCount = { topTabs.size })
            val scope = rememberCoroutineScope()
            var tabScrollJob by remember { mutableStateOf<Job?>(null) }
            val scrollToTab: (Int) -> Unit = { targetIndex ->
                val safeIndex = targetIndex.coerceIn(0, topTabs.lastIndex)
                tabScrollJob?.cancel()
                tabScrollJob = scope.launch {
                    pagerState.animateScrollToPage(safeIndex)
                }
            }
            val isTopTab = currentRoute == ROUTE_HOME

            BackHandler(enabled = isTopTab && pagerState.currentPage != 0) {
                scrollToTab(0)
            }

            val navigateToTargetRoute: (String) -> Unit = { route ->
                when {
                    route == "rituals" -> {
                        navController.popBackStack(ROUTE_HOME, inclusive = false)
                        scrollToTab(TopTab.Rituals.order)
                    }
                    route == ROUTE_NOTIFICATIONS -> {
                        navController.navigate(ROUTE_NOTIFICATIONS) { launchSingleTop = true }
                    }
                    route == ROUTE_MODERATION -> {
                        navController.navigate(ROUTE_MODERATION) { launchSingleTop = true }
                    }
                    route == ROUTE_PROVIDER_DASHBOARD -> {
                        navController.navigate(ROUTE_PROVIDER_DASHBOARD) { launchSingleTop = true }
                    }
                    route == ROUTE_MESSAGES -> {
                        navController.navigate(ROUTE_MESSAGES) { launchSingleTop = true }
                    }
                    route.startsWith("dm/") || route.startsWith("group/") -> {
                        navController.navigate(route) { launchSingleTop = true }
                    }
                }
            }

            LaunchedEffect(pendingDeepLinkRoute, activeUser.id) {
                val target = pendingDeepLinkRoute
                if (!target.isNullOrBlank()) {
                    navigateToTargetRoute(target)
                    onConsumeDeepLink()
                }
            }

            val sharePostAction: (PostItem) -> Unit = { post ->
                val credit = post.originalAuthorAlias ?: post.authorAlias
                val textToShare = buildString {
                    append(post.content)
                    append("\n\n— Apunte de @$credit en Vigilia")
                }
                val resultMsg = ImageHelper.shareTextOrCopy(context, textToShare)
                viewModel.emitMessage(resultMsg)
            }

            val tabEasing = VigiliaMotion.StandardEasing
            val tabFadeInSpec = VigiliaMotion.FadeInSpec
            val tabFadeOutSpec = VigiliaMotion.FadeOutSpec

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavigationRail = maxWidth >= 600.dp

                Scaffold(
                    containerColor = palette.bg,
                    contentWindowInsets = if (isTopTab) WindowInsets.safeDrawing else WindowInsets(0, 0, 0, 0),
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        if (isTopTab) {
                            TopAppBar(
                                title = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Vigilia",
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                            color = palette.textPrimary
                                        )
                                        LunarHeaderPill(
                                            lunarStatus = lunarStatus,
                                            onClick = { showLunarSheet = true }
                                        )
                                    }
                                },
                                actions = {
                                    val notifDesc = if (unreadNotificationCount > 0) {
                                        "Notificaciones, $unreadNotificationCount sin leer"
                                    } else {
                                        "Notificaciones"
                                    }
                                    IconButton(
                                        onClick = {
                                            navController.navigate(ROUTE_NOTIFICATIONS) {
                                                launchSingleTop = true
                                            }
                                        },
                                        modifier = Modifier
                                            .testTag("topbar_notifications_button")
                                            .semantics { contentDescription = notifDesc }
                                    ) {
                                        Box(modifier = Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Outlined.Notifications,
                                                contentDescription = null,
                                                tint = palette.textSecondary,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            if (unreadNotificationCount > 0) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .size(if (unreadNotificationCount > 9) 18.dp else 16.dp)
                                                        .background(palette.accentSecondary, CircleShape),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = if (unreadNotificationCount > 9) "9+" else unreadNotificationCount.toString(),
                                                        color = palette.bg,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        lineHeight = 10.sp
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    val dmDesc = if (unreadDirectCount > 0) {
                                        "Mensajes privados, $unreadDirectCount sin leer"
                                    } else {
                                        "Mensajes privados"
                                    }
                                    IconButton(
                                        onClick = {
                                            navController.navigate(ROUTE_MESSAGES) {
                                                launchSingleTop = true
                                            }
                                        },
                                        modifier = Modifier
                                            .testTag("topbar_messages_button")
                                            .semantics { contentDescription = dmDesc }
                                    ) {
                                        Box(modifier = Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Outlined.ChatBubbleOutline,
                                                contentDescription = null,
                                                tint = palette.textSecondary,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            if (unreadDirectCount > 0) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .size(if (unreadDirectCount > 9) 18.dp else 16.dp)
                                                        .background(palette.accent, CircleShape),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = if (unreadDirectCount > 9) "9+" else unreadDirectCount.toString(),
                                                        color = palette.onAccent,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        lineHeight = 10.sp
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    IconButton(
                                        onClick = { showThemeSheet = true },
                                        modifier = Modifier.testTag("topbar_theme_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Palette,
                                            contentDescription = "Cambiar tema visual",
                                            tint = palette.textSecondary
                                        )
                                    }
                                },
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = palette.bg,
                                    titleContentColor = palette.textPrimary
                                )
                            )
                        }
                    },
                    floatingActionButton = {
                        AnimatedVisibility(
                            visible = isTopTab && pagerState.targetPage == TopTab.Feed.order,
                            enter = fadeIn(tabFadeInSpec) + scaleIn(
                                initialScale = 0.85f,
                                animationSpec = tween(durationMillis = 220, easing = tabEasing)
                            ),
                            exit = fadeOut(tabFadeOutSpec) + scaleOut(
                                targetScale = 0.85f,
                                animationSpec = tween(durationMillis = 170, easing = tabEasing)
                            )
                        ) {
                            FloatingActionButton(
                                onClick = {
                                    editingPostTarget = null
                                    showComposerOverlay = true
                                },
                                shape = CircleShape,
                                containerColor = palette.accent,
                                contentColor = palette.onAccent,
                                elevation = FloatingActionButtonDefaults.elevation(
                                    defaultElevation = 3.dp,
                                    pressedElevation = 6.dp
                                ),
                                modifier = Modifier.testTag("fab_new_post")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = "Nuevo apunte",
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    },
                    bottomBar = {
                        if (isTopTab && !useNavigationRail) {
                            Surface(
                                color = palette.bg,
                                contentColor = palette.textPrimary,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.navigationBarsPadding()) {
                                    HorizontalDivider(color = palette.border, thickness = 0.5.dp)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(54.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        topTabs.forEachIndexed { index, tab ->
                                            val selected = pagerState.targetPage == index
                                            val iconScale by animateFloatAsState(
                                                targetValue = if (selected) 1.08f else 1f,
                                                animationSpec = spring(
                                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                                    stiffness = Spring.StiffnessMedium
                                                ),
                                                label = "tabIconScale_${tab.route}"
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                                    .clickable(
                                                        role = Role.Tab,
                                                        onClick = { scrollToTab(index) }
                                                    )
                                                    .testTag("nav_${tab.route}"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label,
                                                    tint = if (selected) palette.textPrimary else palette.textSecondary,
                                                    modifier = Modifier
                                                        .size(26.dp)
                                                        .scale(iconScale)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (isTopTab && useNavigationRail) {
                            NavigationRail(
                                containerColor = palette.bg,
                                contentColor = palette.textPrimary
                            ) {
                                topTabs.forEachIndexed { index, tab ->
                                    val selected = pagerState.targetPage == index
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { scrollToTab(index) },
                                        alwaysShowLabel = false,
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label,
                                                modifier = Modifier.size(26.dp)
                                            )
                                        },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = palette.textPrimary,
                                            indicatorColor = Color.Transparent,
                                            unselectedIconColor = palette.textSecondary
                                        )
                                    )
                                }
                            }
                        }

                        NavHost(
                            navController = navController,
                            startDestination = ROUTE_HOME,
                            modifier = Modifier.weight(1f),
                            enterTransition = VigiliaMotion.navEnterTransition(),
                            exitTransition = VigiliaMotion.navExitTransition(),
                            popEnterTransition = VigiliaMotion.navPopEnterTransition(),
                            popExitTransition = VigiliaMotion.navPopExitTransition()
                        ) {
                            composable(ROUTE_HOME) {
                                HorizontalPager(
                                    state = pagerState,
                                    beyondViewportPageCount = 0,
                                    userScrollEnabled = true,
                                    key = { page -> topTabs[page].route },
                                    modifier = Modifier.fillMaxSize()
                                ) { page ->
                                    when (topTabs[page]) {
                                        TopTab.Feed -> {
                                            FeedScreen(
                                                posts = feedPosts,
                                                currentUserId = activeUser.id,
                                                filterState = filterState,
                                                onSearchChange = { viewModel.updateSearchQuery(it) },
                                                onSelectCategory = { viewModel.toggleCategoryFilter(it) },
                                                onFilterByAuthor = { viewModel.filterByAuthorAlias(it) },
                                                onClearFilters = { viewModel.clearFilters() },
                                                onToggleLike = { viewModel.toggleLikePost(it.id) },
                                                onOpenComments = { commentsTarget = it },
                                                onToggleSave = { viewModel.toggleSavePost(it.id) },
                                                onOpenRepost = { repostTarget = it },
                                                onShareText = sharePostAction,
                                                onOpenImages = { imgs, idx -> imageViewerPayload = ImageViewerPayload(imgs, idx) },
                                                onEditPost = { post ->
                                                    editingPostTarget = post
                                                    showComposerOverlay = true
                                                },
                                                onDeletePost = { deleteConfirmPost = it },
                                                onReportPost = { post ->
                                                    reportTarget = ReportTarget("post", post.id, "apunte de @${post.authorAlias}")
                                                },
                                                onBlockUser = { uid, alias -> viewModel.blockUser(uid, alias) }
                                            )
                                        }

                                        TopTab.Rituals -> {
                                            RitualsScreen(
                                                currentUser = activeUser,
                                                services = ritualServices,
                                                allServices = allRitualServices,
                                                allUsers = allUsers,
                                                requests = ritualRequests,
                                                filterState = ritualFilterState,
                                                onSearchChange = { viewModel.updateRitualSearchQuery(it) },
                                                onSelectType = { viewModel.toggleRitualTypeFilter(it) },
                                                onSelectSort = { viewModel.setRitualSortOption(it) },
                                                onClearFilters = { viewModel.clearRitualFilters() },
                                                onSaveService = { editId, title, type, desc, priceClp, durationMinutes, modality, onSaved ->
                                                    viewModel.saveRitualService(
                                                        editServiceId = editId,
                                                        title = title,
                                                        ritualType = type,
                                                        description = desc,
                                                        priceClp = priceClp,
                                                        durationMinutes = durationMinutes,
                                                        modality = modality,
                                                        onSaved = onSaved
                                                    )
                                                },
                                                onDeleteService = { serviceId -> viewModel.deleteRitualService(serviceId) },
                                                onRequestService = { service, note, onSent ->
                                                    viewModel.requestRitualService(service, note, onSent)
                                                },
                                                onUpdateRequestStatus = { reqId, status ->
                                                    viewModel.updateRitualRequestStatus(reqId, status)
                                                },
                                                onOpenChat = { targetUserId ->
                                                    navController.navigate("dm/$targetUserId") {
                                                        launchSingleTop = true
                                                    }
                                                },
                                                onOpenPractitionerProfile = { uid ->
                                                    navController.navigate("user/$uid") {
                                                        launchSingleTop = true
                                                    }
                                                },
                                                onToggleVerifiedOnly = { viewModel.toggleVerifiedOnlyFilter() },
                                                onSubmitVerification = { specialty, note, onSubmitted ->
                                                    viewModel.submitVerificationRequest(specialty, note, onSubmitted)
                                                },
                                                onOpenProviderDashboard = {
                                                    navController.navigate(ROUTE_PROVIDER_DASHBOARD) {
                                                        launchSingleTop = true
                                                    }
                                                },
                                                openEditorTrigger = ritualsEditorTrigger,
                                                openRequestsTrigger = ritualsRequestsTrigger
                                            )
                                        }

                                        TopTab.Groups -> {
                                            GroupsScreen(
                                                groups = groups,
                                                onOpenGroup = { groupId -> navController.navigate("group/$groupId") },
                                                onJoinOrRequest = { viewModel.joinOrRequestGroup(it) },
                                                onCancelRequest = { viewModel.cancelJoinRequest(it) },
                                                onCreateGroup = { name, desc, focus, approval ->
                                                    viewModel.createGroup(name, desc, focus, approval) { groupId ->
                                                        navController.navigate("group/$groupId")
                                                    }
                                                }
                                            )
                                        }

                                        TopTab.Saved -> {
                                            SavedScreen(
                                                savedPosts = savedPosts,
                                                currentUserId = activeUser.id,
                                                onToggleLike = { viewModel.toggleLikePost(it.id) },
                                                onOpenComments = { commentsTarget = it },
                                                onToggleSave = { viewModel.toggleSavePost(it.id) },
                                                onOpenRepost = { repostTarget = it },
                                                onShareText = sharePostAction,
                                                onOpenImages = { imgs, idx -> imageViewerPayload = ImageViewerPayload(imgs, idx) },
                                                onFilterByAuthor = { alias ->
                                                    viewModel.filterByAuthorAlias(alias)
                                                    scope.launch { pagerState.animateScrollToPage(TopTab.Feed.order) }
                                                },
                                                onEditPost = { post ->
                                                    editingPostTarget = post
                                                    showComposerOverlay = true
                                                },
                                                onDeletePost = { deleteConfirmPost = it },
                                                onReportPost = { post ->
                                                    reportTarget = ReportTarget("post", post.id, "apunte de @${post.authorAlias}")
                                                },
                                                onBlockUser = { uid, alias -> viewModel.blockUser(uid, alias) }
                                            )
                                        }

                                        TopTab.Profile -> {
                                            val myServicesCount = remember(allRitualServices, activeUser.id) {
                                                allRitualServices.count { it.practitionerId == activeUser.id }
                                            }
                                            val pendingReceivedCount = remember(ritualRequests, activeUser.id) {
                                                ritualRequests.count {
                                                    it.practitionerId == activeUser.id &&
                                                        it.status == RitualRequestStatus.PENDING
                                                }
                                            }
                                            ProfileScreen(
                                                user = activeUser,
                                                allPosts = allPosts,
                                                savedPosts = savedPosts,
                                                onUpdateProfile = { alias, bio, practice, role, avatar, cover, links, onDone ->
                                                    viewModel.updateProfile(alias, bio, practice, role, avatar, cover, links, onDone)
                                                },
                                                onOpenSettings = { navController.navigate("settings") },
                                                onToggleLike = { viewModel.toggleLikePost(it.id) },
                                                onOpenComments = { commentsTarget = it },
                                                onToggleSave = { viewModel.toggleSavePost(it.id) },
                                                onOpenRepost = { repostTarget = it },
                                                onShareText = sharePostAction,
                                                onOpenImages = { imgs, idx -> imageViewerPayload = ImageViewerPayload(imgs, idx) },
                                                onFilterByAuthor = { alias ->
                                                    viewModel.filterByAuthorAlias(alias)
                                                    scope.launch { pagerState.animateScrollToPage(TopTab.Feed.order) }
                                                },
                                                onEditPost = { post ->
                                                    editingPostTarget = post
                                                    showComposerOverlay = true
                                                },
                                                onDeletePost = { deleteConfirmPost = it },
                                                onReportPost = { post ->
                                                    reportTarget = ReportTarget("post", post.id, "apunte de @${post.authorAlias}")
                                                },
                                                onBlockUser = { uid, alias -> viewModel.blockUser(uid, alias) },
                                                onEmitMessage = { viewModel.emitMessage(it) },
                                                myServicesCount = myServicesCount,
                                                pendingReceivedRequestsCount = pendingReceivedCount,
                                                onQuickPublishService = {
                                                    ritualsEditorTrigger++
                                                    scope.launch { pagerState.animateScrollToPage(TopTab.Rituals.order) }
                                                },
                                                onOpenRitualRequests = {
                                                    ritualsRequestsTrigger++
                                                    scope.launch { pagerState.animateScrollToPage(TopTab.Rituals.order) }
                                                },
                                                onOpenProviderDashboard = {
                                                    navController.navigate(ROUTE_PROVIDER_DASHBOARD) {
                                                        launchSingleTop = true
                                                    }
                                                },
                                                onSubmitVerification = { specialty, note, onSubmitted ->
                                                    viewModel.submitVerificationRequest(specialty, note, onSubmitted)
                                                },
                                                onOpenDailyCard = {
                                                    navController.navigate("daily_card") {
                                                        launchSingleTop = true
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            composable("group/{groupId}") { entry ->
                                val groupId = entry.arguments?.getString("groupId").orEmpty()
                                val group = groups.firstOrNull { it.id == groupId }
                                if (group != null) {
                                    val members by viewModel.observeGroupMembers(groupId)
                                        .collectAsStateWithLifecycle(initialValue = emptyList())
                                    val messages by viewModel.observeGroupMessages(groupId)
                                        .collectAsStateWithLifecycle(initialValue = emptyList())
                                    val scheduledMessages by remember(groupId) {
                                        viewModel.observeScheduledForTarget("group", groupId)
                                    }.collectAsStateWithLifecycle(initialValue = emptyList())
                                    GroupDetailScreen(
                                        group = group,
                                        currentUserId = activeUser.id,
                                        members = members,
                                        messages = messages,
                                        scheduledMessages = scheduledMessages,
                                        allUsers = allUsers,
                                        onBack = { navController.popBackStack() },
                                        onOpenUserProfile = { uid ->
                                            if (uid == activeUser.id) {
                                                navController.popBackStack(ROUTE_HOME, inclusive = false)
                                                scope.launch { pagerState.animateScrollToPage(TopTab.Profile.order) }
                                            } else {
                                                navController.navigate("user/$uid") {
                                                    launchSingleTop = true
                                                }
                                            }
                                        },
                                        onStartDirectMessage = { uid ->
                                            if (uid != activeUser.id) {
                                                navController.navigate("dm/$uid") {
                                                    launchSingleTop = true
                                                }
                                            }
                                        },
                                        onSendMessage = { content, img, replyTo, audioUri, audioDur, onSent ->
                                            viewModel.sendGroupMessage(
                                                groupId = groupId,
                                                content = content,
                                                imageUri = img,
                                                replyTo = replyTo,
                                                audioUri = audioUri,
                                                audioDurationMs = audioDur,
                                                onSent = onSent
                                            )
                                        },
                                        onScheduleMessage = { content, img, audioUri, audioDur, replyTo, scheduledAt, onScheduled ->
                                            viewModel.scheduleMessage(
                                                targetType = "group",
                                                targetId = groupId,
                                                targetAlias = group.name,
                                                content = content,
                                                imageUri = img,
                                                audioUri = audioUri,
                                                audioDurationMs = audioDur,
                                                replyToMessageId = replyTo?.id,
                                                replyToSenderAlias = replyTo?.senderAlias,
                                                replyToPreview = replyTo?.content?.ifBlank {
                                                    if (!replyTo.audioUri.isNullOrBlank()) "Nota de voz" else "Foto"
                                                },
                                                scheduledAtMillis = scheduledAt,
                                                onScheduled = onScheduled
                                            )
                                        },
                                        onSendScheduledNow = { id -> viewModel.sendScheduledNow(id) },
                                        onRescheduleMessage = { id, millis -> viewModel.rescheduleMessage(id, millis) },
                                        onCancelScheduled = { id -> viewModel.cancelScheduledMessage(id) },
                                        onToggleReaction = { msgId, emoji ->
                                            viewModel.toggleGroupMessageReaction(msgId, emoji)
                                        },
                                        onTogglePin = { msgId, pinned -> viewModel.togglePinMessage(msgId, pinned) },
                                        onEditMessage = { msgId, content, onDone ->
                                            viewModel.editGroupMessage(msgId, content, groupId, onDone)
                                        },
                                        onDeleteMessage = { msgId -> viewModel.deleteGroupMessage(msgId, groupId) },
                                        onReportMessage = { msg: GroupMessageItem ->
                                            reportTarget = ReportTarget("message", msg.id, "mensaje de @${msg.senderAlias}")
                                        },
                                        onOpenImages = { imgs, idx -> imageViewerPayload = ImageViewerPayload(imgs, idx) },
                                        onApproveMember = { uid -> viewModel.approveMember(groupId, uid) },
                                        onRejectOrRemoveMember = { uid -> viewModel.rejectOrRemoveMember(groupId, uid) },
                                        onEditGroup = { name, desc, focus, approval, onDone ->
                                            viewModel.editGroup(groupId, name, desc, focus, approval, onDone)
                                        },
                                        onDeleteGroup = {
                                            viewModel.deleteGroup(groupId) {
                                                navController.popBackStack()
                                            }
                                        },
                                        onLeaveGroup = {
                                            viewModel.leaveGroup(groupId) {
                                                navController.popBackStack()
                                            }
                                        },
                                        onEmitMessage = { viewModel.emitMessage(it) }
                                    )
                                }
                            }

                            composable(ROUTE_MESSAGES) {
                                DirectMessagesInboxScreen(
                                    currentUserId = activeUser.id,
                                    conversations = directConversations,
                                    availableUsers = allUsers,
                                    onBack = { navController.popBackStack() },
                                    onOpenConversation = { otherUserId ->
                                        navController.navigate("dm/$otherUserId") {
                                            launchSingleTop = true
                                        }
                                    }
                                )
                            }

                            composable("dm/{otherUserId}") { entry ->
                                val otherUserId = entry.arguments?.getString("otherUserId").orEmpty()
                                val otherUserStateFlow = remember(otherUserId) {
                                    viewModel.observePublicUserState(otherUserId)
                                }
                                val messagesFlow = remember(otherUserId) {
                                    viewModel.observeDirectMessages(otherUserId)
                                }
                                val otherUserState by otherUserStateFlow
                                    .collectAsStateWithLifecycle(initialValue = PublicUserState.Loading)
                                val messages by messagesFlow
                                    .collectAsStateWithLifecycle(initialValue = emptyList())
                                when (val state = otherUserState) {
                                    is PublicUserState.Loading -> {
                                        PublicUserPlaceholderScreen(
                                            isLoading = true,
                                            title = "Cargando chat",
                                            message = "Obteniendo conversación...",
                                            onBack = { navController.popBackStack() }
                                        )
                                    }
                                    is PublicUserState.NotFound -> {
                                        PublicUserPlaceholderScreen(
                                            isLoading = false,
                                            title = "Usuario no disponible",
                                            message = "No pudimos encontrar esta cuenta para abrir el chat privado.",
                                            onBack = { navController.popBackStack() }
                                        )
                                    }
                                    is PublicUserState.Loaded -> {
                                        val targetUser = state.user
                                        val scheduledMessages by remember(otherUserId) {
                                            viewModel.observeScheduledForTarget("dm", otherUserId)
                                        }.collectAsStateWithLifecycle(initialValue = emptyList())
                                        DirectChatScreen(
                                            otherUser = targetUser,
                                            currentUserId = activeUser.id,
                                            messages = messages,
                                            scheduledMessages = scheduledMessages,
                                            onBack = { navController.popBackStack() },
                                            onOpenProfile = {
                                                navController.navigate("user/$otherUserId") {
                                                    launchSingleTop = true
                                                }
                                            },
                                            onMarkRead = { viewModel.markDirectConversationRead(otherUserId) },
                                            onSendMessage = { content, img, replyTo, audioUri, audioDur, onSent ->
                                                viewModel.sendDirectMessage(
                                                    recipientId = otherUserId,
                                                    content = content,
                                                    imageUri = img,
                                                    replyTo = replyTo,
                                                    audioUri = audioUri,
                                                    audioDurationMs = audioDur,
                                                    onSent = onSent
                                                )
                                            },
                                            onScheduleMessage = { content, img, audioUri, audioDur, replyTo, scheduledAt, onScheduled ->
                                                viewModel.scheduleMessage(
                                                    targetType = "dm",
                                                    targetId = otherUserId,
                                                    targetAlias = "@${targetUser.alias}",
                                                    content = content,
                                                    imageUri = img,
                                                    audioUri = audioUri,
                                                    audioDurationMs = audioDur,
                                                    replyToMessageId = replyTo?.id,
                                                    replyToSenderAlias = replyTo?.senderAlias,
                                                    replyToPreview = replyTo?.content?.ifBlank {
                                                        if (!replyTo.audioUri.isNullOrBlank()) "Nota de voz" else "Foto"
                                                    },
                                                    scheduledAtMillis = scheduledAt,
                                                    onScheduled = onScheduled
                                                )
                                            },
                                            onSendScheduledNow = { id -> viewModel.sendScheduledNow(id) },
                                            onRescheduleMessage = { id, millis -> viewModel.rescheduleMessage(id, millis) },
                                            onCancelScheduled = { id -> viewModel.cancelScheduledMessage(id) },
                                            onEditMessage = { msgId, content, onDone ->
                                                viewModel.editDirectMessage(msgId, content, onDone)
                                            },
                                            onDeleteMessage = { msgId -> viewModel.deleteDirectMessage(msgId) },
                                            onReportMessage = { msg: DirectMessageItem ->
                                                reportTarget = ReportTarget(
                                                    "dm_message",
                                                    msg.id,
                                                    "mensaje privado de @${targetUser.alias}"
                                                )
                                            },
                                            onOpenImages = { imgs, idx -> imageViewerPayload = ImageViewerPayload(imgs, idx) },
                                            onEmitMessage = { viewModel.emitMessage(it) }
                                        )
                                    }
                                }
                            }

                            composable("user/{userId}") { entry ->
                                val userId = entry.arguments?.getString("userId").orEmpty()
                                val profileUserStateFlow = remember(userId) {
                                    viewModel.observePublicUserState(userId)
                                }
                                val profileUserState by profileUserStateFlow
                                    .collectAsStateWithLifecycle(initialValue = PublicUserState.Loading)
                                when (val state = profileUserState) {
                                    is PublicUserState.Loading -> {
                                        PublicUserPlaceholderScreen(
                                            isLoading = true,
                                            title = "Cargando perfil",
                                            message = "Buscando la información del usuario...",
                                            onBack = { navController.popBackStack() }
                                        )
                                    }
                                    is PublicUserState.NotFound -> {
                                        PublicUserPlaceholderScreen(
                                            isLoading = false,
                                            title = "Perfil no disponible",
                                            message = "No encontramos este perfil en Vigilia.",
                                            onBack = { navController.popBackStack() }
                                        )
                                    }
                                    is PublicUserState.Loaded -> {
                                        val targetUser = state.user
                                        val userPosts = remember(allPosts, userId) {
                                            allPosts.filter { it.authorId == userId }
                                        }
                                        val userServices = remember(allRitualServices, userId) {
                                            allRitualServices.filter { it.practitionerId == userId }
                                        }
                                        UserProfileScreen(
                                            user = targetUser,
                                            currentUserId = activeUser.id,
                                            userPosts = userPosts,
                                            userServices = userServices,
                                            onRequestService = { service ->
                                                profileRequestServiceTarget = service
                                            },
                                            onBack = { navController.popBackStack() },
                                            onSendMessage = {
                                                navController.navigate("dm/$userId") {
                                                    launchSingleTop = true
                                                }
                                            },
                                            onToggleLike = { viewModel.toggleLikePost(it.id) },
                                            onOpenComments = { commentsTarget = it },
                                            onToggleSave = { viewModel.toggleSavePost(it.id) },
                                            onOpenRepost = { repostTarget = it },
                                            onShareText = sharePostAction,
                                            onOpenImages = { imgs, idx -> imageViewerPayload = ImageViewerPayload(imgs, idx) },
                                            onEditPost = { post ->
                                                editingPostTarget = post
                                                showComposerOverlay = true
                                            },
                                            onDeletePost = { deleteConfirmPost = it },
                                            onReportPost = { post ->
                                                reportTarget = ReportTarget("post", post.id, "apunte de @${post.authorAlias}")
                                            },
                                            onReportUser = {
                                                reportTarget = ReportTarget("user", targetUser.id, "@${targetUser.alias}")
                                            },
                                            onBlockUser = {
                                                viewModel.blockUser(targetUser.id, targetUser.alias)
                                                navController.popBackStack()
                                            },
                                            onEmitMessage = { viewModel.emitMessage(it) }
                                        )
                                    }
                                }
                            }

                            composable(ROUTE_NOTIFICATIONS) {
                                NotificationsScreen(
                                    notifications = notifications,
                                    onBack = { navController.popBackStack() },
                                    onOpenNotification = { item ->
                                        viewModel.markNotificationRead(item.id)
                                        navigateToTargetRoute(item.targetRoute)
                                    },
                                    onMarkAllRead = { viewModel.markAllNotificationsRead() },
                                    onClearAll = { viewModel.clearNotifications() },
                                    onEmitMessage = { viewModel.emitMessage(it) }
                                )
                            }

                            composable(ROUTE_MODERATION) {
                                ModerationScreen(
                                    currentUserId = activeUser.id,
                                    reports = moderationReports,
                                    onBack = { navController.popBackStack() },
                                    onResolveReport = { reportId, status, note ->
                                        viewModel.resolveReport(reportId, status, note)
                                    },
                                    onApplyReportAction = { reportId, removeContent, blockAuthor, note ->
                                        viewModel.applyReportAction(reportId, removeContent, blockAuthor, note)
                                    },
                                    verificationRequests = verificationRequests,
                                    onReviewVerification = { targetUserId, approve, note ->
                                        viewModel.reviewVerification(targetUserId, approve, note)
                                    },
                                    isAdminAuthorized = isAdmin
                                )
                            }

                            composable(ROUTE_PROVIDER_DASHBOARD) {
                                val myServicesCount = remember(allRitualServices, activeUser.id) {
                                    allRitualServices.count { it.practitionerId == activeUser.id }
                                }
                                com.example.ui.screens.ProviderDashboardScreen(
                                    currentUser = activeUser,
                                    allRequests = ritualRequests,
                                    myServicesCount = myServicesCount,
                                    onBack = { navController.popBackStack() },
                                    onUpdateRequestStatus = { reqId, status ->
                                        viewModel.updateRitualRequestStatus(reqId, status)
                                    },
                                    onOpenChat = { targetUserId ->
                                        navController.navigate("dm/$targetUserId") {
                                            launchSingleTop = true
                                        }
                                    },
                                    onSaveAvailability = { availability, onDone ->
                                        viewModel.updateProviderAvailability(availability, onDone)
                                    },
                                    onPublishService = {
                                        navController.popBackStack()
                                        ritualsEditorTrigger++
                                        scope.launch { pagerState.animateScrollToPage(TopTab.Rituals.order) }
                                    },
                                    onOpenProfile = {
                                        navController.popBackStack()
                                        scope.launch { pagerState.animateScrollToPage(TopTab.Profile.order) }
                                    }
                                )
                            }

                            composable("settings") {
                                SettingsScreen(
                                    currentTheme = themeMode,
                                    currentHemisphere = hemisphere,
                                    blockedUsers = blockedUsers,
                                    pendingReportsCount = pendingReportsCount + pendingVerificationCount,
                                    notificationPreferences = notificationPreferences,
                                    dailyCardState = dailyCardState,
                                    onBack = { navController.popBackStack() },
                                    onOpenDailyCard = { navController.navigate("daily_card") },
                                    onOpenThemeSheet = { showThemeSheet = true },
                                    onOpenLunarSheet = { showLunarSheet = true },
                                    onOpenGuidelines = { showGuidelinesSheet = true },
                                    onOpenModeration = {
                                        navController.navigate(ROUTE_MODERATION) {
                                            launchSingleTop = true
                                        }
                                    },
                                    onUpdateNotificationPreferences = { dm, groupsOn, rituals ->
                                        viewModel.updateNotificationPreferences(dm, groupsOn, rituals)
                                    },
                                    onSendTestNotification = { viewModel.sendTestNotification() },
                                    onUnblockUser = { uid, alias -> viewModel.unblockUser(uid, alias) },
                                    onLogout = {
                                        viewModel.logout()
                                        if (Firebase.auth.currentUser != null) {
                                            signOutFirebaseAndCredentials(credentialManager, rootScope)
                                        }
                                    },
                                    onEmitMessage = { viewModel.emitMessage(it) },
                                    showModerationRow = isAdmin,
                                    onOpenPrivacyPolicy = {
                                        navController.navigate("$ROUTE_LEGAL/0") { launchSingleTop = true }
                                    },
                                    onOpenTerms = {
                                        navController.navigate("$ROUTE_LEGAL/1") { launchSingleTop = true }
                                    },
                                    onOpenOnboarding = { showOnboardingReplay = true },
                                    isGoogleAccount = viewModel.isGoogleSignedIn(),
                                    onDeleteAccountWithPassword = { password, onError, onDone ->
                                        viewModel.verifyPasswordAndDeleteAccount(
                                            password = password,
                                            onError = onError,
                                            onDone = {
                                                onDone()
                                                if (Firebase.auth.currentUser != null) {
                                                    signOutFirebaseAndCredentials(credentialManager, rootScope)
                                                }
                                            }
                                        )
                                    },
                                    onDeleteAccountWithGoogle = { onError, onDone ->
                                        reauthenticateWithGoogle(
                                            context = context,
                                            credentialManager = credentialManager,
                                            scope = rootScope,
                                            onSuccess = {
                                                viewModel.deleteAccount(
                                                    onDone = {
                                                        onDone()
                                                        if (Firebase.auth.currentUser != null) {
                                                            signOutFirebaseAndCredentials(credentialManager, rootScope)
                                                        }
                                                    },
                                                    onError = onError
                                                )
                                            },
                                            onError = onError,
                                            onCancelled = {
                                                onError("Verificación cancelada. Tu cuenta no fue eliminada.")
                                            }
                                        )
                                    }
                                )
                            }

                            composable("$ROUTE_LEGAL/{tab}") { entry ->
                                val initialTab = entry.arguments?.getString("tab")?.toIntOrNull() ?: 0
                                LegalScreen(
                                    initialTab = initialTab,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable("daily_card") {
                                DailyCardScreen(
                                    dailyCardState = dailyCardState,
                                    onRevealToday = { viewModel.revealDailyCardToday() },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = showComposerOverlay,
                    enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.96f, animationSpec = tween(200)),
                    exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.96f, animationSpec = tween(150))
                ) {
                    val editing = editingPostTarget
                    TwitterComposerOverlay(
                        user = activeUser,
                        editingPost = editing,
                        initialDraftText = if (editing == null) draftText else "",
                        initialDraftCategory = editing?.category ?: draftCategory,
                        onSaveDraft = { text, cat ->
                            if (editing == null) viewModel.saveDraft(text, cat)
                        },
                        onClearDraft = { viewModel.clearDraft() },
                        onPublish = { editId, cat, content, imgs ->
                            viewModel.publishPost(editId, cat, content, imgs) {
                                showComposerOverlay = false
                                editingPostTarget = null
                            }
                        },
                        onDismiss = {
                            showComposerOverlay = false
                            editingPostTarget = null
                        },
                        onEmitMessage = { viewModel.emitMessage(it) }
                    )
                }

                AnimatedVisibility(
                    visible = showOnboardingReplay,
                    enter = fadeIn(tween(200)),
                    exit = fadeOut(tween(160))
                ) {
                    OnboardingScreen(
                        isReplay = true,
                        onOpenThemeSheet = { showThemeSheet = true },
                        onFinish = { showOnboardingReplay = false }
                    )
                }
            }
        }

        // Hojas modales y diálogos compartidos
        if (showLunarSheet) {
            LunarDetailSheet(
                lunarStatus = lunarStatus,
                onSelectHemisphere = { viewModel.setHemisphere(it) },
                onDismiss = { showLunarSheet = false }
            )
        }

        if (showThemeSheet) {
            ThemePickerSheet(
                currentTheme = themeMode,
                onSelectTheme = { mode ->
                    viewModel.setThemeMode(mode)
                    showThemeSheet = false
                },
                onDismiss = { showThemeSheet = false }
            )
        }

        if (activeUser != null) {
            if (showGuidelinesSheet) {
                GuidelinesSheet(onDismiss = { showGuidelinesSheet = false })
            }

            commentsTarget?.let { post ->
                val commentsFlow = remember(post.id) {
                    viewModel.observeCommentsForPost(post.id)
                }
                val comments by commentsFlow
                    .collectAsStateWithLifecycle(initialValue = emptyList())
                CommentsSheet(
                    post = post,
                    comments = comments,
                    currentUserId = activeUser.id,
                    onAddComment = { text, onAdded -> viewModel.addComment(post.id, text, onAdded) },
                    onDeleteComment = { commentId -> viewModel.deleteComment(commentId, post.id) },
                    onDismiss = { commentsTarget = null }
                )
            }

            repostTarget?.let { target ->
                RepostSheet(
                    post = target,
                    joinedGroups = groups,
                    onConfirmRepost = { quote, groupId ->
                        viewModel.repost(target, quote, groupId)
                        repostTarget = null
                    },
                    onDismiss = { repostTarget = null }
                )
            }

            reportTarget?.let { target ->
                ReportDialog(
                    targetLabel = target.label,
                    onSubmit = { reason, details ->
                        viewModel.submitReport(target.type, target.id, reason, details)
                        reportTarget = null
                    },
                    onDismiss = { reportTarget = null }
                )
            }

            deleteConfirmPost?.let { post ->
                AlertDialog(
                    onDismissRequest = { deleteConfirmPost = null },
                    containerColor = palette.surface,
                    titleContentColor = palette.textPrimary,
                    textContentColor = palette.textSecondary,
                    title = { Text("Eliminar apunte") },
                    text = { Text("Esta acción borra tu publicación de forma permanente.") },
                    confirmButton = {
                        Button(
                            onClick = {
                                viewModel.deletePost(post.id)
                                deleteConfirmPost = null
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.danger,
                                contentColor = palette.onAccent
                            )
                        ) {
                            Text("Eliminar")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { deleteConfirmPost = null }) {
                            Text("Cancelar")
                        }
                    }
                )
            }

            imageViewerPayload?.let { payload ->
                ImageViewerDialog(
                    images = payload.images,
                    initialIndex = payload.index,
                    onSaveToDevice = { src -> viewModel.saveImageToDevice(src) },
                    onShareImage = { src -> viewModel.shareImage(src, "Compartido desde Vigilia") },
                    onDismiss = { imageViewerPayload = null }
                )
            }

            profileRequestServiceTarget?.let { service ->
                RequestRitualSheet(
                    service = service,
                    onSubmit = { note ->
                        viewModel.requestRitualService(service, note) {
                            profileRequestServiceTarget = null
                        }
                    },
                    onDismiss = { profileRequestServiceTarget = null }
                )
            }
        }
    }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PublicUserPlaceholderScreen(
    isLoading: Boolean,
    title: String,
    message: String,
    onBack: () -> Unit
) {
    val palette = LocalVigiliaPalette.current
    BackHandler(onBack = onBack)
    Scaffold(
        containerColor = palette.bg,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = palette.bg,
                    titleContentColor = palette.textPrimary,
                    navigationIconContentColor = palette.textPrimary
                ),
                title = {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("placeholder_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Volver"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = palette.accent,
                        strokeWidth = 3.dp,
                        modifier = Modifier.testTag("public_user_loading_indicator")
                    )
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.PersonOff,
                        contentDescription = null,
                        tint = palette.textSecondary,
                        modifier = Modifier.size(48.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = onBack,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent
                        ),
                        modifier = Modifier.testTag("public_user_not_found_back_button")
                    ) {
                        Text("Volver")
                    }
                }
            }
        }
    }
}

