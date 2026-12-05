(ns top.kzre.krro.plugin.painting.core.oplog.brush-stroke
  (:require
   [top.kzre.krro.brush.core :as brush-core]
   [top.kzre.krro.core.reframe.reframe :as rf]
   [top.kzre.krro.plugin.painting.core.changes.raster-layer :as change]
   [top.kzre.krro.plugin.painting.core.oplog.events :as oplog]
   [top.kzre.krro.plugin.painting.core.record :as record]
   [top.kzre.krro.plugin.painting.core.store :as store]
   [top.kzre.krro.plugin.painting.core.transactions.brush-stroke :as tx-brush-stroke]))

;; 这个事件必须和事务分段处理，不然无法处理笔触的累积，生产消费会失衡
(rf/reg-event-fx
  store/app-id :oplog/brush-stroke
  (fn [cofx [_ record-id layer-id
             {:keys [stroke
                     original-canvas                        ;; 原画布，转移语义
                     working-canvas                         ;; 工作画布，持有, nil表示在当前图层上进行积累
                     ]}
             ctx]]
    (let [record (:record cofx)
          {:keys [layer layer-transform]}
          (record/layer-context (:record cofx) layer-id)
          in-canvas (or working-canvas (.copy (:canvas layer)))
          out-canvas (.copy in-canvas)
          result
          (brush-core/render-stroke!
            original-canvas out-canvas stroke
            (tx-brush-stroke/get-stroke-state record))
          {:keys [dirty-tiles]} result
          op (change/make-raster-layer-dirty
               layer-id in-canvas out-canvas
               dirty-tiles layer-transform)]
      ;; 释放持有
      (.close original-canvas)
      ;; 读画布和应用必须立马完成，不然有脏读的问题， 事件合complete-stroke-rendering
      (update
        (oplog/handler cofx [:oplog/log record-id op ctx])
        :record
        (fn [r]
          ;; 标记笔触渲染完成
          (when r (tx-brush-stroke/complete-stroke-rendering r result)))))))