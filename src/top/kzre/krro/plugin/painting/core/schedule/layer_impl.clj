(ns top.kzre.krro.plugin.painting.core.schedule.layer-impl
  (:require
    [top.kzre.krro.plugin.painting.core.schedule.protocol :as proto]
    [top.kzre.krro.plugin.painting.core.schedule.util :as schedule.util])
  (:import
    (java.lang AutoCloseable)
    (top.kzre.krro.util.math KMath)
    (top.kzre.krro.util.tile TiledCanvas)))


(defrecord Layer
  [id
   ^TiledCanvas canvas
   ^floats transform
   ^boolean visible
   ^float opacity
   blend-mode
   ^boolean wrap?]
  proto/ILayer
  (layer-id [_] id)
  (canvas [_] canvas)
  (transform [_] transform)
  (visible? [_] visible)
  (opacity [_] opacity)
  (blend-mode [_] blend-mode)
  AutoCloseable
  (close [_]
    (when-not wrap?
      (.close canvas))))

(def ^:private identity-matrix* (KMath/mat2dIdentity))

(defn make-layer
  ([id canvas] (make-layer id canvas identity-matrix* true 1.0 :normal))
  ([id canvas transform] (make-layer id canvas transform true 1.0 :normal))
  ([id canvas transform visible] (make-layer id canvas transform visible 1.0 :normal))
  ([id canvas transform visible opacity ] (make-layer id canvas transform visible opacity :normal))
  ([id canvas transform visible opacity blend-mode]
   {:pre [(some? id)
          (some? canvas)
          (boolean? visible)]}
   (->Layer id canvas transform visible opacity blend-mode false)))

(defn wrap-layer [id canvas]
  (->Layer id canvas identity-matrix* true 1.0 :normal true))

(defn empty-layer [id]
  (make-layer id (schedule.util/empty-canvas)))
