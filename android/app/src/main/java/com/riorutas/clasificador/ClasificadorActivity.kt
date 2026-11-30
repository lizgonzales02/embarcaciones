package com.riorutas.clasificador

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.asRequestBody
import org.tensorflow.lite.Interpreter
import java.io.File
import java.io.FileOutputStream

class ClasificadorActivity : Activity() {
    private var foto: Bitmap? = null
    private var imageView: ImageView? = null
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(32,32,32,32)
        }
        val image = ImageView(this)
        imageView = image
        val result = TextView(this)
        val pick = Button(this).apply { text = "Elegir foto" }
        val classify = Button(this).apply { text = "Clasificar y guardar en API" }
        pick.setOnClickListener { startActivityForResult(Intent(Intent.ACTION_PICK).apply { type = "image/*" }, 100) }
        classify.setOnClickListener { enviar(imageToFile()) }
        layout.addView(pick); layout.addView(image); layout.addView(classify); layout.addView(result)
        setContentView(layout)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (resultCode == RESULT_OK && requestCode == 100) {
            contentResolver.openInputStream(data!!.data!!)?.use {
                foto = BitmapFactory.decodeStream(it)
                imageView?.setImageBitmap(foto)
            }
        }
    }

    private fun imageToFile(): File {
        val file = File(cacheDir, "foto.jpg")
        FileOutputStream(file).use { foto?.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        return file
    }

    private fun enviar(file: File) {
        val body = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("foto", "foto.jpg", file.asRequestBody("image/jpeg".toMediaType()))
            .addFormDataPart("origen", "android").build()
        val request = Request.Builder().url("http://10.0.2.2:8000/api/clasificaciones/").post(body).build()
        OkHttpClient().newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: java.io.IOException) {}
            override fun onResponse(call: Call, response: Response) {}
        })
    }
}
