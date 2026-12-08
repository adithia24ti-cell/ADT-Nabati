package com.example.adt_nabati.Beranda

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.view.MenuItem
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.adt_nabati.R
import com.example.adt_nabati.databinding.ActivityScanQrBinding
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class ScanQrActivity : AppCompatActivity() {

    private lateinit var binding: ActivityScanQrBinding

    private lateinit var cameraExecutor: ExecutorService

    // Khusus hanya format QR Code
    private var scanner = BarcodeScanning.getClient(
        BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .build()
    )

    // Analyzer berjalan di setiap frame, penanda ini mencegah Detail dibuka berulang kali
    private var sudahTerbaca = false

    // Launcher untuk izin kamera, hasilnya diterima di sini
    private val permissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        if (isGranted) {
            Log.e("Scan QR", "Izin kamera diberikan")
            startCamera()
        } else {
            Log.e("Scan QR", "Izin kamera ditolak")
            Toast.makeText(this, R.string.toast_izin_kamera, Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.e("onCreate", "ScanQrActivity dibuat pertama kali")

        enableEdgeToEdge()
        binding = ActivityScanQrBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            title = getString(R.string.title_scan_qr)
            setDisplayHomeAsUpEnabled(true)
            setDisplayShowHomeEnabled(true)
            setHomeAsUpIndicator(R.drawable.ic_arrow_back)
        }

        cameraExecutor = Executors.newSingleThreadExecutor()

        // Jika izin sudah ada kamera langsung dibuka, jika belum izin diminta dulu
        if (hasCameraPermission()) {
            startCamera()
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Cek apakah penggunaan kamera sudah diizinkan
    private fun hasCameraPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
    }

    // Tampilkan pratinjau kamera dan analisis tiap frame untuk mencari QR Code
    @androidx.annotation.OptIn(ExperimentalGetImage::class)
    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder().build().apply {
                setSurfaceProvider(binding.previewView.surfaceProvider)
            }

            val imageAnalyzer = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .apply {
                    setAnalyzer(cameraExecutor) { imageProxy ->
                        val mediaImage = imageProxy.image ?: return@setAnalyzer imageProxy.close()
                        val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)

                        scanner.process(image)
                            .addOnSuccessListener { barcodes ->
                                if (barcodes.isNotEmpty() && !sudahTerbaca) {
                                    val rawValue = barcodes[0].rawValue ?: ""
                                    runOnUiThread {
                                        bukaProduk(rawValue)
                                    }
                                }
                            }
                            .addOnCompleteListener { imageProxy.close() }
                    }
                }

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageAnalyzer)
                Log.e("Scan QR", "Kamera dimulai")
            } catch (e: Exception) {
                Log.e("Scan QR", "Gagal mulai kamera", e)
            }
        }, ContextCompat.getMainExecutor(this))
    }

    // Cocokkan isi QR dengan ID produk, jika cocok buka detail produknya
    private fun bukaProduk(rawValue: String) {
        if (sudahTerbaca) return

        val produk = DataProduk.cariDariId(this, rawValue)
        if (produk == null) {
            Log.e("Scan QR", "QR tidak dikenal: $rawValue")
            binding.textHasilScan.text = getString(R.string.scan_bukan_produk)
            return
        }

        sudahTerbaca = true
        Log.e("Scan QR", "QR terbaca: $rawValue, produk: ${produk.nama}")
        binding.textHasilScan.text = getString(R.string.fmt_scan_hasil, produk.nama)

        // Data dikirim dengan key yang sama seperti dari Beranda
        val intent = Intent(this, SnackDetailActivity::class.java)
        intent.putExtra("nama", produk.nama)
        intent.putExtra("deskripsi", produk.deskripsi)
        intent.putExtra("gambar", produk.gambar)
        intent.putExtra("takaran", produk.takaran)
        intent.putExtra("energi", produk.energi)
        intent.putExtra("lemak", produk.lemak)
        intent.putExtra("protein", produk.protein)
        intent.putExtra("karbo", produk.karbo)
        intent.putExtra("gula", produk.gula)
        intent.putExtra("natrium", produk.natrium)
        startActivity(intent)
        finish()
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                onBackPressedDispatcher.onBackPressed()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    // Matikan scanner dan executor agar tidak bocor
    override fun onDestroy() {
        super.onDestroy()
        scanner.close()
        cameraExecutor.shutdown()
        Log.e("onDestroy", "ScanQrActivity dihapus dari stack")
    }
}
