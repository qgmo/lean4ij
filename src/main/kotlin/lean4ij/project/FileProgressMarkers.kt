package lean4ij.project

import com.intellij.openapi.editor.Editor
import com.intellij.openapi.editor.colors.TextAttributesKey
import com.intellij.openapi.editor.markup.HighlighterLayer
import com.intellij.openapi.editor.markup.HighlighterTargetArea
import com.intellij.openapi.editor.markup.RangeHighlighter
import com.intellij.openapi.util.text.StringUtil
import kotlin.math.min

/**
 * The gutter markers showing which lines of a file are still being processed by the Lean server.
 *
 * A highlighter belongs to the markup model of the editor it was added to, and removing it through the model of another
 * editor fails with an AssertionError. The editor of a file changes when the file is closed and reopened or shown in a
 * split, possibly while it is being processed, hence the owner is remembered along with the highlighters.
 */
internal class FileProgressMarkers {

    private var owner: Editor? = null
    private val highlighters = mutableListOf<RangeHighlighter>()

    /**
     * this is for avoiding flashing, a highlighter is always added in the first line
     */
    private var firstLineHighlighter: RangeHighlighter? = null

    /**
     * Replace the markers by ones for [processing], which are pairs of start line and end line
     */
    fun update(editor: Editor, processing: List<Pair<Int, Int>>) {
        removeProcessingHighlighters()
        if (owner !== editor) {
            removeFirstLineHighlighter()
            owner = editor
        }
        val document = editor.document
        val markupModel = editor.markupModel
        val firstLine = firstLineHighlighter
            ?: markupModel.addLineHighlighter(0, 1, null).also { firstLineHighlighter = it }
        firstLine.lineMarkerRenderer = leanFileProgressFinishedFillingLineMarkerRender
        for ((start, end) in processing) {
            val startLine = if (start == 0) {
                firstLine.lineMarkerRenderer = leanFileProgressFillingLineMarkerRender
                1
            } else {
                start
            }
            val endLine = min(end, document.lineCount - 1)
            val startLineOffset = StringUtil.lineColToOffset(document.charsSequence, startLine, 0)
            val endLineOffset = StringUtil.lineColToOffset(document.charsSequence, endLine, 0)
            // TODO Here it may incur an exception:
            //      https://github.com/onriv/lean4ij/issues/148
            //      In a large chance it may be caused by the file is edited currently
            //      For a temporary solution, just ignore it
            if (endLineOffset == -1 || startLineOffset == -1) {
                continue
            }
            // The start line is bumped to 1 when the server reports line 0 (see above), and the end line
            // is clamped to the document size; both can leave startLineOffset > endLineOffset, which makes
            // addRangeHighlighter throw "IllegalArgumentException: Incorrect offsets: start=8; end=0".
            // Such a range has nothing to mark, so skip it.
            if (endLineOffset < startLineOffset) {
                continue
            }
            val rangeHighlighter = markupModel.addRangeHighlighter(
                EMPTY_TEXT_ATTRIBUTES_KEY,
                startLineOffset, endLineOffset, HighlighterLayer.LAST, HighlighterTargetArea.LINES_IN_RANGE)
            rangeHighlighter.lineMarkerRenderer = leanFileProgressFillingLineMarkerRender
            highlighters.add(rangeHighlighter)
        }
    }

    private fun removeProcessingHighlighters() {
        highlighters.forEach(::removeFromOwner)
        highlighters.clear()
    }

    private fun removeFirstLineHighlighter() {
        firstLineHighlighter?.let(::removeFromOwner)
        firstLineHighlighter = null
    }

    private fun removeFromOwner(highlighter: RangeHighlighter) {
        val editor = owner ?: return
        // the highlighters of a disposed editor are gone with it
        if (editor.isDisposed) return
        editor.markupModel.removeHighlighter(highlighter)
    }

    private companion object {
        val EMPTY_TEXT_ATTRIBUTES_KEY = TextAttributesKey.createTextAttributesKey("LEAN_FILE_PROGRESS_EMPTY")
    }
}
