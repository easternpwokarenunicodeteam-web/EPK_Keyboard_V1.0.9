package com.EPKUT.epkkeyboard.ui

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.hardware.input.InputManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.Settings
import android.view.InputDevice
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Shortcut
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.EPKUT.epkkeyboard.R
import com.EPKUT.epkkeyboard.ui.theme.SkyBlue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private data class LayoutHelpItem(
    val id: String,
    val title: String,
    val description: String,
    val drawableRes: Int,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PhysicalKeyboardScreen(
    isDarkMode: Boolean,
    keepSoftKeyboardVisible: Boolean,
    onKeepSoftKeyboardVisibleToggle: (Boolean) -> Unit,
    contentPadding: PaddingValues = PaddingValues(16.dp),
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val inputManager = remember(context) {
        context.getSystemService(Context.INPUT_SERVICE) as InputManager
    }

    var connectedKeyboards by remember {
        mutableStateOf(getPhysicalKeyboards(inputManager))
    }

    val layoutHelpList = remember {
        listOf(
            LayoutHelpItem(
                id = "eastern_pwo",
                title = "Eastern Pwo Karen",
                description = "Physical keyboard layout diagram for Eastern Pwo Karen.",
                drawableRes = R.drawable.layout_eastern_pwo,
            ),
            LayoutHelpItem(
                id = "western_pwo",
                title = "Western Pwo Karen",
                description = "Physical keyboard layout diagram for Western Pwo Karen.",
                drawableRes = R.drawable.layout_western_pwo,
            ),
            LayoutHelpItem(
                id = "sgaw_karen",
                title = "Sgaw Karen",
                description = "Physical keyboard layout diagram for Sgaw Karen.",
                drawableRes = R.drawable.layout_sgaw_karen,
            ),
        )
    }

    var selectedLayoutIndex by remember { mutableIntStateOf(0) }
    var showFullscreenDialog by remember { mutableStateOf(false) }
    var isSavingImage by remember { mutableStateOf(false) }

    DisposableEffect(inputManager) {
        val listener = object : InputManager.InputDeviceListener {
            override fun onInputDeviceAdded(deviceId: Int) {
                connectedKeyboards = getPhysicalKeyboards(inputManager)
            }

            override fun onInputDeviceRemoved(deviceId: Int) {
                connectedKeyboards = getPhysicalKeyboards(inputManager)
            }

            override fun onInputDeviceChanged(deviceId: Int) {
                connectedKeyboards = getPhysicalKeyboards(inputManager)
            }
        }
        inputManager.registerInputDeviceListener(listener, Handler(Looper.getMainLooper()))
        onDispose {
            inputManager.unregisterInputDeviceListener(listener)
        }
    }

    fun openBluetoothSettings() {
        try {
            val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "Unable to open Bluetooth settings", Toast.LENGTH_SHORT).show()
        }
    }

    fun openOTGSettings() {
        try {
            val intent = Intent(Settings.ACTION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "Unable to open Settings", Toast.LENGTH_SHORT).show()
        }
    }

    fun saveLayoutImage(item: LayoutHelpItem) {
        if (isSavingImage) return
        isSavingImage = true
        coroutineScope.launch(Dispatchers.IO) {
            val success = saveImageToGallery(context, item.drawableRes, item.title)
            withContext(Dispatchers.Main) {
                isSavingImage = false
                if (success) {
                    Toast.makeText(
                        context,
                        "Saved ${item.title} layout image to Pictures/EPKKeyboard",
                        Toast.LENGTH_LONG
                    ).show()
                } else {
                    Toast.makeText(
                        context,
                        "Failed to save image",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Header
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .background(SkyBlue.copy(alpha = 0.15f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Keyboard,
                        contentDescription = "Physical Keyboard",
                        tint = SkyBlue,
                        modifier = Modifier.size(36.dp),
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Physical Keyboard Support",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Connect USB OTG or Bluetooth external keyboards to type in Eastern Pwo Karen & other languages.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        }

        // Section: Connected Keyboards
        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = if (isDarkMode) MaterialTheme.colorScheme.surfaceVariant else Color.White,
                ),
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Devices,
                                contentDescription = null,
                                tint = SkyBlue,
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Connected Keyboards",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        IconButton(onClick = {
                            connectedKeyboards = getPhysicalKeyboards(inputManager)
                        }) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh",
                                tint = SkyBlue,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    if (connectedKeyboards.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.KeyboardHide,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.size(40.dp),
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "No Physical Keyboard Connected",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Plug in a USB OTG keyboard or pair a Bluetooth keyboard below.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    } else {
                        connectedKeyboards.forEachIndexed { index, device ->
                            if (index > 0) {
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                                    modifier = Modifier.padding(vertical = 8.dp),
                                )
                            }
                            ConnectedKeyboardItem(device = device)
                        }
                    }
                }
            }
        }

        // Section: Try Typing Test Area (Large Text Box)
        item {
            val bringIntoViewRequester = remember { BringIntoViewRequester() }
            var testText by remember { mutableStateOf("") }

            OutlinedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewRequester(bringIntoViewRequester),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isDarkMode) Color.White.copy(alpha = 0.12f) else SkyBlue.copy(alpha = 0.25f),
                ),
                colors = CardDefaults.outlinedCardColors(
                    containerColor = if (isDarkMode) {
                        Color.White.copy(alpha = 0.05f)
                    } else {
                        SkyBlue.copy(alpha = 0.05f)
                    },
                ),
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null,
                                tint = SkyBlue,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Try Typing",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        if (testText.isNotEmpty()) {
                            IconButton(
                                onClick = { testText = "" },
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Clear",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = testText,
                        onValueChange = { testText = it },
                        placeholder = {
                            Text("Click here and start typing with your physical keyboard to test...")
                        },
                        minLines = 4,
                        maxLines = 8,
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
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SkyBlue,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                        ),
                    )
                }
            }
        }

        // Section: Keyboard Layout Help & Images
        item {
            val currentLayout = layoutHelpList[selectedLayoutIndex]

            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = if (isDarkMode) MaterialTheme.colorScheme.surfaceVariant else Color.White,
                ),
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Map,
                            contentDescription = null,
                            tint = SkyBlue,
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Keyboard Layout Help",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Physical key mappings for Karen keyboard layouts. Tap image to view in fullscreen, zoom, or save.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Language Selection Tabs
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        layoutHelpList.forEachIndexed { index, item ->
                            FilterChip(
                                selected = selectedLayoutIndex == index,
                                onClick = { selectedLayoutIndex = index },
                                label = {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selectedLayoutIndex == index) FontWeight.Bold else FontWeight.Normal,
                                    )
                                },
                                modifier = Modifier.weight(1f),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SkyBlue,
                                    selectedLabelColor = Color.White,
                                ),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Layout Image Container with Zoom
                    CardLayoutHelpViewer(
                        layoutItem = currentLayout,
                        onFullscreenClick = { showFullscreenDialog = true },
                        onSaveClick = { saveLayoutImage(currentLayout) },
                        isSaving = isSavingImage,
                        isDarkMode = isDarkMode
                    )
                }
            }
        }

        // Section: Physical Keyboard Behavior Settings
        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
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
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Physical Keyboard Behavior",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    ListItem(
                        headlineContent = {
                            Text("Keep Soft Keyboard Visible", fontWeight = FontWeight.SemiBold)
                        },
                        supportingContent = {
                            Text("Display on-screen keyboard while typing on external physical keyboard")
                        },
                        leadingContent = {
                            Icon(Icons.Default.Keyboard, contentDescription = null, tint = SkyBlue)
                        },
                        trailingContent = {
                            Switch(
                                checked = keepSoftKeyboardVisible,
                                onCheckedChange = onKeepSoftKeyboardVisibleToggle,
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

        // Section: USB Keyboard (OTG)
        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = if (isDarkMode) MaterialTheme.colorScheme.surfaceVariant else Color.White,
                ),
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Usb,
                            contentDescription = null,
                            tint = Color(0xFF0288D1),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "USB Keyboard (OTG)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "1. Connect an OTG Adapter (USB Type-C or Micro-USB) to your phone.\n" +
                                "2. Plug your USB wired or 2.4GHz wireless keyboard dongle into the OTG adapter.\n" +
                                "3. If your phone requires OTG permission (e.g. OPPO, Vivo, Realme), turn on OTG in system settings.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 22.sp,
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedButton(
                        onClick = { openOTGSettings() },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, SkyBlue),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = null,
                            tint = SkyBlue,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open System Settings", color = SkyBlue, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Section: Bluetooth Keyboard
        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = if (isDarkMode) MaterialTheme.colorScheme.surfaceVariant else Color.White,
                ),
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Bluetooth,
                            contentDescription = null,
                            tint = Color(0xFF3F51B5),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Bluetooth External Keyboard",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "1. Turn on your Bluetooth keyboard and set it to pairing mode.\n" +
                                "2. Open Bluetooth Settings on your device and pair the keyboard.\n" +
                                "3. Once connected, your physical keyboard will automatically work with this app.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 22.sp,
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedButton(
                        onClick = { openBluetoothSettings() },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, SkyBlue),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bluetooth,
                            contentDescription = null,
                            tint = SkyBlue,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open Bluetooth Settings", color = SkyBlue, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Section: Shortcuts Guidance
        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = if (isDarkMode) MaterialTheme.colorScheme.surfaceVariant else Color.White,
                ),
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Shortcut,
                            contentDescription = null,
                            tint = SkyBlue,
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Keyboard Shortcuts",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    ShortcutRow("Ctrl + Shift", "Switch keyboard language")
                    ShortcutRow("Backspace", "Delete character")
                    ShortcutRow("Delete", "Forward delete")
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // Fullscreen Dialog Lightbox
    if (showFullscreenDialog) {
        val currentLayout = layoutHelpList[selectedLayoutIndex]
        FullscreenLayoutImageDialog(
            layoutItem = currentLayout,
            onDismiss = { showFullscreenDialog = false },
            onSaveClick = { saveLayoutImage(currentLayout) },
            isSaving = isSavingImage
        )
    }
}

