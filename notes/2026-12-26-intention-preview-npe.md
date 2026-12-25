# NPE in PlaceHolderInlayHintsProvider on intention preview (2026-12-26)

## Symptom

Selecting `Try this: ...` in the Alt+Enter popup reports:

```
Exceptions occurred on invoking the intention 'Try this: gcongr' (class com.redhat.devtools.lsp4ij.features.codeAction.quickfix.LSPQuickFixIntentionAction) on a copy of the file.
java.lang.NullPointerException: Cannot invoke "com.intellij.openapi.vfs.VirtualFile.getPath()" because the return value of "com.intellij.psi.PsiFile.getVirtualFile()" is null
    at lean4ij.language.PlaceHolderInlayHintsProvider.createCollector(InlayHints.kt:461)
    at com.intellij.codeInsight.hints.declarative.impl.toggle.DeclarativeHintsTogglingIntentionMenuContributor$Context$Companion.gather(DeclarativeHintsTogglingIntentionMenuContributor.kt:110)
    ...
    at com.intellij.codeInsight.intention.impl.preview.IntentionPreviewComputable.generateFallbackDiff(IntentionPreviewComputable.kt:187)
```

## Root cause

The preview runs on an in-memory copy of the file, whose `virtualFile` is null. The other inlay hint providers already
return no collector in that case, `PlaceHolderInlayHintsProvider` did not check.

## Fix

Return null when the file has no virtual file.
