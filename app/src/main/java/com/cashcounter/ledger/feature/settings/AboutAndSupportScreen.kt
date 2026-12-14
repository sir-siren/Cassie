package com.cashcounter.ledger.feature.settings

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.cashcounter.ledger.BuildConfig
import com.cashcounter.ledger.R
import com.cashcounter.ledger.core.designsystem.CaisseIcons
import com.cashcounter.ledger.core.designsystem.ExpressiveMorphButton
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme
import com.cashcounter.ledger.core.designsystem.HapticStyle
import com.cashcounter.ledger.core.ui.ApplyWindowBlurBehind
import com.cashcounter.ledger.core.ui.CaisseHaptics
import com.cashcounter.ledger.core.ui.LocalBottomBarClearance
import com.cashcounter.ledger.core.ui.LocalExternalPickerGuard
import com.cashcounter.ledger.core.ui.LocalHapticsEnabled
import com.cashcounter.ledger.core.ui.RegisterBackdropBlurEffect
import com.cashcounter.ledger.core.ui.SafePlatformActions
import com.cashcounter.ledger.core.ui.ShareUtils

private enum class AboutPolicyType {
    PRIVACY_POLICY,
    TERMS_OF_USE,
    PLATFORM_RULES,
    COOKIE_POLICY,
    SUPPORT,
}

@Immutable
private data class AboutRowSpec(
    val id: String,
    val title: String,
    val testTag: String,
    val showExternalIcon: Boolean,
    val keywords: String,
    val policyType: AboutPolicyType?,
)

@Immutable
private data class OpenSourceLicenseItem(
    val id: String,
    val libraryName: String,
    val licenseName: String,
    val copyright: String,
    val summary: String,
)

private val AboutPolicyRows = listOf(
    AboutRowSpec(
        id = "privacy_policy",
        title = "Privacy Policy",
        testTag = "about_row_privacy_policy",
        showExternalIcon = true,
        keywords = "privacy offline data personal zero tracking",
        policyType = AboutPolicyType.PRIVACY_POLICY,
    ),
    AboutRowSpec(
        id = "third_party_licenses",
        title = "Third-party Licenses",
        testTag = "about_row_third_party_licenses",
        showExternalIcon = false,
        keywords = "third party open source licenses apache mit sil font",
        policyType = null,
    ),
    AboutRowSpec(
        id = "terms_of_use",
        title = "Terms of Use",
        testTag = "about_row_terms_of_use",
        showExternalIcon = true,
        keywords = "terms use mit license disclaimer responsibility",
        policyType = AboutPolicyType.TERMS_OF_USE,
    ),
    AboutRowSpec(
        id = "platform_rules",
        title = "Platform Rules",
        testTag = "about_row_platform_rules",
        showExternalIcon = true,
        keywords = "platform rules guidelines backups reconciliation biometric",
        policyType = AboutPolicyType.PLATFORM_RULES,
    ),
    AboutRowSpec(
        id = "cookie_policy",
        title = "Cookie Policy",
        testTag = "about_row_cookie_policy",
        showExternalIcon = true,
        keywords = "cookie cookies trackers analytics storage local",
        policyType = AboutPolicyType.COOKIE_POLICY,
    ),
    AboutRowSpec(
        id = "support",
        title = "Support",
        testTag = "about_row_support",
        showExternalIcon = true,
        keywords = "support help github issues bug report diagnostics",
        policyType = AboutPolicyType.SUPPORT,
    ),
)

