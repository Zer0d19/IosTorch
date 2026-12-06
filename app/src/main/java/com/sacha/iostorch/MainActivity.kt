package com.sacha.iostorch

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val pad = (24 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(pad, pad, pad, pad)
        }

        val info = TextView(this).apply {
            textSize = 16f
            text = "1. Autorise l'affichage par-dessus les autres applis.\n" +
                "2. Autorise les notifications.\n" +
                "3. Démarre le service.\n\n" +
                "Ensuite, allume la lampe : le contrôle façon iOS apparaît. " +
                "Glisse vers le haut ou le bas pour la luminosité, " +
                "appuie sur l'icône pour éteindre."
        }

        val overlayBtn = Button(this).apply {
            text = "1. Autoriser l'affichage par-dessus"
            setOnClickListener {
                startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName"),
                    )
                )
            }
        }

        val notifBtn = Button(this).apply {
            text = "2. Autoriser les notifications"
            setOnClickListener {
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
            }
        }

        val startBtn = Button(this).apply {
            text = "3. Démarrer le service"
            setOnClickListener {
                startForegroundService(Intent(this@MainActivity, TorchService::class.java))
            }
        }

        val stopBtn = Button(this).apply {
            text = "Arrêter le service"
            setOnClickListener {
                stopService(Intent(this@MainActivity, TorchService::class.java))
            }
        }

        listOf(info, overlayBtn, notifBtn, startBtn, stopBtn).forEach { root.addView(it) }
        setContentView(root)
    }
}
