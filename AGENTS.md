# AGENTS.md — curio-pixel-dungeon

本仓库是 **Shattered Pixel Dungeon v4.0.0** 的 fork，核心改动目标：新增「奇物（Curio）」系统。
上游为 GPLv3，代码基本与官方一致，改动以 `//curio mod：` 前缀注释标记。

## 设计文档（唯一事实来源）

- **`curio.md`**：奇物系统设计文档，人/agent 共同维护。协作约定（摘）：
  - 人类改文档 → agent 按文档实现代码；
  - agent 实现新需求后必须**把设计同步回 curio.md**；
  - 发现文档与代码冲突时，**先改文档再动手实现**；
  - 文档只写设计意图与代码锚点，不写实现细节。
- 改 curio 相关代码前**必须先读 curio.md 最新版**（可能有并发会话刚改过）。

## 构建与运行

- 环境：JDK 11+（推荐 21），Gradle wrapper 9.5.0（`./gradlew`，Windows 用 `gradlew.bat`）。
- **内置 Android SDK**：`asdk/` 为本仓库专用 SDK，**不入库**（已 gitignore）。`setup-android-sdk.bat` 按需下载命令行工具并安装 `platform-tools` / `build-tools;36.0.0` / `platforms;android-36`，同时写好 `local.properties`；`build.bat` 起手会先调它。组件版本以 `build.gradle` 的 `appAndroidCompileSDK` 为准，升级时两处同步改。
- **辅助脚本**（从 ringed 仓库移植）：
  - `setup-android-sdk.bat`：准备 `asdk/`（缺组件才下载）；
  - `run.bat`：停 Gradle daemon 后跑桌面调试；
  - `build.bat`：一键打包。留空密码 → `assembleDebug`；输入密码 → 用 `android/key/7z.exe` 解密 `key.zip` 得 `key.jks`（不存在则交互式创建并 AES256 加密保存），完整构建后自动删除明文 key。**`key.jks` 已 gitignore，切勿提交**；`key.zip`（密文）可提交。
- 本地调试：`./gradlew desktop:debug`（最快验证方式，改动 core 后用它跑）。
- 打包：`./gradlew desktop:release`（JAR → `desktop/build/libs`）、`./gradlew jpackageImage`（原生包）。
- Android 经 Android Studio 运行/打包；iOS 需 macOS + RoboVM（基本不在本项目触碰）。
- 平台构建细节见 `docs/getting-started-*.md`。

## 模块结构

```
settings.gradle 模块依赖：
SPD-classes  ←api libGDX 1.14.0        # 自研 noosa 引擎层（对 libGDX 的封装）
core         ←api :SPD-classes          # 全部游戏逻辑（本项目的所有改动都在这里）
services     （纯接口容器；4 个子实现模块：updates/news × debug/线上）
desktop/android/ios  ← :core            # 平台壳 + 对应 libGDX 后端
```

- 平台入口：`desktop/.../DesktopLauncher.java`（main）、`android/.../AndroidLauncher.java`（Activity）。
- 服务用 Service Locator 注入：平台启动时给 `Updates.service` / `News.service` 赋值。注意 `UpdateImpl`/`NewsImpl` 有 4 份同名类，按 buildType 互斥。
- 资源全在 `core/src/main/assets/`（精灵图、本地化 properties、音乐音效、字体）。

## 架构要点（core 包，根包 `com.shatteredpixel.shatteredpixeldungeon`）

- **引擎层（SPD-classes，com.watabou.noosa）**：`Game`（ApplicationListener，帧循环 render/step/update + switchScene）→ `Scene` → `Group`/`Gizmo`/`Visual`/`Image`/`MovieClip`；多 `Camera`；输入为「入队-帧末 Signal 分发」；`Bundle`/`Bundlable` 负责 JSON 存档序列化。渲染不走 libGDX Scene2D，自己调 GL。
- **游戏类**：`ShatteredPixelDungeon extends Game`。启动场景 `WelcomeScene` → `TitleScene` → `HeroSelectScene`/`StartScene` → `GameScene`。
- **全局状态 `Dungeon`**：静态字段 `hero/level/depth/branch/seed/gold/energy/generatedLevels/challenges` 等；`Dungeon.newLevel()` 按 depth/branch 实例化具体 `Level` 子类。
- **楼层切换/存档**：`scenes/InterlevelScene`（Mode: DESCEND/ASCEND/CONTINUE/RESURRECT 等）。存档 = 各对象 `storeInBundle(Bundle)`/`restoreFromBundle(Bundle)` 递归序列化。**任何新增持久化字段都必须实现这两个方法**；读档时 Buff 不保留，由持有者在 restore 后重建（参考 `Belongings.restoreFromBundle` 对已装备物品重新 `activate`）。
- **回合调度 `actors/Actor`**：所有 Char/Buff/Blob 都是 Actor，`Actor.process()` 在 GameScene 的后台线程循环，选 `time` 最小者执行 `act()`，同刻按 `actPriority`（HERO_PRIO=0 > MOB_PRIO=-20 > BUFF_PRIO=-30）。
- **战斗 `Char`**：`attack → hit → damageRoll → defenseProc → attackProc → damage`，成长/修正通过挂 Buff 查询实现。
- **Buff `actors/buffs/Buff`**：`Buff.affect`（有则复用）/ `append`（叠加新实例）/ `prolong`（延时）；周期逻辑重写 `act()` + `spend(TICK)`；模板：`FlavourBuff`（到期自动脱离）、`Regeneration`（每回合被动）、`ShieldBuff`、`CounterBuff`。
- **物品 `items/Item`**：`actions(hero)` 决定可用动作（默认 DROP/THROW），`execute` 执行，`collect(Bag)` 递归进子容器，`doPickUp` 拾取。被动生效两种先例：
  - **Artifact 式**：装备槽 + `passiveBuff`/`activate(Char)`/`doUnequip` 挂摘 Buff；
  - **Trinket 式**（更贴近 Curio）：不挂 Buff，效果判定点用 `belongings.getItem(Class)` 静态查询是否持有。
