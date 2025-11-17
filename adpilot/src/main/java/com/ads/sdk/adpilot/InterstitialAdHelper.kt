package com.ads.sdk.adpilot

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback

object InterstitialAdHelper {

    private var interstitialAd: InterstitialAd? = null

    private val TAG: String = "Interstitial_Helper"

    private var isInLoading = false
    var isAdShowing = false
    var isMaxAdShowing = false

    fun isDisplayingAd():Boolean{
        return (isAdShowing || isMaxAdShowing)
    }

    fun isInterAdLoaded(): Boolean{
        return interstitialAd!=null
    }



    fun showIntersitialAd(activity: Activity,
                          onNextAction: () -> Unit,
                          admobAdUnit: String,
                          MaxAdUnit: String,
                          isReload: Boolean){


        Log.d(TAG, "Trying to show interstitial ad ")
        if(isInterAdLoaded()){
            Log.d(TAG, "Trying to show Admob Interstitial")
            showAdmobInterstitialAd(activity,admobAdUnit,onNextAction,isReload)
        }
        else{
            Log.d(TAG, "No add are loaded")
            onNextAction.invoke()
        }

    }
    // Load Interstitial Ad
    fun loadAdmobInterstitialAd(
        context: Context,
        adUnitId: String,
        onAdLoadSuccess:()-> Unit,onAdFailed: (adError: LoadAdError)->Unit) {

        if(isInLoading){
            Log.d(TAG, "Ad is already in loading state")
            return
        }

        if(isInterAdLoaded()){
            Log.d(TAG, "Ad is already loaded")
            return
        }

        val adRequest = AdRequest.Builder().build()
        isInLoading=true
        InterstitialAd.load(context, adUnitId, adRequest, object : InterstitialAdLoadCallback() {
            override fun onAdLoaded(ad: InterstitialAd) {
                Log.d(TAG, "Admob inter Ad is loaded")
                isInLoading=false
                interstitialAd = ad
                onAdLoadSuccess.invoke()
            }

            override fun onAdFailedToLoad(error: LoadAdError) {
                Log.d(TAG, "Admob inter Ad Failed to load ")
                isInLoading=false
                interstitialAd = null
                onAdFailed.invoke(error)
            }
        })
    }



    // Show Interstitial Ad with "Showing Ad" screen
    fun showAdmobInterstitialAd(activity: Activity, adUnitId: String, onNextAction :()-> Unit, reload: Boolean = false ) {


        if(isAdShowing || isMaxAdShowing){
            onNextAction.invoke()
            return
        }

        if (interstitialAd != null) {
            // Start ShowingAdActivity before displaying the ad
//            val intent = Intent(activity, ShowingAdActivity::class.java)
//            activity.startActivityForResult(intent,123)

            Handler(Looper.getMainLooper()).postDelayed({
                activity.finishActivity(123)
                interstitialAd?.fullScreenContentCallback = object: FullScreenContentCallback() {
                    override fun onAdClicked() {
                        // Called when a click is recorded for an ad.
                        Log.d(TAG, "Ad was clicked.")
                    }

                    override fun onAdDismissedFullScreenContent() {
                        // Called when ad is dismissed.
                        Log.d(TAG, "Ad dismissed fullscreen content.")
                        interstitialAd = null
                        isAdShowing = false
                        onNextAction.invoke()
                        if(reload){
                            loadAdmobInterstitialAd(activity,adUnitId,{

                            },{

                            })
                        }
                    }

                    override fun onAdFailedToShowFullScreenContent(p0: AdError) {
                        super.onAdFailedToShowFullScreenContent(p0)
                        Log.d(TAG, "Ad failed to show full screen content")
                        interstitialAd = null
                        isAdShowing = false
                        onNextAction.invoke()
                    }

                    override fun onAdImpression() {
                        // Called when an impression is recorded for an ad.
                        Log.d(TAG, "Ad recorded an impression.")
                    }

                    override fun onAdShowedFullScreenContent() {
                        // Called when ad is shown.
                        Log.d(TAG, "Ad showed fullscreen content.")
                        isAdShowing = true
                    }
                }
                interstitialAd?.show(activity)
            }, 800) // 800ms delay before showing the ad
        }
        else{
            if(reload){
                loadAdmobInterstitialAd(activity,adUnitId,{

                },{

                })
            }
            onNextAction.invoke()
        }
    }

    private var loadingDialog: Dialog? = null

    fun loadAndShowAdmobInterstitialAd(
        activity: Activity,
        adUnitId: String,
        onNextAction: () -> Unit
    ) {
        // If ad already showing (AdMob or MAX)
        if (isAdShowing || isMaxAdShowing) {
            onNextAction.invoke()
            return
        }

        // If ad is already loaded → directly show it
        if (interstitialAd != null) {
            showAdmobInterstitialAd(activity, adUnitId, onNextAction, false)
            return
        }

        // If ad is in loading state → just wait, dialog is already shown
        if (isInLoading) {
            Log.d(TAG, "Ad is already loading, waiting...")
            return  // Don't invoke onNextAction yet, it will be called later
        }

        // === Show Full-Screen Loading Dialog ===
        showFullScreenLoadingDialog(activity)

        // Begin loading the ad
        isInLoading = true
        val adRequest = AdRequest.Builder().build()

        InterstitialAd.load(activity, adUnitId, adRequest, object : InterstitialAdLoadCallback() {
            override fun onAdLoaded(ad: InterstitialAd) {
                Log.d(TAG, "Admob Inter Ad loaded (loadAndShow)")
                isInLoading = false
                interstitialAd = ad

                // Hide loading dialog
                dismissLoadingDialog()

                // Show the ad immediately
                showAdmobInterstitialAd(activity, adUnitId, onNextAction, false)
            }

            override fun onAdFailedToLoad(error: LoadAdError) {
                Log.d(TAG, "Admob Inter Ad failed to load: ${error.message}")
                isInLoading = false
                interstitialAd = null

                // Hide loading dialog and continue
                dismissLoadingDialog()
                onNextAction.invoke()
            }
        })
    }

    // === Show Full-Screen Loading Dialog ===
    private fun showFullScreenLoadingDialog(activity: Activity) {
        dismissLoadingDialog() // safety: dismiss any previous one

        loadingDialog = Dialog(activity, android.R.style.Theme_Translucent_NoTitleBar).apply {
            requestWindowFeature(Window.FEATURE_NO_TITLE)
            setCancelable(false) // prevent back button dismiss (optional)
            setContentView(R.layout.dialog_fullscreen_loading) // we'll create this layout

            window?.apply {
                setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT)) // transparent background
                // Optional: dim behind
                addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                attributes.dimAmount = 0.7f
            }

            show()
        }
    }

    // === Dismiss Loading Dialog Safely ===
    private fun dismissLoadingDialog() {
        loadingDialog?.let {
            if (it.isShowing) {
                try {
                    it.dismiss()
                } catch (e: Exception) {
                    // Ignore if window is leaked or already dismissed
                }
            }
            loadingDialog = null
        }
    }
}
