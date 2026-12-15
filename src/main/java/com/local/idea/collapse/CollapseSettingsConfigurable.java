package com.local.idea.collapse;

import com.intellij.openapi.options.SearchableConfigurable;
import org.jetbrains.annotations.NotNull;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.Component;

public class CollapseSettingsConfigurable implements SearchableConfigurable {

    private JPanel panel;
    private JCheckBox foldMethodBodies;
    private JCheckBox foldDocComments;
    private JCheckBox foldOtherComments;
    private JCheckBox foldImports;
    private JCheckBox foldFileHeader;
    private JCheckBox syncExpandMethodDeclaration;

    @Override
    public @NotNull String getId() {
        return "com.local.idea.collapse.settings";
    }

    @Override
    public String getDisplayName() {
        return "Collapse Methods Only";
    }

    @Override
    public JComponent createComponent() {
        if (panel == null) {
            panel = new JPanel();
            panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
            panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

            foldMethodBodies = addCheckBox("折叠方法体");
            foldDocComments = addCheckBox("折叠文档注释（Javadoc）");
            foldOtherComments = addCheckBox("折叠其他注释（块注释、单行注释）");
            foldImports = addCheckBox("折叠 Import 语句");
            foldFileHeader = addCheckBox("折叠文件头");
            syncExpandMethodDeclaration = addCheckBox("展开方法体时同步展开文档注释、注解等");

            JLabel note = new JLabel("<html>前五项只影响 Collapse Methods Only 动作，<br>"
                    + "不影响 IDEA 打开文件时的“默认折叠”设置。<br>"
                    + "勾选“折叠方法体”时，方法内部的所有折叠会保持展开。<br>"
                    + "最后一项控制展开方法体时是否同步展开其文档注释、注解等。</html>");
            note.setAlignmentX(Component.LEFT_ALIGNMENT);
            note.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
            panel.add(note);
        }
        return panel;
    }

    private JCheckBox addCheckBox(String text) {
        JCheckBox checkBox = new JCheckBox(text);
        checkBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(checkBox);
        return checkBox;
    }

    @Override
    public boolean isModified() {
        if (panel == null) {
            return false;
        }
        return foldMethodBodies.isSelected() != CollapseSettings.isFoldMethodBodies()
                || foldDocComments.isSelected() != CollapseSettings.isFoldDocComments()
                || foldOtherComments.isSelected() != CollapseSettings.isFoldOtherComments()
                || foldImports.isSelected() != CollapseSettings.isFoldImports()
                || foldFileHeader.isSelected() != CollapseSettings.isFoldFileHeader()
                || syncExpandMethodDeclaration.isSelected() != CollapseSettings.isSyncExpandMethodDeclaration();
    }

    @Override
    public void apply() {
        CollapseSettings.setFoldMethodBodies(foldMethodBodies.isSelected());
        CollapseSettings.setFoldDocComments(foldDocComments.isSelected());
        CollapseSettings.setFoldOtherComments(foldOtherComments.isSelected());
        CollapseSettings.setFoldImports(foldImports.isSelected());
        CollapseSettings.setFoldFileHeader(foldFileHeader.isSelected());
        CollapseSettings.setSyncExpandMethodDeclaration(syncExpandMethodDeclaration.isSelected());
    }

    @Override
    public void reset() {
        if (panel == null) {
            return;
        }
        foldMethodBodies.setSelected(CollapseSettings.isFoldMethodBodies());
        foldDocComments.setSelected(CollapseSettings.isFoldDocComments());
        foldOtherComments.setSelected(CollapseSettings.isFoldOtherComments());
        foldImports.setSelected(CollapseSettings.isFoldImports());
        foldFileHeader.setSelected(CollapseSettings.isFoldFileHeader());
        syncExpandMethodDeclaration.setSelected(CollapseSettings.isSyncExpandMethodDeclaration());
    }

    @Override
    public void disposeUIResources() {
        panel = null;
        foldMethodBodies = null;
        foldDocComments = null;
        foldOtherComments = null;
        foldImports = null;
        foldFileHeader = null;
        syncExpandMethodDeclaration = null;
    }
}