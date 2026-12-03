package ir.jacktransfer.app

import android.app.Activity
import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.integration.android.IntentIntegrator
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.EOFException
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.security.SecureRandom
import java.util.Collections
import kotlin.concurrent.thread

class MainActivity : Activity() {
    companion object {
        private const val PORT = 8988
        private const val PROTOCOL = "JACKTRANSFER"
        private const val VERSION = 1
        private const val PICK_FILES = 100
        private const val SCAN_QR = 201
        private const val MAX_FILES = 100
    }

    private lateinit var status: TextView
    private lateinit var hostInput: EditText
    private lateinit var pinInput: EditText
    private lateinit var qrImage: ImageView
    private lateinit var progress: ProgressBar
    @Volatile private var serverSocket: ServerSocket? = null
    @Volatile private var receiverPin: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 28, 24, 28)
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        fun text(value: String, size: Float = 16f, bold: Boolean = false): TextView =
            TextView(this).apply {
                text = value
                textSize = size
                gravity = Gravity.CENTER
                if (bold) setTypeface(null, android.graphics.Typeface.BOLD)
                setPadding(4, 10, 4, 10)
            }
        fun button(value: String, action: () -> Unit) = Button(this).apply {
            text = value
            isAllCaps = false
            setOnClickListener { action() }
        }
        fun add(view: View, top: Int = 6) {
            page.addView(view, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = top })
        }

        add(text("Jack Transfer", 28f, true), 0)
        add(text("انتقال مستقیم فایل بین دو گوشی؛ بدون اینترنت\nهر دو گوشی باید به یک وای‌فای یا هات‌اسپات وصل باشند.", 15f))
        add(button("۱) دریافت فایل در این گوشی") { startReceiver() })
        add(button("خاموش‌کردن حالت دریافت") { stopReceiver() })
        qrImage = ImageView(this).apply {
            adjustViewBounds = true
            scaleType = ImageView.ScaleType.FIT_CENTER
            visibility = View.GONE
            setBackgroundColor(android.graphics.Color.WHITE)
            setPadding(18, 18, 18, 18)
        }
        add(qrImage)
        add(text("۲) ارسال فایل به گوشی دیگر", 20f, true))
        hostInput = EditText(this).apply {
            hint = "IP گوشی دریافت‌کننده"
            setSingleLine(true)
            inputType = android.text.InputType.TYPE_CLASS_TEXT
            textDirection = View.TEXT_DIRECTION_LTR
        }
        add(hostInput)
        pinInput = EditText(this).apply {
            hint = "کد ۶ رقمی نمایش‌داده‌شده در گوشی گیرنده"
            setSingleLine(true)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            textDirection = View.TEXT_DIRECTION_LTR
        }
        add(pinInput)
        add(button("اسکن QR گوشی دریافت‌کننده") { scanQr() })
        add(button("انتخاب چند فایل و ارسال") { chooseFiles() })
        progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = 0
        }
        add(progress)
        status = text("آماده؛ ابتدا در گوشی گیرنده دکمه دریافت را بزن.", 15f)
        add(status)
        add(text("فایل‌های دریافتی در پوشه Downloads/JackTransfer ذخیره می‌شوند. هنگام انتقال برنامه را باز نگه دار.", 13f))
        val scroll = ScrollView(this).apply { addView(page) }
        setContentView(scroll)
    }

    private fun startReceiver() {
        if (serverSocket != null) {
            status.text = "حالت دریافت از قبل روشن است."
            return
        }
        val pin = (100000 + SecureRandom().nextInt(900000)).toString()
        receiverPin = pin
        status.text = "در حال آماده‌سازی دریافت..."
        qrImage.visibility = View.GONE
        thread(name = "jack-transfer-server") {
            try {
                val listening = ServerSocket(PORT)
                serverSocket = listening
                val ip = localIpv4()
                val qrPayload = Uri.Builder()
                    .scheme("jacktransfer").authority("connect")
                    .appendQueryParameter("ip", ip)
                    .appendQueryParameter("port", PORT.toString())
                    .appendQueryParameter("pin", pin)
                    .build().toString()
                val qr = makeQr(qrPayload)
                runOnUiThread {
                    qrImage.setImageBitmap(qr)
                    qrImage.visibility = View.VISIBLE
                    status.text = "آماده دریافت فایل\nIP این گوشی: $ip\nکد اتصال: $pin\nگوشی فرستنده QR را اسکن کند یا IP و کد را دستی وارد کند."
                }
                listening.accept().use { socket ->
                    socket.tcpNoDelay = true
                    val input = DataInputStream(BufferedInputStream(socket.getInputStream()))
                    val output = DataOutputStream(BufferedOutputStream(socket.getOutputStream()))
                    val magic = input.readUTF()
                    val version = input.readInt()
                    val suppliedPin = input.readUTF()
                    val count = input.readInt()
                    if (magic != PROTOCOL || version != VERSION || suppliedPin != receiverPin || count !in 1..MAX_FILES) {
                        output.writeBoolean(false)
                        output.writeUTF("کد اتصال یا اطلاعات ارسال معتبر نیست.")
                        output.flush()
                        throw SecurityException("کد اتصال اشتباه است یا اطلاعات فایل معتبر نیست.")
                    }
                    output.writeBoolean(true)
                    output.writeUTF("OK")
                    output.flush()
                    receiveFiles(input, count)
                }
            } catch (e: Exception) {
                if (serverSocket != null) {
                    runOnUiThread { status.text = "دریافت متوقف شد: ${e.localizedMessage ?: "ارتباط قطع شد"}" }
                }
            } finally {
                try { serverSocket?.close() } catch (_: Exception) {}
                serverSocket = null
                receiverPin = null
            }
        }
    }

    private fun receiveFiles(input: DataInputStream, count: Int) {
        for (index in 1..count) {
            val name = safeName(input.readUTF())
            val size = input.readLong()
            if (size < 0L) throw IllegalArgumentException("اندازه فایل نامعتبر است")
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, name)
                put(MediaStore.Downloads.MIME_TYPE, mimeFor(name))
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/JackTransfer")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("ساخت فایل مقصد ناموفق بود")
            try {
                contentResolver.openOutputStream(uri)?.use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var remaining = size
                    var received = 0L
                    var lastTime = System.currentTimeMillis()
                    var lastBytes = 0L
                    while (remaining > 0L) {
                        val amount = minOf(buffer.size.toLong(), remaining).toInt()
                        input.readFully(buffer, 0, amount)
                        output.write(buffer, 0, amount)
                        remaining -= amount
                        received += amount
                        val now = System.currentTimeMillis()
                        if (now - lastTime >= 500 || remaining == 0L) {
                            val percent = if (size == 0L) 100 else (received * 100 / size).toInt()
                            val speed = if (now == lastTime) 0L else ((received - lastBytes) * 1000L / (now - lastTime))
                            runOnUiThread {
                                progress.progress = percent
                                status.text = "دریافت فایل $index از $count: $name\n$percent٪  |  ${formatSpeed(speed)}"
                            }
                            lastTime = now
                            lastBytes = received
                        }
                    }
                    output.flush()
                } ?: throw IllegalStateException("نوشتن فایل ممکن نشد")
                contentResolver.update(uri, ContentValues().apply {
                    put(MediaStore.Downloads.IS_PENDING, 0)
                }, null, null)
            } catch (e: Exception) {
                contentResolver.delete(uri, null, null)
                throw e
            }
        }
        runOnUiThread {
            progress.progress = 100
            status.text = "همه فایل‌ها با موفقیت دریافت شدند.\nپوشه: Downloads/JackTransfer"
            Toast.makeText(this, "دریافت کامل شد", Toast.LENGTH_LONG).show()
        }
    }

    private fun chooseFiles() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            type = "*/*"
            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
            addCategory(Intent.CATEGORY_OPENABLE)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivityForResult(intent, PICK_FILES)
    }

    private fun scanQr() {
        try {
            IntentIntegrator(this).apply {
                setRequestCode(SCAN_QR)
                setDesiredBarcodeFormats(IntentIntegrator.QR_CODE)
                setPrompt("QR گوشی دریافت‌کننده را اسکن کن")
                setBeepEnabled(false)
                setOrientationLocked(false)
            }.initiateScan()
        } catch (e: Exception) {
            status.text = "بازکردن اسکنر ممکن نشد: ${e.localizedMessage}"
        }
    }

    private fun sendFiles(uris: List<Uri>) {
        val host = hostInput.text.toString().trim()
        val pin = pinInput.text.toString().trim()
        if (host.isBlank() || pin.length != 6) {
            status.text = "IP گوشی گیرنده و کد ۶ رقمی را وارد کن یا QR را اسکن کن."
            return
        }
        if (uris.isEmpty() || uris.size > MAX_FILES) {
            status.text = "تعداد فایل‌ها باید بین ۱ تا $MAX_FILES باشد."
            return
        }
        progress.progress = 0
        thread(name = "jack-transfer-send") {
            try {
                val files = uris.map { uri ->
                    val name = queryName(uri)
                    val size = querySize(uri)
                    if (size < 0L) throw IllegalStateException("اندازه فایل «$name» از فایل‌ساز گوشی قابل خواندن نیست.")
                    Triple(uri, name, size)
                }
                runOnUiThread { status.text = "در حال اتصال به گوشی گیرنده..." }
                Socket().use { socket ->
                    socket.connect(java.net.InetSocketAddress(host, PORT), 15000)
                    socket.tcpNoDelay = true
                    val output = DataOutputStream(BufferedOutputStream(socket.getOutputStream()))
                    val input = DataInputStream(BufferedInputStream(socket.getInputStream()))
                    output.writeUTF(PROTOCOL)
                    output.writeInt(VERSION)
                    output.writeUTF(pin)
                    output.writeInt(files.size)
                    output.flush()
                    val accepted = input.readBoolean()
                    val message = input.readUTF()
                    if (!accepted) throw SecurityException(message)
                    var totalSent = 0L
                    val totalSize = files.sumOf { it.third }.coerceAtLeast(1L)
                    files.forEachIndexed { index, file ->
                        val (uri, name, size) = file
                        output.writeUTF(name)
                        output.writeLong(size)
                        contentResolver.openInputStream(uri)?.use { stream ->
                            val buffer = ByteArray(64 * 1024)
                            var fileSent = 0L
                            var lastTime = System.currentTimeMillis()
                            var lastBytes = 0L
                            while (fileSent < size) {
                                val wanted = minOf(buffer.size.toLong(), size - fileSent).toInt()
                                val read = stream.read(buffer, 0, wanted)
                                if (read < 0) throw EOFException("فایل هنگام خواندن کوتاه شد: $name")
                                output.write(buffer, 0, read)
                                fileSent += read
                                totalSent += read
                                val now = System.currentTimeMillis()
                                if (now - lastTime >= 500 || fileSent == size) {
                                    val percent = (totalSent * 100 / totalSize).toInt()
                                    val speed = if (now == lastTime) 0L else ((totalSent - lastBytes) * 1000L / (now - lastTime))
                                    runOnUiThread {
                                        progress.progress = percent
                                        status.text = "ارسال فایل ${index + 1} از ${files.size}: $name\n$percent٪  |  ${formatSpeed(speed)}"
                                    }
                                    lastTime = now
                                    lastBytes = totalSent
                                }
                            }
                        } ?: throw IllegalStateException("بازکردن فایل ممکن نشد: $name")
                    }
                    output.flush()
                }
                runOnUiThread {
                    progress.progress = 100
                    status.text = "ارسال همه فایل‌ها کامل شد."
                    Toast.makeText(this, "ارسال کامل شد", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                runOnUiThread { status.text = "خطای ارسال: ${e.localizedMessage ?: "نامشخص"}" }
            }
        }
    }

    private fun queryName(uri: Uri): String {
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) return it.getString(0) ?: "file"
        }
        return "file"
    }

    private fun querySize(uri: Uri): Long {
        contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use {
            if (it.moveToFirst() && !it.isNull(0)) return it.getLong(0)
        }
        return try { contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L }
        catch (_: Exception) { -1L }
    }

    private fun safeName(value: String): String {
        val cleaned = value.substringAfterLast('/').substringAfterLast('\\')
            .filter { it.isLetterOrDigit() || it in "._- ()" }
            .take(120)
        return cleaned.ifBlank { "received_file" }
    }

    private fun mimeFor(name: String): String =
        android.webkit.MimeTypeMap.getSingleton()
            .getMimeTypeFromExtension(name.substringAfterLast('.', "").lowercase())
            ?: "application/octet-stream"

    private fun localIpv4(): String {
        return try {
            val interfaces = Collections.list(NetworkInterface.getNetworkInterfaces())
                .filter { it.isUp && !it.isLoopback }
                .sortedBy { if (it.name.lowercase().contains("wlan") || it.name.lowercase().contains("ap")) 0 else 1 }
            interfaces.asSequence()
                .flatMap { Collections.list(it.inetAddresses).asSequence() }
                .firstOrNull { !it.isLoopbackAddress && it is Inet4Address }
                ?.hostAddress ?: "IP پیدا نشد"
        } catch (_: Exception) { "IP پیدا نشد" }
    }

    private fun makeQr(value: String): Bitmap {
        val matrix = QRCodeWriter().encode(value, BarcodeFormat.QR_CODE, 640, 640)
        val pixels = IntArray(640 * 640)
        for (y in 0 until 640) for (x in 0 until 640) {
            pixels[y * 640 + x] = if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE
        }
        return Bitmap.createBitmap(pixels, 640, 640, Bitmap.Config.ARGB_8888)
    }

    private fun formatSpeed(bytesPerSecond: Long): String {
        val kb = bytesPerSecond / 1024.0
        return if (kb >= 1024) String.format("%.1f MB/s", kb / 1024) else String.format("%.0f KB/s", kb)
    }

    private fun stopReceiver() {
        try { serverSocket?.close() } catch (_: Exception) {}
        serverSocket = null
        receiverPin = null
        qrImage.visibility = View.GONE
        status.text = "حالت دریافت خاموش شد."
    }

    @Deprecated("Deprecated in Android API")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == SCAN_QR) {
            val result = IntentIntegrator.parseActivityResult(requestCode, resultCode, data)
            val contents = result?.contents
            if (resultCode == RESULT_OK && !contents.isNullOrBlank()) {
                try {
                    val parsed = Uri.parse(contents)
                    if (parsed.scheme != "jacktransfer") throw IllegalArgumentException("این QR مربوط به Jack Transfer نیست.")
                    hostInput.setText(parsed.getQueryParameter("ip") ?: "")
                    pinInput.setText(parsed.getQueryParameter("pin") ?: "")
                    status.text = "اطلاعات اتصال از QR دریافت شد؛ حالا فایل‌ها را انتخاب و ارسال کن."
                } catch (e: Exception) {
                    status.text = "QR معتبر نیست: ${e.localizedMessage}"
                }
            }
            return
        }
        if (requestCode == PICK_FILES && resultCode == RESULT_OK && data != null) {
            val selected = mutableListOf<Uri>()
            data.clipData?.let { clip ->
                for (i in 0 until clip.itemCount) selected.add(clip.getItemAt(i).uri)
            }
            if (selected.isEmpty()) data.data?.let { selected.add(it) }
            if (selected.isNotEmpty()) sendFiles(selected.distinct())
        }
    }

    override fun onDestroy() {
        try { serverSocket?.close() } catch (_: Exception) {}
        serverSocket = null
        super.onDestroy()
    }
}
