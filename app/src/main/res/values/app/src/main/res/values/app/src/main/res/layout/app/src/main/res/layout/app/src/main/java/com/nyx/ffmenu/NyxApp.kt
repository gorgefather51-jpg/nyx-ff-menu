package com.nyx.ffmenu

import android.app.Application
import org.opencv.android.OpenCVLoader

class NyxApp : Application() {
    override fun onCreate() {
        super.onCreate()
        OpenCVLoader.initLocal()
    }
}
