package com.local.idea.collapse;

import com.intellij.openapi.editor.Document;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.editor.FoldRegion;
import com.intellij.openapi.editor.FoldingModel;
import com.intellij.openapi.util.TextRange;
import com.intellij.psi.PsiCodeBlock;
import com.intellij.psi.PsiComment;
import com.intellij.psi.javadoc.PsiDocComment;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiImportList;
import com.intellij.psi.PsiImportStatementBase;
import com.intellij.psi.PsiJavaFile;
import com.intellij.psi.PsiMethod;
import com.intellij.psi.PsiPackageStatement;
import com.intellij.psi.PsiWhiteSpace;
import com.intellij.psi.util.PsiTreeUtil;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

final class JavaFoldTargets {

    private JavaFoldTargets() {
    }

    static FoldSelection collect(PsiJavaFile javaFile, Editor editor,
                                 boolean foldMethods,
                                 boolean foldDocComments,
                                 boolean foldOtherComments,
                                 boolean foldImports,
                                 boolean foldFileHeader) {
        Set<TextRange> methodBodyRanges = foldMethods
                ? collectTopLevelMethodBodyRanges(javaFile)
                : new LinkedHashSet<>();

        Set<TextRange> importRanges = foldImports
                ? collectImportRanges(javaFile)
                : new LinkedHashSet<>();

        Set<TextRange> fileHeaderRanges = foldFileHeader
                ? collectFileHeaderRanges(javaFile)
                : new LinkedHashSet<>();

        List<CommentInfo> comments = new ArrayList<>();
        if (foldDocComments || foldOtherComments) {
            for (PsiComment comment : PsiTreeUtil.findChildrenOfType(javaFile, PsiComment.class)) {
                comments.add(new CommentInfo(comment.getTextRange(), comment instanceof PsiDocComment));
            }
            comments.sort(Comparator.comparingInt(comment -> comment.range.getStartOffset()));
        }

        Document document = editor.getDocument();
        FoldingModel foldingModel = editor.getFoldingModel();
        List<FoldRegion> collapseRegions = new ArrayList<>();
        for (FoldRegion region : foldingModel.getAllFoldRegions()) {
            if (!region.isValid()) {
                continue;
            }
            TextRange range = region.getTextRange();
            if (foldMethods && isStrictlyInside(range, methodBodyRanges)) {
                continue;
            }

            boolean shouldCollapse = (foldMethods && methodBodyRanges.contains(range))
                    || (foldImports && importRanges.contains(range))
                    || (foldFileHeader && fileHeaderRanges.contains(range))
                    || (foldDocComments && isCommentFoldRange(range, comments, document, true))
                    || (foldOtherComments && isCommentFoldRange(range, comments, document, false));
            if (shouldCollapse) {
                collapseRegions.add(region);
            }
        }
        return new FoldSelection(methodBodyRanges, collapseRegions);
    }

    static boolean isStrictlyInside(TextRange range, Set<TextRange> containerRanges) {
        for (TextRange container : containerRanges) {
            if (range.equals(container)) {
                continue;
            }
            if (range.getStartOffset() >= container.getStartOffset()
                    && range.getEndOffset() <= container.getEndOffset()) {
                return true;
            }
        }
        return false;
    }

    private static Set<TextRange> collectTopLevelMethodBodyRanges(PsiJavaFile javaFile) {
        Set<TextRange> ranges = new LinkedHashSet<>();
        for (PsiMethod method : PsiTreeUtil.findChildrenOfType(javaFile, PsiMethod.class)) {
            PsiCodeBlock body = method.getBody();
            if (body == null || isNestedInAnotherMethod(method)) {
                continue;
            }
            ranges.add(body.getTextRange());
        }
        return ranges;
    }

    private static boolean isNestedInAnotherMethod(PsiMethod method) {
        for (PsiElement parent = method.getParent(); parent != null; parent = parent.getParent()) {
            if (parent instanceof PsiMethod) {
                return true;
            }
        }
        return false;
    }

    private static Set<TextRange> collectImportRanges(PsiJavaFile javaFile) {
        Set<TextRange> ranges = new LinkedHashSet<>();
        PsiImportList importList = javaFile.getImportList();
        if (importList == null) {
            return ranges;
        }
        PsiImportStatementBase[] imports = importList.getAllImportStatements();
        if (imports.length <= 1) {
            return ranges;
        }
        PsiElement firstChild = imports[0].getFirstChild();
        if (firstChild == null) {
            return ranges;
        }
        int start = firstChild.getTextRange().getEndOffset() + 1;
        int end = imports[imports.length - 1].getTextRange().getEndOffset();
        if (start < end) {
            ranges.add(new TextRange(start, end));
        }
        return ranges;
    }

    private static Set<TextRange> collectFileHeaderRanges(PsiJavaFile javaFile) {
        Set<TextRange> ranges = new LinkedHashSet<>();
        PsiElement first = javaFile.getFirstChild();
        if (first instanceof PsiWhiteSpace) {
            first = first.getNextSibling();
        }
        PsiElement element = first;
        while (element instanceof PsiComment) {
            if (element instanceof PsiDocComment
                    && PsiTreeUtil.skipWhitespacesForward(element) instanceof PsiPackageStatement
                    && "package-info.java".equals(javaFile.getName())) {
                break;
            }
            element = element.getNextSibling();
            if (element instanceof PsiWhiteSpace) {
                element = element.getNextSibling();
            }
        }
        if (element == null) {
            return ranges;
        }
        PsiElement prevSibling = element.getPrevSibling();
        if (prevSibling instanceof PsiWhiteSpace) {
            element = prevSibling;
        }
        if (element.equals(first)) {
            return ranges;
        }
        int start = first.getTextOffset();
        int end = element.getTextOffset();
        if (start < end) {
            ranges.add(new TextRange(start, end));
        }
        return ranges;
    }

    private static boolean isCommentFoldRange(TextRange range, List<CommentInfo> comments,
                                              Document document, boolean docComment) {
        int previousEnd = -1;
        boolean matchedAny = false;
        for (CommentInfo comment : comments) {
            if (comment.range.getStartOffset() < range.getStartOffset()
                    || comment.range.getEndOffset() > range.getEndOffset()) {
                continue;
            }
            if (comment.docComment != docComment) {
                return false;
            }
            if (!matchedAny) {
                if (comment.range.getStartOffset() != range.getStartOffset()) {
                    return false;
                }
                matchedAny = true;
            } else if (!isWhitespaceOnly(document.getCharsSequence(), previousEnd, comment.range.getStartOffset())) {
                return false;
            }
            previousEnd = comment.range.getEndOffset();
        }
        return matchedAny && previousEnd == range.getEndOffset();
    }

    private static boolean isWhitespaceOnly(CharSequence text, int start, int end) {
        for (int i = start; i < end; i++) {
            if (!Character.isWhitespace(text.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    static final class FoldSelection {
        final Set<TextRange> methodBodyRanges;
        final List<FoldRegion> collapseRegions;

        FoldSelection(Set<TextRange> methodBodyRanges, List<FoldRegion> collapseRegions) {
            this.methodBodyRanges = methodBodyRanges;
            this.collapseRegions = collapseRegions;
        }
    }

    private static final class CommentInfo {
        final TextRange range;
        final boolean docComment;

        CommentInfo(TextRange range, boolean docComment) {
            this.range = range;
            this.docComment = docComment;
        }
    }
}