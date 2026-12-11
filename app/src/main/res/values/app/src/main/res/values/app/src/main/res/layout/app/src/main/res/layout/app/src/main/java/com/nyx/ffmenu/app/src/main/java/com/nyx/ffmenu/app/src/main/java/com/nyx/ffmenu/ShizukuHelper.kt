package com.nyx.ffmenu

import android.util.Log

object ShizukuHelper {
    private const val TAG = "nyx-shizuku"
    private val lock = Object()
    @Volatile private var shell: Process? = null

    private fun getShell(): Process? = synchronized(lock) {
        val cur = shell
        if (cur != null && cur.isAlive) return cur
        shell = try {
            val m = rikka.shizuku.Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            )
            m.isAccessible = true
            m.invoke(null, arrayOf("sh"), null, "/") as Process
        } catch (t: Throwable) {
            Log.e(TAG, "newProcess failed", t)
            null
        }
        shell
    }

    fun exec(cmd: String) {
        val p = getShell() ?: return
        try {
            p.outputStream.write((cmd + "\n").toByteArray())
            p.outputStream.flush()
        } catch (t: Throwable) { Log.e(TAG, "exec failed: $cmd", t) }
    }

    fun tap(x: Int, y: Int) = exec("input tap $x $y")

    fun swipe(x1: Int, y1: Int, x2: Int, y2: Int, ms: Int) =
        exec("input swipe $x1 $y1 $x2 $y2 $ms")

    fun keyevent(code: Int) = exec("input keyevent $code")
}
