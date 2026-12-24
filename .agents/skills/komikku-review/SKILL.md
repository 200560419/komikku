---
name: komikku-review
description: 针对 Komikku 魔改分支 feat/zaimanhua-shelf 的云端静态代码审查与上游同步冲突评审规范。聚焦 5 个魔改隔离文件及其直接调用点，按固定验收红线输出三级结论，禁止在云端执行全量 Gradle 构建。
---

# Komikku 魔改分支云端审查规范 (`feat/zaimanhua-shelf`)

本规范用于评审上游 `komikku-app/komikku` 同步 PR（`sync/v*` → `feat/zaimanhua-shelf`）及针对再漫画书架/精简阅读栏的增量改动。

## 1. 聚焦范围（白名单优先）

仅重点审查以下 5 个魔改隔离文件及其直接调用/关联文件；上游 `komikku-app/komikku` 其余无关大面积改动**直接跳过**，不做逐行审查。

### 核心魔改隔离文件（必审）
1. `domain/src/main/java/tachiyomi/domain/library/service/LibraryPreferences.kt`
2. `app/src/main/java/eu/kanade/presentation/library/components/LibraryFolderGrid.kt`
3. `app/src/main/java/eu/kanade/presentation/library/components/ZaimanhuaShelfComponents.kt`
4. `app/src/main/java/eu/kanade/tachiyomi/ui/library/TitleInitialHelper.kt`
5. `app/src/main/java/eu/kanade/presentation/reader/appbars/ZaimanhuaReaderBars.kt`

### 直接调用 / 关联入口（仅当 diff 触及时审查）
- `app/src/main/java/eu/kanade/presentation/library/components/LibraryContent.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/library/LibraryScreenModel.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/library/ZaimanhuaShelfModels.kt`
- `app/src/main/java/eu/kanade/presentation/reader/appbars/ReaderAppBars.kt`
- `app/src/main/java/eu/kanade/presentation/reader/settings/GeneralSettingsPage.kt`
- `app/src/main/java/eu/kanade/presentation/more/settings/screen/SettingsReaderScreen.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/reader/ReaderActivity.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/reader/setting/ReaderPreferences.kt`
- `app/src/test/java/eu/kanade/tachiyomi/ui/library/TitleInitialHelperTest.kt`
- `data/src/main/java/tachiyomi/data/release/ReleaseServiceImpl.kt`

## 2. 固定验收红线

逐项核对以下 5 条红线，任何破坏均属于 `[阻断合并]`：

1. **Compose 状态与性能**：检查 `remember` / `derivedStateOf` / `LaunchedEffect` / `DisposableEffect` 键与生命周期，防止不必要的大范围重组、未取消协程或引用 `Context`/`Activity` 导致的内存泄漏。
2. **再漫画风格书架与字母分组**：
   - 确认 4 标签（默认 / 更新 / 分类 / 书名）切换、过滤与内存 A–Z / `#` 分组行为完整；
   - 确认 `TitleInitialHelper` 中 API 29+ `android.icu.text.Transliterator` 路径与低版本 GB2312 码表回退逻辑未被上游改动破坏，且无低版本 `NoClassDefFoundError` 风险。
3. **精简阅读栏与阅读模式回退**：
   - 确认 `zaimanhuaCompactReaderBar` 偏好项默认值保持为 `true`；
   - 确认 44dp 单行顶栏、3.5dp 进度滑块轨道及 38dp 触控热区参数未被覆盖或回归；
   - 确认非 HTTP / 本地源（LocalSource 等）下阅读模式切换与降级回退逻辑完好。
4. **R8 混淆兼容性**：检查魔改组件、数据模型、枚举、序列化或反射调用（含 `Transliterator` 等平台 API）在 R8 全量优化下是否可能被误删或裁剪，必要时要求补 ProGuard/R8 keep 规则。
5. **CI 与密钥安全**：
   - 确认 `.github/workflows/` 未被上游提交覆盖或篡改；
   - 严禁仓库或 PR 中出现任何签名密钥、证书、keystore（`*.jks`、`*.keystore`、`*.p12`、`*.pem`、`*.key`）或明文口令。

## 3. 执行与输出约束

- **禁止全量打包**：云端审查只做静态代码审查、冲突分析与最小补丁建议，**严禁**在云端沙箱执行 `./gradlew assemble*` 等全量 APK 编译打包任务（构建与签名统一由 GitHub Actions 负责）。
- **固定三级结论**：只按以下三级分类输出，禁止寒暄、背景复述或冗长客套话：
  - `[阻断合并]`：触发红线、存在冲突未解、编译/运行时崩溃或安全隐患；必须附精确 `文件路径:行号` 与最小修改补丁。
  - `[建议优化]`：不阻断合并，但存在重组开销、边界条件或可维护性问题；附 `文件路径:行号` 与最小修改补丁。
  - `[可直接放行]`：白名单范围内无问题时仅输出此结论与核对清单摘要。
