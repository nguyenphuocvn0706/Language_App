package com.example.language_app.utils

import android.app.Activity
import android.widget.ImageView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import android.util.Log

object ImageLoaderUtil {
    private const val TAG = "ImageLoaderUtil"

    /**
     * Load an image URL into an ImageView using Glide with error handling.
     * Includes caching strategy and fallback error handling.
     *
     * @param activity The Activity context (for Glide.with() scope)
     * @param imageUrl The URL of the image to load
     * @param imageView The target ImageView
     * @param fallbackDrawable Optional fallback drawable resource ID
     */
    fun loadImage(
        activity: Activity,
        imageUrl: String,
        imageView: ImageView?,
        fallbackDrawable: Int? = null
    ) {
        if (imageView == null) {
            Log.w(TAG, "ImageView is null, cannot load image from $imageUrl")
            return
        }

        if (imageUrl.isBlank()) {
            Log.w(TAG, "Image URL is empty or blank")
            fallbackDrawable?.let { imageView.setImageResource(it) }
            return
        }

        try {
            // Glide.with(View) gắn vòng đời với view, tránh rò rỉ Activity và API deprecated.
            val glideRequest = Glide.with(imageView)
                .load(imageUrl)
                .diskCacheStrategy(DiskCacheStrategy.AUTOMATIC)
                .centerInside()

            if (fallbackDrawable != null) {
                glideRequest.error(fallbackDrawable)
            }

            glideRequest
                .into(imageView)

            Log.d(TAG, "Successfully loaded image into ImageView: $imageUrl")
        } catch (e: Exception) {
            Log.e(TAG, "Error loading image $imageUrl", e)
            fallbackDrawable?.let { imageView.setImageResource(it) }
        }
    }

    /**
     * Batch load multiple images into corresponding ImageViews.
     *
     * @param activity The Activity context
     * @param imageConfigs List of Pair<ImageView, URL>
     */
    fun loadImages(activity: Activity, imageConfigs: List<Pair<ImageView?, String>>) {
        for ((imageView, url) in imageConfigs) {
            loadImage(activity, url, imageView)
        }
    }

    /**
     * Clear all Glide memory and disk caches.
     * Use sparingly and preferably on a background thread.
     *
     * @param activity The Activity context
     */
    fun clearCache(activity: Activity) {
        try {
            Glide.get(activity).clearMemory()
            Log.d(TAG, "Glide memory cache cleared")
        } catch (e: Exception) {
            Log.e(TAG, "Error clearing Glide cache", e)
        }
    }
}