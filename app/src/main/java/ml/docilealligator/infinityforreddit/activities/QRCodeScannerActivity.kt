package ml.docilealligator.infinityforreddit.activities

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.addCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import com.google.zxing.ResultPoint
import com.journeyapps.barcodescanner.BarcodeCallback
import com.journeyapps.barcodescanner.BarcodeResult
import com.journeyapps.barcodescanner.DecoratedBarcodeView
import ml.docilealligator.infinityforreddit.R

class QRCodeScannerActivity : AppCompatActivity() {
    companion object {
        const val EXTRA_QR_CODE_RESULT = "EQCR"
    }

    private lateinit var scanner: DecoratedBarcodeView
    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) scanner.resume()
        } else {
            Toast.makeText(this, R.string.camera_permission_required, Toast.LENGTH_SHORT).show()
            cancelScan()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_qrcode_scanner)
        setSupportActionBar(findViewById<Toolbar>(R.id.toolbar_qrcode_scanner_activity))
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        setTitle(R.string.scan_qr_code)
        onBackPressedDispatcher.addCallback(this) { cancelScan() }
        scanner = requireNotNull(findViewById(R.id.barcode_scanner))
        scanner.decodeContinuous(object : BarcodeCallback {
            override fun barcodeResult(result: BarcodeResult) {
                val value = result.text ?: return
                if (isFinishing) return
                setResult(RESULT_OK, Intent().putExtra(EXTRA_QR_CODE_RESULT, value))
                finish()
            }

            override fun possibleResultPoints(resultPoints: List<ResultPoint>) = Unit
        })
        if (!hasCameraPermission() && savedInstanceState == null) permission.launch(Manifest.permission.CAMERA)
    }

    private fun hasCameraPermission() =
        ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

    override fun onResume() {
        super.onResume()
        if (!isFinishing && hasCameraPermission()) scanner.resume()
    }

    override fun onPause() {
        scanner.pause()
        super.onPause()
    }

    override fun onSupportNavigateUp(): Boolean {
        cancelScan()
        return true
    }

    private fun cancelScan() {
        setResult(RESULT_CANCELED)
        finish()
    }
}
