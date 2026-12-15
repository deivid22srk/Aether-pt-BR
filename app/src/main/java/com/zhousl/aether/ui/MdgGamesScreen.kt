package com.zhousl.aether.ui

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.zhousl.aether.R
import com.zhousl.aether.storage.MdgGamesStorage
import java.io.File
import java.io.FileNotFoundException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Tela da pasta `/storage/emulated/0/Download/mdg-emu-games/`.
 *
 * Explica por que a permissão é necessária, concede o acesso (Android 11+:
 * "Todos os arquivos"; Android 10-: permissões legadas) e lista os arquivos,
 * exibindo as imagens da pasta com [AetherImage].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MdgGamesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var hasAccess by remember { mutableStateOf(MdgGamesStorage.hasAllFilesAccess(context)) }
    var requestedOnce by remember { mutableStateOf(false) }
    var files by remember { mutableStateOf<List<File>>(emptyList()) }
    var folderMissing by remember { mutableStateOf(false) }
    var loadFailed by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasAccess = MdgGamesStorage.hasAllFilesAccess(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val legacyPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        hasAccess = result.values.any { it } && MdgGamesStorage.hasAllFilesAccess(context)
    }

    fun requestAccess() {
        requestedOnce = true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching { context.startActivity(MdgGamesStorage.allFilesAccessIntent(context)) }
                .onFailure {
                    runCatching { context.startActivity(MdgGamesStorage.appSettingsIntent(context)) }
                }
        } else {
            legacyPermissionLauncher.launch(MdgGamesStorage.legacyPermissions())
        }
    }

    LaunchedEffect(hasAccess) {
        if (!hasAccess) {
            files = emptyList()
            return@LaunchedEffect
        }
        loading = true
        folderMissing = false
        loadFailed = false
        val result = withContext(Dispatchers.IO) { MdgGamesStorage.listMdgGames() }
        result.fold(
            onSuccess = { files = it },
            onFailure = { error ->
                files = emptyList()
                if (error.cause is FileNotFoundException) folderMissing = true else loadFailed = true
            },
        )
        loading = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.mdg_games_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.common_back))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.mdg_games_description),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = stringResource(R.string.mdg_folder_path),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )

            if (!hasAccess) {
                Button(onClick = ::requestAccess, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.mdg_permission_grant))
                }
                OutlinedButton(
                    onClick = {
                        runCatching { context.startActivity(MdgGamesStorage.appSettingsIntent(context)) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.mdg_open_settings))
                }
                if (requestedOnce) {
                    Text(
                        text = stringResource(R.string.mdg_permission_denied),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                return@Column
            }

            Text(
                text = stringResource(R.string.mdg_permission_granted),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )

            when {
                loading -> {
                    Spacer(Modifier.height(8.dp))
                    RowLoading()
                }
                folderMissing -> Text(
                    stringResource(R.string.mdg_folder_missing, MdgGamesStorage.MDG_GAMES_ABSOLUTE_PATH),
                )
                loadFailed -> Text(stringResource(R.string.mdg_permission_denied))
                files.isEmpty() -> Text(stringResource(R.string.mdg_empty_folder))
                else -> {
                    val images = files.filter { !it.isDirectory && MdgGamesStorage.isImageFile(it) }
                    if (images.isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.chat_files),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(96.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = images.size < 12),
                            contentPadding = PaddingValues(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(images, key = { it.absolutePath }) { image ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    AetherImage(
                                        model = image,
                                        contentDescription = image.name,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(96.dp),
                                    )
                                    Text(image.name, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                }
                            }
                        }
                    } else {
                        Text(stringResource(R.string.mdg_no_images))
                    }
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        items(files, key = { it.absolutePath }) { file ->
                            Column {
                                Text(file.name, style = MaterialTheme.typography.bodyMedium)
                                if (!file.isDirectory) {
                                    Text(
                                        text = MdgGamesStorage.formatSize(file.length()),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
private fun RowLoading() {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.mdg_loading))
            Icon(Icons.Rounded.Folder, contentDescription = null)
            Icon(Icons.Rounded.Image, contentDescription = null)
        }
    }
}
