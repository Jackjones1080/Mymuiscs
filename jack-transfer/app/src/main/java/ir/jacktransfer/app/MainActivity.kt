package ir.jacktransfer.app

import android.app.Activity
import android.content.Intent
import android.net.wifi.WifiManager
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var status: TextView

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
        status = TextView(this).apply {
            text = "انتقال مستقیم فایل بین دو گوشی"
            textSize = 17f
            gravity = Gravity.CENTER
            setPadding(0, 28, 0, 28)
        }
        val send = Button(this).apply {
            text = "انتخاب فایل برای ارسال"
            setOnClickListener {
                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    type = "*/*"
                    addCategory(Intent.CATEGORY_OPENABLE)
                }
                startActivityForResult(intent, 10)
            }
        }
        val receive = Button(this).apply {
            text = "راهنمای دریافت فایل"
            setOnClickListener {
                status.text = "برای نسخه آزمایشی، هر دو گوشی باید به یک هات‌اسپات یا وای‌فای متصل باشند. دریافت مستقیم در مرحله بعدی فعال می‌شود."
            }
        }
        root.addView(title)
        root.addView(status)
        root.addView(send)
        root.addView(receive)
        setContentView(root)
    }

    @Deprecated("Deprecated in Android API")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 10 && resultCode == RESULT_OK) {
            status.text = "فایل انتخاب شد: ${data?.data?.lastPathSegment ?: "فایل"}"
        }
    }
}
