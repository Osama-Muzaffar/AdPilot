package com.ads.sdk.adpilot
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.BitmapDrawable
import android.util.AttributeSet
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.palette.graphics.Palette
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import com.google.android.gms.ads.nativead.NativeAdView

class MyNativeAdView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    private var shimmerView: View? = null
    private var adView: NativeAdView? = null
    private var nativeAd: NativeAd? = null

    init {
        attrs?.let {
            val typedArray = context.obtainStyledAttributes(it, R.styleable.AdShimmerView)
            val shimmerLayoutRes = typedArray.getResourceId(R.styleable.AdShimmerView_shimmerLayout, -1)
            val adLayoutRes = typedArray.getResourceId(R.styleable.AdShimmerView_adLayout, -1)
            typedArray.recycle()

            if (shimmerLayoutRes != -1) {
                shimmerView = LayoutInflater.from(context).inflate(shimmerLayoutRes, this, false)
                addView(shimmerView)
            } else {
                Log.e("AdShimmerView", "Invalid shimmerLayout resource ID")
            }

            if (adLayoutRes != -1) {
                adView = LayoutInflater.from(context).inflate(adLayoutRes, this, false) as? NativeAdView
                adView?.visibility = GONE
                if (adView != null) {
                    addView(adView)
                } else {
                    Log.e("AdShimmerView", "Failed to inflate adLayout as NativeAdView")
                }
            } else {
                Log.e("AdShimmerView", "Invalid adLayout resource ID")
            }
        }
    }

    fun loadNativeAd(adUnitId: String,isMediaAvailable: Boolean=true,
                     onAdLoaded: ()-> Unit = {},onFailed: (LoadAdError)-> Unit={}) {
        val adLoader = AdLoader.Builder(context, adUnitId)
            .forNativeAd { ad ->
                if (nativeAd != null) {
                    nativeAd?.destroy()
                }
                nativeAd = ad
                if(isMediaAvailable) {
                    populateNativeAdView(ad, adView!!)
                }
                else{
                    populateNativeAdWithoutMediaView(ad,adView!!)
                }
                showAd()
            }
            .withAdListener(object : AdListener() {
                override fun onAdFailedToLoad(error: LoadAdError) {
                    // Keep shimmer visible if ad fails
                    onFailed.invoke(error)
                    showShimmer()
                }

                override fun onAdLoaded() {
                    super.onAdLoaded()
                    onAdLoaded.invoke()

                }
            })
            .withNativeAdOptions(
                NativeAdOptions.Builder()
                    .setAdChoicesPlacement(NativeAdOptions.ADCHOICES_TOP_RIGHT)
                    .build()
            )
            .build()

        adLoader.loadAd(AdRequest.Builder().build())
    }

    private fun populateNativeAdWithoutMediaView(nativeAd: NativeAd, nativeAdView: NativeAdView) {
        nativeAdView.headlineView = nativeAdView.findViewById(R.id.header_txt)
        nativeAdView.bodyView = nativeAdView.findViewById(R.id.desc_txt)
        nativeAdView.callToActionView = nativeAdView.findViewById(R.id.cta)
        nativeAdView.iconView = nativeAdView.findViewById(R.id.icon)

        // Set text and visibility for each element
        (nativeAdView.headlineView as? TextView)?.text = nativeAd.headline ?: ""
        (nativeAdView.bodyView as? TextView)?.text = nativeAd.body ?: ""
        (nativeAdView.callToActionView as? Button)?.apply {
            text = nativeAd.callToAction ?: ""
            visibility = if (nativeAd.callToAction != null) VISIBLE else INVISIBLE
        }

        (nativeAdView.iconView as? ImageView)?.apply {
            nativeAd.icon?.let { setImageDrawable(it.drawable) } ?: run { visibility = GONE }
        }

        (nativeAdView.advertiserView as? TextView)?.apply {
            text = nativeAd.advertiser ?: ""
            visibility = if (nativeAd.advertiser != null) VISIBLE else GONE
        }

        nativeAdView.setNativeAd(nativeAd)
    }

    private fun populateNativeAdView(nativeAd: NativeAd, nativeAdView: NativeAdView) {
        nativeAdView.headlineView = nativeAdView.findViewById(R.id.header_txt)
        nativeAdView.bodyView = nativeAdView.findViewById(R.id.desc_txt)
        nativeAdView.callToActionView = nativeAdView.findViewById(R.id.cta)
        nativeAdView.iconView = nativeAdView.findViewById(R.id.icon)
        nativeAdView.mediaView = nativeAdView.findViewById(R.id.media_view)
//        nativeAdView.advertiserView = nativeAdView.findViewById(R.id.ad_attribute)

        // Set text and visibility for each element
        (nativeAdView.headlineView as? TextView)?.text = nativeAd.headline ?: ""
        (nativeAdView.bodyView as? TextView)?.text = nativeAd.body ?: ""
        (nativeAdView.callToActionView as? Button)?.apply {
            text = nativeAd.callToAction ?: ""
            visibility = if (nativeAd.callToAction != null) VISIBLE else INVISIBLE
        }

        (nativeAdView.iconView as? ImageView)?.apply {
            nativeAd.icon?.let { setImageDrawable(it.drawable) } ?: run { visibility = GONE }
        }

        (nativeAdView.advertiserView as? TextView)?.apply {
            text = nativeAd.advertiser ?: ""
            visibility = if (nativeAd.advertiser != null) VISIBLE else GONE
        }

        nativeAdView.mediaView?.let { mediaView ->
            nativeAd.mediaContent?.let { mediaContent ->
                mediaView.mediaContent = mediaContent
                mediaView.visibility = VISIBLE
                setMediaViewBackground(nativeAdView, nativeAd)
            } ?: run {
                mediaView.visibility = GONE
            }
        }

        nativeAdView.setNativeAd(nativeAd)
    }
    fun setMediaViewBackground(nativeAdView: NativeAdView, nativeAd: NativeAd) {
        val mediaView = nativeAdView.mediaView

        if (mediaView == null) {
            Log.e("NativeAd", "MediaView is null, cannot set background")
            return
        }

        // Get the main image from the native ad
        val imageDrawable = nativeAd.images.firstOrNull()?.drawable

        if (imageDrawable is BitmapDrawable) {
            val bitmap = imageDrawable.bitmap

            // Use Palette to extract the dominant color
            Palette.from(bitmap).generate { palette ->
                val dominantColor = palette?.getDominantColor(Color.WHITE) // Default to white
                dominantColor?.let {
                    mediaView.setBackgroundColor(it)
                }
            }
        } else {
            // Fallback in case there's no image
            mediaView.setBackgroundColor(Color.WHITE)
        }
    }

    fun showNativeAd(nativeAd: NativeAd,isMediaShowed: Boolean= false){
        nativeAd?.let { ad ->
            adView?.let { view ->
                if (isMediaShowed) {
                    populateNativeAdView(ad, view)
                } else {
                    populateNativeAdWithoutMediaView(ad, view)
                }
                showAd()

            }
        } ?: run {
            // If the ad is not loaded, show shimmer
            showShimmer()
        }

    }

    fun showShimmer() {
        shimmerView?.isVisible = true
        adView?.isVisible = false
    }

    fun showAd() {
        shimmerView?.isVisible = false
        adView?.isVisible = true
    }


}
