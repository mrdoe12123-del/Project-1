package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.compose.ContentFrame
import com.example.audio.AudioFileHelper
import com.example.data.ShortSoundContext
import com.example.data.ShortVideo
import com.example.ui.theme.DeepForest
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.LikeRose
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.VibrantGold
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun ShortCameraRecorderScreen(
    soundContext: ShortSoundContext?,
    resolveVideoSource: suspend (ShortVideo) -> Result<String>,
    onClose: () -> Unit,
    onPickVideoFallback: () -> Unit,
    onVideoReady: (Uri, ShortSoundContext?) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        hasCameraPermission = grants[Manifest.permission.CAMERA] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        hasAudioPermission = grants[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission || !hasAudioPermission) {
            permissionLauncher.launch(
                arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
            )
        }
    }

    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var isRecording by remember { mutableStateOf(false) }
    var isMuxingAudio by remember { mutableStateOf(false) }
    var elapsedMs by remember { mutableLongStateOf(0L) }
    var recorderError by remember { mutableStateOf<String?>(null) }
    var previewVideoFile by remember { mutableStateOf<File?>(null) }
    var activeRecording by remember { mutableStateOf<Recording?>(null) }
    var videoCaptureUseCase by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var resolvedSoundSource by remember { mutableStateOf<String?>(null) }
    var isSoundLoading by remember { mutableStateOf(soundContext?.sourceShort != null) }

    // Reference sound player (plays the reused sound while recording)
    val soundPlayer = remember(context) {
        ExoPlayer.Builder(context.applicationContext).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
            playWhenReady = false
        }
    }

    // Preview player (plays the newly recorded + muxed short video before publishing)
    val previewPlayer = remember(context) {
        ExoPlayer.Builder(context.applicationContext).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
            playWhenReady = true
        }
    }

    DisposableEffect(soundPlayer, previewPlayer) {
        onDispose {
            try {
                activeRecording?.stop()
            } catch (_: Exception) {
            }
            soundPlayer.release()
            previewPlayer.release()
        }
    }

    LaunchedEffect(soundContext?.sourceShort?.id) {
        val sourceShort = soundContext?.sourceShort
        if (sourceShort == null) {
            isSoundLoading = false
            resolvedSoundSource = null
            return@LaunchedEffect
        }
        isSoundLoading = true
        resolveVideoSource(sourceShort)
            .onSuccess { source ->
                resolvedSoundSource = source
                soundPlayer.setMediaItem(
                    MediaItem.Builder()
                        .setUri(source)
                        .setClippingConfiguration(
                            MediaItem.ClippingConfiguration.Builder()
                                .setEndPositionMs(AudioFileHelper.MAX_SHORT_VIDEO_DURATION_MS)
                                .build()
                        )
                        .build()
                )
                soundPlayer.prepare()
            }
            .onFailure {
                resolvedSoundSource = null
            }
        isSoundLoading = false
    }

    LaunchedEffect(previewVideoFile) {
        val file = previewVideoFile
        if (file != null && file.exists()) {
            previewPlayer.setMediaItem(MediaItem.fromUri(Uri.fromFile(file)))
            previewPlayer.prepare()
            previewPlayer.playWhenReady = true
            previewPlayer.play()
        } else {
            previewPlayer.stop()
            previewPlayer.clearMediaItems()
        }
    }

    LaunchedEffect(isRecording) {
        if (!isRecording) return@LaunchedEffect
        val startTime = System.currentTimeMillis()
        while (isRecording) {
            val current = System.currentTimeMillis() - startTime
            elapsedMs = current.coerceAtMost(AudioFileHelper.MAX_SHORT_VIDEO_DURATION_MS)
            if (current >= AudioFileHelper.MAX_SHORT_VIDEO_DURATION_MS) {
                activeRecording?.stop()
                break
            }
            delay(100L)
        }
    }

    BackHandler {
        if (isRecording) {
            activeRecording?.stop()
        } else if (previewVideoFile != null) {
            previewVideoFile = null
        } else {
            onClose()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("short_camera_recorder_screen")
    ) {
        if (!hasCameraPermission) {
            CameraPermissionFallback(
                soundContext = soundContext,
                onRequestPermission = {
                    permissionLauncher.launch(
                        arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                    )
                },
                onPickVideoFallback = onPickVideoFallback,
                onClose = onClose
            )
            return@Box
        }

        val readyFile = previewVideoFile
        if (readyFile != null) {
            // Post-recording preview with reused sound
            ContentFrame(
                player = previewPlayer,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent)
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                        )
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { previewVideoFile = null },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .testTag("camera_preview_retake_icon")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Discard clip", tint = Color.White)
                }

                if (soundContext != null) {
                    SoundPillBadge(
                        soundTitle = soundContext.soundTitle,
                        creatorName = soundContext.soundCreatorName,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 22.dp)
                    .align(Alignment.BottomCenter),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { previewVideoFile = null },
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("camera_retake_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Retake", color = Color.White, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = {
                        previewPlayer.pause()
                        onVideoReady(Uri.fromFile(readyFile), soundContext)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VibrantGold,
                        contentColor = DeepForest
                    ),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(52.dp)
                        .testTag("camera_next_post_button")
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Next • Post Short", fontWeight = FontWeight.ExtraBold)
                }
            }
            return@Box
        }

        // Live CameraX PreviewView
        val previewView = remember(context) {
            PreviewView(context).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
            }
        }

        LaunchedEffect(lensFacing, hasCameraPermission) {
            if (!hasCameraPermission) return@LaunchedEffect
            val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
            cameraProviderFuture.addListener({
                try {
                    val cameraProvider = cameraProviderFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    val qualitySelector = QualitySelector.fromOrderedList(
                        listOf(Quality.HD, Quality.SD),
                        FallbackStrategy.lowerQualityOrHigherThan(Quality.SD)
                    )
                    val recorder = Recorder.Builder()
                        .setQualitySelector(qualitySelector)
                        .build()
                    val videoCapture = VideoCapture.withOutput(recorder)
                    val selector = CameraSelector.Builder()
                        .requireLensFacing(lensFacing)
                        .build()

                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        selector,
                        preview,
                        videoCapture
                    )
                    videoCaptureUseCase = videoCapture
                    recorderError = null
                } catch (e: Exception) {
                    Log.w("ShortCamera", "Camera bind failed", e)
                    recorderError = e.localizedMessage ?: "Unable to start camera preview"
                }
            }, ContextCompat.getMainExecutor(context))
        }

        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize()
        )

        // Contrast scrims
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent)
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                    )
                )
        )

        // Top controls + sound pill
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .align(Alignment.TopCenter),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isRecording) {
                LinearProgressIndicator(
                    progress = {
                        (elapsedMs.toFloat() / AudioFileHelper.MAX_SHORT_VIDEO_DURATION_MS.toFloat())
                            .coerceIn(0f, 1f)
                    },
                    color = LikeRose,
                    trackColor = Color.White.copy(alpha = 0.25f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        if (isRecording) activeRecording?.stop() else onClose()
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .testTag("camera_close_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close camera", tint = Color.White)
                }

                if (soundContext != null) {
                    SoundPillBadge(
                        soundTitle = soundContext.soundTitle,
                        creatorName = soundContext.soundCreatorName,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .padding(horizontal = 8.dp)
                    )
                } else {
                    Surface(
                        shape = CircleShape,
                        color = ForestGreen.copy(alpha = 0.82f),
                        border = BorderStroke(1.dp, VibrantGold.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = "Record 1-Min Short",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = VibrantGold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                IconButton(
                    onClick = {
                        if (!isRecording) {
                            lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                                CameraSelector.LENS_FACING_FRONT
                            } else {
                                CameraSelector.LENS_FACING_BACK
                            }
                        }
                    },
                    enabled = !isRecording,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .testTag("camera_flip_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Cameraswitch,
                        contentDescription = "Switch camera",
                        tint = Color.White
                    )
                }
            }

            if (isRecording || elapsedMs > 0L) {
                Surface(
                    shape = CircleShape,
                    color = if (isRecording) LikeRose.copy(alpha = 0.9f) else Color.Black.copy(alpha = 0.6f),
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(
                        text = "${AudioFileHelper.formatMillis(elapsedMs)} / 01:00",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
        }

        if (recorderError != null) {
            Surface(
                color = StudioSurface.copy(alpha = 0.92f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, VibrantGold.copy(alpha = 0.5f)),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = recorderError ?: "Camera unavailable",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = onPickVideoFallback,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VibrantGold,
                            contentColor = DeepForest
                        )
                    ) {
                        Text("Pick Video Instead", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (isMuxingAudio || isSoundLoading) {
            Surface(
                color = Color.Black.copy(alpha = 0.78f),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, VibrantGold.copy(alpha = 0.6f)),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        color = VibrantGold,
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.5.dp
                    )
                    Text(
                        text = if (isMuxingAudio) "Applying original video sound..." else "Loading sound...",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }

        // Bottom TikTok capture controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 22.dp)
                .align(Alignment.BottomCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onPickVideoFallback,
                enabled = !isRecording && !isMuxingAudio,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(20.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("camera_upload_gallery_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.VideoLibrary,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Upload", color = Color.White, style = MaterialTheme.typography.labelMedium)
            }

            CameraRecordShutterButton(
                isRecording = isRecording,
                enabled = videoCaptureUseCase != null && !isMuxingAudio && !isSoundLoading,
                onClick = {
                    val vc = videoCaptureUseCase ?: return@CameraRecordShutterButton
                    if (isRecording) {
                        activeRecording?.stop()
                        return@CameraRecordShutterButton
                    }

                    val rawOutFile = AudioFileHelper.createTempCameraVideoFile(context)
                    val outputOptions = FileOutputOptions.Builder(rawOutFile).build()
                    var pendingRecording = vc.output.prepareRecording(context, outputOptions)
                    // When reusing another video's sound, mute mic capture if not needed or keep mic if no external sound
                    val shouldRecordMic = hasAudioPermission && resolvedSoundSource == null
                    if (shouldRecordMic) {
                        pendingRecording = pendingRecording.withAudioEnabled()
                    }

                    activeRecording = pendingRecording.start(
                        ContextCompat.getMainExecutor(context)
                    ) { event ->
                        when (event) {
                            is VideoRecordEvent.Start -> {
                                isRecording = true
                                elapsedMs = 0L
                                if (resolvedSoundSource != null) {
                                    soundPlayer.seekTo(0L)
                                    soundPlayer.playWhenReady = true
                                    soundPlayer.play()
                                }
                            }
                            is VideoRecordEvent.Finalize -> {
                                isRecording = false
                                soundPlayer.pause()
                                activeRecording = null
                                if (event.hasError()) {
                                    rawOutFile.delete()
                                    recorderError = "Recording error (${event.error}). Try again or upload a video."
                                } else {
                                    val soundSrc = resolvedSoundSource
                                    if (!soundSrc.isNullOrBlank()) {
                                        scope.launch {
                                            isMuxingAudio = true
                                            val finalFile = AudioFileHelper.muxVideoWithOriginalAudio(
                                                context = context,
                                                recordedVideoFile = rawOutFile,
                                                originalAudioSourcePathOrUrl = soundSrc
                                            )
                                            isMuxingAudio = false
                                            previewVideoFile = finalFile
                                        }
                                    } else {
                                        previewVideoFile = rawOutFile
                                    }
                                }
                            }
                        }
                    }
                }
            )

            // Placeholder spacer/indicator to keep shutter centered
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(84.dp)
            ) {
                Text(
                    text = if (resolvedSoundSource != null) "Sound Sync" else "60s Max",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = VibrantGold
                )
            }
        }
    }
}

@Composable
private fun CameraRecordShutterButton(
    isRecording: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val pulseTransition = rememberInfiniteTransition(label = "record_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.09f,
        animationSpec = infiniteRepeatable(
            animation = tween(650),
            repeatMode = RepeatMode.Reverse
        ),
        label = "record_scale"
    )

    Box(
        modifier = Modifier
            .size(84.dp)
            .scale(if (isRecording) pulseScale else 1f)
            .clip(CircleShape)
            .border(4.dp, if (isRecording) LikeRose else VibrantGold, CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag("camera_record_shutter_button"),
        contentAlignment = Alignment.Center
    ) {
        if (isRecording) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(LikeRose),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Stop,
                    contentDescription = "Stop recording",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(LikeRose)
            )
        }
    }
}

@Composable
private fun SoundPillBadge(
    soundTitle: String,
    creatorName: String?,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = Color.Black.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, VibrantGold.copy(alpha = 0.7f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = VibrantGold,
                modifier = Modifier.size(16.dp)
            )
            Column(modifier = Modifier.weight(1f, fill = false)) {
                Text(
                    text = soundTitle,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!creatorName.isNullOrBlank()) {
                    Text(
                        text = "Original sound • @$creatorName",
                        style = MaterialTheme.typography.labelSmall,
                        color = VibrantGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun CameraPermissionFallback(
    soundContext: ShortSoundContext?,
    onRequestPermission: () -> Unit,
    onPickVideoFallback: () -> Unit,
    onClose: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioObsidian)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp)
    ) {
        IconButton(
            onClick = onClose,
            modifier = Modifier
                .align(Alignment.TopStart)
                .minimumInteractiveComponentSize()
        ) {
            Icon(Icons.Rounded.Close, contentDescription = "Close camera", tint = Color.White)
        }

        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(ForestGreen.copy(alpha = 0.6f))
                    .border(2.dp, VibrantGold, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Videocam,
                    contentDescription = null,
                    tint = VibrantGold,
                    modifier = Modifier.size(36.dp)
                )
            }
            Text(
                text = "Camera Access Required",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (soundContext != null) {
                    "Allow camera access to record your 1-minute video reusing \"${soundContext.soundTitle}\"."
                } else {
                    "Allow camera and microphone access to record a 1-minute Short video."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.78f),
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onRequestPermission,
                colors = ButtonDefaults.buttonColors(
                    containerColor = VibrantGold,
                    contentColor = DeepForest
                ),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("grant_camera_permission_button")
            ) {
                Text("Allow Camera", fontWeight = FontWeight.ExtraBold)
            }
            OutlinedButton(
                onClick = onPickVideoFallback,
                border = BorderStroke(1.dp, VibrantGold.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Pick Video from Device Instead", color = VibrantGold, fontWeight = FontWeight.Bold)
            }
        }
    }
}