private val ThirdPartyLicenses = listOf(
    OpenSourceLicenseItem(
        id = "caisse_mit",
        libraryName = "Caisse",
        licenseName = "MIT License",
        copyright = "Copyright (c) 2026 Caisse Contributors",
        summary = "Permission is granted, free of charge, to use, copy, modify, merge, publish, and distribute this software subject to the MIT License notice.",
    ),
    OpenSourceLicenseItem(
        id = "jetpack_compose",
        libraryName = "AndroidX Jetpack Compose & Material 3",
        licenseName = "Apache License 2.0",
        copyright = "Copyright (c) The Android Open Source Project",
        summary = "Licensed under the Apache License, Version 2.0. Used for declarative UI, Material 3 components, animations, and adaptive layouts.",
    ),
    OpenSourceLicenseItem(
        id = "androidx_room",
        libraryName = "AndroidX Room & DataStore",
        licenseName = "Apache License 2.0",
        copyright = "Copyright (c) The Android Open Source Project",
        summary = "Licensed under the Apache License, Version 2.0. Used for structured on-device ledger persistence and preference storage.",
    ),
    OpenSourceLicenseItem(
        id = "androidx_glance",
        libraryName = "AndroidX Jetpack Glance",
        licenseName = "Apache License 2.0",
        copyright = "Copyright (c) The Android Open Source Project",
        summary = "Licensed under the Apache License, Version 2.0. Powers the Material 3 Caisse Quick Register home screen widget.",
    ),
    OpenSourceLicenseItem(
        id = "androidx_nav_biometric",
        libraryName = "AndroidX NavigationEvent, Lifecycle & Biometric",
        licenseName = "Apache License 2.0",
        copyright = "Copyright (c) The Android Open Source Project",
        summary = "Licensed under the Apache License, Version 2.0. Provides predictive back navigation, lifecycle state handling, and device lock authentication.",
    ),
    OpenSourceLicenseItem(
        id = "kotlin_coroutines",
        libraryName = "Kotlin Standard Library & Coroutines",
        licenseName = "Apache License 2.0",
        copyright = "Copyright (c) JetBrains s.r.o.",
        summary = "Licensed under the Apache License, Version 2.0. Used for asynchronous background processing and reactive state flows.",
    ),
    OpenSourceLicenseItem(
        id = "google_sans_flex",
        libraryName = "Google Sans Flex Typography",
        licenseName = "SIL Open Font License 1.1",
        copyright = "Copyright (c) Google LLC",
        summary = "Licensed under the SIL Open Font License, Version 1.1. Bundled locally for crisp tabular numbers and multi-weight typography.",
    ),
)

