# idea-collapse-methods-only

一个面向 IntelliJ IDEA 的本地 Java 代码折叠插件，主要解决“折叠方法时不想把方法内部的 `if`、`for` 等代码块一起折叠”的问题。

当前版本：**1.0.4**  
适用 IDE：**IntelliJ IDEA 2026.1 及以上**（`since-build=261`）  
依赖模块：Java 插件（`com.intellij.modules.java`）

## 功能

### 1. 折叠方法及指定区域

通过插件自己的动作折叠 Java 文件中的代码，**不读取也不改变** IDEA Code Folding 里的“默认折叠”设置。

使用入口：

- 菜单：`Code → Folding → Collapse Methods Only`
- 全局搜索：`Ctrl + Shift + A`，搜索 `Collapse Methods Only`
- 快捷键：插件不绑定默认快捷键，可在 `Settings → Keymap` 中自行绑定，例如 `Ctrl + Shift + -`

动作支持按插件设置折叠以下类别：

- 方法体（含构造方法）
- 文档注释（Javadoc）
- 其他注释（连续的 `//` 注释块、`/* ... */` 块注释）
- Import 语句
- 文件头（整个 `.java` 文件最顶部、`package` / `import` / 类声明之前的版权或文件说明注释块）

行为说明：

- 只处理当前 Java 文件，其它类型文件不执行。
- 默认只勾选“方法体”和“文档注释”，其它类别可在插件设置中开启。
- 勾选“折叠方法体”时，动作会折叠方法体，并展开方法内部的所有子折叠，避免方法展开后内部的 `if`、`for` 等仍保持折叠。
- 取消“折叠方法体”时，动作不处理方法体和方法内部。
- 只折叠不位于其它方法体内部的方法；方法内部局部类、匿名类里的方法不会单独被折叠。
- 动作只负责折叠，不会展开已经折叠的方法；查看方法内容时使用 IDEA 自带展开操作即可。
- 插件设置与 IDEA 的 `Settings → Editor → General → Code Folding → 默认折叠` 完全独立：IDEA 的设置只控制打开文件时的默认折叠状态，插件的设置只控制本插件动作。

### 2. 展开方法体时同步展开相关折叠

在编辑器中点击方法左侧的展开箭头，或用键盘展开方法体时，插件会自动展开该方法声明区域的折叠，包括：

- 方法的 Javadoc 文档注释
- 方法上的注解
- 参数注解、签名处的其它折叠

注意事项：

- 只处理**展开方向**；折叠方法体时不会同步折叠文档注释和注解。
- 只展开方法声明区域，不改变方法体内部子折叠的状态。
- 该行为由插件设置控制，默认开启。
- 该行为只在方法体折叠区域被展开时触发，不影响打开文件时的默认折叠。

## 安装

本插件为本地插件，未发布到 JetBrains Marketplace。

1. 打开 `Settings → Plugins`
2. 点击插件页右上角的齿轮图标 → `Install Plugin from Disk...`
3. 选择发布包：
   - `dist/collapse-methods-only-1.0.4.zip`（推荐）
   - 或备用单 jar：`dist/collapse-methods-only-1.0.4.jar`
4. 重启 IDEA
5. 在 `Settings → Plugins → 已安装` 中确认插件已启用

## 使用

### 绑定快捷键

1. 打开 `Settings → Keymap`
2. 搜索 `Collapse Methods Only`
3. 右键动作 → `Add Keyboard Shortcut`
4. 按需要设置快捷键，例如 `Ctrl + Shift + -`
5. 如果提示与原生的 `Collapse All` 冲突，按提示移除原绑定或替换即可

### 折叠测试

在 Java 文件中按下已绑定的快捷键后：

- 多行方法折叠成 `{...}` 形式
- 方法内部代码块、注释保持展开；展开方法后不会出现内部仍是 `{...}` 的情况
- 根据插件设置，文档注释、Import、文件头等也会一起折叠

### 展开方法及其文档

点击方法左侧的展开箭头，方法体和该方法声明区域的 Javadoc、注解等会一起展开；该行为可在插件设置中关闭。

## 插件设置

设置位置：`Settings → Tools → Collapse Methods Only`

| 设置项 | 默认值 | 说明 |
|---|---|---|
| 折叠方法体 | 勾选 | 折叠方法、构造方法的方法体 |
| 折叠文档注释（Javadoc） | 勾选 | 折叠 `/** ... */` 文档注释 |
| 折叠其他注释（块注释、单行注释） | 未勾选 | 折叠普通块注释和连续单行注释组 |
| 折叠 Import 语句 | 未勾选 | 折叠多条 Import 语句区域 |
| 折叠文件头 | 未勾选 | 折叠文件顶部、package/import/类声明之前的文件头注释块 |
| 展开方法体时同步展开文档注释、注解等 | 勾选 | 展开方法体时同步展开该方法声明区域的折叠 |

