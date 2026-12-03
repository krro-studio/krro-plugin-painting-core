(ns top.kzre.krro.plugin.painting.core.schedule.vector.core
  (:require
   [taoensso.timbre :as log]
   [top.kzre.krro.canvas.vector.core :as vector-layer]
   [top.kzre.krro.core.util.computing-graph :as cg]
   [top.kzre.krro.core.util.promise :as promise]
   [top.kzre.krro.plugin.painting.core.schedule.graph :as graph]
   [top.kzre.krro.plugin.painting.core.schedule.layer-impl :as layer-impl]
   [top.kzre.krro.plugin.painting.core.schedule.util :as schedule.util]
   [top.kzre.krro.canvas.core.layer.core :as layer.core])
  (:import
   [java.lang AutoCloseable]
   (top.kzre.krro.util.tile TiledCanvas)))

(defrecord VectorLayerNode [vector-layer]
  cg/INode
  (node-id [_] (:id vector-layer))
  (dependencies [_] [:context])
  (release [_ result]
    ;(when (instance? AutoCloseable result)
    ;  (.close ^AutoCloseable result))
    )
  (compute [this [{:keys [tile-size viewport-w viewport-h view-dirty-tiles]}]]
    (if (layer.core/visible? vector-layer)
      (let [canvas (schedule.util/empty-canvas)]
        (->
          (promise/spawn
            (fn []
              (vector-layer/render-to-canvas! vector-layer canvas
                                              {:view-width  viewport-w
                                               :view-height viewport-h
                                               :dirty-tiles view-dirty-tiles})
              (promise/resolved (layer-impl/make-layer (cg/node-id this) canvas))))
          (promise/handle
            (fn [v e]
              (when e
                (log/error "vector layer render railed"
                           e
                           {:node-id (cg/node-id this)
                            :layer vector-layer})
                (try (.close canvas)
                     (catch Throwable _
                       (throw e))))
              v))))
      (promise/resolved (layer-impl/empty-layer (cg/node-id this) )))))

(defn make-raster-layer-node [vector-layer]
  {:pre [(some? vector-layer)
         (= :vector (:type vector-layer))]}
  (->VectorLayerNode vector-layer))

(defmethod graph/build-leaf :vector
  [atom _]
  (let [node (make-raster-layer-node atom)]
    {:nodes [node]
     :root  node}))