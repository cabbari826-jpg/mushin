package app.mushin

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import app.mushin.data.I18n

/**
 * Lock on opening: the phone's own fingerprint, face or PIN (Mushin keeps no password of its own).
 * Locks again after the app has been in the background for [AWAY_MS]. «Мне плохо» never waits for it.
 */
object Lock {
    const val AWAY_MS = 30_000L
    private const val AUTH = BIOMETRIC_WEAK or DEVICE_CREDENTIAL
    var enabled by mutableStateOf(false); private set
    var locked by mutableStateOf(true)
    private var stoppedAt = 0L

    val shut: Boolean get() = enabled && locked

    fun init(ctx: Context) {
        enabled = ctx.getSharedPreferences("mushin", Context.MODE_PRIVATE).getBoolean("lock", false)
    }

    fun set(ctx: Context, v: Boolean) {
        enabled = v; locked = false
        ctx.getSharedPreferences("mushin", Context.MODE_PRIVATE).edit().putBoolean("lock", v).apply()
    }

    /** The one-time offer after the first entry was already shown (answered either way). */
    fun offered(ctx: Context) = ctx.getSharedPreferences("mushin", Context.MODE_PRIVATE).getBoolean("lockOffered", false)
    fun markOffered(ctx: Context) = ctx.getSharedPreferences("mushin", Context.MODE_PRIVATE).edit().putBoolean("lockOffered", true).apply()

    fun onStop(now: Long = System.currentTimeMillis()) { stoppedAt = now }
    fun onStart(now: Long = System.currentTimeMillis()) { if (enabled && stoppedAt > 0 && now - stoppedAt >= AWAY_MS) locked = true }

    /** The phone has a screen lock or fingerprint set up, so the prompt can work. */
    fun available(ctx: Context) = availableForTest ?: (BiometricManager.from(ctx).canAuthenticate(AUTH) == BiometricManager.BIOMETRIC_SUCCESS)
    /** Tests have no fingerprint hardware; they set this instead. */
    var availableForTest: Boolean? = null

    fun prompt(a: FragmentActivity, onOk: () -> Unit) {
        // the phone's lock was removed after the app lock was set: nothing to check against, so let the owner in
        if (!available(a)) { onOk(); return }
        val p = BiometricPrompt(a, ContextCompat.getMainExecutor(a), object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onOk()
        })
        p.authenticate(
            BiometricPrompt.PromptInfo.Builder().setTitle(I18n.tr("Открыть Mushin")).setSubtitle(I18n.tr("Отпечаток, лицо или PIN телефона"))
                .setAllowedAuthenticators(AUTH).build(),
        )
    }
}
