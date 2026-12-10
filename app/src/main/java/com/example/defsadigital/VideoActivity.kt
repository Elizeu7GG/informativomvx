package com.example.defsadigital

import android.net.Uri
import android.os.Bundle
import android.widget.MediaController
import android.widget.Toast
import android.widget.VideoView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton

/**
 * Tela de reprodução do vídeo institucional de encerramento das provas.
 * O arquivo vive em `res/raw` (dentro do APK), então não depende de rede.
 * Registro no plano: PLANO_E_ESTADO.md seção 2.9.
 */
class VideoActivity : AppCompatActivity() {

    private lateinit var videoPlayer: VideoView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_video)
        setTitle(R.string.video_titulo)

        videoPlayer = findViewById(R.id.video_player)
        val controller = MediaController(this).apply { setAnchorView(videoPlayer) }
        videoPlayer.setMediaController(controller)
        videoPlayer.setVideoURI(
            Uri.parse("android.resource://$packageName/${R.raw.mundivox_2026}")
        )
        videoPlayer.setOnPreparedListener { it.start() }
        videoPlayer.setOnErrorListener { _, _, _ ->
            Toast.makeText(this, R.string.video_erro, Toast.LENGTH_LONG).show()
            finish()
            true
        }

        findViewById<MaterialButton>(R.id.button_fechar_video).setOnClickListener { finish() }
    }

    override fun onPause() {
        super.onPause()
        if (videoPlayer.isPlaying) videoPlayer.pause()
    }
}
