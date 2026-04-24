# AI智能衣橱（KMP）产品与技术设计 V1

## 1. 产品范围（当前实现）

本次先落地第一阶段 MVP，目标是形成可运行的业务闭环：

1. 手动录入衣物（类型/季节/颜色/风格）
2. 本地衣橱管理（列表、筛选、删除）
3. 规则推荐穿搭（上衣+下装+鞋）
4. 首页展示今日推荐与历史记录
5. 搭配页提供场景筛选与反馈入口

> 第二阶段（抠图、自动颜色识别）和第三阶段（AI embedding 推荐）预留接口。

## 2. 分层架构

### UI 层（Compose Multiplatform）
- 承载页面展示与交互
- 管理底部导航：首页 / 衣橱 / 添加 / 搭配 / 我的
- 调用共享层 UseCase，渲染状态

### KMP 共享层（shared）
- 领域模型：衣物、穿搭、场景、反馈
- 仓储抽象：`WardrobeRepository`
- 推荐引擎：`RuleBasedOutfitRecommender`
- 业务用例：新增衣物、查询衣物、生成推荐、保存历史、收藏、反馈

### 平台层（Android/iOS，后续增强）
- 相机与相册
- 抠图与识别 API 接入
- 端侧模型（TFLite/CoreML）

## 3. 数据模型（V1）

### ClothingItem
- `id`: String
- `name`: String
- `type`: ClothingType
- `season`: Season
- `color`: ColorTag
- `style`: StyleTag
- `createdAtMillis`: Long

### OutfitRecommendation
- `id`: String
- `season`: Season
- `occasion`: Occasion
- `top`: ClothingItem
- `bottom`: ClothingItem
- `shoes`: ClothingItem
- `score`: Int
- `reason`: String
- `createdAtMillis`: Long

## 4. 推荐策略（规则）

1. 先按季节过滤衣物
2. 类型位匹配：上衣 + 下装（裤/裙） + 鞋
3. 按颜色组合打分（中性色优先、互补色加分）
4. 随机扰动避免重复感
5. 返回分数最高的一组

## 5. 信息架构与页面

- 首页：天气占位 + 今日推荐 + 历史横滑
- 衣橱：网格 + 类型/季节/颜色筛选 + 多选删除
- 添加：三步流程（来源、预览占位、信息编辑）
- 搭配：场景筛选 + 换一套 + 收藏 + 喜好反馈
- 我的：统计、收藏数、阶段计划

## 6. 迭代路线

### Phase 1（本次）
- 手动录入
- 本地仓储（可替换为数据库）
- 规则推荐闭环

### Phase 2
- 图片抠图接入
- 自动颜色识别
- 衣物主体识别

### Phase 3
- AI 推荐（embedding / CLIP）
- 基于反馈个性化
- 云同步

## 7. 待你决策（阻塞成熟化落地）

1. 登录体系：先匿名本地，还是手机号/微信？
2. 云同步优先级：是否第二阶段就上？
3. 天气来源：和风/高德/Apple Weather 哪个优先？
4. 标签体系：风格是否需要支持多选？
5. 隐私策略：是否支持本地加密与导出备份？
