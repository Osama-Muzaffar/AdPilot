package com.ads.sdk.adpilot

import android.os.Bundle
import android.util.Log
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.ads.sdk.adpilot.InterstitialAdHelper.loadAndShowAdmobInterstitialAd
import com.ads.sdk.adpilot.databinding.ActivityMainBinding
import com.ads.sdk.adpilot.databinding.DialogFullscreenLoadingBinding

class MainActivity : AppCompatActivity() {

    val binding by lazy {
        ActivityMainBinding.inflate(layoutInflater)
    }
    private var appOpenManager: AppOpenManager? = null
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        appOpenManager =
            AppOpenManager(
                this.application,
                "ca-app-pub-3940256099942544/9257395921",
                false,
                DialogFullscreenLoadingBinding.inflate(layoutInflater)
            )

        appOpenManager?.forceLoadAndShowAd(this) {

        }
        binding.showInterBtn.setOnClickListener {
            loadAndShowAdmobInterstitialAd(
                this,
                "ca-app-pub-3940256099942544/1033173712"
            ){

            }
        }

        binding.NativeAdView.loadNativeAd("ca-app-pub-3940256099942544/2247696110",true, onAdLoaded = {
            Log.d("Fav_LOG", "Native Ad Loaded successfully")
        })


        binding.bannerView.loadBanner(this,"ca-app-pub-3940256099942544/9214589741")


    }
}