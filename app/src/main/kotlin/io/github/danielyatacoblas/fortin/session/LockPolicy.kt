package io.github.danielyatacoblas.fortin.session

/**
 * Pure auto-lock rule. Timeout 0 locks as soon as the app leaves the screen; otherwise it locks
 * on return if the app stayed in the background at least the timeout. Trips we caused ourselves
 * (device credential screen, system file picker) do not count.
 */
class LockPolicy {
    private var backgroundAtMs: Long? = null

    /** @return true when the vault must lock right now. */
    fun onBackground(nowMs: Long, timeoutSeconds: Int, externalUiInProgress: Boolean): Boolean {
        if (externalUiInProgress) return false
        if (timeoutSeconds == 0) return true
        backgroundAtMs = nowMs
        return false
    }

    /** @return true when the vault must lock before showing anything. */
    fun onForeground(nowMs: Long, timeoutSeconds: Int): Boolean {
        val since = backgroundAtMs ?: return false
        backgroundAtMs = null
        return nowMs - since >= timeoutSeconds * MS_PER_SECOND
    }

    private companion object {
        const val MS_PER_SECOND = 1_000L
    }
}
