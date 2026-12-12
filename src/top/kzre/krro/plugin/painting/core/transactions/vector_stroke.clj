(ns top.kzre.krro.plugin.painting.core.transactions.vector-stroke
  "矢量笔触事务。

   stroke 累积、layer-backup 起点快照、preview-path-id 固定、path-style 从应用层传入。

   每次 drag / commit：
     - 从 record 当前 paths 删除 preview-path-id（先删）
     - 渲染新 path，加入 preview-path-id（后加）
     - 用 dispatch-n 分发两个 change

   rollback：
     - 从 layer-backup 全量恢复")
