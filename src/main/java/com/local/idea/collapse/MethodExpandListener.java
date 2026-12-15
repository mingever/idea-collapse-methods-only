package com.local.idea.collapse;

import com.intellij.openapi.Disposable;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.ModalityState;
import com.intellij.openapi.application.ReadAction;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.editor.FoldRegion;
import com.intellij.openapi.editor.FoldingModel;
import com.intellij.openapi.editor.event.EditorFactoryEvent;
import com.intellij.openapi.editor.event.EditorFactoryListener;
import com.intellij.openapi.editor.ex.FoldingListener;
import com.intellij.openapi.editor.ex.FoldingModelEx;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.Disposer;
import com.intellij.openapi.util.TextRange;
import com.intellij.psi.PsiCodeBlock;
import com.intellij.psi.PsiDocumentManager;
import com.intellij.psi.PsiFile;
import com.intellij.psi.PsiJavaFile;
import com.intellij.psi.PsiMethod;
import com.intellij.psi.javadoc.PsiDocComment;
import com.intellij.psi.util.PsiTreeUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class MethodExpandListener implements EditorFactoryListener, FoldingListener {

    private final Map<Editor, Disposable> listeners = new ConcurrentHashMap<>();
    private static final ThreadLocal<Boolean> SUPPRESSED = ThreadLocal.withInitial(() -> Boolean.FALSE);

    @Override
    public void editorCreated(EditorFactoryEvent event) {
        Editor editor = event.getEditor();
        Project project = editor.getProject();
        if (project == null || project.isDefault() || project.isDisposed()) {
            return;
        }
        FoldingModel foldingModel = editor.getFoldingModel();
        if (!(foldingModel instanceof FoldingModelEx)) {
            return;
        }
        Disposable disposable = Disposer.newDisposable();
        ((FoldingModelEx) foldingModel).addListener(this, disposable);
        Disposable previous = listeners.put(editor, disposable);
        if (previous != null) {
            Disposer.dispose(previous);
        }
    }

    @Override
    public void editorReleased(EditorFactoryEvent event) {
        Disposable disposable = listeners.remove(event.getEditor());
        if (disposable != null) {
            Disposer.dispose(disposable);
        }
    }

    public static void runSuppressed(Runnable action) {
        boolean previous = SUPPRESSED.get();
        SUPPRESSED.set(Boolean.TRUE);
        try {
            action.run();
        } finally {
            SUPPRESSED.set(previous);
        }
    }

    @Override
    public void onFoldRegionStateChange(FoldRegion region) {
        if (SUPPRESSED.get()) {
            return;
        }
        if (!CollapseSettings.isSyncExpandMethodDeclaration()) {
            return;
        }
        if (!region.isValid() || !region.isExpanded()) {
            return;
        }
        Editor editor = region.getEditor();
        if (editor == null) {
            return;
        }
        Project project = editor.getProject();
        if (project == null || project.isDisposed()) {
            return;
        }

        int startOffset = region.getStartOffset();
        int endOffset = region.getEndOffset();
        ApplicationManager.getApplication().invokeLater(() -> {
            if (project.isDisposed() || !region.isValid() || !region.isExpanded()) {
                return;
            }
            FoldingModel foldingModel = editor.getFoldingModel();
            if (foldingModel.getFoldRegion(startOffset, endOffset) != region) {
                return;
            }
            List<FoldRegion> relatedFoldRegions = ReadAction.computeBlocking(
                    () -> collectRelatedFoldRegions(project, editor, startOffset, endOffset));
            if (relatedFoldRegions.isEmpty()) {
                return;
            }
            MethodExpandListener.runSuppressed(() -> foldingModel.runBatchFoldingOperation(() -> {
                for (FoldRegion related : relatedFoldRegions) {
                    if (related.isValid() && !related.isExpanded()) {
                        related.setExpanded(true);
                    }
                }
            }));
        }, ModalityState.any());
    }

    private static List<FoldRegion> collectRelatedFoldRegions(Project project, Editor editor,
                                                              int methodBodyStart, int methodBodyEnd) {
        PsiFile file = PsiDocumentManager.getInstance(project).getPsiFile(editor.getDocument());
        if (!(file instanceof PsiJavaFile)) {
            return new ArrayList<>();
        }

        PsiMethod matchedMethod = null;
        PsiCodeBlock matchedBody = null;
        for (PsiMethod method : PsiTreeUtil.findChildrenOfType((PsiJavaFile) file, PsiMethod.class)) {
            PsiCodeBlock body = method.getBody();
            if (body == null) {
                continue;
            }
            TextRange bodyRange = body.getTextRange();
            if (bodyRange.getStartOffset() == methodBodyStart && bodyRange.getEndOffset() == methodBodyEnd) {
                matchedMethod = method;
                matchedBody = body;
                break;
            }
        }
        if (matchedMethod == null || matchedBody == null) {
            return new ArrayList<>();
        }

        int declarationStart = matchedMethod.getTextRange().getStartOffset();
        PsiDocComment docComment = matchedMethod.getDocComment();
        if (docComment != null) {
            declarationStart = Math.min(declarationStart, docComment.getTextRange().getStartOffset());
        }
        int declarationEnd = matchedBody.getTextRange().getStartOffset();
        if (declarationStart >= declarationEnd) {
            return new ArrayList<>();
        }

        List<FoldRegion> related = new ArrayList<>();
        for (FoldRegion foldRegion : editor.getFoldingModel().getAllFoldRegions()) {
            if (!foldRegion.isValid() || foldRegion.isExpanded()) {
                continue;
            }
            TextRange range = foldRegion.getTextRange();
            if (range.getStartOffset() >= declarationStart && range.getEndOffset() <= declarationEnd) {
                related.add(foldRegion);
            }
        }
        return related;
    }
}