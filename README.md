# Android ElasticLayout

## 核心特性：弹性与跟随

ElasticLayout 是一个横向空间分配组件，将子 View 划分为两种角色：

| 角色 | 标记方式 | 行为 |
|---|---|---|
| **弹性区域** | `app:layout_elastic="true"` 或第一个子 View | 承载主要内容，空间不足时被压缩 |
| **跟随区域** | `app:layout_follower="true"` 或第二个子 View | 始终保持完整宽度，不被压缩 |

**空间关系**：

- 跟随区域**紧随**弹性区域之后排列，不强制贴右。
- 弹性内容较短时，两者紧邻靠左；弹性内容变长时，弹性区域被压缩，跟随区域仍紧邻其后、完整可见。
- 跟随区域隐藏时，弹性区域占据全部可用宽度。

```
空间充足时：
┌────────────────────────────────────────────┐
│  弹性内容（自然宽度）          [跟随]       │
└────────────────────────────────────────────┘

空间不足时：
┌──────────────────────────────┐
│  弹性内容被压缩...        [跟随]           │
└──────────────────────────────┘
```

典型场景：列表项中标题 + 标签——标题无论长短，标签始终紧跟在标题后面且完整显示，不会被挤出屏幕。

![screenshot1](./screenshot1.jpg)

## 特性

- 弹性区域与跟随区域的智能宽度分配
- 跟随区域紧随弹性区域排列，不强制贴右
- 基于可用空间自动计算宽度
- 支持 XML 属性（`layout_elastic`、`layout_follower`）指定子 View 角色
- 兜底策略：未标记时按索引分配（首个子 View = 弹性，第二个 = 跟随）
- 正确处理子 View 可见性变化
- 支持 RTL 布局
- 最低 SDK 21（Android 5.0）

## 项目结构

```
Android-ElasticLayout/
├── ElasticLayout/          # 库模块
│   └── src/main/
│       ├── java/.../elastic/ElasticLayout.kt   # 核心实现
│       └── res/values/attrs.xml                # 自定义属性
└── app/                    # 示例应用模块
    └── src/main/
        ├── java/.../elastic/example/MainActivity.kt
        └── res/layout/activity_main.xml
```

## 构建命令

```bash
# 构建整个项目
./gradlew build

# 仅构建库模块
./gradlew :ElasticLayout:build

# 安装示例应用到设备/模拟器
./gradlew :app:installDebug

# 运行测试
./gradlew test
./gradlew connectedAndroidTest
```

## 使用方式

### 添加依赖

```kotlin
dependencies {
    implementation("io.github.xesam:android-elastic:0.0.2")
}
```

### 基础用法

默认按索引分配角色：第一个子 View 为弹性区域，第二个为跟随区域。

```xml
<io.github.xesam.android.elastic.ElasticLayout
    android:layout_width="match_parent"
    android:layout_height="wrap_content">

    <TextView
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:ellipsize="end"
        android:maxLines="1"
        android:text="这段文本在空间不足时会被压缩" />

    <TextView
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="[标签]" />
</io.github.xesam.android.elastic.ElasticLayout>
```

### 使用 XML 属性

通过 `app:layout_elastic` / `app:layout_follower` 显式标记角色，不依赖子 View 顺序。

```xml
<io.github.xesam.android.elastic.ElasticLayout
    android:layout_width="match_parent"
    android:layout_height="wrap_content">

    <TextView
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        app:layout_elastic="true"
        android:text="弹性内容" />

    <TextView
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        app:layout_follower="true"
        android:text="跟随内容" />
</io.github.xesam.android.elastic.ElasticLayout>
```

## 工作原理

1. **第一轮测量**：测量所有子 View 获取自然宽度。
2. **空间计算**：根据父容器的 MeasureSpec 确定可用宽度。
3. **宽度分配**：
   - 跟随区域隐藏 → 弹性区域使用全部可用宽度。
   - 空间充足 → 两者均以自然宽度显示，跟随区域紧邻弹性区域之后。
   - 空间不足 → 跟随区域保持完整宽度，弹性区域获得剩余空间并被压缩。
4. **第二轮测量**：以精确宽度重新测量弹性子 View，使其自行处理省略/裁剪。

## 环境要求

- Android SDK 21+（Android 5.0 Lollipop）
- Kotlin 1.8+
- AndroidX Core KTX

## 发布信息

- Group: `io.github.xesam`
- Artifact: `android-elastic`
- Version: `0.0.2`

## 许可证

本项目按项目配置中指定的条款授权。
