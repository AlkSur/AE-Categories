# AE Categories（AE 分类）

给 Applied Energistics 2 终端使用的全网络折叠分类。

> English version: [README.md](README.md)

![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1-4C4C4C?style=flat)
![NeoForge](https://img.shields.io/badge/NeoForge-21.1.234%2B-1F1F1F?style=flat)
![AE2](https://img.shields.io/badge/AE2-19.2.x-orange?style=flat)
![Version](https://img.shields.io/badge/version-0.5.0--beta-8A2BE2?style=flat)
![License](https://img.shields.io/badge/code-GPL--3.0--only-blue?style=flat)

受够了在一长串物品里翻找？AE 分类把 ME 物品列表整理成带名字的分类。用过滤器卡片描述一次
分组，同一网络上的所有终端都会显示同样的分类。把暂时用不到的分类折叠起来，几步就能找到
真正要的那个物品。

## 截图

![ME 终端中的分类显示](docs/terminal-categories-zh.png)

*ME 终端按分类显示物品。截图中的客户端为中文界面，因此分类名也是中文。*

## 你会得到什么

- **分类显示。** 同一网络上的所有终端显示同样的分类，设置一次，处处生效。
- **折叠与展开。** 点击分类标题即可折叠或展开。这个选择按玩家保存在本地。
- **一个物品出现在多个分类。** 一张过滤器可以同时匹配多个分类。所有副本指向同一份库存，
  显示的数量就是网络里的真实数量。
- **没有归属的物品不会消失。** 未匹配的资源归入末尾的「其他」分类。
- **不改变你的 AE2 终端。** 排序、搜索、置顶行和 Shift 点击的行为都保持原样。

## 运行要求

| | |
| --- | --- |
| Minecraft | 1.21.1 |
| 加载器 | NeoForge 21.1.234 起的 21.1 系列 |
| Applied Energistics 2 | 19.2.17 至 19.2.x（AE2 需要 GuideME） |
| Java | 21 |
| 可选 | Create、JEI、EMI |

服务端和每个会打开终端的客户端都要安装本模组。可选模组只有在你需要它们的联动时才装。

## 安装

1. 把 `ae-categories-<version>.jar` 放进服务端和客户端的 `mods` 文件夹。
2. 启动游戏。物品在「AE 分类」创造标签页里。

> **从旧版模组 ID 升级：** 0.4.0 之前的版本使用 `mecategories`，现在的 ID 是
> `aecategories`。控制器、过滤器及其配置**不会**自动迁移，切换前请先备份存档。

## 开始使用

1. 把 **ME 分类控制器** 放在已供电、并且存放物品的 ME 网络上。它占用 1 个频道，待机功耗
   0.5 AE/t。
2. 制作过滤器：手持 **ME 列表过滤器** 或 **ME 属性过滤器** 右击空气，输入名称，点击背包
   样品，设置规则后保存。样品不消耗。
3. 右击控制器，按住 Shift 点击背包中的过滤器安装。已经配置好的机械动力过滤器也能这样装。
4. 控制器内可滚轮翻页。改名点勾号，按回车确认，箭头调整优先级，叉号退回过滤器。控制器上
   显示的名字与卡片本身的名字相互独立。
5. 打开同一网络的任意终端，点击分类标题折叠或展开。如果觉得可见行数少，在 AE2 左侧工具栏
   把终端高度切换为全高。模组不会更改你的 AE2 设置。

## 编写过滤器

**列表过滤器**是搭建分类最快的方式：把最多 27 个样品物品放进去，过滤器就会匹配这些物品。
打开严格匹配后还会比较数据组件，因此改过名或损坏的物品只会被那个物品本身匹配到。列表
过滤器也可以把另一张已配置的卡片作为样品，这样就能组合出「既是红石又是方块」这类分组。
嵌套最多 8 层。

**属性过滤器**不靠举例，而是按属性描述物品：模组、物品标签、创造标签页、方块、食物、耐久、
附魔、可冶炼、盛装流体等。每条条件都可以反向，卡片可以选择匹配任意一条、全部匹配或全部
不匹配。安装了 Create 时会一并调用它的属性系统。

过滤器按你排定的顺序依次检查，第一条匹配的过滤器决定分类归属。开启多重匹配后，一个物品
可以同时出现在多个分类里。

单张卡片的规则数据上限为 18000 个字符。分类数量没有上限，实际表现取决于网络里有多少种
物品以及规则有多复杂。

## 哪些终端可用

凡是显示 AE2 标准仓储列表的终端都会出现分类，包括 ME 终端、合成终端、样板编码终端、
无线终端和无线合成终端。附属模组的终端只要沿用 AE2 的终端界面同样生效；使用自有界面的
终端会自动回到 AE2 原始物品列表。

便携流体单元列出的是流体而不是物品，因此不显示分类。

## 无序合成

| 物品 | 材料 |
| --- | --- |
| ME 分类控制器 | ME 终端、ME 箱子、运算处理器、逻辑处理器、福鲁伊克斯水晶、4 铁锭 |
| ME 列表过滤器 | 纸、逻辑处理器、赛特斯石英水晶 |
| ME 属性过滤器 | 纸、运算处理器、福鲁伊克斯水晶 |

## 从源码构建

```bash
git clone https://github.com/AlkSur/AE-Categories.git
cd AE-Categories
./gradlew build        # Linux / macOS
gradlew.bat build      # Windows
```

使用 JDK 21。构建产物在 `build/libs` 中，依赖从 NeoForge 和 Modrinth 的 Maven 仓库获取。

## 授权

- **代码：** [GPL-3.0-only](LICENSES/GPL-3.0-only.txt)。允许商用。分发修改后的程序时需遵循
  GPL 第 3 版，提供相应源码并保留许可及变更说明。
- **原创图标、贴图与模型：** [CC BY-NC-SA 4.0](LICENSES/CC-BY-NC-SA-4.0.txt)。使用时须署名
  AlkSur、保留许可链接并说明改动，仅限非商业用途，分享改编作品时须按相同方式许可。
- 代码开源，含原版美术资源的完整发行包受非商业条款约束。商业项目可使用自行制作或另获授权
  的替代资源。具体适用范围见 [LICENSE](LICENSE)。

美术素材在 AI 帮助与辅助创作下完成，设计取舍、逐像素绘制与最终选稿均由作者决定。

本项目与 Applied Energistics 无关，也未得到其认可。感谢
[Applied Energistics](https://github.com/AppliedEnergistics/Applied-Energistics-2) 和
[Create](https://github.com/Creators-of-Create/Create) 开放的模组。
