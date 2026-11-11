package com.EPKUT.epkkeyboard

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ContactSupport
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.EPKUT.epkkeyboard.ui.KeyboardLanguage
import com.EPKUT.epkkeyboard.ui.PhysicalKeyboardScreen
import com.EPKUT.epkkeyboard.ui.theme.EPKKeyboardTheme
import com.EPKUT.epkkeyboard.ui.theme.SkyBlue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val settingsManager = SettingsManager(this)
        enableEdgeToEdge()
        setContent {
            val scope = rememberCoroutineScope()
            val selectedLangs by settingsManager.selectedLanguages.collectAsState(initial = emptyList())
            val isTapSoundEnabled by settingsManager.isTapSoundEnabled.collectAsState(initial = false)
            val isAppDarkMode by settingsManager.isAppDarkMode.collectAsState(initial = false)
            val keepSoftKeyboardVisible by settingsManager.keepSoftKeyboardVisible.collectAsState(initial = true)

            val pagerState = rememberPagerState { 3 }

            EPKKeyboardTheme(darkTheme = isAppDarkMode) {
                val isImeVisible = WindowInsets.isImeVisible

                DisposableEffect(isAppDarkMode) {
                    enableEdgeToEdge(
                        statusBarStyle = if (isAppDarkMode) {
                            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                        } else {
                            SystemBarStyle.light(
                                android.graphics.Color.TRANSPARENT,
                                android.graphics.Color.TRANSPARENT,
                            )
                        },
                        navigationBarStyle = if (isAppDarkMode) {
                            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                        } else {
                            SystemBarStyle.light(
                                android.graphics.Color.TRANSPARENT,
                                android.graphics.Color.TRANSPARENT,
                            )
                        },
                    )
                    onDispose {}
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        AnimatedVisibility(
                            visible = !isImeVisible,
                            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPadding()
                                    .padding(horizontal = 20.dp, vertical = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                val offsetFloat = pagerState.currentPage + pagerState.currentPageOffsetFraction
                                FloatingSegmentedPageSwitcher(
                                    currentPageOffset = offsetFloat,
                                    onTabSelected = { targetPage ->
                                        scope.launch {
                                            pagerState.animateScrollToPage(
                                                page = targetPage,
                                                animationSpec = spring(
                                                    stiffness = Spring.StiffnessMediumLow,
                                                    dampingRatio = Spring.DampingRatioLowBouncy,
                                                ),
                                            )
                                        }
                                    },
                                    isDarkMode = isAppDarkMode,
                                )
                            }
                        }
                    },
                    contentWindowInsets = WindowInsets.safeDrawing,
                ) { innerPadding ->
                    val pageContentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = innerPadding.calculateTopPadding() + 16.dp,
                        bottom = innerPadding.calculateBottomPadding() + 16.dp,
                    )

                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize(),
                    ) { page ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                                    val absOffset = pageOffset.absoluteValue

                                    // Depth zoom effect during page transition
                                    val scale = 0.88f + ((1f - absOffset.coerceIn(0f, 1f)) * 0.12f)
                                    scaleX = scale
                                    scaleY = scale

                                    // Smooth alpha fade transition
                                    alpha = 0.35f + (1f - absOffset.coerceIn(0f, 1f)) * 0.65f

                                    // Layered horizontal parallax translation
                                    translationX = pageOffset * size.width * 0.22f

                                    // Subtle 3D card rotation for fluid page swipe feel
                                    rotationY = pageOffset * -7f
                                    cameraDistance = 12f * density
                                }
                        ) {
                            when (page) {
                                0 -> {
                                    SettingsPageContent(
                                        isDarkMode = isAppDarkMode,
                                        selectedLangs = selectedLangs,
                                        isTapSoundEnabled = isTapSoundEnabled,
                                        onEnableKeyboard = {
                                            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                                        },
                                        onSelectInputMethod = {
                                            val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
                                            imm.showInputMethodPicker()
                                        },
                                        onLanguageToggle = { language ->
                                            val newList = if (selectedLangs.contains(language)) {
                                                if (selectedLangs.size > 1) selectedLangs - language else selectedLangs
                                            } else {
                                                selectedLangs + language
                                            }
                                            scope.launch {
                                                settingsManager.updateSelectedLanguages(newList)
                                            }
                                        },
                                        onThemeToggle = { dark ->
                                            scope.launch {
                                                settingsManager.setAppDarkMode(dark)
                                            }
                                        },
                                        onTapSoundToggle = { enabled ->
                                            scope.launch {
                                                settingsManager.setTapSoundEnabled(enabled)
                                            }
                                        },
                                        onNavigateToPhysicalKeyboard = {
                                            scope.launch {
                                                pagerState.animateScrollToPage(
                                                    page = 1,
                                                    animationSpec = spring(
                                                        stiffness = Spring.StiffnessMediumLow,
                                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                                    ),
                                                )
                                            }
                                        },
                                        onNavigateToAbout = {
                                            scope.launch {
                                                pagerState.animateScrollToPage(
                                                    page = 2,
                                                    animationSpec = spring(
                                                        stiffness = Spring.StiffnessMediumLow,
                                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                                    ),
                                                )
                                            }
                                        },
                                        contentPadding = pageContentPadding,
                                    )
                                }
                                1 -> {
                                    PhysicalKeyboardScreen(
                                        isDarkMode = isAppDarkMode,
                                        keepSoftKeyboardVisible = keepSoftKeyboardVisible,
                                        onKeepSoftKeyboardVisibleToggle = { enabled ->
                                            scope.launch {
                                                settingsManager.setKeepSoftKeyboardVisible(enabled)
                                            }
                                        },
                                        contentPadding = pageContentPadding,
                                    )
                                }
                                else -> {
                                    AboutUsScreen(
                                        isDarkMode = isAppDarkMode,
                                        contentPadding = pageContentPadding,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FloatingSegmentedPageSwitcher(
    currentPageOffset: Float,
    onTabSelected: (Int) -> Unit,
    isDarkMode: Boolean,
    modifier: Modifier = Modifier,
) {
    val items = remember {
        listOf(
            TabItem("Settings", Icons.Default.Settings),
            TabItem("Physical KB", Icons.Default.Keyboard),
            TabItem("About", Icons.Default.Info),
        )
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(60.dp),
        shape = CircleShape,
        color = if (isDarkMode) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f) else Color.White.copy(alpha = 0.95f),
        shadowElevation = 14.dp,
        border = BorderStroke(
            width = 1.dp,
            color = if (isDarkMode) Color.White.copy(alpha = 0.12f) else SkyBlue.copy(alpha = 0.18f),
        ),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(5.dp),
        ) {
            val tabWidth = this.maxWidth / items.size
            val indicatorOffset = tabWidth * currentPageOffset

            // Animated sliding indicator pill
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(tabWidth)
                    .fillMaxHeight()
                    .background(
                        color = SkyBlue,
                        shape = CircleShape,
                    ),
            )

            // Row of tab items
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEachIndexed { index, item ->
                    val distance = (currentPageOffset - index).absoluteValue
                    val progress = (1f - distance).coerceIn(0f, 1f)

                    val contentColor = if (progress > 0.5f) {
                        Color.White
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }

                    val scale = 1f + (progress * 0.06f)

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .clickable { onTabSelected(index) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 12.dp),
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                tint = contentColor,
                                modifier = Modifier
                                    .size(20.dp)
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                    },
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (progress > 0.5f) FontWeight.Bold else FontWeight.Medium,
                                color = contentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class TabItem(
    val label: String,
    val icon: ImageVector,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SettingsPageContent(
    isDarkMode: Boolean,
    selectedLangs: List<KeyboardLanguage>,
    isTapSoundEnabled: Boolean,
    onEnableKeyboard: () -> Unit,
    onSelectInputMethod: () -> Unit,
    onLanguageToggle: (KeyboardLanguage) -> Unit,
    onThemeToggle: (Boolean) -> Unit,
    onTapSoundToggle: (Boolean) -> Unit,
    onNavigateToPhysicalKeyboard: () -> Unit,
    onNavigateToAbout: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(16.dp),
) {
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val versionName = remember(context) {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0.5"
        } catch (_: Exception) {
            "1.0.5"
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            // Header with Logo
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.app_logo),
                    contentDescription = "Logo",
                    modifier = Modifier
                        .size(160.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop,
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    "Eastern Pwo Karen Unicode Keyboard",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    lineHeight = 28.sp,
                )
                Text(
                    "Version $versionName",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            SetupStepCard(
                stepNumber = "1",
                title = "Enable Keyboard",
                description = "Grant permission to use the keyboard in your language settings.",
                icon = Icons.Default.Settings,
                buttonText = "Open Settings",
                isDarkMode = isDarkMode,
                onClick = onEnableKeyboard,
            )
        }

        item {
            SetupStepCard(
                stepNumber = "2",
                title = "Select Input Method",
                description = "Set this keyboard as your active typing method.",
                icon = Icons.Default.Keyboard,
                buttonText = "Switch Now",
                isDarkMode = isDarkMode,
                onClick = onSelectInputMethod,
            )
        }

        item {
            LanguageSelectionCard(
                selectedLangs = selectedLangs,
                isDarkMode = isDarkMode,
                onLanguageToggle = onLanguageToggle,
            )
        }

        item {
            AppThemeSettingsCard(
                isDarkMode = isDarkMode,
                onThemeToggle = onThemeToggle,
                isTapSoundEnabled = isTapSoundEnabled,
                onTapSoundToggle = onTapSoundToggle,
                onNavigateToPhysicalKeyboard = onNavigateToPhysicalKeyboard,
                onNavigateToAbout = onNavigateToAbout,
            )
        }

        item {
            OutlinedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewRequester(bringIntoViewRequester),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.outlinedCardColors(
                    containerColor = if (isDarkMode) {
                        Color.White.copy(alpha = 0.05f)
                    } else {
                        SkyBlue.copy(alpha = 0.05f)
                    },
                ),
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = null,
                            tint = SkyBlue,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Try Typing",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    var text by remember { mutableStateOf("") }
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        placeholder = { Text("Tap here to test your keyboard...") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { focusState ->
                                if (focusState.isFocused) {
                                    coroutineScope.launch {
                                        delay(250)
                                        bringIntoViewRequester.bringIntoView()
                                    }
                                }
                            },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SkyBlue,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        ),
                    )
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun SetupStepCard(
    stepNumber: String,
    title: String,
    description: String,
    icon: ImageVector,
    buttonText: String,
    isDarkMode: Boolean,
    onClick: () -> Unit,
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = if (isDarkMode) MaterialTheme.colorScheme.surfaceVariant else Color.White,
        ),
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(SkyBlue, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(stepNumber, color = Color.White, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onClick,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SkyBlue),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp),
                ) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(buttonText, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun LanguageSelectionCard(
    selectedLangs: List<KeyboardLanguage>,
    isDarkMode: Boolean,
    onLanguageToggle: (KeyboardLanguage) -> Unit,
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = if (isDarkMode) MaterialTheme.colorScheme.surfaceVariant else Color.White,
        ),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Language,
                    contentDescription = null,
                    tint = SkyBlue,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    "Step 3: Languages",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "Pick the languages for your keyboard.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 36.dp),
            )

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
            )

            KeyboardLanguage.entries.forEach { language ->
                ListItem(
                    headlineContent = { Text(language.displayName, fontWeight = FontWeight.Medium) },
                    trailingContent = {
                        Switch(
                            checked = selectedLangs.contains(language),
                            onCheckedChange = { onLanguageToggle(language) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = SkyBlue,
                                checkedTrackColor = SkyBlue.copy(alpha = 0.5f),
                            ),
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                )
            }
        }
    }
}

@Composable
fun AppThemeSettingsCard(
    isDarkMode: Boolean,
    onThemeToggle: (Boolean) -> Unit,
    isTapSoundEnabled: Boolean,
    onTapSoundToggle: (Boolean) -> Unit,
    onNavigateToPhysicalKeyboard: () -> Unit,
    onNavigateToAbout: () -> Unit,
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = if (isDarkMode) MaterialTheme.colorScheme.surfaceVariant else Color.White,
        ),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Tune,
                    contentDescription = null,
                    tint = SkyBlue,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    "General Settings",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // App Dark/Light Theme Toggle
            ListItem(
                headlineContent = { Text("App Theme") },
                supportingContent = { Text(if (isDarkMode) "Dark Mode" else "Light Mode") },
                leadingContent = {
                    Icon(
                        if (isDarkMode) Icons.Default.DarkMode else Icons.Default.LightMode,
                        contentDescription = null,
                        tint = SkyBlue,
                    )
                },
                trailingContent = {
                    Switch(
                        checked = isDarkMode,
                        onCheckedChange = onThemeToggle,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = SkyBlue,
                            checkedTrackColor = SkyBlue.copy(alpha = 0.5f),
                        ),
                    )
                },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            )

            // Tap Sound Toggle
            ListItem(
                headlineContent = { Text("Keyboard Tap Sound") },
                supportingContent = { Text("Sound on keypress") },
                leadingContent = {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = SkyBlue)
                },
                trailingContent = {
                    Switch(
                        checked = isTapSoundEnabled,
                        onCheckedChange = onTapSoundToggle,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = SkyBlue,
                            checkedTrackColor = SkyBlue.copy(alpha = 0.5f),
                        ),
                    )
                },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            )

            // OTG Physical Keyboard Soft Keyboard Visibility Toggle
            ListItem(
                headlineContent = { Text("Physical Keyboard Support") },
                supportingContent = { Text("USB OTG & Bluetooth external keyboard settings") },
                leadingContent = {
                    Icon(Icons.Default.Keyboard, contentDescription = null, tint = SkyBlue)
                },
                trailingContent = {
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier.clickable { onNavigateToPhysicalKeyboard() },
            )

            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
            )

            // About Link
            ListItem(
                headlineContent = { Text("About") },
                supportingContent = { Text("Eastern Pwo Karen Unicode Team") },
                leadingContent = {
                    Icon(Icons.Default.Info, contentDescription = null, tint = SkyBlue)
                },
                trailingContent = {
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier.clickable { onNavigateToAbout() },
            )
        }
    }
}

