package com.local.idea.collapse;

import com.intellij.codeInsight.folding.CodeFoldingManager;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.application.ReadAction;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.editor.FoldRegion;
import com.intellij.openapi.editor.FoldingModel;
import com.intellij.openapi.project.Project;
import com.intellij.psi.PsiDocumentManager;
import com.intellij.psi.PsiFile;
import com.intellij.psi.PsiJavaFile;
import org.jetbrains.annotations.NotNull;

public class CollapseMethodsOnlyAction extends AnAction {

    @Override
    public void actionPerformed(@NotNull AnActionEvent event) {
        Project project = event.getProject();
        Editor editor = event.getData(CommonDataKeys.EDITOR);
        if (project == null || editor == null) {
            return;
        }

        boolean foldMethods = CollapseSettings.isFoldMethodBodies();
        boolean foldDocComments = CollapseSettings.isFoldDocComments();
        boolean foldOtherComments = CollapseSettings.isFoldOtherComments();
        boolean foldImports = CollapseSettings.isFoldImports();
        boolean foldFileHeader = CollapseSettings.isFoldFileHeader();
        if (!foldMethods && !foldDocComments && !foldOtherComments && !foldImports && !foldFileHeader) {
            return;
        }

        JavaFoldTargets.FoldSelection selection = ReadAction.computeBlocking(() -> {
            PsiFile file = PsiDocumentManager.getInstance(project).getPsiFile(editor.getDocument());
            if (!(file instanceof PsiJavaFile)) {
                return null;
            }
            CodeFoldingManager.getInstance(project).updateFoldRegions(editor);
            return JavaFoldTargets.collect((PsiJavaFile) file, editor,
                    foldMethods, foldDocComments, foldOtherComments, foldImports, foldFileHeader);
        });
        if (selection == null) {
            return;
        }

        FoldingModel foldingModel = editor.getFoldingModel();
        MethodExpandListener.runSuppressed(() -> foldingModel.runBatchFoldingOperation(() -> {
            FoldRegion[] regions = foldingModel.getAllFoldRegions();
            // 勾选方法体时，方法内部的所有折叠保持展开
            for (FoldRegion region : regions) {
                if (region.isValid() && JavaFoldTargets.isStrictlyInside(region.getTextRange(), selection.methodBodyRanges)) {
                    region.setExpanded(true);
                }
            }
            for (FoldRegion region : selection.collapseRegions) {
                if (region.isValid()) {
                    region.setExpanded(false);
                }
            }
        }));
    }

}