package com.nyx.ffmenu

import kotlin.concurrent.thread

object MacroEngine {
    var rapidFire = false
    var fireX = 0
    var fireY = 0
    private var worker: Thread? = null

    fun setFireButton(x: Int, y: Int) { fireX = x; fireY = y }

    fun start() {
        if (worker?.isAlive == true) return
        worker = thread(name = "fire", start = true) {
            while (rapidFire) {
                if (fireX > 0) ShizukuHelper.tap(fireX, fireY)
                Thread.sleep(120)
            }
        }
    }
    fun stop() { rapidFire = false }
}
