package io.github.artcraftandroid.capcraft

import android.content.Context
import android.app.Application
import android.content.ComponentCallbacks2
import android.system.Os
import io.github.artcraftandroid.capcraft.core.init
import io.github.artcraftandroid.capcraft.core.trimMemory
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.launch

class CapCraftApplication : Application() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** The engine, started once per process on a background thread. */
    val engine: Deferred<Result<Unit>> by lazy {
        scope.async {
            runCatching {
                // Rust's temporary folder and home on Android are not the app's own: point them at
                // it before the library first reads them.
                Os.setenv("TMPDIR", cacheDir.absolutePath, true)
                Os.setenv("HOME", filesDir.absolutePath, true)
                File(cacheDir, "exports").mkdirs()
                init(filesDir.absolutePath, cacheDir.absolutePath)
                NativeContext.start(this@CapCraftApplication)
                // the speech model that ships inside the APK is put where the engine looks for it
                BundledModels.ensure(this@CapCraftApplication)
                engineLoaded = true
            }
        }
    }

    @Volatile
    private var engineLoaded = false

    override fun onCreate() {
        super.onCreate()
        CrashReport.install(this)
        // begun with the process rather than with the first screen: it is ready the sooner
        engine
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN && engineLoaded) {
            scope.launch { runCatching { trimMemory() } }
        }
    }
}

/**
 * The TinyASR speech-to-text models that are packed into the APK, so automatic captions can
 * start at once and offline. Copied out of the assets into the engine's tinyasr folder the first
 * time: the recognizer (Spanish, English, Italian, Portuguese), its Silero VAD and tinylid.
 */
object BundledModels {
    /** The asset files and their sizes in bytes: a copy that does not match is copied again. */
    private val FILES = mapOf(
        "en-es-it-pt.tzf" to 36_923_569L,
        "silero_vad.onnx" to 2_204_103L,
        "tinylid.bin" to 4_443_098L,
    )

    @Synchronized
    fun ensure(context: Context) {
        runCatching {
            val assets = context.assets
            // absent in builds made without the download step: then nothing is bundled
            val listed = assets.list("tinyasr")?.toSet() ?: return
            if (listed.isEmpty()) return
            val folder = File(context.filesDir, "engine/tinyasr").apply { mkdirs() }
            for ((name, bytes) in FILES) {
                if (name !in listed) continue
                val target = File(folder, name)
                if (target.isFile && target.length() == bytes) continue
                val part = File(folder, "$name.part")
                part.delete()
                assets.open("tinyasr/$name").use { input ->
                    part.outputStream().use { output -> input.copyTo(output, 256 * 1024) }
                }
                if (part.length() != bytes) {
                    part.delete()
                    continue
                }
                if (!part.renameTo(target)) {
                    target.delete()
                    if (!part.renameTo(target)) {
                        part.delete()
                    }
                }
            }
        }
    }
}

/**
 * A crash written down as it happens and offered on the next launch, so a beta user can copy it or
 * report it instead of only saying "it closed". Nothing leaves the phone unless they choose to.
 */
object CrashReport {
    private const val FILE = "last-crash.txt"

    fun install(app: Application) {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching {
                val version = runCatching { app.packageManager.getPackageInfo(app.packageName, 0).versionName }.getOrNull()
                File(app.filesDir, FILE).writeText(
                    "CapCraft Forge $version · Android ${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT}) · " +
                        "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}\nThread: ${thread.name}\n\n" + error.stackTraceToString(),
                )
            }
            // the system still ends the app as it always did
            previous?.uncaughtException(thread, error)
        }
    }

    /** The last crash's report, if there is one not yet seen. */
    fun pending(context: Context): String? = runCatching { File(context.filesDir, FILE).takeIf { it.exists() }?.readText() }.getOrNull()

    fun dismiss(context: Context) {
        runCatching { File(context.filesDir, FILE).delete() }
    }
}
