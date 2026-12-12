(ns top.kzre.krro.plugin.painting.core.project.raster-layer
  (:require
    [taoensso.timbre :as log]
    [top.kzre.krro.canvas.core.layer.path :as layer.path]
    [top.kzre.krro.canvas.raster.core]
    [top.kzre.krro.core.core :as kcc]
    [top.kzre.krro.core.project :as proj]
    [top.kzre.krro.core.rdb :refer [defschema]]
    [top.kzre.krro.plugin.painting.core.project.canvas :as pc])
  (:import (top.kzre.krro.util.tile TiledCanvas)))

(defn raster-table-key
  "光栅数据表"
  [] :krro.painting/raster)

;; TODO 放弃侧表，使用虚拟序列化
;; 注册保护键
(proj/register-protected-key! (raster-table-key))

;; canvas 在侧表，适合直接封装为Java 对象
(defschema (raster-table-key)
           :primary-key :id
           :not-null [:id :canvas-id :data]
           ;; 侧表能更好的维持一致性
           :foreign-keys [{:column :canvas-id
                           :references {:table (pc/canvas-table-key)
                                        :column :id}
                           :validator (fn [raster-row canvas-row]
                                        (let [layers (:layers canvas-row)]
                                          (some? (layer.path/get-path
                                                   layers (:id raster-row)))))
                           :on-delete :cascade}])

(defn create-raster!
  "创建光栅数据记录，直接使用给定的 TiledCanvas。"
  [layer-id canvas-id ^TiledCanvas canvas]
  {:pre [(keyword? layer-id)
         (keyword? canvas-id)
         (instance? TiledCanvas canvas)]}
  (kcc/insert! (raster-table-key) {:id layer-id :canvas-id canvas-id :data canvas}))

(defn delete-raster! [layer-id]
  (kcc/delete-by-id! (raster-table-key) layer-id))

(defn unchecked-create-raster!
  "无事务保证的直接 swap! 操作（用于 undo 等非安全状态），canvas 为 TiledCanvas 实例。"
  [layer-id canvas-id ^TiledCanvas canvas]
  {:pre [(keyword? layer-id) (keyword? canvas-id)
         (instance? TiledCanvas canvas)]}
  (swap! proj/project assoc-in [(raster-table-key) layer-id]
         {:id layer-id :canvas-id canvas-id :data canvas}))

;; ── 图层持久化与激活 ────────────────────────────
(defmethod pc/persistable-layer :raster [layer]
  ;; 图层结构不直接包含 canvas，只保留标识，canvas 通过侧表管理
  (dissoc layer :canvas))

(defmethod pc/persistable-layer! :raster [layer canvas-id]
  (let [canvas (:canvas layer)
        layer-id (:id layer)]
    (if (kcc/select-by-id (raster-table-key) layer-id)
      (kcc/update-by-id! (raster-table-key) layer-id #(assoc % :data canvas))
      (create-raster! layer-id canvas-id canvas))
    (dissoc layer :canvas)))

(defn- get-raster!
  [layer-id]
  (proj/activate-resource! [(raster-table-key) layer-id]))

(defmethod pc/active-layer! :raster [layer _canvas-id]
  (if (:canvas layer)
    ;; 如果图层已经激活，返回原图层
    layer
    ;; 否则从侧表恢复
    (if-let [raster-record (get-raster! (:id layer))]
      (let [canvas (:data raster-record)]
        (assoc layer :canvas canvas))
      ;; 侧表无记录，新建空画布，并记录异常日志
      (do
        (log/error "WARN: No raster record found for layer" (:id layer) ", creating empty canvas.")
        (assoc layer :canvas (TiledCanvas. pc/global-tile-size))))))