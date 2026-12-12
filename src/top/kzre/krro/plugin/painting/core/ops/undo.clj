(ns top.kzre.krro.plugin.painting.core.ops.undo
  "做与 undo 的桥接，核心逻辑移动到 reframe.")
;; TODO fix: undo 笔触时候没有恢复图层备份
(defonce undo-type-key ::type)
;; 图层数据提交
(defonce undo-type-layer-commit ::layer-commit)
;; 图层渲染属性更新
(defonce undo-type-layer-render-attrs-changed ::layer-render-attrs-changed)
;; 图层编辑属性更新
(defonce undo-type-layer-edit-attrs-changed ::layer-edit-attrs-changed)

;; 光栅图层操作类型
(defonce undo-type-raster-stroke ::raster-stroke)
(defonce undo-type-raster-layer-add ::raster-layer-add)
(defonce undo-type-raster-layer-remove ::raster-layer-remove)

;; ── 序列号管理 ────────────────────────────────────
(def undo-metadata-seq-key ::canvas-raster-state-seq)

(defn ^:deprecated inc-undo-metadata-seq-key [])

;; ═══════════════════════════════════════════════════════
;; 笔触元数据工厂
;; ═══════════════════════════════════════════════════════
(defn ^:deprecated make-raster-stroke-meta
  "构造光栅笔触撤销元数据，现保存完整画布快照（全量）。"
  [canvas-id layer-id old-canvas new-canvas dirties])

(defn ^:deprecated make-layer-commit-meta [canvas-id old-layer-backup new-layer-backup])

(defn ^:deprecated make-raster-layer-remove-meta [canvas-id path layer snapshot-wrapper])

(defn ^:deprecated make-layer-edit-attrs-changed-meta [canvas-id])

(defn ^:deprecated make-layer-render-attrs-changed-meta [canvas-id])


;; ═══════════════════════════════════════════════════════
;; 记录函数
;; ═══════════════════════════════════════════════════════
(defn ^:deprecated record-layer-edit-attrs-state! [canvas-id])

(defn ^:deprecated record-layer-render-attrs-state! [canvas-id])

(defn ^:deprecated record-raster-layer-added!
  [canvas-id path layer])

(defn ^:deprecated record-raster-layer-remove!
  [canvas-id path removed])

(defn ^:deprecated record-raster-layer-updated!
  [canvas-id layer-id old-canvas new-canvas dirties & [dirty-transform]])


(defn ^:deprecated record-layer-commit! [canvas-id old-state new-state])
