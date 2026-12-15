package com.zhousl.aether.storage

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.ContextCompat
import java.io.File
import java.io.FileNotFoundException

/**
 * Acesso à pasta de jogos do MDG em `/storage/emulated/0/Download/mdg-emu-games/`.
 *
 * O app usa targetSdk 28 de propósito (execução do Alpine/ELF em armazenamento
 * privado do app), mas em dispositivos Android 11+ o acesso amplo a pastas
 * arbitrárias via [File] exige "Todos os arquivos" (MANAGE_EXTERNAL_STORAGE).
 */
object MdgGamesStorage {
    const val MDG_GAMES_RELATIVE_PATH = "Download/mdg-emu-games"
    const val MDG_GAMES_ABSOLUTE_PATH = "/storage/emulated/0/Download/mdg-emu-games/"

    private val imageExtensions = setOf("jpg", "jpeg", "png", "webp", "gif", "avif", "bmp")

    @Suppress("DEPRECATION")
    fun mdgGamesDir(): File {
        val base = try {
            Environment.getExternalStorageDirectory()
        } catch (_: Exception) {
            null
        }
        return if (base != null) File(base, MDG_GAMES_RELATIVE_PATH)
        else File(MDG_GAMES_ABSOLUTE_PATH)
    }

    /** True quando o app pode ler pastas arbitrárias do armazenamento externo. */
    fun hasAllFilesAccess(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_EXTERNAL_STORAGE,
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    /** Permissões legadas/granulares para Android 10 ou anterior (e reforço no 13+). */
    fun legacyPermissions(): Array<String> {
        val permissions = mutableListOf(
            Manifest.permission.READ_EXTERNAL_STORAGE,
            Manifest.permission.WRITE_EXTERNAL_STORAGE,
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions += listOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_AUDIO,
            )
        }
        return permissions.toTypedArray()
    }

    /** Abre a tela do sistema para conceder "Todos os arquivos" ao app (Android 11+). */
    fun allFilesAccessIntent(context: Context): Intent {
        val packageUri = Uri.parse("package:${context.packageName}")
        return Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, packageUri)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun appSettingsIntent(context: Context): Intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    /**
     * Lista o conteúdo de mdg-emu-games sem travar quando a pasta não existe
     * ou não pode ser lida. Retorna falha com mensagem tratável pela UI.
     */
    fun listMdgGames(dir: File = mdgGamesDir()): Result<List<File>> = runCatching {
        if (!dir.exists()) throw FileNotFoundException(dir.absolutePath)
        if (!dir.canRead()) throw SecurityException("Sem permissão de leitura: ${dir.absolutePath}")
        val children = dir.listFiles()
            ?: throw SecurityException("Não foi possível listar: ${dir.absolutePath}")
        children.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
    }.recoverCatching { error ->
        throw MdgGamesException(error)
    }

    fun isImageFile(file: File): Boolean =
        file.extension.lowercase() in imageExtensions

    fun formatSize(bytes: Long): String = when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "${bytes / 1024} KB"
        bytes < 1024 * 1024 * 1024 -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
        else -> String.format("%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
    }
}

class MdgGamesException(cause: Throwable) : Exception(cause.message, cause)
