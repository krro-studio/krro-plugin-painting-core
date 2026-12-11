(ns top.kzre.krro.plugin.painting.core.project.core
  (:require [top.kzre.krro.plugin.painting.core.project.canvas]
            [top.kzre.krro.plugin.painting.core.project.layer-meta]
            [top.kzre.krro.plugin.painting.core.project.raster-layer]
            [top.kzre.krro.plugin.painting.core.project.vector-layer]
            [top.kzre.krro.plugin.painting.core.project.perspective-layer]))


;; TODO 整理好之后把图层实现往外拆.光栅图层可能没法往外拆，整个合成，就光栅是基础依赖，无法向外拆。
;; 先把编辑器层插件化，再来插件化这些，每个功能一个模块库+一个编辑器注册库.
;; krro-plugin-painting-raster 光栅图层(open
;; krro-plugin-painting-vector 矢量图层(open
;; krro-plugin-painting-perspective 透视图层(open
;; krro-plugin-painting-3d 3D 图层(private
;; krro-plugin-painting-computing 计算图层(open
;; 计算着色器要 430 得独立跑抽象
;; krro-plugin-painting-computing-screen-<gl> 滤镜节点 lwjgl. cpu版是纯java 跑 哪里倒行，gl是pc版，走 lwjgl, android-gl 走 android 的gl 合成
;; krro-plugin-painting-computing-post-<gl> 后期特效节点(包括图层特效, 小波分解，等)
;; krro-plugin-painting-computing-particle-<gl> 2D 粒子系统
;; krro-plugin-painting-text 文字图层(private
;; 粒子笔刷, 形变工具.液化，笔刷LOD.
;; editor-core 应当兼容 pc和android(宽屏). 窄屏 android 独立写
;; 静态对账，笔刷显示缓存导到缓存文件去.两种 笔刷s形纹理，cpu normal 合成到左前景色，右背景色的背景上.dam点的压力值给 LUT 表
;; TODO krro-canvas-gl 隔离gl平台后端. 以便支持android
;; krro-canvas-gl-core
;; krro-canvas-gl-lwjgl
;; krro-canvass-gl-android
;; 笔刷实例放固定文件表. 实机位置 .krro/... 配置文件，包括本地下载位置. .krro/location 本级下载基位置文本文件不带后缀.
;; krro-plugin-painting-core 仅保留核心数据和求值框架
;; krro-plugin-painting-tool-brush
;; krro-plugin-painting-editor-tool-brush
;; krro-plugin-painting-editor-tool-vector-brush
;; krro-plugin-painting-editor-tool-vector-brush
;; krro-plugin-painting-tool-fill 填充工具插件 包括事务，oplog 主要是求值
;; krro-plugin-painting-editor-tool-fill 编辑器的填充图层注册(pc) ，移动端不适合UI 并列。用具体依赖，直接枚举更好

;; 编辑器拆往前合并，一直合并到应用层
;; 时间旅行要记录的不是oplog, 而是事务指令，事务指令避免读全局状态。因此全局状态往外拆。事务留在核心，UI 事件往下移动到独立库也就是上面的工具
;; 那么插件一共有
;; 图层插件, 提供图层 和 changes
;; 工具核心, 提供计算和事务
;; 工具事件， 工具编辑器注册(pc)
;; android 不一样，不能用插件模式，反而直接依赖，因为android功能优先，功能放在哪里必须精打细算，没法通用插件注册
;; 当前只有 pipeline 流水线笔刷引擎，需要开发其他笔刷引擎，但不管是什么笔刷引擎，都必须可分解
;; project 原子任意变化都安全变更的过程, 无效 UI 支持
;; 持久化数据往undo拆，给默认的命令抽象, 提取，注入