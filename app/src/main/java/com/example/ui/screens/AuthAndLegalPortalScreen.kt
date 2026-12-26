package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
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
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.data.local.UserProfileEntity
import com.example.ui.components.FitLifeCard
import com.example.ui.components.SingleLineButtonText
import com.example.ui.theme.*
import com.example.viewmodel.FitLifeViewModel
import kotlinx.coroutines.delay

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
    var credentialManager by remember(context) { mutableStateOf<CredentialManager?>(null) }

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

    // Wait for initial window surface sync before creating CredentialManager and checking existing Firebase auth session
    LaunchedEffect(Unit) {
        delay(300L)
        val cm = credentialManager ?: CredentialManager.create(context).also { credentialManager = it }
        if (!profile.isLoggedIn && onCloseLegalOverlay == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = cm,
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

    val responsive = LocalFitLifeResponsive.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .fitLifeAtmosphereBackground()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = responsive.screenPadding, vertical = 16.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            bannerMessage?.let { msg ->
                Surface(
                    color = FitLifeTheme.colors.surfaceRaised,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(0.65.dp, FitLifeTheme.colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            msg,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = { viewModel.clearBanner() },
                            modifier = Modifier.heightIn(min = 44.dp)
                        ) {
                            SingleLineButtonText("Dismiss")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Clean Luxury Brand Header
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    shadowElevation = 6.dp,
                    color = FitSurfaceLight,
                    border = BorderStroke(0.65.dp, FitLifeTheme.colors.border),
                    modifier = Modifier.size(68.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(R.drawable.img_fitlife_brand_logo)
                                .size(192)
                                .crossfade(false)
                                .build(),
                            contentDescription = "FitLife Logo",
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(6.dp),
                            contentScale = ContentScale.Fit
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        "FitLife",
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        "Eat Better. Move Better. Live Better.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = FitLifeTheme.colors.accentForText,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Atmospheric Hero Banner with High-Contrast Scrim
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(RoundedCornerShape(24.dp))
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(R.drawable.img_hero_wellness_1796412854343)
                        .size(960, 540)
                        .crossfade(false)
                        .build(),
                    contentDescription = "FitLife Wellness Sanctuary",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Transparent,
                                    FitBgDark.copy(alpha = 0.35f),
                                    FitBgDark.copy(alpha = 0.88f)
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
                        color = FitTextPrimaryDark
                    )
                    Text(
                        "Workouts, nutrition & daily habits synced cleanly.",
                        style = MaterialTheme.typography.bodySmall,
                        color = FitTextSecondaryDark
                    )
                }
            }

            // Primary Focused Auth Card (High Contrast, Single Legal Consent Block)
            FitLifeCard(
                raised = true,
                contentPadding = PaddingValues(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Welcome to FitLife",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Sign in with Google for seamless cloud backup across all your devices.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }

                    errorMessage?.let { err ->
                        Surface(
                            color = FitLifeTheme.colors.error.copy(alpha = 0.14f),
                            border = BorderStroke(0.65.dp, FitLifeTheme.colors.error.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                err,
                                color = FitLifeTheme.colors.error,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    // Primary Google Auth Button (54dp height, single-row, crisp contrast)
                    Button(
                        onClick = {
                            if (!acceptedLegal) {
                                errorMessage = "Please agree to the Privacy Policy and Terms of Service before continuing."
                                return@Button
                            }
                            errorMessage = null
                            isGoogleLoading = true
                            val cm = credentialManager ?: CredentialManager.create(context).also { credentialManager = it }
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = cm,
                                onAuthSuccess = { firebaseUser, resolvedGoogleName ->
                                    isGoogleLoading = false
                                    viewModel.completeGoogleSignIn(
                                        uid = firebaseUser.uid,
                                        displayName = resolvedGoogleName ?: firebaseUser.displayName,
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
                            containerColor = FitLifeTheme.colors.accent,
                            contentColor = FitLifeTheme.colors.onAccent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("google_sign_in_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            if (isGoogleLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = FitLifeTheme.colors.onAccent,
                                    strokeWidth = 2.5.dp
                                )
                                Spacer(Modifier.width(12.dp))
                                SingleLineButtonText(
                                    text = "Signing in...",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            } else {
                                Surface(
                                    shape = CircleShape,
                                    color = FitSurfaceLight,
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        GoogleGEmblem(modifier = Modifier.size(18.dp))
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                SingleLineButtonText(
                                    text = "Continue with Google",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                        }
                    }

                    // Single Clean Consent Checkbox + Single Non-Duplicated Legal Link Row
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { acceptedLegal = !acceptedLegal }
                                .padding(vertical = 2.dp)
                        ) {
                            Checkbox(
                                checked = acceptedLegal,
                                onCheckedChange = { acceptedLegal = it },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = FitLifeTheme.colors.accent,
                                    checkmarkColor = FitLifeTheme.colors.onAccent
                                ),
                                modifier = Modifier.testTag("login_accept_legal_checkbox")
                            )
                            Text(
                                text = "I agree to FitLife's Privacy Policy and Terms of Service.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            TextButton(
                                onClick = { activeLegalPage = LegalDocumentPage.PRIVACY_POLICY },
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .testTag("login_privacy_page_button")
                            ) {
                                Text(
                                    text = "Privacy Policy",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = FitLifeTheme.colors.accentForText,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            Text(
                                text = "•",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(
                                onClick = { activeLegalPage = LegalDocumentPage.TERMS_OF_SERVICE },
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .testTag("login_terms_page_button")
                            ) {
                                Text(
                                    text = "Terms of Service",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = FitLifeTheme.colors.accentForText,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = FitLifeTheme.colors.border)

                    // Discreet Toggle for Email / Sample / Offline Sign-In
                    TextButton(
                        onClick = {
                            showOtherSignInOptions = !showOtherSignInOptions
                            errorMessage = null
                        },
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .testTag("toggle_other_signin_options")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (showOtherSignInOptions) "Hide email & offline options" else "More sign-in options",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = FitLifeTheme.colors.accentForText,
                                maxLines = 1,
                                softWrap = false
                            )
                            Icon(
                                imageVector = if (showOtherSignInOptions) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = FitLifeTheme.colors.accentForText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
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
                                    label = { SingleLineButtonText("Email Login") },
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
                                    label = { SingleLineButtonText("Create Account") },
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
                                    shape = RoundedCornerShape(16.dp),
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
                                shape = RoundedCornerShape(16.dp),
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
                                shape = RoundedCornerShape(16.dp),
                                trailingIcon = {
                                    IconButton(
                                        onClick = { passwordVisible = !passwordVisible },
                                        modifier = Modifier.size(48.dp)
                                    ) {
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
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("login_submit_button")
                            ) {
                                SingleLineButtonText(if (isSignUpMode) "Create Local Account" else "Sign In with Email")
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
                                    shape = RoundedCornerShape(16.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 44.dp)
                                        .testTag("login_sample_button")
                                ) {
                                    SingleLineButtonText("Sample Login")
                                }
                                OutlinedButton(
                                    onClick = {
                                        errorMessage = null
                                        viewModel.continueAsGuest(
                                            acceptedTermsAndPrivacy = acceptedLegal,
                                            onError = { errorMessage = it }
                                        )
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 44.dp)
                                        .testTag("login_guest_button")
                                ) {
                                    SingleLineButtonText("Offline Mode")
                                }
                            }
                        }
                    }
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
                                Text("You have full control in Profile & Settings to export your activity and nutrition reports, clear all logged health and activity history while keeping your profile (Delete Data), or permanently erase your account and all local and cloud records (Delete Account).")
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
                                Text("FitLife operates offline-first and optionally syncs with your Google Account when signed in. You can export reports or delete your data anytime from Profile & Settings.")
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
                                    "Tap the red button below to immediately and irreversibly erase your FitLife account profile, credentials, synced cloud profile and daily logs, and all saved health, nutrition, workout, weight, body measurement, fasting, water, sleep, and habit records."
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

            if (showDeletionTabs) {
                item {
                    val urlChecks by viewModel.legalUrlChecks.collectAsState()
                    GithubPlayConsoleUrlsCard(
                        profile = profile,
                        activePage = page,
                        urlChecks = urlChecks,
                        onSaveUrls = { owner, repo, privacy, terms, deleteAcc, deleteData ->
                            viewModel.updateGithubLegalUrls(
                                githubUsernameOrOrg = owner,
                                githubRepoName = repo,
                                privacyPolicyUrl = privacy,
                                termsOfServiceUrl = terms,
                                deleteAccountUrl = deleteAcc,
                                deleteDataUrl = deleteData
                            )
                        },
                        onVerifyUrls = { map -> viewModel.verifyLegalUrlsReachable(map) },
                        onClearUrls = { viewModel.clearSavedLegalUrls() },
                        onShowBanner = { msg -> viewModel.showBanner(msg) }
                    )
                }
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

private fun isLegacyDeadLegalUrl(url: String): Boolean {
    val lower = url.trim().lowercase()
    return lower.contains("fyzapptech.github.io") || lower.contains("example.com")
}

@Composable
private fun GithubPlayConsoleUrlsCard(
    profile: UserProfileEntity,
    activePage: LegalDocumentPage,
    urlChecks: Map<String, com.example.viewmodel.LegalUrlCheckResult>,
    onSaveUrls: (
        owner: String,
        repo: String,
        privacy: String,
        terms: String,
        deleteAccount: String,
        deleteData: String
    ) -> Unit,
    onVerifyUrls: (Map<String, String>) -> Unit,
    onClearUrls: () -> Unit,
    onShowBanner: (String) -> Unit
) {
    val context = LocalContext.current

    // Automatically strip old broken placeholder URLs from any previously saved profile
    val savedOwner = profile.githubUsernameOrOrg.trim().takeUnless { it.equals("fyzapptech", ignoreCase = true) }.orEmpty()
    val savedRepo = if (savedOwner.isBlank()) "" else profile.githubRepoName.trim()
    val savedPrivacy = profile.privacyPolicyUrl.trim().takeUnless { isLegacyDeadLegalUrl(it) }.orEmpty()
    val savedTerms = profile.termsOfServiceUrl.trim().takeUnless { isLegacyDeadLegalUrl(it) }.orEmpty()
    val savedDeleteAccount = profile.deleteAccountUrl.trim().takeUnless { isLegacyDeadLegalUrl(it) }.orEmpty()
    val savedDeleteData = profile.deleteDataUrl.trim().takeUnless { isLegacyDeadLegalUrl(it) }.orEmpty()

    LaunchedEffect(profile.privacyPolicyUrl, profile.deleteAccountUrl, profile.deleteDataUrl, profile.githubUsernameOrOrg) {
        if (
            profile.githubUsernameOrOrg.equals("fyzapptech", ignoreCase = true) ||
            isLegacyDeadLegalUrl(profile.privacyPolicyUrl) ||
            isLegacyDeadLegalUrl(profile.deleteAccountUrl) ||
            isLegacyDeadLegalUrl(profile.deleteDataUrl)
        ) {
            onClearUrls()
        }
    }

    val hasAnyConfiguredUrl = savedPrivacy.isNotBlank() || savedDeleteAccount.isNotBlank() || savedDeleteData.isNotBlank()
    var showEditor by remember(hasAnyConfiguredUrl) { mutableStateOf(!hasAnyConfiguredUrl) }
    var ownerInput by remember(savedOwner) { mutableStateOf(savedOwner) }
    var repoInput by remember(savedRepo) { mutableStateOf(savedRepo) }
    var privacyInput by remember(savedPrivacy) { mutableStateOf(savedPrivacy) }
    var termsInput by remember(savedTerms) { mutableStateOf(savedTerms) }
    var deleteAccountInput by remember(savedDeleteAccount) { mutableStateOf(savedDeleteAccount) }
    var deleteDataInput by remember(savedDeleteData) { mutableStateOf(savedDeleteData) }

    val cleanOwner = ownerInput.trim()
        .removePrefix("https://")
        .removePrefix("http://")
        .removePrefix("www.")
        .removePrefix("github.com/")
        .substringBefore(".github.io")
        .substringBefore("/")
        .removePrefix("@")
        .lowercase()
    val cleanRepo = repoInput.trim()
        .removePrefix("https://")
        .removePrefix("http://")
        .removePrefix("www.")
        .removePrefix("github.com/")
        .trim('/')
        .removeSuffix(".git")
        .let { if (it.contains("/")) it.substringAfterLast("/") else it }
    val previewBase = if (cleanOwner.isNotBlank() && cleanRepo.isNotBlank()) {
        if (cleanRepo.equals("$cleanOwner.github.io", ignoreCase = true)) {
            "https://$cleanOwner.github.io"
        } else {
            "https://$cleanOwner.github.io/$cleanRepo"
        }
    } else {
        ""
    }

    fun copyUrl(label: String, url: String) {
        if (url.isBlank()) {
            onShowBanner("Set your live GitHub Pages URL first.")
            return
        }
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, url))
        onShowBanner("$label copied to clipboard.")
    }

    fun openUrl(url: String) {
        if (url.isBlank()) {
            onShowBanner("Set your live GitHub Pages URL first.")
            return
        }
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        }.onFailure {
            onShowBanner("Could not open browser for URL.")
        }
    }

    FitLifeCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("github_play_console_urls_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Play Console Legal & Deletion URLs",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (hasAnyConfiguredUrl) {
                            "Verify HTTP 200 OK before pasting into Google Play Console"
                        } else {
                            "Old 404 placeholder URLs removed. Enter your live GitHub Pages repo or HTTPS URLs below."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = { showEditor = !showEditor },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("toggle_github_url_editor")
                ) {
                    SingleLineButtonText(if (showEditor) "Hide" else "Edit URLs")
                }
            }

            if (hasAnyConfiguredUrl) {
                GithubUrlActionRow(
                    label = "Privacy Policy URL",
                    url = savedPrivacy,
                    status = urlChecks["privacy"],
                    highlighted = activePage == LegalDocumentPage.PRIVACY_POLICY,
                    onCopy = { copyUrl("Privacy Policy URL", savedPrivacy) },
                    onOpen = { openUrl(savedPrivacy) },
                    testTagPrefix = "privacy_policy_url"
                )
                GithubUrlActionRow(
                    label = "Delete Account URL",
                    url = savedDeleteAccount,
                    status = urlChecks["delete_account"],
                    highlighted = activePage == LegalDocumentPage.DELETE_ACCOUNT,
                    onCopy = { copyUrl("Delete Account URL", savedDeleteAccount) },
                    onOpen = { openUrl(savedDeleteAccount) },
                    testTagPrefix = "delete_account_url"
                )
                GithubUrlActionRow(
                    label = "Delete Data URL",
                    url = savedDeleteData,
                    status = urlChecks["delete_data"],
                    highlighted = activePage == LegalDocumentPage.DELETE_DATA,
                    onCopy = { copyUrl("Delete Data URL", savedDeleteData) },
                    onOpen = { openUrl(savedDeleteData) },
                    testTagPrefix = "delete_data_url"
                )
                GithubUrlActionRow(
                    label = "Terms of Service URL",
                    url = savedTerms,
                    status = urlChecks["terms"],
                    highlighted = activePage == LegalDocumentPage.TERMS_OF_SERVICE,
                    onCopy = { copyUrl("Terms of Service URL", savedTerms) },
                    onOpen = { openUrl(savedTerms) },
                    testTagPrefix = "terms_of_service_url"
                )

                val isChecking = urlChecks.values.any { it.isChecking }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            onVerifyUrls(
                                mapOf(
                                    "privacy" to savedPrivacy,
                                    "delete_account" to savedDeleteAccount,
                                    "delete_data" to savedDeleteData,
                                    "terms" to savedTerms
                                )
                            )
                        },
                        enabled = !isChecking,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("verify_legal_urls_button")
                    ) {
                        Icon(Icons.Default.Verified, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        SingleLineButtonText(if (isChecking) "Checking..." else "Verify 200 OK")
                    }
                    OutlinedButton(
                        onClick = {
                            onClearUrls()
                            ownerInput = ""
                            repoInput = ""
                            privacyInput = ""
                            termsInput = ""
                            deleteAccountInput = ""
                            deleteDataInput = ""
                            showEditor = true
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("clear_legal_urls_button")
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        SingleLineButtonText("Clear")
                    }
                }
            }

            AnimatedVisibility(visible = showEditor) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    Text(
                        text = "Option A — GitHub Pages Auto-Builder (push repo to GitHub & enable Settings → Pages first to avoid 404):",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = ownerInput,
                        onValueChange = { ownerInput = it },
                        label = { Text("Your GitHub Username / Org") },
                        placeholder = { Text("e.g. yourusername") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("github_owner_input")
                    )
                    OutlinedTextField(
                        value = repoInput,
                        onValueChange = { repoInput = it },
                        label = { Text("Exact GitHub Repo Name (case-sensitive)") },
                        placeholder = { Text("e.g. FitLife") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("github_repo_input")
                    )
                    if (previewBase.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                privacyInput = "$previewBase/privacy-policy.html"
                                termsInput = "$previewBase/terms-of-service.html"
                                deleteAccountInput = "$previewBase/delete-account.html"
                                deleteDataInput = "$previewBase/delete-data.html"
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("fill_github_pages_urls_button")
                        ) {
                            Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            SingleLineButtonText("Fill GitHub Pages URLs")
                        }
                    }

                    Text(
                        text = "Option B — Or paste your exact working HTTPS URLs directly:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = privacyInput,
                        onValueChange = { privacyInput = it },
                        label = { Text("Privacy Policy URL") },
                        placeholder = { Text("https://.../privacy-policy.html") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("privacy_url_input")
                    )
                    OutlinedTextField(
                        value = deleteAccountInput,
                        onValueChange = { deleteAccountInput = it },
                        label = { Text("Delete Account URL") },
                        placeholder = { Text("https://.../delete-account.html") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("delete_account_url_input")
                    )
                    OutlinedTextField(
                        value = deleteDataInput,
                        onValueChange = { deleteDataInput = it },
                        label = { Text("Delete Data URL") },
                        placeholder = { Text("https://.../delete-data.html") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("delete_data_url_input")
                    )
                    OutlinedTextField(
                        value = termsInput,
                        onValueChange = { termsInput = it },
                        label = { Text("Terms of Service URL") },
                        placeholder = { Text("https://.../terms-of-service.html") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("terms_url_input")
                    )

                    Button(
                        onClick = {
                            val finalPrivacy = privacyInput.trim().ifBlank { if (previewBase.isNotBlank()) "$previewBase/privacy-policy.html" else "" }
                            val finalTerms = termsInput.trim().ifBlank { if (previewBase.isNotBlank()) "$previewBase/terms-of-service.html" else "" }
                            val finalDeleteAccount = deleteAccountInput.trim().ifBlank { if (previewBase.isNotBlank()) "$previewBase/delete-account.html" else "" }
                            val finalDeleteData = deleteDataInput.trim().ifBlank { if (previewBase.isNotBlank()) "$previewBase/delete-data.html" else "" }
                            if (finalPrivacy.isBlank() && finalDeleteAccount.isBlank() && finalDeleteData.isBlank()) {
                                onShowBanner("Enter your GitHub username & repo name, or paste your live HTTPS URLs.")
                                return@Button
                            }
                            onSaveUrls(
                                cleanOwner,
                                cleanRepo,
                                finalPrivacy,
                                finalTerms,
                                finalDeleteAccount,
                                finalDeleteData
                            )
                            showEditor = false
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("save_github_urls_button")
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        SingleLineButtonText("Save Live URLs")
                    }
                }
            }
        }
    }
}

@Composable
private fun GithubUrlActionRow(
    label: String,
    url: String,
    status: com.example.viewmodel.LegalUrlCheckResult?,
    highlighted: Boolean,
    onCopy: () -> Unit,
    onOpen: () -> Unit,
    testTagPrefix: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (highlighted) {
            FitLifeTheme.colors.accentGlow
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        },
        border = BorderStroke(
            width = if (highlighted) 1.dp else 0.65.dp,
            color = if (highlighted) FitLifeTheme.colors.accent else FitLifeTheme.colors.border
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (highlighted) FitLifeTheme.colors.accentForText else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = url.ifBlank { "Not configured yet" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                status?.let { check ->
                    Text(
                        text = check.message,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = when {
                            check.isChecking -> MaterialTheme.colorScheme.onSurfaceVariant
                            check.isReachable -> FitLifeTheme.colors.accentForText
                            else -> MaterialTheme.colorScheme.error
                        }
                    )
                }
            }
            IconButton(
                onClick = onCopy,
                enabled = url.isNotBlank(),
                modifier = Modifier.testTag("${testTagPrefix}_copy_button")
            ) {
                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = "Copy $label",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = onOpen,
                enabled = url.isNotBlank(),
                modifier = Modifier.testTag("${testTagPrefix}_open_button")
            ) {
                Icon(
                    imageVector = Icons.Default.OpenInNew,
                    contentDescription = "Open $label",
                    tint = FitLifeTheme.colors.accentForText,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

