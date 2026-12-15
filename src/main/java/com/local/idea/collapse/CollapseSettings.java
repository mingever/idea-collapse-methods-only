package com.local.idea.collapse;

import com.intellij.ide.util.PropertiesComponent;

public final class CollapseSettings {

    private static final String PREFIX = "com.local.idea.collapse.";
    private static final String METHOD_BODIES_KEY = PREFIX + "methodBodies";
    private static final String DOC_COMMENTS_KEY = PREFIX + "docComments";
    private static final String OTHER_COMMENTS_KEY = PREFIX + "otherComments";
    private static final String IMPORTS_KEY = PREFIX + "imports";
    private static final String FILE_HEADER_KEY = PREFIX + "fileHeader";
    private static final String SYNC_EXPAND_DECLARATION_KEY = PREFIX + "syncExpandMethodDeclaration";

    private CollapseSettings() {
    }

    public static boolean isFoldMethodBodies() {
        return PropertiesComponent.getInstance().getBoolean(METHOD_BODIES_KEY, true);
    }

    public static boolean isFoldDocComments() {
        return PropertiesComponent.getInstance().getBoolean(DOC_COMMENTS_KEY, true);
    }

    public static boolean isFoldOtherComments() {
        return PropertiesComponent.getInstance().getBoolean(OTHER_COMMENTS_KEY, false);
    }

    public static boolean isFoldImports() {
        return PropertiesComponent.getInstance().getBoolean(IMPORTS_KEY, false);
    }

    public static boolean isFoldFileHeader() {
        return PropertiesComponent.getInstance().getBoolean(FILE_HEADER_KEY, false);
    }
    public static boolean isSyncExpandMethodDeclaration() {
        return PropertiesComponent.getInstance().getBoolean(SYNC_EXPAND_DECLARATION_KEY, true);
    }

    public static void setFoldMethodBodies(boolean value) {
        PropertiesComponent.getInstance().setValue(METHOD_BODIES_KEY, value, true);
    }

    public static void setFoldDocComments(boolean value) {
        PropertiesComponent.getInstance().setValue(DOC_COMMENTS_KEY, value, true);
    }

    public static void setFoldOtherComments(boolean value) {
        PropertiesComponent.getInstance().setValue(OTHER_COMMENTS_KEY, value, false);
    }

    public static void setFoldImports(boolean value) {
        PropertiesComponent.getInstance().setValue(IMPORTS_KEY, value, false);
    }

    public static void setFoldFileHeader(boolean value) {
        PropertiesComponent.getInstance().setValue(FILE_HEADER_KEY, value, false);
    }
    public static void setSyncExpandMethodDeclaration(boolean value) {
        PropertiesComponent.getInstance().setValue(SYNC_EXPAND_DECLARATION_KEY, value, true);
    }
}