package lean4ij.language

import com.intellij.testFramework.LoggedErrorProcessor
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import lean4ij.setting.Lean4Settings
import com.intellij.openapi.components.service

/**
 * The IDE builds intention previews on an in-memory copy of the file, for which [com.intellij.psi.PsiFile.getVirtualFile]
 * is null. The inlay hint providers are asked for a collector on that copy too.
 */
class InlayHintsProviderTest : BasePlatformTestCase() {

    override fun setUp() {
        // see Lean4AbbreviationSpaceTest
        LoggedErrorProcessor.executeWith<Throwable>(object : LoggedErrorProcessor() {
            override fun processError(category: String, message: String, details: Array<String>, t: Throwable?): Set<Action> {
                if (message.contains("Cannot create extension") && message.contains("com.intellij.modules.ultimate")) {
                    return Action.NONE
                }
                return super.processError(category, message, details, t)
            }
        }) {
            super.setUp()
        }
        service<Lean4Settings>().enableLanguageServer = false
    }

    fun testNoCollectorForInMemoryCopy() {
        val file = myFixture.configureByText("A.lean", "example : 1 = 1 := _\n")
        val copy = file.copy() as com.intellij.psi.PsiFile
        assertNull(copy.virtualFile)
        assertNull(PlaceHolderInlayHintsProvider().createCollector(copy, myFixture.editor))
        assertNull(OmitTypeInlayHintsProvider().createCollector(copy, myFixture.editor))
        assertNull(GoalInlayHintsProvider().createCollector(copy, myFixture.editor))
    }
}
