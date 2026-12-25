package lean4ij.util

import com.intellij.util.EnvironmentUtil
import java.nio.file.InvalidPathException
import java.nio.file.Path

/**
 * Locates the elan installation. elan honours the `ELAN_HOME` environment variable and falls back to
 * `$HOME/.elan`, so the plugin has to do the same.
 */
object ElanUtil {

    /**
     * [EnvironmentUtil] is used rather than [System.getenv] because on macOS an IDE started from the Dock does not
     * inherit the shell environment, while [EnvironmentUtil] loads it.
     */
    val elanHome: Path
        get() = resolveElanHome(EnvironmentUtil.getValue("ELAN_HOME"), System.getProperty("user.home"))

    val elanBin: Path
        get() = elanHome.resolve("bin")

    /**
     * The directory name used by elan replaces the slash by a double dash and the colon by a triple dash, e.g.
     * `leanprover/lean4:v4.37.1` is installed in `toolchains/leanprover--lean4---v4.37.1`
     */
    fun toolchainPath(toolchain: String): Path {
        return elanHome.resolve("toolchains").resolve(toolchain.replace("/", "--").replace(":", "---"))
    }

    internal fun resolveElanHome(elanHomeVariable: String?, userHome: String): Path {
        val default = Path.of(userHome, ".elan")
        val value = elanHomeVariable?.trim()
        if (value.isNullOrEmpty()) return default
        return try {
            Path.of(value)
        } catch (e: InvalidPathException) {
            default
        }
    }
}
