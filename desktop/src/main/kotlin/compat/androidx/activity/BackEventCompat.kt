package androidx.activity

/** Where a back gesture has got to; see PredictiveBackHandler, which has none to tell of. */
class BackEventCompat(val touchX: Float, val touchY: Float, val progress: Float, val swipeEdge: Int)
