package ir.jacktransfer.app

import android.app.Activity
import android.content.ContentValues
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import kotlin.concurrent.thread

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var hostInput: EditText
    @Volatile private var server: ServerSocket? = null
    private val port = 8988

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 36, 28, 24)
            gravity = Gravity.CENTER_HORIZONTAL
        }
        val title = TextView(this).apply {
            text = "Jack Transfer"
            textSize = 28f
            gravity = Gravity.CENTER
        }
        val intro = TextView(this).apply {
            text = "انتقال مستقیم فایل بدون اینترنت\nهر دو گوشی را به یک وای‌فای یا هات‌اسپات وصل کن."
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(0, 18, 0, 18)
        }
        hostInput = EditText(this).apply {
            hint = "IP گوشی دریافت‌کننده؛ مثل 192.168.43.1"
            setSingleLine(true)
            inputType =  android.text.InputType.TYPE_CLASS_TEXT
        }
        val send = Button(this).apply {
            text = "انتخاب فایل و ارسال"
            setOnClickListener {
                if (hostInput.text.toString().trim().isEmpty()) {
                    status.text = "اول IP گوشی دریافت‌کننده را وارد کن."
                } else {
                    val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                        type = "*/*"
                        addCategory(Intent.CATEGORY_OPENABLE)
                    }
                    startActivityForResult(intent, 10)
                }
            }
        }
        val receive = Button(this).apply {
            text = "روشن‌کردن دریافت فایل"
            setOnClickListener { startReceiver() }
        }
        status = TextView(this).apply {
            text = "آماده"
            textSize = 15f
            gravity = Gravity.CENTER
            setPadding(0, 20, 0, 0)
        }
        root.addView(title)
        root.addView(intro)
        root.addView(hostInput)
        root.addView(send)
        root.addView(receive)
        root.addView(status)
        setContentView(root)
    }

    private fun startReceiver() {
        if (server != null) {
            status.text = "دریافت‌کننده از قبل روشن است."
            return
        }
        thread(name = "jack-transfer-server") {
            try {
                val listening = ServerSocket(port)
                server = listening
                val ip = localIpv4()
                runOnUiThread {
                    status.text = "آماده دریافت\nIP این گوشی: $ip\nپورت: $port\nدر گوشی فرستنده این IP را وارد کن."
                }
                val client = listening.accept()
                client.use { socket ->
                    socket.soTimeout = 120000
                    val input = DataInputStream(BufferedInputStream(socket.getInputStream()))
                    val name = sanitize(input.readUTF())
                    val size = input.readLong()
                    if (size < 0L) throw IllegalArgumentException("اندازه فایل نامعتبر است")
                    val resolver = contentResolver
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, name)
                        put(MediaStore.Downloads.MIME_TYPE, "application/octet-stream")
                        put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/JackTransfer")
                        put(MediaStore.Downloads.IS_PENDING, 1)
                    }
                    val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                        ?: throw IllegalStateException("ساخت فایل مقصد ناموفق بود")
                    try {
                        resolver.openOutputStream(uri)?.use { output ->
                            val buffer = ByteArray(64 * 1024)
                            var remaining = size
                            while (remaining > 0) {
                                val count = input.read(buffer, 0, minOf(buffer.size.toLong(), remaining).toInt())
                                if (count < 0) throw java.io.EOFException("انتقال ناقص بود")
                                output.write(buffer, 0, count)
                                remaining -= count
                            }
                            output.flush()
                        } ?: throw IllegalStateException("نوشتن فایل ممکن نشد")
                        val done = ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }
                        resolver.update(uri, done, null, null)
                        runOnUiThread { status.text = "دریافت کامل شد: $name\nپوشه Downloads/JackTransfer" }
                    } catch (e: Exception) {
                        resolver.delete(uri, null, null)
                        throw e
                    }
                }
            } catch (e: Exception) {
                runOnUiThread { status.text = "خطای دریافت: ${e.localizedMessage ?: "نامشخص"}" }
            } finally {
                try { server?.close() } catch (_: Exception) {}
                server = null
            }
        }
    }

    private fun sendFile(uri: Uri) {
        val host = hostInput.text.toString().trim()
        thread(name = "jack-transfer-send") {
            try {
                val name = queryName(uri)
                val size = contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
                if (size < 0) throw IllegalStateException("خواندن اندازه فایل ممکن نشد")
                runOnUiThread { status.text = "در حال اتصال به $host ..." }
                Socket(host, port).use { socket ->
                    socket.soTimeout = 120000
                    val output = DataOutputStream(BufferedOutputStream(socket.getOutputStream()))
                    output.writeUTF(name)
                    output.writeLong(size)
                    contentResolver.openInputStream(uri)?.use { input ->
                        val buffer = ByteArray(64 * 1024)
                        var sent = 0L
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            output.write(buffer, 0, count)
                            sent += count
                            val percent = if (size == 0L) 100 else (sent * 100 / size).toInt()
                            runOnUiThread { status.text = "در حال ارسال $name\n$percent٪" }
                        }
                        output.flush()
                    } ?: throw IllegalStateException("بازکردن فایل ممکن نشد")
                }
                runOnUiThread { status.text = "ارسال کامل شد: $name" }
            } catch (e: Exception) {
                runOnUiThread { status.text = "خطای ارسال: ${e.localizedMessage ?: "نامشخص"}" }
            }
        }
    }

    private fun queryName(uri: Uri): String {
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) return it.getString(0) ?: "received_file"
        }
        return "received_file"
    }

    private fun sanitize(value: String): String {
        val cleaned = value.substringAfterLast('/').substringAfterLast('\\').filter { it.isLetterOrDigit() || it in "._- ()" }
        return cleaned.take(120).ifBlank { "received_file" }
    }

    private fun localIpv4(): String {
        return try {
            NetworkInterface.getNetworkInterfaces().toList()
                .flatMap { it.inetAddresses.toList() }
                .firstOrNull { !it.isLoopbackAddress && it is Inet4Address }
                ?.hostAddress ?: "IP پیدا نشد؛ وای‌فای/هات‌اسپات را بررسی کن"
        } catch (_: Exception) { "IP پیدا نشد" }
    }

    @Deprecated("Deprecated in Android API")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 10 && resultCode == RESULT_OK) {
            data?.data?.let { sendFile(it) }
        }
    }

    override fun onDestroy() {
        try { server?.close() } catch (_: Exception) {}
        server = null
        super.onDestroy()
    }
}
