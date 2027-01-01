package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.FavoriteFood
import com.example.data.HealthRating
import com.example.data.MealImageCodec
import com.example.data.MealType
import com.example.data.QUICK_FOOD_PRESETS
import com.example.data.QuickFoodPreset
import com.example.data.ScannedFoodResult
import com.example.ui.components.HandPortionGuideCard
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidScanPulseOrb
import com.example.ui.components.MealThumbnailBox
import com.example.ui.components.SnapCalDrawableImage
import com.example.ui.components.healthColorPair
import com.example.ui.theme.LocalSemanticPalette
import com.example.viewmodel.ScanUiState
import com.example.viewmodel.SnapCalSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun ScanScreen(
    snapshot: SnapCalSnapshot,
    scanState: ScanUiState,
    onBitmapCaptured: (Bitmap) -> Unit,
    onVoiceCaptured: (String) -> Unit,
    onPresetSelected: (QuickFoodPreset) -> Unit,
    onFavoriteSelected: (FavoriteFood) -> Unit,
    onSpeakFood: (ScannedFoodResult, Double) -> Unit,
    onSaveMeal: (ScannedFoodResult, MealType, Double, String, Boolean) -> Unit,
    onDismissResult: () -> Unit,
    onNotify: (String) -> Unit,
    onLogWalkMinutes: ((Long) -> Unit)? = null,
    onOpenHealthProfile: (() -> Unit)? = null,
    onSpeakGuide: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var presetFilter by remember { mutableStateOf("ALL") }
    val filteredPresets = remember(searchQuery, presetFilter) {
        val trimmed = searchQuery.trim()
        QUICK_FOOD_PRESETS.filter { preset ->
            val matchesQuery = trimmed.isEmpty() || preset.name.contains(trimmed, ignoreCase = true)
            val matchesFilter = when (presetFilter) {
                "GOOD" -> preset.healthRating == HealthRating.GOOD
                "PROTEIN" -> preset.proteinG >= 8.0
                "ENERGY" -> preset.carbsG >= 25.0
                else -> true
            }
            matchesQuery && matchesFilter
        }
    }
    val presetRows = remember(filteredPresets) { filteredPresets.chunked(3) }

    fun handlePhotoUri(uri: Uri, errorText: String) {
        scope.launch {
            val bmp = withContext(Dispatchers.IO) { decodeBitmapFromUri(context, uri) }
            if (bmp != null) onBitmapCaptured(bmp)
            else onNotify(errorText)
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { saved ->
        if (saved) {
            pendingPhotoUri?.let { uri ->
                handlePhotoUri(uri, "Could not open camera photo.")
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = createTempPhotoUri(context)
            pendingPhotoUri = uri
            takePictureLauncher.launch(uri)
        } else {
            onNotify("Camera access needed to snap food. You can also pick a photo.")
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            handlePhotoUri(uri, "Could not open selected photo.")
        }
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                onVoiceCaptured(spoken)
            }
        }
    }

    fun launchCameraFlow() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            val uri = createTempPhotoUri(context)
            pendingPhotoUri = uri
            takePictureLauncher.launch(uri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun launchVoiceFlow() {
        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Say what you ate")
            }
            voiceLauncher.launch(intent)
        } catch (_: Exception) {
            onNotify("Voice input is not available on this phone.")
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Add Food",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = "Snap, pick, speak, or type",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Instant Scan State Display
        item {
            when (val currentState = scanState) {
                is ScanUiState.Analyzing -> {
                    LiquidGlassCard(
                        shape = RoundedCornerShape(32.dp),
                        strong = true,
                        tint = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("scan_analyzing_card")
                            .semantics { liveRegion = LiveRegionMode.Polite }
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp)
                        ) {
                            LiquidScanPulseOrb(orbSize = 98.dp)
                            Spacer(modifier = Modifier.height(18.dp))
                            Text(
                                text = currentState.message,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Checking plate & nutrition...",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                            )
                        }
                    }
                }

                is ScanUiState.ResultReady -> {
                    ScanResultCard(
                        food = currentState.result,
                        previewBitmap = currentState.previewBitmap,
                        dailyProteinGoal = snapshot.profile.dailyProteinGoal,
                        dailyCarbsGoal = snapshot.profile.dailyCarbsGoal,
                        dailyFatGoal = snapshot.profile.dailyFatGoal,
                        onSpeak = { adjustedFood, mult -> onSpeakFood(adjustedFood, mult) },
                        onSave = { adjustedFood, type, mult, label, fav ->
                            onSaveMeal(adjustedFood, type, mult, label, fav)
                        },
                        onDismiss = onDismissResult,
                        userProfile = snapshot.profile,
                        onLogWalkMinutes = onLogWalkMinutes,
                        onOpenHealthProfile = onOpenHealthProfile,
                        onSpeakMessage = onSpeakGuide ?: onNotify
                    )
                }

                is ScanUiState.Error -> {
                    val sem = LocalSemanticPalette.current
                    LiquidGlassCard(
                        shape = RoundedCornerShape(26.dp),
                        tint = sem.limitBg,
                        accentBorder = sem.limitFg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("scan_error_banner")
                            .semantics { liveRegion = LiveRegionMode.Assertive }
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = sem.limitFg,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = currentState.message,
                                style = MaterialTheme.typography.bodyLarge,
                                color = sem.limitFg,
                                textAlign = TextAlign.Center
                            )
                            OutlinedButton(
                                onClick = onDismissResult,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("retry_scan_button")
                            ) {
                                Text("Try Again")
                            }
                        }
                    }
                }

                ScanUiState.Idle -> {
                    ScanActionHero(
                        onCameraClick = { launchCameraFlow() },
                        onGalleryClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onVoiceClick = { launchVoiceFlow() },
                        onSpeakGuide = onSpeakGuide ?: onNotify
                    )
                }
            }
        }

        // Favorites Horizontal Strip
        if (snapshot.favorites.isNotEmpty() && scanState is ScanUiState.Idle) {
            item {
                Text(
                    text = "My Favorites",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.semantics { heading() }
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    snapshot.favorites.forEach { fav ->
                        val (fg, bg) = healthColorPair(fav.healthEnum())
                        LiquidGlassCard(
                            shape = RoundedCornerShape(22.dp),
                            tint = bg,
                            accentBorder = fg,
                            modifier = Modifier
                                .width(126.dp)
                                .semantics(mergeDescendants = true) {
                                    role = Role.Button
                                    contentDescription = "Favorite ${fav.name}, ${fav.calories} calories, ${fav.healthEnum().label}"
                                }
                                .clickable { onFavoriteSelected(fav) }
                                .testTag("fav_preset_${fav.id}")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp)
                            ) {
                                MealThumbnailBox(
                                    imageBase64 = fav.imageBase64,
                                    emoji = fav.foodEmoji,
                                    foodName = fav.name,
                                    backgroundColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                                    boxSize = 48.dp,
                                    cornerRadius = 14.dp,
                                    emojiSize = 24.sp
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = fav.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1
                                )
                                Text(
                                    text = "${fav.calories} cal",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = fg,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Universal Quick-Tap Food Grid with Search & Visual Filters
        if (scanState is ScanUiState.Idle) {
            item {
                Text(
                    text = "Quick Tap Food",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .semantics { heading() }
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Type any food (e.g., 2 eggs & toast)") },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            val trimmed = searchQuery.trim()
                            if (trimmed.length >= 2) {
                                onVoiceCaptured(trimmed)
                            }
                        }
                    ),
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("clear_preset_search_button")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("preset_search_input")
                )
                if (searchQuery.trim().length >= 2) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { onVoiceCaptured(searchQuery.trim()) },
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("type_check_food_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Check \"${searchQuery.trim()}\"",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                val filters = listOf(
                    "ALL" to "All",
                    "GOOD" to "🟢 Good",
                    "PROTEIN" to "💪 Protein",
                    "ENERGY" to "⚡ Energy"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val sem = LocalSemanticPalette.current
                    filters.forEach { (key, label) ->
                        val isSel = presetFilter == key
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isSel) MaterialTheme.colorScheme.primary else sem.glassSurface,
                            border = BorderStroke(
                                1.dp,
                                if (isSel) Color.Transparent else sem.glassBorderTop.copy(alpha = 0.6f)
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(50))
                                .semantics(mergeDescendants = true) {
                                    this.selected = isSel
                                    role = Role.RadioButton
                                    contentDescription = "Filter $label"
                                }
                                .clickable { presetFilter = key }
                                .testTag("preset_filter_${key.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
            if (filteredPresets.isEmpty()) {
                item {
                    LiquidGlassCard(
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (searchQuery.trim().length >= 2) {
                                    "Not in quick list — tap Check above to get calories, burn plan & safety advice."
                                } else {
                                    "No quick match found. Try Take Photo, Speak, or type any food above."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            OutlinedButton(
                                onClick = {
                                    searchQuery = ""
                                    presetFilter = "ALL"
                                },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Show All Foods")
                            }
                        }
                    }
                }
            } else {
                items(presetRows.size) { rowIndex ->
                    val rowItems = presetRows[rowIndex]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { preset ->
                            PresetFoodTile(
                                preset = preset,
                                onClick = { onPresetSelected(preset) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(3 - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }
}

@Composable
private fun ScanActionHero(
    onCameraClick: () -> Unit,
    onGalleryClick: () -> Unit,
    onVoiceClick: () -> Unit,
    onSpeakGuide: (String) -> Unit
) {
    val sem = LocalSemanticPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(30.dp))
                .border(
                    BorderStroke(1.5.dp, sem.glassBorderTop),
                    RoundedCornerShape(30.dp)
                )
                .semantics(mergeDescendants = true) {
                    role = Role.Button
                    contentDescription = "Point camera at your plate to scan food"
                }
                .clickable(onClick = onCameraClick)
                .testTag("scan_hero_card")
        ) {
            SnapCalDrawableImage(
                drawableRes = R.drawable.snapcal_scan_guide_1798695432602,
                contentDescription = "Sample healthy plate to scan",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.62f))
                        )
                    )
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(18.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CameraAlt,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Point camera at your plate",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
            }
        }

        // Clean 10% single-accent Camera CTA
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(MaterialTheme.colorScheme.primary)
                .border(
                    BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                    RoundedCornerShape(22.dp)
                )
                .semantics(mergeDescendants = true) {
                    role = Role.Button
                    contentDescription = "Take Photo"
                }
                .clickable(onClick = onCameraClick)
                .testTag("take_photo_button")
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.CameraAlt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    "Take Photo",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
        }

        // Calm 30% neutral Gallery + Speak pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = onGalleryClick,
                shape = RoundedCornerShape(22.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = sem.glassSurfaceStrong,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp)
                    .testTag("pick_photo_button")
            ) {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Gallery", style = MaterialTheme.typography.labelLarge)
            }

            Button(
                onClick = onVoiceClick,
                shape = RoundedCornerShape(22.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = sem.glassSurfaceStrong,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp)
                    .testTag("speak_food_button")
            ) {
                Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Speak", style = MaterialTheme.typography.labelLarge)
            }
        }

        // Visual Accuracy Tips Strip
        LiquidGlassCard(
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                ScanTipPill(icon = Icons.Rounded.WbSunny, label = "Good Light")
                ScanTipPill(icon = Icons.Rounded.RestaurantMenu, label = "Full Plate")
                ScanTipPill(icon = Icons.Rounded.CenterFocusStrong, label = "Top View")
            }
        }

        // Easy hand-size portion guide for accurate visual estimating
        HandPortionGuideCard(onSpeakText = onSpeakGuide)
    }
}

@Composable
private fun ScanTipPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier.semantics(mergeDescendants = true) {}
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = LocalSemanticPalette.current.accentInk,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun PresetFoodTile(
    preset: QuickFoodPreset,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (fg, bg) = healthColorPair(preset.healthRating)
    LiquidGlassCard(
        shape = RoundedCornerShape(22.dp),
        modifier = modifier
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = "${preset.name}, ${preset.calories} calories, ${preset.healthRating.label}"
            }
            .clickable(onClick = onClick)
            .testTag("preset_${preset.name.lowercase().replace(" ", "_")}")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 6.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(bg)
            ) {
                Text(text = preset.emoji, fontSize = 24.sp)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = preset.name,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
            Text(
                text = "${preset.calories} cal",
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private fun createTempPhotoUri(context: Context): Uri {
    val dir = File(context.cacheDir, "meal_photos").apply { mkdirs() }
    val photoFile = File.createTempFile("scan_", ".jpg", dir)
    return FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        photoFile
    )
}

private fun decodeBitmapFromUri(context: Context, uri: Uri): Bitmap? {
    return try {
        val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val maxDim = 640
                val w = info.size.width
                val h = info.size.height
                if (w > maxDim || h > maxDim) {
                    val scale = maxDim.toFloat() / maxOf(w, h).toFloat()
                    decoder.setTargetSize(
                        (w * scale).toInt().coerceAtLeast(1),
                        (h * scale).toInt().coerceAtLeast(1)
                    )
                }
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
        }
        MealImageCodec.scaleDown(raw, 640)
    } catch (_: Exception) {
        null
    }
}
