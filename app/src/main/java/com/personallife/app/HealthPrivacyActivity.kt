package com.personallife.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import com.personallife.app.core.designsystem.LifeTheme
import com.personallife.app.core.designsystem.Spacing

private const val HEALTH_POLICY =
    "Data langkah dan jarak Mi Fitness dibaca lewat Health Connect hanya untuk mengisi ringkasan harian dan grafik 7 hari di perangkat ini. Data disimpan lokal dan tidak dikirim ke mana pun. Sensor langkah HP dipakai sebagai cadangan jika Health Connect atau Mi Fitness tidak tersedia."

class HealthPrivacyActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            LifeTheme {
                Surface(Modifier.safeDrawingPadding()) {
                    Text(HEALTH_POLICY, Modifier.padding(Spacing.margin))
                }
            }
        }
    }
}
