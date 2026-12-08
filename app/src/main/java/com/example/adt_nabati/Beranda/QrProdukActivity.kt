package com.example.adt_nabati.Beranda

import android.graphics.Bitmap
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.view.MenuItem
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.adt_nabati.R
import com.example.adt_nabati.databinding.ActivityQrProdukBinding
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter

class QrProdukActivity : AppCompatActivity() {

    private lateinit var binding: ActivityQrProdukBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.e("onCreate", "QrProdukActivity dibuat pertama kali")

        enableEdgeToEdge()
        binding = ActivityQrProdukBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            title = getString(R.string.title_qr_produk)
            setDisplayHomeAsUpEnabled(true)
            setDisplayShowHomeEnabled(true)
            setHomeAsUpIndicator(R.drawable.ic_arrow_back)
        }

        // Nama produk dikirim dari SnackDetailActivity, ID-nya dicari di DataProduk
        val nama = intent.getStringExtra("nama") ?: ""
        val idProduk = DataProduk.cariIdDariNama(this, nama)
        Log.e("QR Produk", "Produk: $nama, ID: $idProduk")

        if (idProduk == null) {
            Toast.makeText(this, R.string.toast_qr_gagal, Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        binding.textNamaProduk.text = nama
        binding.textIdProduk.text = getString(R.string.fmt_id_produk, idProduk)

        // Isi QR Code hanya ID produk
        binding.imgQr.setImageBitmap(createQR(idProduk))
        Log.e("QR Produk", "QR Code dibuat dengan isi $idProduk")
    }

    // Ubah teks menjadi gambar QR Code 500 x 500 piksel dengan ZXing
    private fun createQR(text: String): Bitmap {
        val writer = QRCodeWriter()
        val matrix = writer.encode(
            text,
            BarcodeFormat.QR_CODE,
            500,
            500,
            mapOf(EncodeHintType.CHARACTER_SET to "UTF-8")
        )
        return Bitmap.createBitmap(500, 500, Bitmap.Config.RGB_565).apply {
            for (x in 0 until 500) {
                for (y in 0 until 500) {
                    setPixel(x, y, if (matrix.get(x, y)) Color.BLACK else Color.WHITE)
                }
            }
        }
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

    override fun onDestroy() {
        super.onDestroy()
        Log.e("onDestroy", "QrProdukActivity dihapus dari stack")
    }
}
