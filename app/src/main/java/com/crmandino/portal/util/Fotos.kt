package com.crmandino.portal.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

// Fotos del problema (servicio al cliente): se toman con la cámara o se eligen de la galería,
// se reducen a máximo 1600 px y se guardan como JPEG (la API acepta hasta 5 MB).
object Fotos {

    private fun carpeta(context: Context): File = File(context.filesDir, "fotos").apply { mkdirs() }

    fun nuevoArchivo(context: Context): File = File(carpeta(context), "foto_${System.currentTimeMillis()}.jpg")

    fun uriPara(context: Context, archivo: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.archivos", archivo)

    // Copia la imagen elegida (uri) reduciéndola y la devuelve como archivo JPEG listo para subir.
    fun prepararJpeg(context: Context, origen: Uri): File? = runCatching {
        val opciones = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(origen)?.use { BitmapFactory.decodeStream(it, null, opciones) }
        var muestreo = 1
        while (opciones.outWidth / muestreo > 1600 || opciones.outHeight / muestreo > 1600) muestreo *= 2
        val bitmap = context.contentResolver.openInputStream(origen)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = muestreo })
        } ?: return null
        val destino = nuevoArchivo(context)
        FileOutputStream(destino).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 82, it) }
        bitmap.recycle()
        destino
    }.getOrNull()
}