private val PolicySheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
private val ActionButtonShape = RoundedCornerShape(14.dp)
private val LicenseCardShape = RoundedCornerShape(14.dp)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutAndSupportScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val palette = ExpressiveTheme.palette
    val context = LocalContext.current
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val pickerGuard = LocalExternalPickerGuard.current
    val bottomClearance = LocalBottomBarClearance.current

    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showingLicenses by rememberSaveable { mutableStateOf(false) }
    var activePolicyName by rememberSaveable { mutableStateOf<String?>(null) }

    val activePolicy = remember(activePolicyName) {
        activePolicyName?.let { name -> AboutPolicyType.entries.firstOrNull { it.name == name } }
    }

    fun handleBack() {
        when {
            activePolicyName != null -> activePolicyName = null
            searchExpanded -> {
                searchExpanded = false
                searchQuery = ""
            }
            showingLicenses -> showingLicenses = false
            else -> onBack()
        }
    }

    val backEventState = rememberNavigationEventState(currentInfo = NavigationEventInfo.None)
    NavigationBackHandler(
        state = backEventState,
        isBackEnabled = true,
        onBackCompleted = ::handleBack,
    )

    val trimmedQuery = searchQuery.trim()
    val filteredRows = remember(trimmedQuery) {
        if (trimmedQuery.isEmpty()) {
            AboutPolicyRows
        } else {
            AboutPolicyRows.filter { row ->
                row.title.contains(trimmedQuery, ignoreCase = true) ||
                    row.keywords.contains(trimmedQuery, ignoreCase = true)
            }
        }
    }
    val filteredLicenses = remember(trimmedQuery) {
        if (trimmedQuery.isEmpty()) {
            ThirdPartyLicenses
        } else {
            ThirdPartyLicenses.filter { item ->
                item.libraryName.contains(trimmedQuery, ignoreCase = true) ||
                    item.licenseName.contains(trimmedQuery, ignoreCase = true) ||
                    item.summary.contains(trimmedQuery, ignoreCase = true)
            }
        }
    }
    val showVersionRows = trimmedQuery.isEmpty() ||
        "version ${BuildConfig.VERSION_NAME} release ${BuildConfig.VERSION_CODE}"
            .contains(trimmedQuery, ignoreCase = true)

    Column(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                val backEvent = (backEventState.transitionState as? NavigationEventTransitionState.InProgress)?.latestEvent
                val backProgress = backEvent?.progress?.coerceIn(0f, 1f) ?: 0f
                if (backProgress > 0f) {
                    val shift = when (backEvent?.swipeEdge) {
                        NavigationEvent.EDGE_LEFT -> backProgress * 22.dp.toPx()
                        NavigationEvent.EDGE_RIGHT -> -backProgress * 22.dp.toPx()
                        else -> 0f
                    }
                    val scale = 1f - (backProgress * 0.03f)
                    scaleX = scale
                    scaleY = scale
                    translationX = shift
                }
            }
            .background(cs.background)
            .testTag("about_and_support_screen"),
    ) {
        AboutTopAppBar(
            title = if (showingLicenses) {
                stringResource(R.string.about_third_party_licenses)
            } else {
                stringResource(R.string.about_and_support_title)
            },
            searchExpanded = searchExpanded,
            searchQuery = searchQuery,
            onSearchQueryChange = { searchQuery = it.take(64) },
            onToggleSearch = {
                CaisseHaptics.click(view, hapticsEnabled)
                searchExpanded = !searchExpanded
                if (!searchExpanded) searchQuery = ""
            },
            onBackClick = {
                CaisseHaptics.click(view, hapticsEnabled)
                handleBack()
            },
        )

        if (showingLicenses) {
            ThirdPartyLicensesBody(
                licenses = filteredLicenses,
                bottomClearance = bottomClearance,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("about_and_support_list"),
                contentPadding = PaddingValues(bottom = bottomClearance + 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (showVersionRows) {
                    item(key = "about_version", contentType = "meta_row") {
                        AboutMetadataRow(
                            label = "Version",
                            value = BuildConfig.VERSION_NAME,
                            onClick = {
                                CaisseHaptics.click(view, hapticsEnabled)
                                ShareUtils.copyToClipboard(
                                    context = context,
                                    label = "Caisse Version",
                                    text = "Caisse v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                                    toastMessage = "Copied version info",
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 720.dp)
                                .testTag("about_version_row"),
                        )
                    }
                    item(key = "about_release", contentType = "meta_row") {
                        AboutMetadataRow(
                            label = "App Release",
                            value = BuildConfig.VERSION_CODE.toString(),
                            onClick = {
                                CaisseHaptics.click(view, hapticsEnabled)
                                ShareUtils.copyToClipboard(
                                    context = context,
                                    label = "Caisse Build",
                                    text = "Caisse v${BuildConfig.VERSION_NAME} • Build ${BuildConfig.VERSION_CODE} • Android ${Build.VERSION.RELEASE}",
                                    toastMessage = "Copied build info",
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 720.dp)
                                .testTag("about_release_row"),
                        )
                    }
                    if (filteredRows.isNotEmpty()) {
                        item(key = "about_divider", contentType = "divider") {
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = palette.border,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                            )
                        }
                    }
                }

                items(
                    items = filteredRows,
                    key = { it.id },
                    contentType = { "action_row" },
                ) { row ->
                    AboutActionRow(
                        title = row.title,
                        showExternalIcon = row.showExternalIcon,
                        onClick = {
                            CaisseHaptics.click(view, hapticsEnabled)
                            if (row.policyType == null) {
                                searchExpanded = false
                                searchQuery = ""
                                showingLicenses = true
                            } else {
                                activePolicyName = row.policyType.name
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 720.dp)
                            .testTag(row.testTag),
                    )
                }

                if (!showVersionRows && filteredRows.isEmpty()) {
                    item(key = "about_empty_search", contentType = "empty") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 48.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = "No matching items",
                                style = ExpressiveTheme.typography.titleMediumEmphasized,
                                color = cs.onBackground,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Try searching for Version, Privacy, Licenses, Terms, or Support.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }

    if (activePolicy != null) {
        AboutPolicyDetailSheet(
            policyType = activePolicy,
            onDismiss = { activePolicyName = null },
            onOpenExternalUrl = { url ->
                CaisseHaptics.click(view, hapticsEnabled)
                SafePlatformActions.safeOpenHttpsUrl(
                    context = context,
                    url = url,
                    onBeforeLaunch = pickerGuard,
                )
            },
            onCopyDiagnostics = {
                CaisseHaptics.confirm(view, hapticsEnabled)
                ShareUtils.copyToClipboard(
                    context = context,
                    label = "Caisse Diagnostics",
                    text = "Caisse v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) • Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
                    toastMessage = "Copied app info",
                )
            },
        )
    }
}

@Composable
private fun AboutTopAppBar(
    title: String,
    searchExpanded: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onToggleSearch: () -> Unit,
    onBackClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val palette = ExpressiveTheme.palette
    val headerBg = if (palette.isDark) cs.surfaceContainerLow else cs.surface

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(headerBg),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 4.dp, vertical = 4.dp),
        ) {
            IconButton(
                onClick = onBackClick,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(48.dp)
                    .testTag("about_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = cs.onSurface,
                )
            }

            if (searchExpanded) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth()
                        .padding(horizontal = 52.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "Search about & support…",
                            style = MaterialTheme.typography.bodyLarge,
                            color = cs.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = cs.onSurface),
                        cursorBrush = SolidColor(cs.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("about_search_input"),
                    )
                }
            } else {
                Text(
                    text = title,
                    style = ExpressiveTheme.typography.titleLargeEmphasized.copy(
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 56.dp),
                )
            }

            IconButton(
                onClick = {
                    if (searchExpanded && searchQuery.isNotEmpty()) {
                        onSearchQueryChange("")
                    } else {
                        onToggleSearch()
                    }
                },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(48.dp)
                    .testTag("about_search_button"),
            ) {
                Icon(
                    imageVector = if (searchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
                    contentDescription = if (searchExpanded) "Close search" else "Search",
                    tint = cs.onSurface,
                )
            }
        }
        HorizontalDivider(thickness = 1.dp, color = palette.border)
    }
}

@Composable
private fun AboutMetadataRow(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .clickable(onClick = onClick)
            .heightIn(min = 58.dp)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = ExpressiveTheme.typography.titleMediumEmphasized.copy(
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = cs.onBackground,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.5.sp),
            color = cs.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun AboutActionRow(
    title: String,
    showExternalIcon: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .clickable(onClick = onClick)
            .heightIn(min = 58.dp)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = ExpressiveTheme.typography.titleMediumEmphasized.copy(
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = cs.onBackground,
            modifier = Modifier.weight(1f),
        )
        if (showExternalIcon) {
            Spacer(modifier = Modifier.width(12.dp))
            Icon(
                imageVector = CaisseIcons.OpenInNew,
                contentDescription = "Open $title",
                tint = cs.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun ThirdPartyLicensesBody(
    licenses: List<OpenSourceLicenseItem>,
    bottomClearance: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val palette = ExpressiveTheme.palette
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    var expandedId by rememberSaveable { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = modifier.testTag("about_licenses_list"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomClearance + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        items(
            items = licenses,
            key = { it.id },
            contentType = { "license_card" },
        ) { item ->
            val isExpanded = expandedId == item.id
            Surface(
                onClick = {
                    CaisseHaptics.click(view, hapticsEnabled)
                    expandedId = if (isExpanded) null else item.id
                },
                shape = LicenseCardShape,
                color = cs.surface,
                border = BorderStroke(1.dp, palette.strongBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .testTag("about_license_${item.id}"),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.libraryName,
                                style = ExpressiveTheme.typography.titleSmallEmphasized.copy(fontSize = 15.5.sp),
                                color = cs.onSurface,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = item.licenseName,
                                style = MaterialTheme.typography.labelMedium,
                                color = cs.onSurfaceVariant,
                            )
                        }
                    }
                    AnimatedVisibility(
                        visible = isExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut(),
                    ) {
                        Column(modifier = Modifier.padding(top = 10.dp)) {
                            HorizontalDivider(color = palette.border)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = item.copyright,
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = item.summary,
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                                color = cs.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AboutPolicyDetailSheet(
    policyType: AboutPolicyType,
    onDismiss: () -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    onCopyDiagnostics: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val palette = ExpressiveTheme.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val repoBaseUrl = "https://github.com/${BuildConfig.GITHUB_REPO}"

    val (title, paragraphs, externalLabel, externalUrl) = when (policyType) {
        AboutPolicyType.PRIVACY_POLICY -> PolicyContent(
            title = "Privacy Policy",
            paragraphs = listOf(
                "Caisse is built to be 100% offline-first. Your cash counts, saved slips, calculator history, and drawer templates remain privately on your device.",
                "No account sign-in is required, and Caisse never collects analytics, advertising IDs, location data, or usage telemetry.",
                "Network access is used strictly when you explicitly tap Check for Updates in Settings to query official GitHub Releases for a newer version.",
            ),
            externalLabel = "View Project on GitHub",
            externalUrl = repoBaseUrl,
        )
        AboutPolicyType.TERMS_OF_USE -> PolicyContent(
            title = "Terms of Use",
            paragraphs = listOf(
                "Caisse is open-source software distributed under the MIT License and provided on an \"as is\" basis without warranty of any kind.",
                "While Caisse uses exact integer and decimal arithmetic for cash counts and calculations, you remain responsible for verifying final cash drawer totals and maintaining regular backups before clearing data or switching devices.",
            ),
            externalLabel = "Read MIT License on GitHub",
            externalUrl = "$repoBaseUrl/blob/main/LICENSE",
        )
        AboutPolicyType.PLATFORM_RULES -> PolicyContent(
            title = "Platform Rules",
            paragraphs = listOf(
                "Offline Data Ownership: You control all exported PDFs, CSV sheets, and .caisse backups. Store backup files in a safe place you trust.",
                "Privacy Controls: Enable Privacy Screen to block screenshots and App Lock to protect your register behind your device's screen lock or biometrics. When enabled, your home screen widget automatically hides amounts and names.",
                "Clean Exports: Keep exported slips accurate by reviewing denominations and digital totals before sharing.",
            ),
            externalLabel = null,
            externalUrl = null,
        )
        AboutPolicyType.COOKIE_POLICY -> PolicyContent(
            title = "Cookie Policy",
            paragraphs = listOf(
                "Caisse does not use browser cookies, web tracking pixels, third-party ad networks, or cross-app identifiers.",
                "Only essential local preferences (such as your chosen theme, GST rate, row density, and language) and your saved register records are stored on your device.",
            ),
            externalLabel = null,
            externalUrl = null,
        )
        AboutPolicyType.SUPPORT -> PolicyContent(
            title = "Support",
            paragraphs = listOf(
                "Need help, found a bug, or want to suggest a feature? Open an issue on the Caisse GitHub repository or copy your app info below to include with your report.",
                "Quick tips: Pull or tap the refresh icon on the home screen widget to sync immediately, and export a .caisse backup regularly before changing devices.",
            ),
            externalLabel = "Open GitHub Support",
            externalUrl = "$repoBaseUrl/issues",
        )
    }

    RegisterBackdropBlurEffect()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = PolicySheetShape,
        containerColor = cs.surface,
        contentColor = cs.onSurface,
        modifier = Modifier.testTag("about_policy_sheet"),
    ) {
        ApplyWindowBlurBehind()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = title,
                style = ExpressiveTheme.typography.headlineSmallEmphasized,
                color = cs.onSurface,
            )

            paragraphs.forEach { body ->
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.5.sp,
                        lineHeight = 21.sp,
                    ),
                    color = cs.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            if (policyType == AboutPolicyType.SUPPORT) {
                ExpressiveMorphButton(
                    onClick = onCopyDiagnostics,
                    containerColor = cs.surfaceContainerHigh,
                    contentColor = cs.onSurface,
                    border = BorderStroke(1.dp, palette.strongBorder),
                    shape = ActionButtonShape,
                    hapticStyle = HapticStyle.CLICK,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("about_copy_diagnostics_button"),
                ) {
                    Icon(
                        imageVector = CaisseIcons.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Copy App Info (v${BuildConfig.VERSION_NAME})",
                        style = ExpressiveTheme.typography.labelLargeEmphasized,
                    )
                }
            }

            if (externalLabel != null && externalUrl != null) {
                ExpressiveMorphButton(
                    onClick = { onOpenExternalUrl(externalUrl) },
                    containerColor = palette.calc.limeFill,
                    contentColor = palette.heroCardFg,
                    border = BorderStroke(1.dp, palette.calc.limeBorder),
                    shape = ActionButtonShape,
                    hapticStyle = HapticStyle.CLICK,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("about_external_link_button"),
                ) {
                    Icon(
                        imageVector = CaisseIcons.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = externalLabel,
                        style = ExpressiveTheme.typography.labelLargeEmphasized,
                    )
                }
            }

            ExpressiveMorphButton(
                onClick = onDismiss,
                containerColor = cs.surface,
                contentColor = cs.onSurface,
                border = BorderStroke(1.dp, palette.strongBorder),
                shape = ActionButtonShape,
                hapticStyle = HapticStyle.CLICK,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("about_policy_close_button"),
            ) {
                Text(
                    text = "Done",
                    style = ExpressiveTheme.typography.labelLargeEmphasized,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

private data class PolicyContent(
    val title: String,
    val paragraphs: List<String>,
    val externalLabel: String?,
    val externalUrl: String?,
)
