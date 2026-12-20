package com.example.data.ads

import android.app.Activity
import android.content.Context
import com.example.domain.ads.ConsentState
import com.example.domain.ads.ConsentStatus
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

/**
 * Wraps Google User Messaging Platform (UMP) SDK to gather, refresh, and revisit privacy consent.
 * Never logs personal identifiers and degrades safely when offline or when Play Services are absent.
 */
@Singleton
class AdConsentManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val _consentState = MutableStateFlow(ConsentState())
    val consentState: StateFlow<ConsentState> = _consentState.asStateFlow()

    private val consentInformation: ConsentInformation? by lazy {
        runCatching { UserMessagingPlatform.getConsentInformation(context) }.getOrNull()
    }

    fun refreshCachedState() {
        val info = consentInformation ?: run {
            _consentState.value = ConsentState(
                status = ConsentStatus.UNAVAILABLE,
                canRequestAds = false,
                privacyOptionsRequired = false
            )
            return
        }
        _consentState.value = mapFromSdk(info, errorMessage = null)
    }

    suspend fun requestConsentUpdate(activity: Activity): ConsentState {
        val info = consentInformation ?: run {
            val unavailable = ConsentState(
                status = ConsentStatus.UNAVAILABLE,
                canRequestAds = false,
                privacyOptionsRequired = false,
                lastErrorMessage = "Consent service unavailable on this device."
            )
            _consentState.value = unavailable
            return unavailable
        }

        val params = ConsentRequestParameters.Builder()
            .setTagForUnderAgeOfConsent(false)
            .build()

        return suspendCancellableCoroutine { cont ->
            val resumed = AtomicBoolean(false)
            try {
                info.requestConsentInfoUpdate(
                    activity,
                    params,
                    {
                        // Present consent form automatically only when UMP requires it.
                        UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { formError ->
                            val updated = mapFromSdk(
                                info = info,
                                errorMessage = formError?.message?.takeIf { it.isNotBlank() }
                            )
                            _consentState.value = updated
                            if (resumed.compareAndSet(false, true) && cont.isActive) {
                                cont.resume(updated)
                            }
                        }
                    },
                    { requestError ->
                        val fallback = mapFromSdk(
                            info = info,
                            errorMessage = requestError.message.takeIf { it.isNotBlank() }
                        )
                        _consentState.value = fallback
                        if (resumed.compareAndSet(false, true) && cont.isActive) {
                            cont.resume(fallback)
                        }
                    }
                )
            } catch (_: Throwable) {
                val unavailable = ConsentState(
                    status = ConsentStatus.UNAVAILABLE,
                    canRequestAds = false,
                    privacyOptionsRequired = false
                )
                _consentState.value = unavailable
                if (resumed.compareAndSet(false, true) && cont.isActive) {
                    cont.resume(unavailable)
                }
            }
        }
    }

    suspend fun showPrivacyOptionsForm(activity: Activity): ConsentState {
        val info = consentInformation ?: return _consentState.value
        return suspendCancellableCoroutine { cont ->
            val resumed = AtomicBoolean(false)
            try {
                UserMessagingPlatform.showPrivacyOptionsForm(activity) { formError ->
                    val updated = mapFromSdk(
                        info = info,
                        errorMessage = formError?.message?.takeIf { it.isNotBlank() }
                    )
                    _consentState.value = updated
                    if (resumed.compareAndSet(false, true) && cont.isActive) {
                        cont.resume(updated)
                    }
                }
            } catch (_: Throwable) {
                if (resumed.compareAndSet(false, true) && cont.isActive) {
                    cont.resume(_consentState.value)
                }
            }
        }
    }

    private fun mapFromSdk(info: ConsentInformation, errorMessage: String?): ConsentState {
        val mappedStatus = when (info.consentStatus) {
            ConsentInformation.ConsentStatus.NOT_REQUIRED -> ConsentStatus.NOT_REQUIRED
            ConsentInformation.ConsentStatus.REQUIRED -> ConsentStatus.REQUIRED
            ConsentInformation.ConsentStatus.OBTAINED -> ConsentStatus.OBTAINED
            else -> ConsentStatus.UNKNOWN
        }
        val privacyRequired =
            info.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        return ConsentState(
            status = mappedStatus,
            canRequestAds = info.canRequestAds(),
            privacyOptionsRequired = privacyRequired,
            lastErrorMessage = errorMessage
        )
    }
}
