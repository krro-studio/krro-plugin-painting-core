(ns top.kzre.krro.plugin.painting.core.project.vector-layer
  "矢量图层数据持久化与激活。
   矢量数据为纯 EDN 描述，无需侧表。激活/钝化直接返回图层。"
  (:require
    [top.kzre.krro.canvas.vector.core :as canvas.vector]
    [top.kzre.krro.canvas.vector.path :as vector.path]
    [top.kzre.krro.plugin.painting.core.project.canvas :as pc])
  (:import
    (top.kzre.krro.canvas.vector.anchor Anchor)))

(defn ^:deprecated paths
  "返回图层的路径映射 {path-id path-data}。"
  [layer]
  (:paths layer {}))

(defn path-tiles
  "返回路径在全局瓦片大小下覆盖的瓦片"
  [path]
  (canvas.vector/path-tiles path pc/global-tile-size))

(defn seg-tiles [path idx]
  (canvas.vector/seg-tiles path idx pc/global-tile-size))

;; project.vector-layer
(defn anchor-tiles
  "锚点两侧段的瓦片集合。
   与 canvas.vector/anchor-tiles 同签名，注入 global-tile-size。"
  [paths ^Anchor anchor]
  (canvas.vector/anchor-tiles paths anchor pc/global-tile-size))

(defn diff!
  "对矢量图层进行diff，迁移缓存数据，主要是弧长参数缓存."
  [old-layer new-layer]
  new-layer)

;; 持久化时候保存到其他地方取，激活时候拿回来, 和光栅数据不一样，这个是派生数据，本质上是渲染缓存, 不放侧表
(defn- clear-arc-params
  "清空矢量图层上携带的弧长参数"
  [layer]
  (update layer :paths
          (fn [paths]
            (into {} (map (fn [[path-id path]]
                            [path-id (dissoc path :arc-params)])
                          paths)))))

(defn- recompute-arc-params
  "清空矢量图层上携带的弧长参数"
  [layer]
  (update layer :paths
          (fn [paths]
            (into {} (map (fn [[path-id path]]
                            [path-id (vector.path/recompute-arc-params path)])
                          paths)))))

(defmethod pc/persistable-layer :vector [layer]
  (clear-arc-params layer))

(defmethod pc/persistable-layer! :vector [layer _canvas-id]
  (clear-arc-params layer))

(defmethod pc/active-layer! :vector [layer _canvas-id]
  (recompute-arc-params layer))