@Composable
private fun CardLayoutHelpViewer(
    layoutItem: LayoutHelpItem,
    onFullscreenClick: () -> Unit,
    onSaveClick: () -> Unit,
    isSaving: Boolean,
    isDarkMode: Boolean
) {
    var scale by remember(layoutItem.id) { mutableFloatStateOf(1f) }
    var offset by remember(layoutItem.id) { mutableStateOf(Offset.Zero) }

    Column {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (isDarkMode) Color.Black.copy(alpha = 0.3f) else Color(0xFFF0F4F8))
                .border(
                    1.dp,
                    if (isDarkMode) Color.White.copy(alpha = 0.12f) else SkyBlue.copy(alpha = 0.3f),
                    RoundedCornerShape(16.dp)
                )
                .clipToBounds()
                .pointerInput(layoutItem.id) {
                    detectTapGestures(
                        onTap = { onFullscreenClick() },
                        onDoubleTap = {
                            if (scale > 1f) {
                                scale = 1f
                                offset = Offset.Zero
                            } else {
                                scale = 2f
                            }
                        }
                    )
                }
                .pointerInput(layoutItem.id) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val newScale = (scale * zoom).coerceIn(1f, 4f)
                        scale = newScale
                        if (newScale > 1f) {
                            offset += pan
                        } else {
                            offset = Offset.Zero
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = layoutItem.drawableRes),
                contentDescription = layoutItem.title,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp)
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = if (scale > 1f) offset.x else 0f,
                        translationY = if (scale > 1f) offset.y else 0f
                    )
            )

            // Fullscreen badge overlay at top right
            IconButton(
                onClick = onFullscreenClick,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                    .size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Fullscreen,
                    contentDescription = "Expand",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Control Bar: Zoom In, Zoom Out, Reset, Fullscreen & Save
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Zoom controls
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = {
                        scale = (scale - 0.5f).coerceAtLeast(1f)
                        if (scale == 1f) offset = Offset.Zero
                    },
                    modifier = Modifier.size(36.dp),
                    enabled = scale > 1f
                ) {
                    Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = "Zoom Out",
                        tint = if (scale > 1f) SkyBlue else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                    )
                }

                Text(
                    text = "${(scale * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.width(42.dp),
                    textAlign = TextAlign.Center
                )

                IconButton(
                    onClick = {
                        scale = (scale + 0.5f).coerceAtMost(4f)
                    },
                    modifier = Modifier.size(36.dp),
                    enabled = scale < 4f
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Zoom In",
                        tint = if (scale < 4f) SkyBlue else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                    )
                }

                if (scale > 1f || offset != Offset.Zero) {
                    IconButton(
                        onClick = {
                            scale = 1f
                            offset = Offset.Zero
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Reset Zoom",
                            tint = SkyBlue
                        )
                    }
                }
            }

            // Save to Device Button
            Button(
                onClick = onSaveClick,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SkyBlue,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                enabled = !isSaving
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = "Save",
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Save",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun FullscreenLayoutImageDialog(
    layoutItem: LayoutHelpItem,
    onDismiss: () -> Unit,
    onSaveClick: () -> Unit,
    isSaving: Boolean
) {
    var scale by remember(layoutItem.id) { mutableFloatStateOf(1f) }
    var offset by remember(layoutItem.id) { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.95f))
        ) {
            // Interactive Image Box
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clipToBounds()
                    .pointerInput(layoutItem.id) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (scale > 1f) {
                                    scale = 1f
                                    offset = Offset.Zero
                                } else {
                                    scale = 2.5f
                                }
                            }
                        )
                    }
                    .pointerInput(layoutItem.id) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (scale * zoom).coerceIn(1f, 5f)
                            scale = newScale
                            if (newScale > 1f) {
                                offset += pan
                            } else {
                                offset = Offset.Zero
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = layoutItem.drawableRes),
                    contentDescription = layoutItem.title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = if (scale > 1f) offset.x else 0f,
                            translationY = if (scale > 1f) offset.y else 0f
                        )
                )
            }

            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(16.dp)
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = layoutItem.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Pinch to zoom • Double tap to reset",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(
                        onClick = onSaveClick,
                        enabled = !isSaving,
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.2f), CircleShape)
                            .size(40.dp)
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = "Save",
                                tint = Color.White
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.2f), CircleShape)
                            .size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.White
                        )
                    }
                }
            }

            // Bottom Floating Zoom Controls Bar
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 24.dp),
                shape = RoundedCornerShape(24.dp),
                color = Color.Black.copy(alpha = 0.75f),
                border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.2f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = {
                            scale = (scale - 0.5f).coerceAtLeast(1f)
                            if (scale == 1f) offset = Offset.Zero
                        },
                        enabled = scale > 1f
                    ) {
                        Icon(
                            imageVector = Icons.Default.Remove,
                            contentDescription = "Zoom Out",
                            tint = if (scale > 1f) Color.White else Color.White.copy(alpha = 0.3f)
                        )
                    }

                    Text(
                        text = "${(scale * 100).toInt()}%",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.width(48.dp),
                        textAlign = TextAlign.Center
                    )

                    IconButton(
                        onClick = {
                            scale = (scale + 0.5f).coerceAtMost(5f)
                        },
                        enabled = scale < 5f
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Zoom In",
                            tint = if (scale < 5f) Color.White else Color.White.copy(alpha = 0.3f)
                        )
                    }

                    if (scale > 1f || offset != Offset.Zero) {
                        IconButton(
                            onClick = {
                                scale = 1f
                                offset = Offset.Zero
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Reset Zoom",
                                tint = SkyBlue
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConnectedKeyboardItem(
    device: InputDevice,
) {
    val keyboardTypeLabel = when {
        device.name.contains("bluetooth", ignoreCase = true) || device.name.contains("bt", ignoreCase = true) -> "Bluetooth Keyboard"
        device.name.contains("usb", ignoreCase = true) -> "USB OTG Keyboard"
        else -> "External Keyboard (USB / BT)"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .background(
                    if (keyboardTypeLabel.contains("Bluetooth")) Color(0xFF3F51B5).copy(alpha = 0.15f)
                    else Color(0xFF0288D1).copy(alpha = 0.15f),
                    CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (keyboardTypeLabel.contains("Bluetooth")) Icons.Default.Bluetooth else Icons.Default.Usb,
                contentDescription = null,
                tint = if (keyboardTypeLabel.contains("Bluetooth")) Color(0xFF3F51B5) else Color(0xFF0288D1),
                modifier = Modifier.size(22.dp),
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = device.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "$keyboardTypeLabel • ID: ${device.id}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Surface(
            shape = CircleShape,
            color = Color(0xFF4CAF50).copy(alpha = 0.15f),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(Color(0xFF4CAF50), CircleShape)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Connected",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF2E7D32),
                )
            }
        }
    }
}

@Composable
private fun ShortcutRow(key: String, action: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        ) {
            Text(
                text = key,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
        Text(
            text = action,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun getPhysicalKeyboards(inputManager: InputManager): List<InputDevice> {
    return try {
        inputManager.inputDeviceIds.map { id ->
            inputManager.getInputDevice(id)
        }.filterNotNull().filter { device ->
            isExternalPhysicalKeyboard(device)
        }
    } catch (_: Exception) {
        emptyList()
    }
}

private fun isExternalPhysicalKeyboard(device: InputDevice): Boolean {
    if (device.isVirtual) return false

    if (device.keyboardType != 2 /* InputDevice.KEYBOARD_TYPE_ALPHANUMERIC */) return false

    if ((device.sources and InputDevice.SOURCE_KEYBOARD) != InputDevice.SOURCE_KEYBOARD) return false

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        if (!device.isExternal) return false
    }

    val name = device.name.lowercase()
    if (name.contains("gpio") ||
        name.contains("power") ||
        name.contains("volume") ||
        name.contains("touch") ||
        name.contains("button") ||
        name.contains("headset") ||
        name.contains("sensor") ||
        name.contains("pmic") ||
        name.contains("atkbd")
    ) {
        return false
    }

    return true
}

@Suppress("DEPRECATION")
private fun saveImageToGallery(context: Context, drawableResId: Int, title: String): Boolean {
    return try {
        val bitmap = BitmapFactory.decodeResource(context.resources, drawableResId) ?: return false
        val filename = "${title.lowercase().replace(" ", "_")}_layout.png"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val contentValues = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/EPKKeyboard")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }

            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
            if (uri != null) {
                resolver.openOutputStream(uri)?.use { outputStream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
                }
                contentValues.clear()
                contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, contentValues, null, null)
                true
            } else false
        } else {
            val imagesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
            val epkDir = File(imagesDir, "EPKKeyboard")
            if (!epkDir.exists()) {
                epkDir.mkdirs()
            }
            val imageFile = File(epkDir, filename)
            FileOutputStream(imageFile).use { outputStream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
            }
            val intent = Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE).apply {
                data = Uri.fromFile(imageFile)
            }
            context.sendBroadcast(intent)
            true
        }
    } catch (e: Exception) {
        e.printStackTrace()
        false
    }
}