@Composable
fun AboutUsScreen(
    isDarkMode: Boolean,
    contentPadding: PaddingValues = PaddingValues(16.dp),
) {
    val context = LocalContext.current

    fun openUrl(url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, url.toUri()).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(context, "Cannot open link: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    val cardBgColor = if (isDarkMode) MaterialTheme.colorScheme.surfaceVariant else Color.White
    val cardBorderColor = if (isDarkMode) Color.White.copy(alpha = 0.08f) else SkyBlue.copy(alpha = 0.15f)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Header Logo & Title
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    // EPKUT Logo & Title
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.epkut),
                            contentDescription = "Eastern Pwo Karen Unicode Team Logo",
                            modifier = Modifier
                                .size(90.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Fit,
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "Eastern Pwo Karen",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        )

                        Text(
                            text = "Unicode Team",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = SkyBlue,
                            textAlign = TextAlign.Center,
                        )
                    }

                    // PLITDT Logo & Title
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.plitdt),
                            contentDescription = "PLITDT Logo",
                            modifier = Modifier
                                .size(90.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop,
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "Plone Literature &",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        )

                        Text(
                            text = "IT Development Team",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.Red,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }

        // About Mission Statement Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = cardBgColor,
                shadowElevation = 4.dp,
                border = BorderStroke(1.dp, cardBorderColor),
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(SkyBlue.copy(alpha = 0.15f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = SkyBlue,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "About Eastern Pwo Karen Unicode Team",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "ပ်ုဝေ့ဍးယိုဝ် မွာဲဝေ့ဍး ဍေပ်ုဏင့်ဆာႋၯာင်ႋၜျာပ်ုဆီ့ထုင်းဍးပ်ုဝေ့ သုဂ်ထျာႋကုံရွာဲဖောဟ်လ်ုဖူ့ မွာဲၜိုဝ်လှ်။\n\nဆ်ုဆင်းထိုဲ့မာၜိုဝ်မာဆိုင် လ်ုဆ်ုခၠုံ့ခဝ့်လ်ုပါ၊ ဍေပ်ုၯာင်ႋၜျာဍးပ်ုဝေ့ ပ်ုဆီ့ထုင်းၯယ်ဝါဝေ့ဆေဝ်ႋလှ်။\n\nပ်ုဆ်ုၯယ်ဆ်ုဝါသီးလ်ုဖးယိုဝ်ဏှ်ဍဝ် ၯယ့်ကဲထင်းဝေ့သာ လ်ု ပ်ုသာအဲလင် ပ်ုဖၠုံဆိုဒ်ဆ ဍေ ပ်ုလိက်ပ်ုလာဲ အ်ုဖင့်ခေါဟ်ဏှ်လှ်။",
                        style = MaterialTheme.typography.bodyLarge,
                        lineHeight = 30.sp,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        // Section Title: Connect & Contact
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
                    .padding(top = 8.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ContactSupport,
                    contentDescription = null,
                    tint = SkyBlue,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Connect & Contact",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        // Contact Items
        item {
            ContactLinkCard(
                icon = Icons.Default.Language,
                iconBgColor = Color(0xFF00BFA5), // Teal Green for Website
                title = "Official Website",
                subtitle = "easternpwokarenunicodeteam.com",
                actionLabel = "Visit",
                isDarkMode = isDarkMode,
                onClick = { openUrl("https://easternpwokarenunicodeteam.com/") },
            )
        }

        item {
            ContactLinkCard(
                iconRes = R.drawable.ic_facebook,
                iconBgColor = Color(0xFF1877F2), // Royal Blue for Facebook
                title = "Facebook Page",
                subtitle = "facebook.com/share/1QCnV4iPjj",
                actionLabel = "Follow",
                isDarkMode = isDarkMode,
                onClick = { openUrl("https://www.facebook.com/share/1QCnV4iPjj/") },
            )
        }

        item {
            ContactLinkCard(
                icon = Icons.Default.PlayCircle,
                iconBgColor = Color(0xFFFF0000), // Crimson Red for YouTube
                title = "YouTube Channel",
                subtitle = "youtube.com/@easternpwokarenunicodeteam",
                actionLabel = "Watch",
                isDarkMode = isDarkMode,
                onClick = { openUrl("https://youtube.com/@easternpwokarenunicodeteam?si=w_14s0siwRID-ZjJ") },
            )
        }

        item {
            ContactLinkCard(
                icon = Icons.Default.Email,
                iconBgColor = Color(0xFFFF6D00), // Amber Orange for Email
                title = "Email Support",
                subtitle = "easternpwokarenunicodeteam@gmail.com",
                actionLabel = "Contact",
                isDarkMode = isDarkMode,
                onClick = { openUrl("mailto:easternpwokarenunicodeteam@gmail.com") },
            )
        }

        // Copyright Footer
        item {
            val context = LocalContext.current
            val versionName = remember(context) {
                try {
                    context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0.5"
                } catch (_: Exception) {
                    "1.0.5"
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "Eastern Pwo Karen Unicode Keyboard",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Version $versionName",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "© Eastern Pwo Karen Unicode Team. All rights reserved.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
fun ContactLinkCard(
    icon: ImageVector? = null,
    iconRes: Int? = null,
    iconBgColor: Color,
    title: String,
    subtitle: String,
    actionLabel: String,
    isDarkMode: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = if (isDarkMode) MaterialTheme.colorScheme.surfaceVariant else Color.White,
        shadowElevation = 3.dp,
        border = BorderStroke(
            width = 1.dp,
            color = if (isDarkMode) Color.White.copy(alpha = 0.08f) else SkyBlue.copy(alpha = 0.12f),
        ),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (iconRes != null) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = title,
                    tint = iconBgColor,
                    modifier = Modifier.size(28.dp),
                )
            } else if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconBgColor,
                    modifier = Modifier.size(28.dp),
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Surface(
                shape = CircleShape,
                color = iconBgColor.copy(alpha = 0.12f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = iconBgColor,
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = null,
                        tint = iconBgColor,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
        }
    }
}
