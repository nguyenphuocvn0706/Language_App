package com.example.language_app.utils

import android.app.Activity
import android.widget.ImageView

/** Hiển thị ảnh tĩnh được đóng gói trong ứng dụng. */
object ImageLoaderUtil {
    @Suppress("UNUSED_PARAMETER")
    fun loadImage(activity: Activity, drawableRes: Int, imageView: ImageView?) {
        imageView?.setImageResource(drawableRes)
    }

    @Suppress("UNUSED_PARAMETER")
    fun loadImages(activity: Activity, imageConfigs: List<Pair<ImageView?, Int>>) {
        for ((imageView, drawableRes) in imageConfigs) {
            imageView?.setImageResource(drawableRes)
        }
    }
}
