package com.zhousl.aether.ui

import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.ImageNotSupported
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.zhousl.aether.R
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Componente reutilizável de imagem do Aether, baseado em Coil (cache em
 * memória e disco padrão do Coil).
 *
 * Aceita como [model]:
 * - [File] local (ex.: capas em `mdg-emu-games/`, já com permissão concedida),
 * - [Uri] (`file://`, `content://` ou `http(s)://`),
 * - [String] URL remota, caminho de arquivo ou `data:image/...;base64,...`,
 * - [ByteArray] de imagem codificada (PNG/JPEG/WebP...),
 * - Base64 pura via [AetherImageFromBase64].
 *
 * Trata carregamento (spinner), erro (ícone + texto) e placeholder vazio.
 */
@Composable
fun AetherImage(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    when (model) {
        null -> AetherImagePlaceholder(modifier)
        is ByteArray -> AetherImageFromBytes(model, contentDescription, modifier, contentScale)
        is String -> {
            val base64Bytes = rememberDecodedBase64(model)
            if (base64Bytes != null) {
                AetherImageFromBytes(base64Bytes, contentDescription, modifier, contentScale)
            } else {
                CoilAetherImage(model, contentDescription, modifier, contentScale)
            }
        }
        else -> CoilAetherImage(model, contentDescription, modifier, contentScale)
    }
}

@Composable
fun AetherImageFromBase64(
    base64: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val bytes = rememberDecodedBase64(base64, forceDecode = true)
    if (bytes != null) {
        AetherImageFromBytes(bytes, contentDescription, modifier, contentScale)
    } else {
        CoilAetherImage(base64, contentDescription, modifier, contentScale)
    }
}

@Composable
private fun CoilAetherImage(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier,
    contentScale: ContentScale,
) {
    val context = LocalContext.current
    val request = ImageRequest.Builder(context)
        .data(model)
        .crossfade(true)
        .build()
    SubcomposeAsyncImage(
        model = request,
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = contentScale,
        loading = {
            Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.size(28.dp))
            }
        },
        error = {
            AetherImageErrorPlaceholder(modifier)
        },
    )
}

@Composable
private fun AetherImageFromBytes(
    bytes: ByteArray,
    contentDescription: String?,
    modifier: Modifier,
    contentScale: ContentScale,
) {
    val decodeState = produceState<Pair<Boolean, ImageBitmap?>>(initialValue = false to null, bytes) {
        val decoded = withContext(Dispatchers.IO) {
            decodeSampledBitmap(bytes, maxDimension = 1024)
        }
        value = true to decoded
    }
    val (finished, bitmap) = decodeState.value
    when {
        bitmap != null -> Image(
            bitmap = bitmap,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale,
        )
        finished -> AetherImageErrorPlaceholder(modifier)
        else -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(Modifier.size(28.dp))
        }
    }
}

@Composable
private fun AetherImagePlaceholder(modifier: Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Icon(Icons.Rounded.ImageNotSupported, contentDescription = null)
    }
}

@Composable
private fun AetherImageErrorPlaceholder(modifier: Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(8.dp)) {
            Icon(Icons.Rounded.BrokenImage, contentDescription = null)
            Text(stringResource(R.string.aether_image_error))
        }
    }
}

/** Decodes a raw Base64 string or a `data:image/...;base64,` URI. Returns null otherwise. */
@Composable
private fun rememberDecodedBase64(rawValue: String, forceDecode: Boolean = false): ByteArray? {
    val payload = when {
        rawValue.startsWith("data:image/") && rawValue.contains(";base64,") ->
            rawValue.substringAfter(";base64,")
        forceDecode && rawValue.isNotBlank() -> rawValue
        else -> return null
    }
    // State keyed by payload so recompositions don't re-decode needlessly.
    val state = produceState<ByteArray?>(initialValue = null, payload) {
        value = withContext(Dispatchers.IO) { runCatching { Base64.decode(payload, Base64.DEFAULT) }.getOrNull() }
    }
    return state.value
}

private fun decodeSampledBitmap(bytes: ByteArray, maxDimension: Int): ImageBitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (bounds.outWidth / sample > maxDimension || bounds.outHeight / sample > maxDimension) {
        sample *= 2
    }
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options) ?: return null
    return bitmap.asImageBitmap()
}