- **物品生成 `items/Generator`**：`Category` 顶层权重 + `classes[]/defaultProbs[]`（deck 递减抽取）。新物品进随机池在此注册。
- **关卡 `levels/`**：流水线 `Dungeon.newLevel → Level.create → RegularLevel.build`：`initRooms()` 组装房间 → `Builder.build()` 摆位置连图（失败返回 null 重试）→ `Painter.paint()` 刷 `map[]` 地形 → `buildFlagMaps/createMobs/createItems`。房间四系注册表：`StandardRoom`/`SpecialRoom`/`SecretRoom`/`ConnectionRoom` 静态块 + 权重数组。
- **UI/资源**：`ui/`（背包槽、快捷栏）、`windows/Wnd*`（弹窗）、`sprites/ItemSpriteSheet`（图集索引常量）、`messages/Messages`（本地化）。本地化键规则：`assets/messages/<域>/<域>.properties`，键 = 去掉根包后的类路径全小写，如 `items.curios.testcurio.name`；动作键 `ac_xxx`。英文 properties 必须存在。

## 奇物系统现状（实现中）

设计见 `curio.md`。已实现骨架：

| 锚点 | 说明 |
|---|---|
| `items/curios/Curio.java` | 基类 extends Item：`tier`（0=负面）、`destructible()/destroyed` 损毁态、生命周期钩子 `onGet/onDestroy/onRepair/onRemove`、`held(Class)` 查询式生效；不可丢弃/出售/偷窃（空 actions + value 0 + unique） |
| `items/curios/CurioHolder.java` | 奇物容器 extends Bag：`canHold` 只收 Curio，固定容量 12（待平衡），满后靠 `Item.collect` 递归溢出主背包 |
| `items/curios/TestCurio.java` | 框架验证用，正式奇物实装后移除 |
| `sprites/CurioSpriteSheet.java` | 独立图集（curios.png），`ItemSprite.view()` 对 Curio 走独立贴图+缩放分支 |
| `ui/ItemSlot.java` | layout 中对 sprite 改用缩放感知的 `width()/height()`（兼容 32px 奇物图标在 16px 槽位的 0.5 缩放） |
| `assets/messages/curios/curios(_zh).properties` | 奇物文案；`Messages.java` 已注册该 bundle |
| `HeroClass.initHero` | 新档自动发 CurioHolder + TestCurio（临时，来源系统接入后移除） |

关键设计：被动效果用**查询式**（`Curio.held(Class)`，Trinket 风格），不是挂 Buff；`onGet` 只在真正获得时触发一次（已处理 collect 递归与读档 restore 的误触发）。

## 改动约定

**上游兼容性原则**：本 MOD 需长期跟随官方更新，一切改动以「拉取官方更新时能自动合并」为准绳：

1. **优先新增，避免修改**：新功能尽量以新增文件实现（新包、新类），把对官方原始文件的改动压到最小；
2. **挂钩点最小化**：必须挂钩官方代码时，改动收敛为尽量少的插入行（理想情况单行调用），不改官方方法签名、不重排官方代码结构；
3. **用继承/组合代替改写**：能继承官方类实现的不复制改写；官方类的行为变更优先用子类重写或外部判定；
4. **挂钩点清单可追踪**：`curio.md` 各表格中的代码锚点即官方文件改动点清单，合并官方更新出现冲突时按清单逐一核对。

- 改动上游代码时加 `//curio mod：` 前缀注释；新增文件（curios 包等）不需要。

### 高危区与历史教训（来自 ringed-pixel-dungeon）

姊妹仓库 ringed-pixel-dungeon 滞留在 SPD 3.2.0 无法升级，原因是对官方活跃迭代区域做了侵入式重写。以下为**高危文件**，改动它们时必须加倍克制（只插入、不重构）：

- `ui/StatusPane.java`、`ui/Toolbar.java`（顶部状态栏/工具栏，官方 v4.0 重构过，饥饿栏 mod 即死于此）；
- `actors/hero/Hero.java`、`actors/hero/Talent.java`、`scenes/GameScene.java`、`actors/mobs/Mob.java`、`levels/Level.java`、`actors/Char.java`、`Badges.java`、`Dungeon.java`（核心类，官方几乎每版本都动）；
- `sprites/ItemSpriteSheet.java` 与 `sprites/items.png`（图集；ringed 的贴图脚本直接写官方 items.png，也是冲突源）。

其他已踩过的坑：

- **usesTargeting 早退坑**：`usesTargeting = true` 的物品在 `execute()` 中若在打开瞄准器之前 return（过热/禁魔等早退分支），QuickSlotButton 仍会武装目标锁定，导致下次点击变成追击敌人。规则：可能早退的分支必须把 `usesTargeting` 设为 `false`，真正进入瞄准流程时设回 `true`（参考 EtherealChains/MasterThievesArmband）。
- 不改官方 `sprites/items.png`；奇物走独立图集 curios.png。
- 新增物品 checklist：Java 类 → `items.properties`（至少 name/desc，同步 `_zh`）→ 图集/图标 → `Generator` 注册（如进随机池）→ `journal/Catalog` 图鉴。
- 本仓库不接受 PR（上游政策）；分发受 GPLv3 约束，credits 不得删条目。
- 全局输出纪律（注释只写为什么、产物不含解释）见用户级 AGENTS.md，本项目同样生效。
