(ns top.kzre.krro.plugin.painting.core.transactions.brush-stroke
  "笔刷笔触事务"
  (:require
    [top.kzre.krro.brush.taper :as taper]
    [top.kzre.krro.canvas.core.layer.core :as layer.core]
    [top.kzre.krro.core.reframe.transaction :as tx]
    [top.kzre.krro.plugin.painting.core.brush.core :as brush]
    [top.kzre.krro.plugin.painting.core.changes.raster-layer :as change]
    [top.kzre.krro.plugin.painting.core.layer.clone :as clone]
    [top.kzre.krro.plugin.painting.core.record :as record]
    [top.kzre.krro.plugin.painting.core.tool.stroke :as stroke]
    [top.kzre.krro.core.reframe.reframe :as rf]
    [top.kzre.krro.plugin.painting.core.store :as store]
    [top.kzre.krro.core.reframe.util :as reframe.util])
  (:import
    (top.kzre.krro.brush Stroke)))

(def ^:private stroke-rendering-key* ::stroke-rendering)
(def ^:private stroke-state-key* ::stroke-state)

(defn- reset-stroke-state [record]
  (assoc record stroke-state-key* nil))

(defn- set-stroke-rendering [record]
  (assoc record stroke-rendering-key* true))

(defn get-stroke-state [record]
  (get record stroke-state-key*))

(defn- get-stroke-dirty-tiles [record]
  (or (:dirty-tiles (get-stroke-state record))
      #{}))

(defn- update-stroke-state [record stroke-state]
  (let [dirty-tiles (get-stroke-dirty-tiles record)
        merged-dirties
        (into dirty-tiles (:dirty-tiles stroke-state))
        stroke-state' (assoc stroke-state :dirty-tiles merged-dirties)]
    (assoc record stroke-state-key* stroke-state')))

(defn complete-stroke-rendering [record stroke-state]
  (-> record
      (assoc stroke-rendering-key* false)
      (update-stroke-state stroke-state)))

(defn- stroke-rendering? [record]
  (boolean (get record stroke-rendering-key*)))

(defn- progressive-renderable?
  "是否可以渐次渲染.
  只要没有尾锥化配置就可以渐次渲染"
  [brush-spec]
  (not (taper/tail-taper? brush-spec)))

(defonce ^:private transaction-kind* ::brush-stroke)

(defn kind [] transaction-kind*)

;; TODO,放 reframe处理果然还是很奇怪，并且可能出现失败，换到独立线程工作
(defn- render-stroke-diff
  [{:keys [rendered-event-count
           layer-backup]
    :as tx} new-stroke
    record layer-id
   force-render?]
  (if (> (.size new-stroke) rendered-event-count)
    (if (or (not (stroke-rendering? record))
            force-render?)
      (let [current-count (.size new-stroke)
            last-count (- current-count rendered-event-count)
            substroke    (.last new-stroke last-count)
            new-t
            (-> tx
                (assoc :stroke new-stroke)
                (assoc :rendered-event-count current-count))]
        [new-t
         {:record (set-stroke-rendering record)
          :dispatch [:oplog/brush-stroke
                     (:canvas-id record) layer-id
                     {:stroke substroke
                      ;; 原画布，转移语义
                      :original-canvas (.copy (:canvas layer-backup))
                      ;; working-canvas 在当前图层画布上进行积累
                      }
                     {:undo? false}]}])
      (let [new-t (assoc tx :stroke new-stroke)]
        [new-t nil]))
    [tx nil]))

(defn- render-step
  [{:keys [^Stroke stroke]
    :as tx}
   record layer-id layer-event]
  (let [pevent     (stroke/->pointer-event layer-event)
        new-stroke (.append stroke pevent)]
    (render-stroke-diff tx new-stroke record layer-id false)))

(defn- render-finalize
  [{:keys [^Stroke stroke]
    :as tx} record layer-id]
  (second (render-stroke-diff tx stroke record layer-id true)))


(defn- commit-stroke-whole [stroke record canvas-backup]
  (let [{:keys [canvas-id layer-id]} (record/layer-context record)]
    {:record (reset-stroke-state record)
     :dispatch [:oplog/brush-stroke canvas-id layer-id
                {:stroke stroke
                 ;; 单笔提交，直接把备份转移给对方
                 :original-canvas canvas-backup
                 :working-canvas (.copy canvas-backup)}
                {:undo? true}]
     :fx [[:tool/set-command-enabled true]]}))

(defn- commit-stroke-acc
  [record layer-backup]
  (let [canvas-id (:canvas-id record)
        layer-id (layer.core/layer-id layer-backup)
        {:keys [layer layer-transform]}
        (record/layer-context record layer-id)
        dirty-tiles (get-stroke-dirty-tiles record)
        canvas-backup (:canvas layer-backup)
        current-canvas (.copy (:canvas layer))
        op (change/make-raster-layer-dirty
             layer-id canvas-backup current-canvas dirty-tiles layer-transform)]
    {:dispatch [:oplog/log canvas-id op {:undo? true}]}))

;; 特殊的事件，处理笔刷末尾时候的提交
(rf/reg-event-fx
  store/app-id
  ::commit-transaction
  (fn [cofx [_ _ layer-backup]]
    (commit-stroke-acc
      (:record cofx)
      layer-backup)))

(defrecord BrushStrokeTransaction
  [^Stroke stroke
   layer-backup
   ^long rendered-event-count
   ^boolean progressive?]

  tx/ITransaction
  (kind [_] (kind))

  (begin [_ _ record]
    (let [{:keys [layer]} (record/layer-context record)
          brush-spec (brush/get-global-brush)
          stroke (stroke/make-stroke brush-spec)
          backup (clone/clone-layer layer)]
      [(->BrushStrokeTransaction
         stroke backup 0
         (progressive-renderable? brush-spec))
       {:record (reset-stroke-state record)}]))

  (operate [this op-kind {:keys [layer-event]} record]
    (case op-kind
      :drag
      (render-step this record (layer.core/layer-id layer-backup) layer-event)
      [this nil]))

  (commit [this _ record]
    (if (and stroke (> (.size stroke) 0))
      (if progressive?
        ;; 可以渐次渲染的笔触, 无需重新渲染，直接提交
        (reframe.util/merge-effects
          (render-finalize this record (layer.core/layer-id layer-backup))
          {:dispatch [::commit-transaction (:canvas-id record) layer-backup]})
        ;; 无法渐次渲染的笔触，必须从备份画布重新渲染
        (commit-stroke-whole
          stroke record
          (:canvas layer-backup)))
      {:fx [[:tool/set-command-enabled true]]}))

  (rollback [_ _ record]
    (let [{:keys [canvas-id layer-id]} (record/layer-context record)
          canvas-backup (:canvas layer-backup)]
      {:dispatch [:oplog/edit-raster-layer
                  canvas-id layer-id
                  {:canvas canvas-backup}
                  {:undo? false}]
       :fx [[:tool/set-command-enabled true]]})))

(tx/reg-transaction (kind) (->BrushStrokeTransaction nil nil 0 false))