# File progress never ends after switching editors (2026-12-26)

## Symptom

An unhandled exception is reported, and the `$/lean/fileProgress` entry of the file in the build window keeps running
(seen for more than an hour) although the server has finished:

```
java.lang.AssertionError: com.intellij.openapi.editor.impl.RangeHighlighterTree@658918b4 (...); this: com.intellij.openapi.editor.impl.RangeHighlighterTree@2c9749e7(...)
    at com.intellij.openapi.editor.impl.IntervalTreeImpl.checkBelongsToTheTree(IntervalTreeImpl.java:1055)
    ...
    at com.intellij.openapi.editor.impl.MarkupModelImpl.removeHighlighter(MarkupModelImpl.java:214)
    at lean4ij.project.LeanFile.tryAddLineMarker(LeanFile.kt:153)
    at lean4ij.project.LeanFile$1$1.invokeSuspend(LeanFile.kt:115)
```

## Root cause

`LeanFile` kept the progress highlighters but not the editor they were added to, and removed them through the markup
model of the currently selected editor. When the file is closed and reopened or shown in a split while it is processed,
that is a different model, which rejects the highlighters.

An `AssertionError` is not an `Exception`, so it skipped the `catch` around the progress loop: `endBuild` was not called,
and the coroutine handling the progress of this file died.

## Fix

- `FileProgressMarkers` remembers the owning editor and removes the highlighters from it.
- `endBuild` is called in a `finally` block.
