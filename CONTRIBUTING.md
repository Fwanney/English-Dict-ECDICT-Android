# 贡献指南

感谢您对 English Dict 项目的关注！我们欢迎任何形式的贡献。

## 如何贡献

### 报告 Bug

1. 在 [Issues](https://github.com/YOUR_USERNAME/English-dict/issues) 页面搜索是否已有相关问题
2. 如果没有，创建一个新的 Issue，请包含：
   - 清晰的问题描述
   - 复现步骤
   - 预期行为 vs 实际行为
   - 设备信息和 Android 版本
   - 截图或录屏（如适用）

### 提交功能建议

1. 在 [Issues](https://github.com/YOUR_USERNAME/English-dict/issues) 页面创建新的 Issue
2. 使用 "Feature Request" 标签
3. 详细描述您希望添加的功能和使用场景

### 提交代码

1. **Fork 项目**
   - 点击项目右上角的 "Fork" 按钮

2. **克隆您的 Fork**
   ```bash
   git clone https://github.com/YOUR_USERNAME/English-dict.git
   cd English-dict
   ```

3. **创建功能分支**
   ```bash
   git checkout -b feature/your-feature-name
   ```

4. **进行修改**
   - 遵循项目的代码规范
   - 添加必要的注释
   - 确保代码能够编译通过

5. **测试您的更改**
   ```bash
   ./gradlew test
   ./gradlew connectedAndroidTest
   ```

6. **提交更改**
   ```bash
   git add .
   git commit -m "feat: Add your feature description"
   ```

7. **推送到您的 Fork**
   ```bash
   git push origin feature/your-feature-name
   ```

8. **创建 Pull Request**
   - 访问原项目页面
   - 点击 "New Pull Request"
   - 选择您的分支
   - 填写 PR 描述

## 代码规范

### Kotlin 代码风格

- 遵循 [Kotlin 编码规范](https://kotlinlang.org/docs/coding-conventions.html)
- 使用 4 个空格缩进
- 类名使用 PascalCase
- 函数和变量使用 camelCase
- 常量使用 UPPER_SNAKE_CASE

### Jetpack Compose 规范

- Composable 函数使用 PascalCase
- 使用 `Modifier` 参数时，将其作为第一个可选参数
- 使用 `remember` 和 `mutableStateOf` 管理状态
- 遵循 Material Design 3 指南

### 提交信息规范

使用 [Conventional Commits](https://www.conventionalcommits.org/) 格式：

```
<type>(<scope>): <subject>

<body>

<footer>
```

类型包括：
- `feat`: 新功能
- `fix`: Bug 修复
- `docs`: 文档更新
- `style`: 代码格式调整（不影响功能）
- `refactor`: 代码重构
- `perf`: 性能优化
- `test`: 测试相关
- `chore`: 构建/工具链更新

示例：
```
feat(search): Add fuzzy search functionality

- Implement fuzzy matching algorithm
- Add search history
- Update UI for search results

Closes #123
```

## 开发环境

### 必需工具

- Android Studio Hedgehog (2023.1.1) 或更高版本
- JDK 17
- Android SDK 34
- Kotlin 1.9.0

### 可选工具

- Git
- Gradle 8.0+
- ADB (Android Debug Bridge)

### 环境配置

1. 安装 Android Studio
2. 配置 Android SDK
3. 克隆项目并导入
4. 等待 Gradle 同步完成

## 项目架构

```
app/
├── data/                    # 数据层
│   ├── audio/              # TTS 语音
│   ├── db/                 # Room 数据库
│   ├── model/              # 数据模型
│   └── repository/         # 仓库层
├── ui/                     # UI 层
│   ├── component/          # Compose 组件
│   └── screen/             # 页面
└── MainActivity.kt         # 主入口
```

## 测试

### 单元测试

```bash
./gradlew test
```

### 集成测试

```bash
./gradlew connectedAndroidTest
```

### 测试覆盖率

```bash
./gradlew jacocoTestReport
```

## 文档

- 代码注释使用 KDoc 格式
- 复杂算法需要添加说明
- 公共 API 必须有文档

## 行为准则

- 尊重所有参与者
- 接受建设性批评
- 专注于对社区最有利的事情
- 对他人表示同理心

## 问题？

如有任何问题，请在 [Issues](https://github.com/YOUR_USERNAME/English-dict/issues) 页面提问。

感谢您的贡献！🎉
