package com.personallife.app.feature.you

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personallife.app.core.designsystem.ParityPage
import com.personallife.app.core.designsystem.ProfilePhoto

@Composable
fun ProfilePhotoPage(model: YouViewModel, back: () -> Unit) {
    val state by model.state.collectAsStateWithLifecycle()
    ParityPage("Foto profil", back, "you_profile_photo_screen") {
        Column(Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            ProfilePhoto(state.profile.photoUri, Modifier.weight(1f).fillMaxWidth(), state.profile.name)
            Text(state.profile.name, style = MaterialTheme.typography.headlineSmall)
        }
    }
}
