package com.zhousl.aether

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.zhousl.aether.ui.MdgGamesScreen
import com.zhousl.aether.ui.theme.AetherTheme

/** Activity dedicada à pasta `mdg-emu-games` (permissão + listagem + imagens). */
class MdgGamesActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AetherTheme {
                MdgGamesScreen(onBack = { finish() })
            }
        }
    }
}
