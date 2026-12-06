# CrystamaeHistoria · 天工开物维护版

本仓库 fork 自 [SlimefunGuguProject/CrystamaeHistoria](https://github.com/SlimefunGuguProject/CrystamaeHistoria)（原作者项目：[Sefiraat/CrystamaeHistoria](https://github.com/Sefiraat/CrystamaeHistoria)），基于上游 `b549048`。`tiangong` 分支是 MiaoMC「天工开物」服务器使用的版本，下方保留上游原有说明。既有物品 ID 不变。

## 相对上游的改动

### 修复
- **「抬高地面」可刷物品、搬走容器和不可破坏方块**：法术把范围内方块改成下落方块时只检查破坏权限，粘液方块被改成空气后方块数据残留，在原位再放方块会掉出机器物品，下落方块落地又得到一个原版方块；容器内容直接消失；基岩等不可破坏方块可被搬走。现在排除粘液方块、容器（TileState）和硬度为 -1 的方块，所有经 `tryBreakBlock` 的法术一并受益。
- **「贤者之石」可转换粘液方块和容器**：原实现只检查破坏权限就把目标方块改成随机材质。现在排除粘液方块和容器，目标为空时不处理。
- **堆叠的充能法术板在液化池中一次全部充满**：两块完全相同的充能法术板可以堆叠，一池水晶会给整组每一块充能。现在液化池拒绝数量大于 1 的充能法术板，需逐块投入。
- **法杖配置器吞掉堆叠的法术板**：每个槽只读取一块法术板，随后清空整格，其余法术板消失。现在读取前把多余的法术板掉落在配置器上方。
- **魔法画笔给潜影盒改色时清空内容**：直接改方块类型会丢弃原方块实体，盒内物品、容器名、锁、自定义数据全部丢失，朝向也会改变。现在更新原方块状态快照，只替换颜色并保留朝向与全部数据。
- **魔法投射物的箭可被拾取**：设置玩家为射手后箭变为可拾取，「漫天飞羽」「混乱风暴」的箭插入方块后可凭空获得箭和光灵箭。现在设为不可拾取。
- **范围法术的附加效果不检查保护**：「火铳」「风暴潮」点燃，「时间膨胀」「冰冻领域」施加负面效果和冻结，「地震波」「新星冲击 II」的负面效果，「卵生动物」放蛋，「生长」「迷魂药」催熟与繁殖，「收获季」施骨粉，均不检查保护或 PVP，可影响相邻岛屿的生物和访客。现在按交互类型检查保护，对玩家另要求世界开启 PVP；「地震波」「新星冲击 II」仅在伤害成功时施加效果；「收获季」的骨粉位置不再逐次偏移。
- **拆除液化池、棱镜镀金器后展示盔甲架残留**：移除时先清除方块数据再查找盔甲架，导致新生成一个又删掉，原盔甲架永久残留（汉化仓库 #125）。现在先按记录的 UUID 移除盔甲架，再清理方块数据。
- **区块卸载后召唤物、魔法投射物、魔法下落方块永久残留**：实体所在区块卸载时记录被立即删除，召唤物恢复原版 AI 留在世界中；重启后也无人回收。现在到期前保留记录，并给魔法投射物与下落方块打标记，区块加载时移除已失效的召唤物和标记实体。
- **魔法投射物命中处理随数量线性增长**：每次投射物命中或方块变化都要遍历整张表，大量投射物时显著影响 TPS（上游 #7）。现在按实体 UUID 索引查找。
- **温室玻璃白天不工作、夜间反而工作**：白天判断写反。现在仅在主世界白天（世界时间 0～12999）生效。
- **尊贵的收割机、农学家、海风取样位置逐次下移**：每次取样都在原位置对象上累加偏移。现在每次取样先复制展台位置，范围与次数不变。
- **尊贵的生产图腾、尊贵的农学家无法制作**：配方登记为液化池配方，但未加入液化池实际加工表。现在改为魔法工作台配方，九格材料不变。
- **牛奶玻璃配方需要成品自身**：中心材料改为魔法牛奶（7 块玻璃 + 1 份魔法牛奶）。
- **奖杯液化池配方漏项与错项**：补登镀金奖杯配方；Oddish 生日奖杯不再覆盖情人节奖杯的配方。
- **圣诞奖杯跨年判断失败**：现在每年 12 月 21 日至次年 1 月 4 日（含首尾）可制作；十周年奖杯仍只在 2023 年 3 月 9～21 日可制作。
- **发光勺粒子提示中断**：遍历在线玩家时遇到第一个未手持发光勺的玩家就结束，其后手持者看不到光源粒子。
- **`block_colors.yml` 缺失时法术报错**：读取方块颜色判空，「指南针」缺色时使用白色粒子，「贤者之石」缺色时不转换方块。

### 调整
- 加载 `block_colors.yml` 时写入 jar 内默认值。原先该文件为空，「贤者之石」实际从不转换方块；本改动使其按原设计生效：约 4% 概率变为铜、铁、绿宝石、钻石或金块，约 35% 概率变为矿石、混凝土或带釉陶瓦，其余为普通方块。如不希望开放，可在 `spells.yml` 设置 `PHILOSOPHERS_STONE: false`。
- 温室玻璃说明由「速度 5/10/20 倍」改为「每周期促生概率 5%/10%/20%，命中时下方目标作物生长 1 级」，与实际行为一致。

### 兼容与构建
- 加入 JUnit 5、Mockito 与 Surefire 测试依赖。

## 验证
`src/test` 共 47 项回归：`MagicPaintbrushTest` 9 项（六种朝向、同色不更新、快照更新失败、羊毛原路径）、`GreenHouseGlassTest` 21 项（日夜、维度、三档概率、成熟作物与遮挡）、`ExaltedSamplingTest` 4 项（取样原点固定）、`UniquesCalendarTest` 13 项（圣诞跨年与十周年日期）。

## 构建
使用 JDK 21 与 Maven 执行 `mvn clean package`（编译目标 Java 11）。依赖 `com.github.SlimefunGuguProject:Slimefun4:2024.3.1`（provided）。

## 许可证
沿用上游 GPL-3.0，见 LICENSE。

---

> 以下为上游原 README。

![](https://github.com/Sefiraat/CrystamaeHistoria/blob/master/images/logo/logo_large.png?raw=true)

魔法水晶编年史是一个 Slimefun4 附属插件。该附属插件添加了一系列的法术，以及用于创建与解锁新法术的进度系统。

任何重大事件或者经历都会在附近留下痕迹。本附属插件允许你从方块中提取原始精华来发掘出这些故事。

## 下载

[下载 CrystamaeHistoria](https://resources.guizhanss.com/plugin/CrystamaeHistoria)

## 记录者

记录者是一个魔法装置，你可以从物品中发掘它们的故事。  
当这些故事被发掘出来后，你便可以直接阅读这些故事。  
故事有不同的等级，根据物品的类型来确定。

<p align="center"><img width="900" src="https://github.com/Sefiraat/CrystamaeHistoria/blob/master/images/wiki/wiki_chronicler_panel.gif?raw=true"></p>

## 现实祭坛

现实祭坛将会从已发掘故事的物品中缓慢地提取魔法能量。这会在现实祭坛周围生成魔法水晶簇。  
当魔法能量完全被提取出来后，你可以破坏生成的魔法水晶簇，以获取其中包含的魔法的物理形态———魔法水晶。  
获得的水晶类型取决于故事的类型。

<p align="center"><img width="900" src="https://github.com/Sefiraat/CrystamaeHistoria/blob/master/images/wiki/wiki_realisation_altar.gif?raw=true"></p>

## 液化池

魔法水晶主要用于液化池。液化池会将投入其中魔法水晶转化为液化魔法水晶。  
当投入有效的催化剂后，液化池中的液体会开始转换为一件魔法造物。

使用液化池时需要小心，错误的配方会导致所有材料的损失，有时候还会有毁灭性的影响。

<p align="center"><img width="900" src="https://github.com/Sefiraat/CrystamaeHistoria/blob/master/images/wiki/wiki_liquefaction_basin.gif?raw=true"></p>

## 魔法板 & 法术板

你可以使用钢板作为催化剂，来制作魔法板。  
在液化池中放入至少3种不同类型的魔法水晶，然后投入魔法板。如果三种魔法水晶可以制造出法术，那么魔法板会开始吸收魔法能量，变成法术板。  
一共有80多种可用的组合等待你发掘。

在法杖配置器中，将法术板绑定至法杖上。

法术板包含一个可用的法术，但如果上面的能量用完，你就要使用制造法术时所使用的3种不同类型的魔法水晶为法术板重新充能。

<p align="center"><img width="900" src="https://github.com/Sefiraat/CrystamaeHistoria/blob/master/images/wiki/wiki_plate_filling.gif?raw=true"></p>

## 法杖配置器

法杖很容易制作。法杖本身没有任何作用，你需要给法杖绑定法术。  
就像巫师使用符文给法杖注入魔力一样，法杖需要法术板才能释放法术。

法杖配置器让你可以给法杖添加最多4个法术（分别通过左键点击、右键点击、Shift+左键点击、Shift+右键点击来释放）。你可以随时更换法杖上绑定的法术。


<p align="center"><img width="900" src="https://github.com/Sefiraat/CrystamaeHistoria/blob/master/images/wiki/wiki_stave_configurator.gif?raw=true"></p>

## 法术

经过你的努力，你得到了什么? 当然是：法术!

<p align="center"><img width="900" src="https://github.com/Sefiraat/CrystamaeHistoria/blob/master/images/wiki/wiki_spell_chaos.gif?raw=true"></p>

<p align="center"><img width="900" src="https://github.com/Sefiraat/CrystamaeHistoria/blob/master/images/wiki/wiki_spell_rof.gif?raw=true"></p>

<p align="center"><img width="900" src="https://github.com/Sefiraat/CrystamaeHistoria/blob/master/images/wiki/wiki_spell_ethereal.gif?raw=true"></p>

<p align="center"><img width="900" src="https://github.com/Sefiraat/CrystamaeHistoria/blob/master/images/wiki/wiki_spell_push.gif?raw=true"></p>
