package com.kangraemin.stash.app

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.kangraemin.stash.BuildConfig
import com.kangraemin.stash.data.DeviceIdManager
import com.revenuecat.purchases.Purchases
import com.revenuecat.purchases.PurchasesConfiguration
import com.revenuecat.purchases.interfaces.UpdatedCustomerInfoListener
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class StashApplication : Application(), ImageLoaderFactory {

    override fun onCreate() {
        super.onCreate()
        Purchases.configure(
            PurchasesConfiguration.Builder(this, BuildConfig.REVENUECAT_API_KEY)
                .appUserID(DeviceIdManager.getDeviceId(this))
                .build(),
        )
        Purchases.sharedInstance.updatedCustomerInfoListener =
            UpdatedCustomerInfoListener { customerInfo ->
                val isPremium = customerInfo.entitlements["premium"]?.isActive == true
                getSharedPreferences("stash_prefs", MODE_PRIVATE)
                    .edit()
                    .putBoolean("is_premium", isPremium)
                    .apply()
            }
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(50L * 1024 * 1024) // 50MB
                    .build()
            }
            .crossfade(true)
            .build()
    }
}