以上设置只影响本插件的行为，不影响 IDEA 自身的默认折叠设置。

## 行为说明与限制

- 目前只支持 Java 文件。
- “文档注释”指 Javadoc（`/** ... */`）；普通块注释（`/* ... */`）和连续单行注释（`//`）属于“其他注释”。
- “文件头”只指整个 `.java` 文件最顶部、`package` / `import` / 类声明之前的前导注释块，不指类或方法内部的普通注释。文件头通常需要跨多行，IDEA 才会生成对应的折叠区域。
- 单行方法的特殊折叠（One-line methods）未单独适配，通常本身不需要折叠。
- 同步展开只处理方法声明区域，不改变方法内部的子折叠。
- 插件设置通过 IDEA 的 `PropertiesComponent` 保存，点击设置页的“应用”后立即生效；设置页的“应用”按钮不会关闭设置窗口，这是 IDEA 的正常行为。
- 如果遇到默认勾选的设置无法取消保存的问题，请确认使用的是 **1.0.4 或以上版本**。

## 构建

构建脚本使用 IntelliJ IDEA 自带的 JBR 25 进行编译（`javac --release 21`），不需要 Gradle 或 Maven。

前置条件：

- 已安装 IntelliJ IDEA 2026.1.4（或兼容版本）
- 机器上可使用 PowerShell

在项目根目录执行：

```powershell
.\build.ps1
```

如果 IDEA 安装目录不是默认的 `D:\install\IntelliJ IDEA 2026.1.4`，可通过参数指定：

```powershell
.\build.ps1 -IdeaHome "C:\Program Files\JetBrains\IntelliJ IDEA 2026.1.4"
```

构建输出：

- `dist/collapse-methods-only-1.0.4.jar`：插件本体 jar
- `dist/collapse-methods-only-1.0.4.zip`：可直接通过 `Install Plugin from Disk` 安装的插件包
- `build/`：编译中间产物，已在 `.gitignore` 中忽略，可随时重新生成
- `dist/`：最终打包产物，保留在仓库中用于分发

打包说明：`tools/PackagePlugin.java` 会生成符合 IDEA 2026.1 要求的插件 zip，其中内部插件 jar 使用 **Store（不压缩）** 方式存放，外层目录结构为 `collapse-methods-only/lib/...`。

## 项目结构

```text
idea-collapse-methods-only/
├── src/
│   └── main/
│       ├── java/com/local/idea/collapse/
│       │   ├── CollapseMethodsOnlyAction.java   # 折叠动作
│       │   ├── JavaFoldTargets.java             # 折叠目标区域识别
│       │   ├── CollapseSettings.java            # 插件设置读写
│       │   ├── CollapseSettingsConfigurable.java# 设置页面
│       │   └── MethodExpandListener.java        # 展开方法体时的同步展开监听
│       └── resources/META-INF/
│           └── plugin.xml                       # 插件描述与扩展注册
├── tools/
│   └── PackagePlugin.java                       # 插件 zip 打包工具
├── build.ps1                                    # 构建脚本
├── dist/                                        # 打包产物（需要提交）
├── build/                                       # 编译中间产物（已忽略）
├── .gitignore
└── README.md
```

## 常见问题

**Q：为什么按了快捷键还是把方法内部的 `if` 折叠了？**

插件的折叠动作会展开方法内部子折叠；如果内部 `if` 仍然折叠，请确认使用的是最新版本，并检查 IDEA 是否在动作之后又重新折叠了该区域。也可以把具体现象反馈出来。

**Q：插件设置和 IDEA 的代码折叠设置是什么关系？**

两者独立。IDEA 的 `Code Folding → 默认折叠` 只负责打开文件时的默认状态；本插件的动作只按 `Settings → Tools → Collapse Methods Only` 中的选项执行。

**Q：为什么注释没有折叠？**

先确认插件设置里对应的选项已勾选。文档注释需要在“折叠文档注释（Javadoc）”中开启，普通块注释和连续单行注释需要在“折叠其他注释”中开启；插件不会读取 IDEA 的默认折叠设置。

**Q：点击展开箭头后，注解和 Javadoc 没有一起展开？**

确认 `Settings → Tools → Collapse Methods Only` 中的“展开方法体时同步展开文档注释、注解等”已勾选，并且展开的是方法体折叠区域；该同步行为只在展开方向触发。
