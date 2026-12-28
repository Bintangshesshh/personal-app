package com.personallife.app.core.data.fitness.watch

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.annotation.RequiresPermission
import com.personallife.app.core.data.fitness.HealthDayRead
import com.personallife.app.core.data.fitness.watch.bt.WatchLink
import com.personallife.app.core.data.fitness.watch.health.ActivitySync
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.KeyStore
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.cancel
import kotlinx.coroutines.withTimeout

@Singleton
class RedmiWatchStepsClient @Inject constructor(@ApplicationContext private val context: Context) {
    private val prefs = context.getSharedPreferences("redmi_watch_direct", Context.MODE_PRIVATE)

    val isConfigured: Boolean get() = !prefs.getString(KEY_MAC, null).isNullOrBlank() &&
        !prefs.getString(KEY_AUTH, null).isNullOrBlank()

    fun savePairing(mac: String, authKey: String) {
        val cleanKey = authKey.trim().removePrefix("0x").removePrefix("0X")
        require(mac.matches(Regex("(?i)([0-9a-f]{2}:){5}[0-9a-f]{2}")))
        require(cleanKey.matches(Regex("(?i)[0-9a-f]{32,}")) && cleanKey.length % 2 == 0)
        prefs.edit().putString(KEY_MAC, mac.uppercase()).putString(KEY_AUTH, encrypt(cleanKey)).apply()
    }

    fun clearPairing() { prefs.edit().clear().apply() }

    @RequiresPermission(android.Manifest.permission.BLUETOOTH_CONNECT)
    suspend fun readToday(zone: ZoneId = ZoneId.systemDefault()): HealthDayRead? = withContext(Dispatchers.IO) {
        if (android.os.Build.VERSION.SDK_INT >= 31 &&
            context.checkSelfPermission(android.Manifest.permission.BLUETOOTH_CONNECT) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) return@withContext null
        val adapter = context.getSystemService(android.bluetooth.BluetoothManager::class.java)?.adapter
        if (adapter?.isEnabled != true) return@withContext null
        val mac = prefs.getString(KEY_MAC, null) ?: return@withContext null
        val encrypted = prefs.getString(KEY_AUTH, null) ?: return@withContext null
        val authKey = decrypt(encrypted)
        val received = CompletableDeferred<HealthDayRead?>()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val link = WatchLink(context, scope)
        var daySteps: Long? = null
        var dayDistance: Double? = null
        var sync: ActivitySync? = null
        link.onAuthenticated = {
            sync = ActivitySync(
                protocolHandler = requireNotNull(link.protocolHandler),
                onDailySummary = { summary ->
                    val date = Instant.ofEpochSecond(summary.date).atZone(zone).toLocalDate()
                    if (date == LocalDate.now(zone)) {
                        daySteps = summary.steps.toLong().coerceAtLeast(0)
                        if (summary.distanceM >= 0) dayDistance = summary.distanceM.toDouble()
                    }
                },
                onSyncCompleted = { received.complete(daySteps?.let { HealthDayRead(it, dayDistance) }) },
            )
            sync?.requestToday()
        }
        link.onCommand = { command -> sync?.handleCommand(command) }
        link.onActivityData = { bytes -> sync?.handleRawData(bytes) }
        try {
            link.connect(mac, authKey)
            withTimeout(35_000) { received.await() }
        } catch (_: TimeoutCancellationException) {
            null
        } finally {
            try { link.disconnect() } finally { scope.cancel() }
        }
    }

    private fun encrypt(value: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val encrypted = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        return android.util.Base64.encodeToString(cipher.iv + encrypted, android.util.Base64.NO_WRAP)
    }

    private fun decrypt(value: String): String {
        val bytes = android.util.Base64.decode(value, android.util.Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, bytes.copyOfRange(0, 12)))
        return cipher.doFinal(bytes.copyOfRange(12, bytes.size)).toString(Charsets.UTF_8)
    }

    private fun secretKey(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
        return generator.generateKey()
    }

    private companion object {
        const val KEY_MAC = "mac"
        const val KEY_AUTH = "auth"
        const val KEY_ALIAS = "redmi_watch_5_lite_auth"
    }
}
