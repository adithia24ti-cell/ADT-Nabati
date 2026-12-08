package com.example.adt_nabati.Beranda

import android.content.Context
import com.example.adt_nabati.R

// Daftar produk beserta ID untuk QR Code, urutannya sama dengan data di Beranda dan Katalog
object DataProduk {

    // Awalan ID agar QR milik aplikasi lain bisa dikenali dan ditolak
    const val AWALAN_ID = "NBT-"

    fun semua(context: Context): List<ProdukModel> {
        return listOf(
            ProdukModel(context.getString(R.string.nama_richeese), context.getString(R.string.desc_richeese),
                R.drawable.nabati_richeese, context.getString(R.string.chip_keju), 37, 190, 10, 2, 24, 11, 70),
            ProdukModel(context.getString(R.string.nama_richoco), context.getString(R.string.desc_richoco),
                R.drawable.nabati_richoco, context.getString(R.string.chip_cokelat), 37, 185, 10, 2, 23, 12, 55),
            ProdukModel(context.getString(R.string.nama_rolls), context.getString(R.string.desc_rolls),
                R.drawable.nabati_rolls, context.getString(R.string.chip_keju), 33, 170, 9, 2, 21, 10, 65)
        )
    }

    // ID dibuat dari urutan produk: NBT-001, NBT-002, NBT-003
    private fun buatId(urutan: Int): String {
        return AWALAN_ID + String.format("%03d", urutan + 1)
    }

    // Cari ID produk dari namanya, null jika produk tidak ada
    fun cariIdDariNama(context: Context, nama: String): String? {
        val daftar = semua(context)
        for (i in daftar.indices) {
            if (daftar[i].nama == nama) {
                return buatId(i)
            }
        }
        return null
    }

    // Cari produk dari ID hasil scan, null jika ID tidak dikenal
    fun cariDariId(context: Context, id: String): ProdukModel? {
        val daftar = semua(context)
        for (i in daftar.indices) {
            if (buatId(i) == id) {
                return daftar[i]
            }
        }
        return null
    }
}
