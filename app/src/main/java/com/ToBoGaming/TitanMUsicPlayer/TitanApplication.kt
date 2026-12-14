package com.ToBoGaming.TitanMUsicPlayer

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle
import android.util.Log
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.appopen.AppOpenAd
import java.util.Date

class TitanApplication : Application(), Application.ActivityLifecycleCallbacks, DefaultLifecycleObserver {

    private lateinit var appOpenAdManager: AppOpenAdManager
    private var currentActivity: Activity? = null

    override fun onCreate() {
        super<Application>.onCreate()
        registerActivityLifecycleCallbacks(this)

        MobileAds.initialize(this) {
            // Mediation Privacy Settings
            
            // Bigo
            sg.bigo.ads.BigoAdSdk.setUserConsent(this, sg.bigo.ads.ConsentOptions.GDPR, true)
            sg.bigo.ads.BigoAdSdk.setUserConsent(this, sg.bigo.ads.ConsentOptions.CCPA, true)
            
            // Liftoff (Vungle)
            com.vungle.ads.VunglePrivacySettings.setGDPRStatus(true, "1.0.0")
            com.vungle.ads.VunglePrivacySettings.setCCPAStatus(true)
            
            // Unity
            val unityGDPR = com.unity3d.ads.metadata.MetaData(this)
            unityGDPR.set("gdpr.consent", true)
            unityGDPR.commit()
            
            val unityCCPA = com.unity3d.ads.metadata.MetaData(this)
            unityCCPA.set("privacy.consent", true)
            unityCCPA.commit()

            // Yandex
            com.yandex.mobile.ads.common.YandexAds.setUserConsent(true)
        }
        appOpenAdManager = AppOpenAdManager()
        appOpenAdManager.loadAd(this)
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)
    }

    override fun onStart(owner: LifecycleOwner) {
        currentActivity?.let {
            appOpenAdManager.showAdIfAvailable(it)
        }
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
    override fun onActivityStarted(activity: Activity) {
        currentActivity = activity
    }
    override fun onActivityResumed(activity: Activity) {
        currentActivity = activity
    }
    override fun onActivityPaused(activity: Activity) {}
    override fun onActivityStopped(activity: Activity) {}
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
    override fun onActivityDestroyed(activity: Activity) {
        currentActivity = null
    }

    /** Inner class that loads and shows app open ads. */
    private class AppOpenAdManager {
        private var appOpenAd: AppOpenAd? = null
        private var isLoadingAd = false
        var isShowingAd = false

        /** Keep track of the time an ad was loaded to ensure you don't show an expired ad. */
        private var loadTime: Long = 0

        fun loadAd(context: Context) {
            if (isLoadingAd || isAdAvailable()) return

            isLoadingAd = true
            val request = AdRequest.Builder().build()
            AppOpenAd.load(
                context,
                "ca-app-pub-1831400416537954/4192718722",
                request,
                object : AppOpenAd.AppOpenAdLoadCallback() {
                    override fun onAdLoaded(ad: AppOpenAd) {
                        appOpenAd = ad
                        isLoadingAd = false
                        loadTime = Date().time
                    }

                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        isLoadingAd = false
                        Log.d("TitanAd", "AppOpenAd failed to load: ${loadAdError.message}. Code: ${loadAdError.code}")
                    }
                }
            )
        }

        private fun isAdAvailable(): Boolean {
            return appOpenAd != null
        }

        private fun wasLoadTimeLessThanNHoursAgo(): Boolean {
            val dateDifference: Long = Date().time - loadTime
            val numMilliSecondsPerHour: Long = 3600000
            return dateDifference < numMilliSecondsPerHour * 4
        }

        fun showAdIfAvailable(activity: Activity) {
            if (isShowingAd) return

            if (!isAdAvailable()) {
                loadAd(activity)
                // Even if not available now, we might want to try showing next time.
                // But the requirement says "always comes on everytime".
                // If it's not loaded, we can't show it immediately.
                return
            }

            appOpenAd?.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    appOpenAd = null
                    isShowingAd = false
                    // Start loading the next ad immediately so it's ready for next time
                    loadAd(activity)
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    appOpenAd = null
                    isShowingAd = false
                    Log.d("TitanAd", "AppOpenAd failed to show: ${adError.message}")
                    loadAd(activity)
                }

                override fun onAdShowedFullScreenContent() {
                    isShowingAd = true
                }
            }
            appOpenAd?.show(activity)
        }
    }
}
