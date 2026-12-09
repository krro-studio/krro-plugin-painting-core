(ns top.kzre.krro.plugin.painting.core.project.computing-layer
  "计算图层，取计算图进行计算，求值结果.")

(defn node-graph
  "图层由计算节点求值得出结果，而不是默认的光栅化. 用于非平凡合成"
  [layer]
  (:node-graph layer))

;; node-graph 接受map 等不可变数据，因此实际上开销非常小.
(defn make-computing-layer []
  {:type :computing
   :node-graph {}})
