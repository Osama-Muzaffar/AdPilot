package com.ads.sdk.adpilot

import android.app.Activity
import android.content.Context
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.WindowManager
import android.widget.RelativeLayout
import com.facebook.shimmer.ShimmerFrameLayout
import com.google.ads.mediation.admob.AdMobAdapter
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.OnPaidEventListener
import com.google.firebase.analytics.FirebaseAnalytics
class BannerAdView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : RelativeLayout(context, attrs, defStyleAttr) {
    private var firebaseAnalytics: FirebaseAnalytics? = null

    private var adView: AdView? = null
    lateinit var shimmerFrameLayout: ShimmerFrameLayout
    private var parent: RelativeLayout? = null
    private var context: Activity? = null


    init {
        attrs?.let {
            val typedArray = context.obtainStyledAttributes(it, R.styleable.AdBannerShimmerView)
            val shimmerLayoutRes = typedArray.getResourceId(R.styleable.AdBannerShimmerView_adType, -1)

            if(shimmerLayoutRes!=-1){
                LayoutInflater.from(context).inflate(shimmerLayoutRes, this, true)
            }
            else{
                LayoutInflater.from(context).inflate(R.layout.banner_ad_view, this, true)
            }
        }
        init(context)
    }

    private fun init(context: Context) {

        parent = findViewById(R.id.parent)
        shimmerFrameLayout = findViewById(R.id.shimmer_frame_layout)

        shimmerFrameLayout.startShimmer()

        firebaseAnalytics = FirebaseAnalytics.getInstance(context)
    }

    public fun loadBanner(context: Activity?, adUnitId: String?,
                          onAdLoaded: () -> Unit= {},onAdFailed: (LoadAdError) -> Unit={}) {
        loadCollapsibleBanner(context, adUnitId, false,onAdLoaded, onAdFailed)
    }




    public fun loadCollapsibleBanner(
        context: Activity?, adUnitId: String?, collapsible: Boolean,
        onAdLoaded: () -> Unit= {},onAdFailed: (LoadAdError) -> Unit={}
    ) {
        this.context = context

        // Create a new AdView instance every time you want to load a new ad.
        adView = AdView(context!!)
        adView!!.adUnitId = adUnitId!!
        adView!!.setAdSize(adSize)

        var builder = AdRequest.Builder()

        if (collapsible) {
            val extras = Bundle()
            extras.putString("collapsible", "bottom")
            builder = builder.addNetworkExtrasBundle(AdMobAdapter::class.java, extras)
        }

        adView!!.loadAd(builder.build())

        val adLayoutParams =
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)

        adView!!.adListener = object : AdListener() {


            override fun onAdLoaded() {
                parent!!.removeAllViews() // Remove any existing views first
                parent!!.addView(adView)
                adView!!.layoutParams = adLayoutParams
                shimmerFrameLayout.stopShimmer()
                shimmerFrameLayout.visibility = GONE
                onAdLoaded.invoke()

            }

            override fun onAdClicked() {
                super.onAdClicked()
            }

            override fun onAdClosed() {
                super.onAdClosed()
            }

            override fun onAdOpened() {
                super.onAdOpened()
            }


            override fun onAdImpression() {
                super.onAdImpression()

                // Log Firebase event for ad impression
                val params = Bundle()
                params.putString(FirebaseAnalytics.Param.AD_UNIT_NAME, adUnitId)
                firebaseAnalytics!!.logEvent(FirebaseAnalytics.Event.AD_IMPRESSION, params)

            }

            override fun onAdFailedToLoad(adError: LoadAdError) {
                shimmerFrameLayout.stopShimmer()
                shimmerFrameLayout.visibility = GONE

                // Log Firebase event for ad failed to load
                val params = Bundle()
                params.putString(FirebaseAnalytics.Param.AD_UNIT_NAME, adUnitId)
                params.putString("ad_error_code", adError.code.toString() + "")
                firebaseAnalytics!!.logEvent("ad_failed_to_load", params)
                onAdFailed.invoke(adError)
            }

        }

