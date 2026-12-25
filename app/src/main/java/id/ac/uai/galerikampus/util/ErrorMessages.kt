package id.ac.uai.galerikampus.util

import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/** Mengubah exception teknis menjadi pesan yang bisa dipahami pengguna. */
fun Throwable.toUserMessage(): String = when (this) {
    is UnknownHostException -> "Tidak ada koneksi internet. Periksa jaringan lalu coba lagi."
    is SocketTimeoutException -> "Koneksi lambat (timeout). Coba lagi."
    is IOException -> "Gangguan jaringan. Coba lagi."
    is HttpException -> "Server merespons dengan kode ${code()}. Coba lagi nanti."
    else -> "Terjadi kesalahan: ${message ?: this::class.java.simpleName}"
}
