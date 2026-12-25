// Google's camera code scanner is a Play services feature; on the desktop the scan fails
// and the Jam is joined by pasting its link instead.
package com.google.mlkit.vision.codescanner

class Barcode(val rawValue: String?)

class ScanTask {
    fun addOnSuccessListener(l: (Barcode) -> Unit): ScanTask = this
    fun addOnFailureListener(l: (Exception) -> Unit): ScanTask { l(UnsupportedOperationException("no camera scanner on the desktop")); return this }
    fun addOnCanceledListener(l: () -> Unit): ScanTask = this
}

class GmsBarcodeScanner { fun startScan(): ScanTask = ScanTask() }

object GmsBarcodeScanning {
    @JvmStatic fun getClient(context: android.content.Context): GmsBarcodeScanner = GmsBarcodeScanner()
    @JvmStatic fun getClient(context: android.content.Context, options: Any?): GmsBarcodeScanner = GmsBarcodeScanner()
}