        adView!!.onPaidEventListener =
            OnPaidEventListener { adValue -> // Convert the value from micros to the standard currency unit
                val adValueInStandardUnits = adValue.valueMicros / 1000000.0

                // Log Firebase event for paid event
                val params = Bundle()
                params.putString(FirebaseAnalytics.Param.AD_UNIT_NAME, adUnitId)
                params.putDouble(FirebaseAnalytics.Param.VALUE, adValueInStandardUnits)
                params.putString(FirebaseAnalytics.Param.CURRENCY, adValue.currencyCode)
                firebaseAnalytics!!.logEvent("ad_paid_event", params)
            }
    }


    public fun loadInlineBanner(
        context: Activity?, adUnitId: String?,
        onAdFailed: (LoadAdError)->Unit = {},onAdLoaded: () -> Unit = {}
    ) {
        this.context = context

        // Create a new AdView instance every time you want to load a new ad.
        adView = AdView(context!!)
        adView!!.adUnitId = adUnitId!!
        adView!!.setAdSize(inLIneAdSize)

        var builder = AdRequest.Builder()

        adView!!.loadAd(builder.build())

        val adLayoutParams =
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)

        adView!!.adListener = object : AdListener() {


            override fun onAdLoaded() {
                parent!!.removeAllViews() // Remove any existing views first
                parent!!.addView(adView)
                adView!!.layoutParams = adLayoutParams
                shimmerFrameLayout.stopShimmer()
                shimmerFrameLayout.visibility = GONE
                onAdLoaded.invoke()


            }

            override fun onAdClicked() {
                super.onAdClicked()
            }

            override fun onAdClosed() {
                super.onAdClosed()
            }

            override fun onAdOpened() {
                super.onAdOpened()
            }


            override fun onAdImpression() {
                super.onAdImpression()

                // Log Firebase event for ad impression
                val params = Bundle()
                params.putString(FirebaseAnalytics.Param.AD_UNIT_NAME, adUnitId)
                firebaseAnalytics!!.logEvent(FirebaseAnalytics.Event.AD_IMPRESSION, params)

            }

            override fun onAdFailedToLoad(adError: LoadAdError) {
                shimmerFrameLayout.stopShimmer()
                shimmerFrameLayout.visibility = GONE

                // Log Firebase event for ad failed to load
                val params = Bundle()
                params.putString(FirebaseAnalytics.Param.AD_UNIT_NAME, adUnitId)
                params.putString("ad_error_code", adError.code.toString() + "")
                firebaseAnalytics!!.logEvent("ad_failed_to_load", params)
                onAdFailed.invoke(adError)

            }

        }

        adView!!.onPaidEventListener =
            OnPaidEventListener { adValue -> // Convert the value from micros to the standard currency unit
                val adValueInStandardUnits = adValue.valueMicros / 1000000.0

                // Log Firebase event for paid event
                val params = Bundle()
                params.putString(FirebaseAnalytics.Param.AD_UNIT_NAME, adUnitId)
                params.putDouble(FirebaseAnalytics.Param.VALUE, adValueInStandardUnits)
                params.putString(FirebaseAnalytics.Param.CURRENCY, adValue.currencyCode)
                firebaseAnalytics!!.logEvent("ad_paid_event", params)
            }
    }


    private val adSize: AdSize
        get() {
            var bounds = Rect()
            var adWidthPixels = parent!!.width.toFloat()

            // If the ad hasn't been laid out, default to the full screen width.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val windowMetrics = context!!.windowManager.currentWindowMetrics
                bounds = windowMetrics.bounds
            } else {
                // Handle the case for older Android versions
                val windowManager =
                    context!!.getSystemService(Context.WINDOW_SERVICE) as WindowManager
                val display = windowManager.defaultDisplay
                display.getRectSize(bounds)
            }
            if (adWidthPixels == 0f) {
                adWidthPixels = bounds.width().toFloat()
            }

            val density = resources.displayMetrics.density
            val adWidth = (adWidthPixels / density).toInt()

            return AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context!!, adWidth)
        }

    private val inLIneAdSize: AdSize
        get() {
            var bounds = Rect()
            var adWidthPixels = parent!!.width.toFloat()

            // If the ad hasn't been laid out, default to the full screen width.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val windowMetrics = context!!.windowManager.currentWindowMetrics
                bounds = windowMetrics.bounds
            } else {
                // Handle the case for older Android versions
                val windowManager =
                    context!!.getSystemService(Context.WINDOW_SERVICE) as WindowManager
                val display = windowManager.defaultDisplay
                display.getRectSize(bounds)
            }
            if (adWidthPixels == 0f) {
                adWidthPixels = bounds.width().toFloat()
            }

            val density = resources.displayMetrics.density
            val adWidth = (adWidthPixels / density).toInt()
            return AdSize.getCurrentOrientationInlineAdaptiveBannerAdSize(context!!, adWidth)
        }

    fun hideAd() {
        adView!!.visibility = GONE
        shimmerFrameLayout.visibility = GONE
    }

    fun showAd() {
        adView!!.visibility = VISIBLE
        shimmerFrameLayout.visibility = VISIBLE
    }
}