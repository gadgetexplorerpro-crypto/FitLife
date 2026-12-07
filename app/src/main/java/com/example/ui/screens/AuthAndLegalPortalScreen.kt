package com.example.ui.screens

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.data.local.UserProfileEntity
import com.example.ui.theme.CoralTertiary
import com.example.ui.theme.GoogleBlue
import com.example.ui.theme.GoogleGreen
import com.example.ui.theme.GoogleRed
import com.example.ui.theme.GoogleYellow
import com.example.viewmodel.FitLifeViewModel

enum class LegalDocumentPage {
    NONE,
    PRIVACY_POLICY,
    TERMS_OF_SERVICE,
    DELETE_ACCOUNT,
    DELETE_DATA
}

@Composable
private fun GoogleGEmblem(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(20.dp)) {
        val strokeWidth = size.minDimension * 0.22f
        val inset = strokeWidth / 2f
        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
        val topLeft = Offset(inset, inset)

        drawArc(
            color = GoogleRed,
            startAngle = -145f,
            sweepAngle = 105f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        drawArc(
            color = GoogleYellow,
            startAngle = 140f,
            sweepAngle = 75f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        drawArc(
            color = GoogleGreen,
            startAngle = 40f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        drawArc(
            color = GoogleBlue,
            startAngle = -5f,
            sweepAngle = 50f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        drawLine(
            color = GoogleBlue,
            start = Offset(size.width * 0.52f, size.height * 0.5f),
            end = Offset(size.width * 0.94f, size.height * 0.5f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Butt
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthAndLegalPortalScreen(
    viewModel: FitLifeViewModel,
    initialLegalPage: LegalDocumentPage = LegalDocumentPage.NONE,
    onCloseLegalOverlay: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val profile by viewModel.userProfile.collectAsState()
    val bannerMessage by viewModel.statusBannerMessage.collectAsState()
    var activeLegalPage by remember(initialLegalPage) { mutableStateOf(initialLegalPage) }

    if (activeLegalPage != LegalDocumentPage.NONE) {
        BackHandler {
            if (onCloseLegalOverlay != null) {
                onCloseLegalOverlay()
            } else {
                activeLegalPage = LegalDocumentPage.NONE
            }
        }
        LegalAndDeletionDocumentScreen(
            page = activeLegalPage,
            profile = profile,
            viewModel = viewModel,
            showDeletionTabs = onCloseLegalOverlay != null,
            onNavigatePage = { activeLegalPage = it },
            onBack = {
                if (onCloseLegalOverlay != null) {
                    onCloseLegalOverlay()
                } else {
                    activeLegalPage = LegalDocumentPage.NONE
                }
            }
        )
        return
    }

    var showOtherSignInOptions by remember { mutableStateOf(false) }
    var isSignUpMode by remember { mutableStateOf(false) }
    var nameInput by remember(profile.name) { mutableStateOf(profile.name) }
    var emailInput by remember(profile.email) { mutableStateOf(profile.email.ifBlank { "user@fitlife.app" }) }
    var passwordInput by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var acceptedLegal by remember(profile.acceptedTermsAndPrivacy) { mutableStateOf(profile.acceptedTermsAndPrivacy || true) }
    var isGoogleLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Attempt silent Google auto sign-in on startup if user was previously authorized
    LaunchedEffect(Unit) {
        if (!profile.isLoggedIn && onCloseLegalOverlay == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { firebaseUser ->
                    viewModel.completeGoogleSignIn(
                        uid = firebaseUser.uid,
                        displayName = firebaseUser.displayName,
                        email = firebaseUser.email,
                        acceptedTermsAndPrivacy = true,
                        onError = { errorMessage = it }
                    )
                },
                onUnauthenticated = { },
                scope = scope
            )
        }
    }

    val primaryGlow = MaterialTheme.colorScheme.primary
    val secondaryGlow = MaterialTheme.colorScheme.secondary
    val bgTop = MaterialTheme.colorScheme.background
    val bgBottom = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(bgTop, bgBottom, bgTop)))
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(primaryGlow.copy(alpha = 0.16f), primaryGlow.copy(alpha = 0f)),
                        center = Offset(size.width * 0.85f, size.height * 0.12f),
                        radius = size.width * 0.7f
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.12f),
                    radius = size.width * 0.7f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(secondaryGlow.copy(alpha = 0.12f), secondaryGlow.copy(alpha = 0f)),
                        center = Offset(size.width * 0.15f, size.height * 0.85f),
                        radius = size.width * 0.65f
                    ),
                    center = Offset(size.width * 0.15f, size.height * 0.85f),
                    radius = size.width * 0.65f
                )
            }
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            bannerMessage?.let { msg ->
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            msg,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { viewModel.clearBanner() }) {
                            Text("Dismiss")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Clean Luxury Brand Header
            Surface(
                shape = CircleShape,
                tonalElevation = 6.dp,
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.size(72.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Image(
                        painter = painterResource(id = R.drawable.img_fitlife_logo_1796412850443),
                        contentDescription = "FitLife Emblem",
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    "FitLife",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    "Eat Better. Move Better. Live Better.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center
                )
            }

            // Atmospheric Editorial Hero Frame
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
                    .clip(RoundedCornerShape(28.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_wellness_1796412854343),
                    contentDescription = "FitLife Wellness Journey",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.background.copy(alpha = 0.05f),
                                    MaterialTheme.colorScheme.background.copy(alpha = 0.35f),
                                    MaterialTheme.colorScheme.background.copy(alpha = 0.88f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        "Your Daily Health Sanctuary",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        "Nutrition, training & recovery synced cleanly.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Primary Focused Google Auth Card
            Surface(
                shape = RoundedCornerShape(28.dp),
                tonalElevation = 4.dp,
                shadowElevation = 2.dp,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "Welcome to FitLife",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        "Sign in once with Google for instant cloud backup across devices.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    errorMessage?.let { err ->
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                err,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    // Premium Google Auth Button
                    Button(
                        onClick = {
                            if (!acceptedLegal) {
                                errorMessage = "Please agree to the Privacy Policy and Terms of Service below before continuing."
                                return@Button
                            }
                            errorMessage = null
                            isGoogleLoading = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = { firebaseUser ->
                                    isGoogleLoading = false
                                    viewModel.completeGoogleSignIn(
                                        uid = firebaseUser.uid,
                                        displayName = firebaseUser.displayName,
                                        email = firebaseUser.email,
                                        acceptedTermsAndPrivacy = acceptedLegal,
                                        onError = { errorMessage = it }
                                    )
                                },
                                onAuthError = { msg ->
                                    isGoogleLoading = false
                                    errorMessage = msg
                                },
                                scope = scope,
                                onAuthCancelled = {
                                    isGoogleLoading = false
                                }
                            )
                        },
                        enabled = !isGoogleLoading,
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("google_sign_in_button")
                    ) {
                        if (isGoogleLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.5.dp
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                "Signing in with Google...",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        } else {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    GoogleGEmblem()
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(
                                "Continue with Google",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    // Subtle Consent Checkbox
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(
                            checked = acceptedLegal,
                            onCheckedChange = { acceptedLegal = it },
                            modifier = Modifier.testTag("login_accept_legal_checkbox")
                        )
                        Text(
                            "I agree to the Privacy Policy & Terms of Service",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                    // Discreet toggle for Local / Sample Sign-In (keeps main view calm and spacious)
                    TextButton(
                        onClick = {
                            showOtherSignInOptions = !showOtherSignInOptions
                            errorMessage = null
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("toggle_other_signin_options")
                    ) {
                        Text(
                            if (showOtherSignInOptions) "Hide email & sample options" else "Use email or sample account",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            if (showOtherSignInOptions) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    AnimatedVisibility(
                        visible = showOtherSignInOptions,
                        enter = fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = !isSignUpMode,
                                    onClick = {
                                        isSignUpMode = false
                                        errorMessage = null
                                    },
                                    label = { Text("Email Login") },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("auth_mode_login_chip")
                                )
                                FilterChip(
                                    selected = isSignUpMode,
                                    onClick = {
                                        isSignUpMode = true
                                        errorMessage = null
                                    },
                                    label = { Text("Create Account") },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("auth_mode_signup_chip")
                                )
                            }

                            if (isSignUpMode) {
                                OutlinedTextField(
                                    value = nameInput,
                                    onValueChange = { nameInput = it },
                                    label = { Text("Full Name") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("login_name_input")
                                )
                            }

                            OutlinedTextField(
                                value = emailInput,
                                onValueChange = { emailInput = it },
                                label = { Text("Email Address") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_email_input")
                            )

                            OutlinedTextField(
                                value = passwordInput,
                                onValueChange = { passwordInput = it },
                                label = { Text("Password (6+ chars)") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                trailingIcon = {
                                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                        Icon(
                                            if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = "Toggle password visibility"
                                        )
                                    }
                                },
                                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_password_input")
                            )

                            FilledTonalButton(
                                onClick = {
                                    errorMessage = null
                                    viewModel.authenticateUser(
                                        name = nameInput,
                                        email = emailInput,
                                        passwordPlain = passwordInput,
                                        isSignUp = isSignUpMode,
                                        acceptedTermsAndPrivacy = acceptedLegal,
                                        onError = { errorMessage = it }
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("login_submit_button")
                            ) {
                                Text(if (isSignUpMode) "Create Local Account" else "Sign In with Email")
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        errorMessage = null
                                        viewModel.signInWithSample(
                                            acceptedTermsAndPrivacy = acceptedLegal,
                                            onError = { errorMessage = it }
                                        )
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("login_sample_button")
                                ) {
                                    Text("Sample Login")
                                }
                                OutlinedButton(
                                    onClick = {
                                        errorMessage = null
                                        viewModel.continueAsGuest(
                                            acceptedTermsAndPrivacy = acceptedLegal,
                                            onError = { errorMessage = it }
                                        )
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("login_guest_button")
                                ) {
                                    Text("Offline Mode")
                                }
                            }
                        }
                    }
                }
            }

            // Minimal Legal Footer (Privacy Policy & Terms of Service only)
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                TextButton(
                    onClick = { activeLegalPage = LegalDocumentPage.PRIVACY_POLICY },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("login_privacy_page_button")
                ) {
                    Text(
                        "Privacy Policy",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    "•",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                TextButton(
                    onClick = { activeLegalPage = LegalDocumentPage.TERMS_OF_SERVICE },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("login_terms_page_button")
                ) {
                    Text(
                        "Terms of Service",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LegalAndDeletionDocumentScreen(
    page: LegalDocumentPage,
    profile: UserProfileEntity,
    viewModel: FitLifeViewModel,
    showDeletionTabs: Boolean = true,
    onNavigatePage: (LegalDocumentPage) -> Unit,
    onBack: () -> Unit
) {
    val bannerMessage by viewModel.statusBannerMessage.collectAsState()
    var showConfirmDeleteDataDialog by remember { mutableStateOf(false) }
    var showConfirmDeleteAccountDialog by remember { mutableStateOf(false) }

    val pageTitle = when (page) {
        LegalDocumentPage.PRIVACY_POLICY -> "Privacy Policy"
        LegalDocumentPage.TERMS_OF_SERVICE -> "Terms of Service"
        LegalDocumentPage.DELETE_ACCOUNT -> "Delete Account"
        LegalDocumentPage.DELETE_DATA -> "Delete Data"
        LegalDocumentPage.NONE -> "Legal"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("FitLife – $pageTitle", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("legal_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            bannerMessage?.let { msg ->
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                msg,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { viewModel.clearBanner() }) {
                                Text("Dismiss")
                            }
                        }
                    }
                }
            }

            // Switcher tabs: only Privacy Policy & Terms of Service from Login page; all tabs inside Profile & Settings
            item {
                ScrollableTabRow(
                    selectedTabIndex = when (page) {
                        LegalDocumentPage.PRIVACY_POLICY -> 0
                        LegalDocumentPage.TERMS_OF_SERVICE -> 1
                        LegalDocumentPage.DELETE_DATA -> if (showDeletionTabs) 2 else 0
                        LegalDocumentPage.DELETE_ACCOUNT -> if (showDeletionTabs) 3 else 0
                        else -> 0
                    },
                    edgePadding = 4.dp
                ) {
                    Tab(
                        selected = page == LegalDocumentPage.PRIVACY_POLICY,
                        onClick = { onNavigatePage(LegalDocumentPage.PRIVACY_POLICY) },
                        text = { Text("Privacy Policy") }
                    )
                    Tab(
                        selected = page == LegalDocumentPage.TERMS_OF_SERVICE,
                        onClick = { onNavigatePage(LegalDocumentPage.TERMS_OF_SERVICE) },
                        text = { Text("Terms of Service") }
                    )
                    if (showDeletionTabs) {
                        Tab(
                            selected = page == LegalDocumentPage.DELETE_DATA,
                            onClick = { onNavigatePage(LegalDocumentPage.DELETE_DATA) },
                            text = { Text("Delete Data") }
                        )
                        Tab(
                            selected = page == LegalDocumentPage.DELETE_ACCOUNT,
                            onClick = { onNavigatePage(LegalDocumentPage.DELETE_ACCOUNT) },
                            text = { Text("Delete Account") }
                        )
                    }
                }
            }

            // Document Content based on active page
            when (page) {
                LegalDocumentPage.PRIVACY_POLICY -> {
                    item {
                        Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("FitLife Privacy Policy", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                Text("Effective Date: December 4, 2026 • App: FitLife", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Text("1. Local-First Data Storage & Cloud Sync", fontWeight = FontWeight.Bold)
                                Text("FitLife stores your personal profile, nutrition logs, food diary, meal calendar, recipes, workout history, body measurements, water intake, fasting timers, sleep logs, and health calculator results locally on your Android device. When you sign in with Google, your profile goals and daily summaries sync securely to your private cloud account.")
                                Text("2. Information We Collect & Purpose", fontWeight = FontWeight.Bold)
                                Text("• Profile & Physiological Metrics (Age, height, weight, sex, activity level): Used to calculate BMR, TDEE, BMI, and daily macronutrient goals.\n• Camera Permission (android.permission.CAMERA): Used only when you actively open the Barcode Scanner or Nutrition Label Scanner. Images are processed in real time and never uploaded to external servers.\n• Activity Recognition (android.permission.ACTIVITY_RECOGNITION): Used only when enabled to read your device's hardware step counter sensor.\n• Foreground Location (ACCESS_FINE_LOCATION): Used only when you explicitly start an optional GPS cardio session.\n• Progress Photos: Selected via the zero-permission Android Photo Picker and kept strictly private on your device.")
                                Text("3. Third-Party Food Lookup (Open Food Facts)", fontWeight = FontWeight.Bold)
                                Text("When you scan or search a product barcode, FitLife queries the public Open Food Facts API using only the numeric EAN/UPC barcode string. No personal identifiers or account data are transmitted.")
                                Text("4. Data Sharing, Selling & Advertising", fontWeight = FontWeight.Bold)
                                Text("FitLife does not sell, rent, trade, or share your personal health or fitness data with third-party advertisers or data brokers.")
                                Text("5. Your Data Deletion & Account Deletion Rights", fontWeight = FontWeight.Bold)
                                Text("You have full control in Profile & Settings to export your data as JSON, wipe all logged health/activity data while keeping your profile (Delete Data), or permanently erase your account and all local & cloud data (Delete Account).")
                            }
                        }
                    }
                }

                LegalDocumentPage.TERMS_OF_SERVICE -> {
                    item {
                        Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("FitLife Terms of Service", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                Text("Last Updated: December 4, 2026 • FitLife", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Text("1. Medical & Nutritional Disclaimer (Important)", fontWeight = FontWeight.Bold, color = CoralTertiary)
                                Text("FitLife is an informational wellness, nutrition tracking, and fitness planning tool—NOT a medical device or licensed healthcare provider. All BMI, BMR, TDEE, body fat, hydration, intermittent fasting, and nutrient prompts are educational estimates. Always consult a qualified physician or registered dietitian before starting any diet, fasting protocol, or exercise program.")
                                Text("2. Intermittent Fasting & Exercise Safety", fontWeight = FontWeight.Bold)
                                Text("Intermittent fasting is not appropriate for minors, pregnant or breastfeeding individuals, people with a history of eating disorders, or individuals with diabetes or medical conditions without medical supervision. Stop any fast or workout immediately if you feel dizzy, faint, or unwell.")
                                Text("3. User Account & Data Responsibility", fontWeight = FontWeight.Bold)
                                Text("FitLife operates offline-first and optionally syncs with your Google Account when signed in. You can export JSON backups or delete your data anytime from Profile & Settings.")
                                Text("4. Subscriptions & Google Play Billing", fontWeight = FontWeight.Bold)
                                Text("Core tracking, 1,000+ recipes, workouts, and calculators are provided free and work offline. Optional FitLife Pro subscriptions are billed and managed through Google Play Billing and can be canceled anytime in your Google Play Store subscription settings.")
                            }
                        }
                    }
                }

                LegalDocumentPage.DELETE_DATA -> {
                    item {
                        Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("Delete User Data (Keep Account Profile)", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                Text("What gets deleted when you execute 'Delete All Activity Data':")
                                Text(
                                    "• All Food Diary entries and custom created foods\n• All personal custom recipes and custom diet plans\n• All scheduled Meal Calendar entries and Grocery List items\n• All completed Workout Sessions and Cardio/GPS logs\n• All logged Weight history and 10-site Body Measurements\n• All Water intake logs, Intermittent Fasting sessions, Step records, Sleep logs, Habit completion logs, Wellness journals, Saved Calculator history, and synced daily cloud logs."
                                )
                                Text("What is retained:")
                                Text("• Your FitLife Login session, Profile settings, and pre-bundled 1,020+ recipes and exercises remain intact so you can start fresh.")

                                Button(
                                    onClick = { showConfirmDeleteDataDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = CoralTertiary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("execute_delete_data_button")
                                ) {
                                    Icon(Icons.Default.DeleteSweep, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Delete All My Logged Health & Fitness Data Now")
                                }
                            }
                        }
                    }
                }

                LegalDocumentPage.DELETE_ACCOUNT -> {
                    item {
                        Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("Delete Account & All Data Permanently", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                Text("How Account Deletion Works:")
                                Text(
                                    "Tap the red button below to immediately and irreversibly wipe your FitLife account profile, credentials, synced cloud profile & daily logs, and all 21 local health, nutrition, workout, weight, body measurement, fasting, water, sleep, and habit tables."
                                )

                                Button(
                                    onClick = { showConfirmDeleteAccountDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("execute_delete_account_button")
                                ) {
                                    Icon(Icons.Default.PersonRemove, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Permanently Delete My Account & All Data")
                                }
                            }
                        }
                    }
                }

                LegalDocumentPage.NONE -> {}
            }
        }
    }

    if (showConfirmDeleteDataDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDeleteDataDialog = false },
            title = { Text("Confirm Delete All Activity Data?") },
            text = {
                Text("This will permanently erase all your logged meals, water, weight, body measurements, workouts, fasting sessions, steps, sleep, and habit history while keeping your login account active. This action cannot be undone.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteAllUserDataOnly()
                        showConfirmDeleteDataDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralTertiary)
                ) {
                    Text("Yes, Delete All Data")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDeleteDataDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showConfirmDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDeleteAccountDialog = false },
            title = { Text("Permanently Delete FitLife Account?") },
            text = {
                Text("This will permanently delete your FitLife account credentials, profile, cloud sync data, and 100% of your logged health, nutrition, workout, and body measurement records, and return you to the login screen. This cannot be undone.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteUserAccountPermanently()
                        showConfirmDeleteAccountDialog = false
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Permanently Delete Account")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDeleteAccountDialog = false }) { Text("Cancel") }
            }
        )
    }
}
