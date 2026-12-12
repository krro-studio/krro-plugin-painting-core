(ns top.kzre.krro.plugin.painting.core.edit.core
  (:require
    [top.kzre.krro.plugin.painting.core.edit.effects]
    [top.kzre.krro.plugin.painting.core.edit.viewport]
    [top.kzre.krro.plugin.painting.core.edit.dispatch :as dispatch]
    [top.kzre.krro.plugin.painting.core.edit.commands]
   [top.kzre.krro.plugin.painting.core.edit.move]))

;; 静态分派表
(defmethod dispatch/tool-event :move
  [_ event-map]
  (case (:type event-map)
    :press :move-tool/press
    :drag :move-tool/drag
    :release :move-tool/release
    nil))

(defmethod dispatch/tool-event :viewport
  [_ event-map]
  (dispatch/viewport-event event-map))

