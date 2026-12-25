package lean4ij.util

import junit.framework.TestCase
import java.nio.file.Path

class ElanUtilTest : TestCase() {

    private val userHome = Path.of("home", "user").toString()
    private val default = Path.of(userHome, ".elan")

    fun testElanHomeVariableWins() {
        val custom = Path.of("custom", "elan")
        assertEquals(custom, ElanUtil.resolveElanHome(custom.toString(), userHome))
        assertEquals(custom, ElanUtil.resolveElanHome(" $custom ", userHome))
    }

    fun testFallsBackToUserHome() {
        assertEquals(default, ElanUtil.resolveElanHome(null, userHome))
        assertEquals(default, ElanUtil.resolveElanHome("", userHome))
        assertEquals(default, ElanUtil.resolveElanHome("  ", userHome))
        assertEquals(default, ElanUtil.resolveElanHome("invalid\u0000path", userHome))
    }

    fun testToolchainDirectoryName() {
        val path = ElanUtil.toolchainPath("leanprover/lean4:v4.37.1")
        assertEquals("leanprover--lean4---v4.37.1", path.fileName.toString())
        assertEquals("toolchains", path.parent.fileName.toString())
    }
}
