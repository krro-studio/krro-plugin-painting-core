(ns top.kzre.krro.plugin.painting.core.oplog.raster-layer
  (:require [top.kzre.krro.core.reframe.core :as rf]
            [top.kzre.krro.plugin.painting.core.changes.raster-layer :as change]
            [top.kzre.krro.plugin.painting.core.record :as record]
            [top.kzre.krro.plugin.painting.core.store :as store])
  (:import (top.kzre.krro.util.tile TiledCanvas)))

(defn edit-raster-layer
  [cofx
   [_ record-id layer-id
    {:keys [canvas old-canvas]}
    ctx]]
  (let [{:keys [layer layer-transform]}
        (record/layer-context (:record cofx) layer-id)
        layer-canvas (or old-canvas (.copy (:canvas layer)))
        dirties (into (set (.getTiles ^TiledCanvas layer-canvas))
                      (set (.getTiles ^TiledCanvas canvas)))
        op (change/make-raster-layer-dirty layer-id layer-canvas canvas dirties layer-transform)]
    {:dispatch [:oplog/log record-id op ctx]}))

;; 任意编辑的更改，一般用于提交或者回退
(rf/reg-event-fx
  store/app-id :oplog/edit-raster-layer
  edit-raster-layer)
