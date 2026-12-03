(ns top.kzre.krro.plugin.painting.core.spec.blend-mode
  "编辑器混合模式能力数据"
  (:import (top.kzre.colorutils.blend  Blend)))

(def ^:private blend-modes*
  #{(keyword Blend/NORMAL)
    (keyword Blend/DISSOLVE)
    (keyword Blend/MULTIPLY)
    (keyword Blend/SCREEN)
    (keyword Blend/OVERLAY)
    (keyword Blend/HARD_LIGHT)
    (keyword Blend/SOFT_LIGHT)
    (keyword Blend/DARKEN)
    (keyword Blend/LIGHTEN)
    (keyword Blend/DIFFERENCE)
    (keyword Blend/EXCLUSION)
    (keyword Blend/COLOR_DODGE)
    (keyword Blend/COLOR_BURN)
    (keyword Blend/LINEAR_LIGHT)
    (keyword Blend/VIVID_LIGHT)
    (keyword Blend/PIN_LIGHT)
    (keyword Blend/HARD_MIX)
    (keyword Blend/SUBTRACT)
    (keyword Blend/DIVIDE)
    (keyword Blend/LINEAR_BURN)
    (keyword Blend/LINEAR_DODGE)})


(defn blend-modes
  "返回支持的合成模式的id序列"
  []
  blend-modes*)
