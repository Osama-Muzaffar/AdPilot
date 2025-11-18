package com.ads.sdk.adpilot

import android.app.Activity
import android.app.Application
import android.app.Dialog
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.ViewGroup
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.viewbinding.ViewBinding
import com.google.android.gms.ads.*
import com.google.android.gms.ads.appopen.AppOpenAd
import com.google.firebase.analytics.FirebaseAnalytics

/**
 * Prefetches App Open Ads with loading dialog support.
 */
class AppOpenManager(
    private val myApplication: Application,
    private var adUnitId: String,
    private val isEnableOnResume: Boolean,
    private val loadingDialogBinding: ViewBinding? = null
) : Application.ActivityLifecycleCallbacks, DefaultLifecycleObserver {

    private var currentActivity: Activity? = null
    private var appOpenAd: AppOpenAd? = null
    private var loadingDialog: Dialog? = null

    private val excludedActivities: MutableSet<Class<*>> = HashSet()

    private var skipNextAd = false
    private val firebaseAnalytics: FirebaseAnalytics = FirebaseAnalytics.getInstance(myApplication)

    init {
        myApplication.registerActivityLifecycleCallbacks(this)
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)
    }

    companion object {
        private const val LOG_TAG = "AppOpenManager"
        var isShowingAd = false
        var isShownAd = false
        var isInProgress = false
    }

    /**
     * Shows loading dialog
     */
    private fun showLoadingDialog(activity: Activity) {
        if (loadingDialogBinding == null) return

        try {
            loadingDialog?.dismiss()
            loadingDialog =
                Dialog(activity, android.R.style.Theme_Black_NoTitleBar_Fullscreen).apply {
                    setContentView(loadingDialogBinding.root)
                    setCancelable(false)
                    window?.setLayout(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    show()
                }
        } catch (e: Exception) {
            Log.e(LOG_TAG, "Error showing loading dialog: ${e.message}")
        }
    }

    /**
     * Dismisses loading dialog
     */
    private fun dismissLoadingDialog() {
        try {
            loadingDialog?.dismiss()
            loadingDialog = null
        } catch (e: Exception) {
            Log.e(LOG_TAG, "Error dismissing loading dialog: ${e.message}")
        }
    }

    /**
     * Load and show ad in one flow
     */
    fun loadAndShowAd() {
        val activity = currentActivity ?: run {
            Log.d(LOG_TAG, "No current activity available")
            return
        }

        if (excludedActivities.contains(activity::class.java)) {
            Log.d(LOG_TAG, "Ad display is skipped for this activity.")
            return
        }

        if (isInProgress) {
            Log.d(LOG_TAG, "Ad display already in progress.")
            return
        }

        if (InterstitialAdHelper.isDisplayingAd()) {
            Log.d(LOG_TAG, "Interstitial ad is already displaying.")
            return
        }

        if (skipNextAd) {
            Log.d(LOG_TAG, "Skipping next ad as requested.")
            skipNextAd = false
            return
        }

        isInProgress = true

        // Show loading dialog
        showLoadingDialog(activity)

        val request = getAdRequest()
        AppOpenAd.load(
            myApplication,
            adUnitId,
            request,
            object : AppOpenAd.AppOpenAdLoadCallback() {
                override fun onAdLoaded(ad: AppOpenAd) {
                    Log.d(LOG_TAG, "Ad loaded successfully")
                    appOpenAd = ad
                    showLoadedAd(activity)
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    Log.e(LOG_TAG, "onAdFailedToLoad: ${loadAdError.message}")

                    dismissLoadingDialog()
                    isInProgress = false

                    // Log Firebase event for ad failed to load
                    val params = Bundle().apply {
                        putString(FirebaseAnalytics.Param.AD_UNIT_NAME, adUnitId)
                        putString("ad_error_code", loadAdError.code.toString())
                    }
                    firebaseAnalytics.logEvent("ad_failed_to_load", params)
                }
            }
        )
    }

    /**
     * Show the loaded ad
     */
    private fun showLoadedAd(activity: Activity) {
        if (isShowingAd || appOpenAd == null) {
            dismissLoadingDialog()
            isInProgress = false
            return
        }

        val fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                Log.d(LOG_TAG, "Ad dismissed")
                appOpenAd = null
                isShowingAd = false
                isInProgress = false
                dismissLoadingDialog()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                Log.e(LOG_TAG, "Ad failed to show: ${adError.message}")
                dismissLoadingDialog()
                isInProgress = false
                isShowingAd = false

                // Log Firebase event for ad failed to show
                val params = Bundle().apply {
                    putString(FirebaseAnalytics.Param.AD_UNIT_NAME, adUnitId)
                    putString("ad_error_code", adError.code.toString())
                }
                firebaseAnalytics.logEvent("ad_failed_to_show", params)
            }

            override fun onAdShowedFullScreenContent() {
                Log.d(LOG_TAG, "Ad showed full screen content")
                dismissLoadingDialog()
                isShowingAd = true
                isShownAd = true

                // Log Firebase event for ad impression
                val params = Bundle().apply {
                    putString(FirebaseAnalytics.Param.AD_UNIT_NAME, adUnitId)
                }
                firebaseAnalytics.logEvent(FirebaseAnalytics.Event.AD_IMPRESSION, params)
            }
        }

        appOpenAd?.apply {
            setOnPaidEventListener { adValue ->
                // Log Firebase event for revenue generated by the ad
                val adValueInStandardUnits = adValue.valueMicros / 1_000_000.0

                val revenueParams = Bundle().apply {
                    putString(FirebaseAnalytics.Param.AD_UNIT_NAME, adUnitId)
                    putDouble(FirebaseAnalytics.Param.VALUE, adValueInStandardUnits)
                    putString(FirebaseAnalytics.Param.CURRENCY, adValue.currencyCode)
                }
                firebaseAnalytics.logEvent("ad_paid_event", revenueParams)
            }
            setFullScreenContentCallback(fullScreenContentCallback)
            show(activity)
        }
    }

    /**
     * Load and show ad with timeout
     */
    fun loadAndShowAdWithTimeout(timeoutMillis: Long = 5000) {
        val activity = currentActivity ?: run {
            Log.d(LOG_TAG, "No current activity available")
            return
        }

        if (excludedActivities.contains(activity::class.java)) {
            Log.d(LOG_TAG, "Ad display is skipped for this activity.")
            return
        }

        if (isInProgress) {
            Log.d(LOG_TAG, "Ad display already in progress.")
            return
        }

        if (InterstitialAdHelper.isDisplayingAd()) {
            Log.d(LOG_TAG, "Interstitial ad is already displaying.")
            return
        }

        if (skipNextAd) {
            Log.d(LOG_TAG, "Skipping next ad as requested.")
            skipNextAd = false
            return
        }

        isInProgress = true
        showLoadingDialog(activity)

        val request = getAdRequest()
        val timeoutHandler = Handler(Looper.getMainLooper())
        var hasTimedOut = false

        val timeoutRunnable = Runnable {
            hasTimedOut = true
            dismissLoadingDialog()
            isInProgress = false
            Log.e(LOG_TAG, "Ad load timed out after $timeoutMillis ms")
        }

        timeoutHandler.postDelayed(timeoutRunnable, timeoutMillis)

        AppOpenAd.load(
            myApplication,
            adUnitId,
            request,
            object : AppOpenAd.AppOpenAdLoadCallback() {
                override fun onAdLoaded(ad: AppOpenAd) {
                    if (!hasTimedOut) {
                        timeoutHandler.removeCallbacks(timeoutRunnable)
                        appOpenAd = ad
                        showLoadedAd(activity)
                    }
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    if (!hasTimedOut) {
                        timeoutHandler.removeCallbacks(timeoutRunnable)
                        dismissLoadingDialog()
                        isInProgress = false
                        Log.e(LOG_TAG, "onAdFailedToLoad: ${loadAdError.message}")

                        val params = Bundle().apply {
                            putString(FirebaseAnalytics.Param.AD_UNIT_NAME, adUnitId)
                            putString("ad_error_code", loadAdError.code.toString())
                        }
                        firebaseAnalytics.logEvent("ad_failed_to_load", params)
                    }
                }
            }
        )
    }

    /**
     * Force load and show ad on specific activity
     */
    fun forceLoadAndShowAd(activity: Activity, adManagerCallback: () -> Unit) {
        if (activity.isFinishing) {
            adManagerCallback.invoke()
            return
        }

        if (isInProgress) {
            Log.d(LOG_TAG, "Ad display already in progress.")
            adManagerCallback.invoke()
            return
        }

        isInProgress = true
        showLoadingDialog(activity)

        val request = getAdRequest()
        AppOpenAd.load(
            myApplication,
            adUnitId,
            request,
            object : AppOpenAd.AppOpenAdLoadCallback() {
                override fun onAdLoaded(ad: AppOpenAd) {
                    appOpenAd = ad
                    showLoadedAdForced(activity, adManagerCallback)
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    dismissLoadingDialog()
                    isInProgress = false
                    Log.e(LOG_TAG, "onAdFailedToLoad: ${loadAdError.message}")

                    val params = Bundle().apply {
                        putString(FirebaseAnalytics.Param.AD_UNIT_NAME, adUnitId)
                        putString("ad_error_code", loadAdError.code.toString())
                    }
                    firebaseAnalytics.logEvent("ad_failed_to_load", params)
                    adManagerCallback.invoke()
                }
            }
        )
    }

    private fun showLoadedAdForced(activity: Activity, adManagerCallback: () -> Unit) {
        if (isShowingAd || appOpenAd == null) {
            dismissLoadingDialog()
            isInProgress = false
            adManagerCallback.invoke()
            return
        }

        val fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                appOpenAd = null
                isShowingAd = false
                isInProgress = false
                dismissLoadingDialog()
                adManagerCallback.invoke()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                dismissLoadingDialog()
                isInProgress = false
                isShowingAd = false

                val params = Bundle().apply {
                    putString(FirebaseAnalytics.Param.AD_UNIT_NAME, adUnitId)
                    putString("ad_error_code", adError.code.toString())
                }
                firebaseAnalytics.logEvent("ad_failed_to_show", params)
                adManagerCallback.invoke()
            }

            override fun onAdShowedFullScreenContent() {
                dismissLoadingDialog()
                isShowingAd = true
                isShownAd = true

                val params = Bundle().apply {
                    putString(FirebaseAnalytics.Param.AD_UNIT_NAME, adUnitId)
                }
                firebaseAnalytics.logEvent(FirebaseAnalytics.Event.AD_IMPRESSION, params)
            }
        }

        appOpenAd?.apply {
            setOnPaidEventListener { adValue ->
                val adValueInStandardUnits = adValue.valueMicros / 1_000_000.0

                val revenueParams = Bundle().apply {
                    putString(FirebaseAnalytics.Param.AD_UNIT_NAME, adUnitId)
                    putDouble(FirebaseAnalytics.Param.VALUE, adValueInStandardUnits)
                    putString(FirebaseAnalytics.Param.CURRENCY, adValue.currencyCode)
                }
                firebaseAnalytics.logEvent("ad_paid_event", revenueParams)
            }
            setFullScreenContentCallback(fullScreenContentCallback)
            show(activity)
        }
    }

    // Legacy methods for backward compatibility (deprecated)
    @Deprecated("Use loadAndShowAd() instead")
    fun showAdIfAvailable() {
        loadAndShowAd()
    }

    @Deprecated("Use forceLoadAndShowAd() instead")
    fun forceShowAdIfAvailable(activity: Activity, adManagerCallback: () -> Unit) {
        forceLoadAndShowAd(activity, adManagerCallback)
    }

    fun skipNextAd() {
        skipNextAd = true
    }

    /**
     * Request an ad (for preloading)
     */
    fun fetchAd() {
        if (isAdAvailable()) {
            return
        }
        isInProgress = false
        val request = getAdRequest()
        AppOpenAd.load(
            myApplication,
            adUnitId,
            request,
            object : AppOpenAd.AppOpenAdLoadCallback() {
                override fun onAdLoaded(ad: AppOpenAd) {
                    appOpenAd = ad
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    Log.e(LOG_TAG, "onAdFailedToLoad: failed to load")

                    val params = Bundle().apply {
                        putString(FirebaseAnalytics.Param.AD_UNIT_NAME, adUnitId)
                        putString("ad_error_code", loadAdError.code.toString())
                    }
                    firebaseAnalytics.logEvent("ad_failed_to_load", params)
                }
            }
        )
    }

    private fun getAdRequest(): AdRequest {
        return AdRequest.Builder().build()
    }

    fun isAdAvailable(): Boolean {
        return appOpenAd != null
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}

    override fun onActivityStarted(activity: Activity) {
        currentActivity = activity
    }

    override fun onActivityResumed(activity: Activity) {
        currentActivity = activity
    }

    override fun onActivityStopped(activity: Activity) {}

    override fun onActivityPaused(activity: Activity) {}

    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}

    override fun onActivityDestroyed(activity: Activity) {
        if (currentActivity == activity) {
            dismissLoadingDialog()
            currentActivity = null
        }
    }

    fun disableAppOpenWithActivity(activityClass: Class<*>) {
        excludedActivities.add(activityClass)
    }

    fun includeAppOpenActivityForAds(activityClass: Class<*>) {
        excludedActivities.remove(activityClass)
    }

    override fun onStart(owner: LifecycleOwner) {
        if (!isShowingAd && isEnableOnResume) {
            loadAndShowAd()
            Log.d(LOG_TAG, "onStart - loading and showing ad")
        }
    }
}