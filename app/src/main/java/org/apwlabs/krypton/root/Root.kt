package org.apwlabs.krypton.root

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.concurrent.thread

object Root {
    class Result(val ok: Boolean, val output: String)

    suspend fun run(command: String): Result = withContext(Dispatchers.IO) {
        try {
            val process = ProcessBuilder("su", "-c", command).redirectErrorStream(true).start()
            val watchdog = thread(isDaemon = true) {
                try {
                    Thread.sleep(60_000)
                    process.destroy()
                } catch (e: InterruptedException) {
                }
            }
            val output = process.inputStream.bufferedReader().use { it.readText() }.trim()
            val code = process.waitFor()
            watchdog.interrupt()
            Result(code == 0, output)
        } catch (e: Exception) {
            Result(false, "Root isn't available")
        }
    }

    suspend fun available(): Boolean = run("id").output.contains("uid=0")
}
