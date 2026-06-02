# English Dict (ECDICT Android)

一个基于 [ECDICT](https://github.com/skywind3000/ECDICT) 词典数据库的 Android 英语词典应用。

## 功能特点

- 📚 包含 76万+ 词条的英汉词典
- 🔍 支持模糊搜索和词干查询
- ⭐ 柯林斯星级标注
- 📊 BNC/当代语料库词频显示
- 🎯 各类考试大纲词汇标注（中考/高考/四六级/雅思/托福/GRE）
- 📖 单词收藏和历史记录
- 🔊 TTS 语音发音
- 🌙 深色模式支持
- 📱 Material Design 3 界面

## 截图

（待添加应用截图）

## 技术栈

- **语言**: Kotlin
- **UI**: Jetpack Compose + Material 3
- **架构**: MVVM + Repository
- **数据库**: Room
- **最低版本**: Android 7.0 (API 24)
- **目标版本**: Android 14 (API 34)

## 构建与运行

### 1. 克隆项目

```bash
git clone https://github.com/YOUR_USERNAME/English-dict.git
cd English-dict
```

### 2. 解压词典数据

词典数据已压缩打包，需要先解压：

```bash
# 解压词典数据到 ECDICT-master 目录
tar -xzf ecdict-data.tar.gz -C ECDICT-master/
```

### 3. 构建应用

使用 Android Studio 打开项目：

1. 启动 Android Studio
2. 选择 `File -> Open`，选择项目根目录
3. 等待 Gradle 同步完成
4. 点击 `Run` 按钮或使用快捷键 `Shift + F10`

或者使用命令行：

```bash
./gradlew assembleDebug
```

生成的 APK 位于 `app/build/outputs/apk/debug/app-debug.apk`

## 词典数据

本项目使用 [ECDICT](https://github.com/skywind3000/ECDICT) 作为词典数据源。

### 词典文件说明

- `ecdict-data.tar.gz` - 压缩的词典数据包（约93MB）
- `ECDICT-master/` - 解压后的词典目录
  - `ecdict.csv` - 完整词典（CSV格式，76万词条）
  - `ecdict.mini.csv` - 精简词典
  - `stardict/` - SQLite 格式词典
  - `lemma.en.txt` - 词干数据库
  - `stardict.py` - Python 工具库

### 词典字段说明

| 字段 | 说明 |
|------|------|
| word | 单词 |
| phonetic | 音标 |
| definition | 英文释义 |
| translation | 中文释义 |
| pos | 词性 |
| collins | 柯林斯星级 |
| oxford | 牛津核心词汇 |
| tag | 考试标签 |
| bnc | BNC词频 |
| frq | 当代语库词频 |
| exchange | 词形变化 |

## 项目结构

```
English-dict/
├── app/                          # Android 应用模块
│   ├── src/main/
│   │   ├── java/com/ecdict/app/
│   │   │   ├── data/            # 数据层
│   │   │   │   ├── audio/       # TTS 语音
│   │   │   │   ├── db/          # 数据库
│   │   │   │   ├── model/       # 数据模型
│   │   │   │   └── repository/  # 仓库层
│   │   │   ├── ui/              # UI 层
│   │   │   │   ├── component/   # Compose 组件
│   │   │   │   └── screen/      # 页面
│   │   │   └── MainActivity.kt
│   │   └── assets/              # 应用资源
│   └── build.gradle.kts
├── ECDICT-master/               # 词典数据（需解压）
├── ecdict-data.tar.gz           # 压缩的词典数据
├── gradle/
├── build.gradle.kts
├── settings.gradle.kts
└── README.md
```

## 开发指南

### 添加新功能

1. 创建功能分支：`git checkout -b feature/your-feature`
2. 提交更改：`git commit -m "Add your feature"`
3. 推送分支：`git push origin feature/your-feature`
4. 创建 Pull Request

### 代码规范

- 遵循 Kotlin 编码规范
- 使用 Jetpack Compose 构建 UI
- 遵循 MVVM 架构模式
- 添加适当的注释和文档

## 许可证

- **应用代码**: [MIT License](LICENSE)
- **词典数据**: [ECDICT](https://github.com/skywind3000/ECDICT) (MIT License)

## 致谢

- [ECDICT](https://github.com/skywind3000/ECDICT) - 提供词典数据库
- [skywind3000](https://github.com/skywind3000) - ECDICT 作者
- [Jetpack Compose](https://developer.android.com/jetpack/compose) - Android UI 工具包
- [Material Design 3](https://m3.material.io/) - 设计系统

## 相关项目

- [ECDICT](https://github.com/skywind3000/ECDICT) - 英汉词典数据库
- [T.vim](https://github.com/sicong-li/T.vim) - Vim 翻译插件
- [Trans.nvim](https://github.com/JuanZoran/Trans.nvim) - Neovim 翻译插件

## 联系方式

- 作者: [Your Name]
- 邮箱: [your.email@example.com]
- GitHub: [@YOUR_USERNAME]

## Star History

如果这个项目对你有帮助，请给它一个 ⭐️！
