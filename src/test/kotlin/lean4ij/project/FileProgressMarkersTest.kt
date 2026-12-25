package lean4ij.project

import com.intellij.openapi.components.service
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.editor.EditorFactory
import com.intellij.testFramework.LoggedErrorProcessor
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import lean4ij.setting.Lean4Settings

class FileProgressMarkersTest : BasePlatformTestCase() {

    private val editors = mutableListOf<Editor>()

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

    override fun tearDown() {
        try {
            editors.filterNot { it.isDisposed }.forEach(EditorFactory.getInstance()::releaseEditor)
        } finally {
            super.tearDown()
        }
    }

    private val document by lazy { EditorFactory.getInstance().createDocument("a\n".repeat(20)) }

    private fun newEditor() = EditorFactory.getInstance().createEditor(document, project).also { editors.add(it) }

    private fun Editor.processingLines() = markupModel.allHighlighters
        .filter { it.lineMarkerRenderer === leanFileProgressFillingLineMarkerRender }
        .map { document.getLineNumber(it.startOffset) to document.getLineNumber(it.endOffset) }

    fun testMarkersAreReplaced() {
        val editor = newEditor()
        val markers = FileProgressMarkers()
        markers.update(editor, listOf(3 to 10))
        assertEquals(listOf(3 to 10), editor.processingLines())
        markers.update(editor, listOf(6 to 10))
        assertEquals(listOf(6 to 10), editor.processingLines())
        markers.update(editor, emptyList())
        assertEmpty(editor.processingLines())
    }

    fun testSwitchToAnotherEditorOfTheSameFile() {
        val first = newEditor()
        val second = newEditor()
        val markers = FileProgressMarkers()
        markers.update(first, listOf(3 to 10))
        markers.update(second, listOf(5 to 10))
        assertEmpty(first.markupModel.allHighlighters.toList())
        assertEquals(listOf(5 to 10), second.processingLines())
    }

    fun testEditorClosedWhileProcessing() {
        val first = newEditor()
        val markers = FileProgressMarkers()
        markers.update(first, listOf(3 to 10))
        EditorFactory.getInstance().releaseEditor(first)
        val second = newEditor()
        markers.update(second, listOf(5 to 10))
        assertEquals(listOf(5 to 10), second.processingLines())
    }
}
