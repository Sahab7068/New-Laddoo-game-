package com.example.ads

import android.app.Activity
import android.content.Context
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform

/**
 * Wraps the official Google User Messaging Platform (UMP) SDK for GDPR / regional privacy compliance.
 * Always fails gracefully when offline so gameplay is never blocked.
 */
class ConsentManager(private val appContext: Context) {

    private val consentInformation: ConsentInformation by lazy {
        UserMessagingPlatform.getConsentInformation(appContext)
    }

    fun canRequestAds(): Boolean {
        return try {
            consentInformation.canRequestAds()
        } catch (_: Throwable) {
            false
        }
    }

    fun isPrivacyOptionsRequired(): Boolean {
        return try {
            consentInformation.privacyOptionsRequirementStatus ==
                ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        } catch (_: Throwable) {
            false
        }
    }

    fun gatherConsent(
        activity: Activity,
        isUnderAgeOfConsent: Boolean,
        isOnline: Boolean,
        onComplete: (ConsentState, canRequest: Boolean, privacyRequired: Boolean, detail: String) -> Unit
    ) {
        if (!isOnline) {
            val cached = canRequestAds()
            onComplete(
                if (cached) ConsentState.OBTAINED else ConsentState.UNAVAILABLE,
                cached,
                isPrivacyOptionsRequired(),
                "Offline: using cached consent status (canRequestAds=$cached)"
            )
            return
        }

        val params = ConsentRequestParameters.Builder()
            .setTagForUnderAgeOfConsent(isUnderAgeOfConsent)
            .build()

        consentInformation.requestConsentInfoUpdate(
            activity,
            params,
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { loadAndShowError ->
                    val status = when (consentInformation.consentStatus) {
                        ConsentInformation.ConsentStatus.OBTAINED -> ConsentState.OBTAINED
                        ConsentInformation.ConsentStatus.NOT_REQUIRED -> ConsentState.NOT_REQUIRED
                        ConsentInformation.ConsentStatus.REQUIRED -> ConsentState.REQUIRED_PENDING
                        else -> if (loadAndShowError != null) ConsentState.UNAVAILABLE else ConsentState.UNKNOWN
                    }
                    val detail = if (loadAndShowError != null) {
                        "Consent form notice: ${loadAndShowError.message}"
                    } else {
                        "UMP status=${status.label}, canRequestAds=${canRequestAds()}"
                    }
                    onComplete(
                        status,
                        canRequestAds(),
                        isPrivacyOptionsRequired(),
                        detail
                    )
                }
            },
            { requestError ->
                val cached = canRequestAds()
                onComplete(
                    if (cached) ConsentState.OBTAINED else ConsentState.UNAVAILABLE,
                    cached,
                    isPrivacyOptionsRequired(),
                    "UMP request failed gracefully: ${requestError.message}"
                )
            }
        )
    }

    fun showPrivacyOptionsForm(
        activity: Activity,
        onComplete: (ConsentState, canRequest: Boolean, detail: String) -> Unit
    ) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { formError ->
            val status = when (consentInformation.consentStatus) {
                ConsentInformation.ConsentStatus.OBTAINED -> ConsentState.OBTAINED
                ConsentInformation.ConsentStatus.NOT_REQUIRED -> ConsentState.NOT_REQUIRED
                ConsentInformation.ConsentStatus.REQUIRED -> ConsentState.REQUIRED_PENDING
                else -> ConsentState.UNKNOWN
            }
            val detail = formError?.message ?: "Privacy preferences updated."
            onComplete(status, canRequestAds(), detail)
        }
    }
}
