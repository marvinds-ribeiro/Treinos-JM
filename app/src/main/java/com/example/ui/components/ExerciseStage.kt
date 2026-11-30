package com.example.ui.components

import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.ExerciseMediaStore
import com.example.domain.BiologicalSex
import com.example.domain.ExerciseInstruction
import com.example.domain.ExerciseLibrary
import com.example.ui.theme.PaleMintContainer
import com.example.ui.theme.OnPaleMint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private sealed interface StageMedia {
    data object None : StageMedia
    data class Video(val source: ExerciseMediaStore.Source) : StageMedia
    data class Still(val bitmap: ImageBitmap) : StageMedia
}

/**
 * Palco do exercício: vídeo em loop da execução com os músculos destacados.
 * Enquanto o vídeo não chega (ou quando o exercício não tem vídeo), mostra o mapa muscular.
 * O botão no canto alterna entre o vídeo e o mapa.
 */
@Composable
fun ExerciseStage(
    exercise: ExerciseInstruction,
    sex: BiologicalSex,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val library = remember(exercise.libraryId, exercise.name) { ExerciseLibrary.resolve(context, exercise) }

    val media by produceState<StageMedia>(initialValue = StageMedia.None, library?.id) {
        val lib = library
        if (lib == null) {
            value = StageMedia.None
            return@produceState
        }
        suspend fun present(resolved: ExerciseMediaStore.Resolved): Boolean {
            resolved.video?.let { value = StageMedia.Video(it); return true }
            val still = resolved.image?.let { decode(context, it) }
            if (still != null) value = StageMedia.Still(still)
            return false
        }
        value = StageMedia.None
        if (!present(ExerciseMediaStore.local(context, lib.id))) {
            present(ExerciseMediaStore.ensure(context, lib))
        }
    }

    var showMuscles by remember(exercise.exerciseId) { mutableStateOf(false) }
    val hasMotion = media !is StageMedia.None

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(4f / 3f)
            .clip(RoundedCornerShape(24.dp))
            .background(Color.White)
    ) {
        Crossfade(
            targetState = if (showMuscles) StageMedia.None else media,
            label = "palco do exercício"
        ) { current ->
            when (current) {
                is StageMedia.Video -> LoopingVideo(current.source, Modifier.fillMaxSize())
                is StageMedia.Still -> Image(
                    bitmap = current.bitmap,
                    contentDescription = "Posição do exercício ${exercise.name}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                StageMedia.None -> MuscleMap(
                    sex = sex,
                    primaryMuscles = exercise.primaryMuscles,
                    secondaryMuscles = exercise.secondaryMuscles,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 36.dp, vertical = 14.dp)
                )
            }
        }

        if (hasMotion) {
            FilledTonalIconButton(
                onClick = { showMuscles = !showMuscles },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
                    .size(48.dp),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = PaleMintContainer,
                    contentColor = OnPaleMint
                )
            ) {
                Icon(
                    imageVector = if (showMuscles) Icons.Rounded.PlayArrow else Icons.Rounded.AccessibilityNew,
                    contentDescription = if (showMuscles) "Ver a execução" else "Ver o mapa de músculos"
                )
            }
        }
    }
}

private suspend fun decode(context: android.content.Context, source: ExerciseMediaStore.Source): ImageBitmap? =
    withContext(Dispatchers.IO) {
        runCatching {
            when (source) {
                is ExerciseMediaStore.Source.LocalFile -> BitmapFactory.decodeFile(source.file.absolutePath)
                is ExerciseMediaStore.Source.Asset -> context.assets.open(source.path).use { BitmapFactory.decodeStream(it) }
            }?.asImageBitmap()
        }.getOrNull()
    }

@Composable
private fun LoopingVideo(source: ExerciseMediaStore.Source, modifier: Modifier) {
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            TextureView(ctx).also { view ->
                view.surfaceTextureListener = LoopingVideoListener(view, source)
            }
        },
        update = { view ->
            (view.surfaceTextureListener as? LoopingVideoListener)?.changeSource(source)
        }
    )
}

/** Toca o arquivo em loop, sem som, recortando o centro para preencher o palco. */
private class LoopingVideoListener(
    private val view: TextureView,
    private var source: ExerciseMediaStore.Source
) : TextureView.SurfaceTextureListener {

    private var player: MediaPlayer? = null
    private var surface: Surface? = null

    fun changeSource(newSource: ExerciseMediaStore.Source) {
        if (newSource == source) return
        source = newSource
        surface?.let { start(it) }
    }

    private fun start(target: Surface) {
        release()
        val mp = MediaPlayer()
        player = mp
        try {
            when (val current = source) {
                is ExerciseMediaStore.Source.LocalFile -> mp.setDataSource(current.file.absolutePath)
                is ExerciseMediaStore.Source.Asset -> view.context.assets.openFd(current.path).use { fd ->
                    mp.setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
                }
            }
            mp.setSurface(target)
            mp.isLooping = true
            mp.setVolume(0f, 0f)
            mp.setOnVideoSizeChangedListener { _, width, height -> applyCenterCrop(width, height) }
            mp.setOnPreparedListener { it.start() }
            mp.setOnErrorListener { _, _, _ -> true }
            mp.prepareAsync()
        } catch (_: Exception) {
            release()
        }
    }

    private fun applyCenterCrop(videoWidth: Int, videoHeight: Int) {
        val viewWidth = view.width.toFloat()
        val viewHeight = view.height.toFloat()
        if (videoWidth <= 0 || videoHeight <= 0 || viewWidth <= 0f || viewHeight <= 0f) return
        val videoRatio = videoWidth.toFloat() / videoHeight
        val viewRatio = viewWidth / viewHeight
        val scaleX: Float
        val scaleY: Float
        if (videoRatio > viewRatio) {
            scaleX = videoRatio / viewRatio
            scaleY = 1f
        } else {
            scaleX = 1f
            scaleY = viewRatio / videoRatio
        }
        view.setTransform(Matrix().apply { setScale(scaleX, scaleY, viewWidth / 2f, viewHeight / 2f) })
    }

    private fun release() {
        player?.let { runCatching { it.release() } }
        player = null
    }

    override fun onSurfaceTextureAvailable(texture: SurfaceTexture, width: Int, height: Int) {
        val created = Surface(texture)
        surface = created
        start(created)
    }

    override fun onSurfaceTextureSizeChanged(texture: SurfaceTexture, width: Int, height: Int) {
        val current = player ?: return
        runCatching { applyCenterCrop(current.videoWidth, current.videoHeight) }
    }

    override fun onSurfaceTextureDestroyed(texture: SurfaceTexture): Boolean {
        release()
        surface?.release()
        surface = null
        return true
    }

    override fun onSurfaceTextureUpdated(texture: SurfaceTexture) = Unit
}
