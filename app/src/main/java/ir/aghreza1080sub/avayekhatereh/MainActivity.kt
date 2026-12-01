package ir.aghreza1080sub.avayekhatereh

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken

data class Station(val name: String, val detail: String, val url: String, val category: String)
data class Track(val title: String, val artist: String)

class MainActivity : AppCompatActivity() {
    private var controller: MediaController? = null
    private lateinit var nowPlaying: TextView
    private lateinit var playPause: Button
    private lateinit var body: LinearLayout
    private lateinit var search: EditText
    private var page = "خانه"
    private var query = ""
    private var category = "همه"

    private val categories = listOf("همه", "پاپ و هیت فارسی", "رپ و زیرزمینی", "موسیقی سنتی", "شوتی و لاتی", "ریمیکس", "خاطرات و دوران طلایی", "هایده", "معین", "ابی", "داریوش", "گوگوش", "Golden Era", "Khaterat", "Sofreh Khooneh")
    private val stations = listOf(
        Station("رادیو ناواهنگ", "پاپ و موسیقی سنتی", "https://navairan.com/;stream.nsv", "موسیقی سنتی"),
        Station("رادیو سیمرغ – موسیقی و فرهنگی", "رادیو سیمرغ", "https://stream.zeno.fm/jl8n7thgcdftv", "خاطرات و دوران طلایی"),
        Station("رادیو سیمرغ – موسیقی اصیل ایرانی", "موسیقی ایرانی", "https://stream.zeno.fm/9svfnobkrxrvv", "موسیقی سنتی"),
        Station("رادیو گچساران", "موسیقی و برنامه‌های فارسی", "https://radio.gachsaran.org/gach", "پاپ و هیت فارسی"),
        Station("رادیو شادی", "موسیقی فارسی", "https://streamdb6web.securenetsystems.net/cirrusencore/SHADI", "پاپ و هیت فارسی"),
        Station("رادیو ملودی ایران", "موسیقی فارسی", "https://global.citrus3.com:8234/stream", "خاطرات و دوران طلایی"),
        Station("رادیو گُدونیا", "موسیقی فارسی", "https://stream.zeno.fm/v5kxmagseg0uv", "ریمیکس"),
        Station("رادیو مژده", "موسیقی و گفتار فارسی", "https://ic2326.c1261.fastserv.com/rm128", "خاطرات و دوران طلایی")
    )
    // Titles below are the tracks explicitly named in previous messages; individual audio files were not available.
    private val tracks = listOf(
        Track("دستای تو", "داریوش"), Track("مرداب", "گوگوش"), Track("سوغاتی", "هایده"),
        Track("اگه یه روز", "فرامرز اصلانی"), Track("گل یخ", "کوروش یغمایی"),
        Track("پوست شیر", "ابی"), Track("جمعه", "فرهاد"), Track("بیا بنویسیم", "مهستی")
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(17,24,39)
        window.navigationBarColor = Color.rgb(11,16,32)
        buildUi()
        connectPlayer()
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16),dp(20),dp(16),dp(10))
            setBackgroundColor(Color.rgb(11,16,32))
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        root.addView(TextView(this).apply {
            text="آوای خاطره"; textSize=29f; gravity=Gravity.CENTER
            setTextColor(Color.WHITE); typeface=Typeface.DEFAULT_BOLD
        }, lp())
        root.addView(TextView(this).apply {
            text="ترانه‌های ماندگار، رادیوهای فارسی و خاطرات موسیقی"
            textSize=13f; gravity=Gravity.CENTER; setTextColor(Color.rgb(217,164,65))
            setPadding(0,dp(5),0,dp(12))
        },lp())

        val playerBox = LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL; gravity=Gravity.CENTER
            setPadding(dp(12),dp(10),dp(12),dp(10)); background=round(Color.rgb(24,32,52),18)
        }
        nowPlaying=TextView(this).apply {
            text="یک ایستگاه رادیویی را انتخاب کنید"; textSize=16f
            gravity=Gravity.CENTER; setTextColor(Color.WHITE); typeface=Typeface.DEFAULT_BOLD
        }
        playerBox.addView(nowPlaying,lp())
        playPause=Button(this).apply {
            text="ادامه پخش"; isEnabled=false; isAllCaps=false
            setOnClickListener { controller?.let { if(it.isPlaying) it.pause() else it.play() }; refreshButton() }
        }
        playerBox.addView(playPause)
        root.addView(playerBox,lp())

        val tabs=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER; setPadding(0,dp(8),0,dp(6)) }
        listOf("خانه","رادیوها","آهنگ‌ها","دسته‌ها").forEach { p ->
            tabs.addView(Button(this).apply {
                text=p; isAllCaps=false; textSize=12f; setTextColor(Color.WHITE)
                background=round(if(page==p) Color.rgb(145,103,37) else Color.rgb(35,45,68),10)
                setOnClickListener { page=p; render() }
            },LinearLayout.LayoutParams(0,dp(44),1f).apply { marginStart=dp(2); marginEnd=dp(2) })
        }
        root.addView(tabs,lp())

        search=EditText(this).apply {
            hint="جست‌وجوی آهنگ، خواننده یا رادیو…"; setSingleLine(true); textSize=14f
            setTextColor(Color.WHITE); setHintTextColor(Color.LTGRAY)
            setPadding(dp(12),0,dp(12),0); background=round(Color.rgb(29,39,59),12)
            addTextChangedListener(object: android.text.TextWatcher {
                override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int) {}
                override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int) { query=s?.toString()?.trim().orEmpty(); render() }
                override fun afterTextChanged(s:android.text.Editable?) {}
            })
        }
        root.addView(search,LinearLayout.LayoutParams(-1,dp(46)).apply { bottomMargin=dp(8) })
        val scroll=ScrollView(this)
        body=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL }
        scroll.addView(body)
        root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        root.addView(TextView(this).apply {
            text="پخش پس‌زمینه با کنترل اعلان و صفحه‌قفل"; textSize=11f
            gravity=Gravity.CENTER; setTextColor(Color.GRAY); setPadding(0,dp(7),0,0)
        },lp())
        setContentView(root)
        render()
    }

    private fun render() {
        body.removeAllViews()
        when(page) {
            "خانه" -> {
                heading("به آوای خاطره خوش آمدید")
                note("رادیوهای فارسی، آهنگ‌های خاطره‌انگیز و دسته‌بندی‌های موسیقی در یک برنامه.")
                action("رفتن به رادیوها","رادیوها")
                action("دیدن آهنگ‌های خاطره‌انگیز","آهنگ‌ها")
                action("مشاهده سبک‌ها و دسته‌ها","دسته‌ها")
                heading("رادیوهای منتخب")
                stations.take(4).forEach { stationCard(it) }
            }
            "رادیوها" -> {
                heading("ایستگاه‌های رادیویی")
                note("ایستگاه‌های دارای نشانی پخش مستقیم ثبت‌شده در پروژه:")
                val filtered=stations.filter { matches(it.name+" "+it.detail+" "+it.category) && (category=="همه" || it.category==category) }
                filtered.forEach { stationCard(it) }
                if(filtered.isEmpty()) note("ایستگاهی با این جست‌وجو یا دسته پیدا نشد.")
            }
            "آهنگ‌ها" -> {
                heading("آهنگ‌های خاطره‌انگیز")
                note("جست‌وجو بر اساس عنوان یا خواننده. برای این عنوان‌ها فایل صوتی مستقل در اطلاعات قبلی سایت در دسترس نبود.")
                val filtered=tracks.filter { matches(it.title+" "+it.artist) }
                filtered.forEach { t ->
                    val box=card()
                    box.addView(TextView(this).apply {
                        text="♫  "+t.title+"\n"+t.artist; textSize=16f
                        setTextColor(Color.WHITE); setPadding(dp(12),dp(10),dp(12),dp(10))
                    },lp())
                    body.addView(box,itemLp())
                }
                if(filtered.isEmpty()) note("آهنگی پیدا نشد.")
            }
            else -> {
                heading("دسته‌بندی‌های موسیقی")
                note("یک دسته را انتخاب کنید تا رادیوهای مرتبط نمایش داده شوند.")
                categories.forEach { c ->
                    body.addView(Button(this).apply {
                        text=if(category==c) "✓  "+c else c
                        isAllCaps=false; setTextColor(Color.WHITE)
                        background=round(if(category==c) Color.rgb(145,103,37) else Color.rgb(35,45,68),12)
                        setOnClickListener { category=c; page="رادیوها"; render() }
                    },itemLp())
                }
            }
        }
    }

    private fun matches(s:String)=query.isBlank() || s.contains(query,ignoreCase=true)
    private fun heading(s:String) { body.addView(TextView(this).apply {
        text=s; textSize=19f; typeface=Typeface.DEFAULT_BOLD
        setTextColor(Color.rgb(244,202,120)); setPadding(0,dp(12),0,dp(8))
    },lp()) }
    private fun note(s:String) { body.addView(TextView(this).apply {
        text=s; textSize=13f; setTextColor(Color.LTGRAY); setPadding(0,dp(4),0,dp(10))
    },lp()) }
    private fun action(s:String,dest:String) { body.addView(Button(this).apply {
        text=s; isAllCaps=false; setOnClickListener { page=dest; render() }
    },itemLp()) }
    private fun stationCard(s:Station) {
        val box=card()
        box.addView(TextView(this).apply {
            text="♫  "+s.name+"\n"+s.detail; textSize=15f
            setTextColor(Color.WHITE); setPadding(dp(10),dp(8),dp(10),dp(4))
        },lp())
        box.addView(Button(this).apply {
            text="پخش این رادیو"; isAllCaps=false; setOnClickListener { playStation(s) }
        })
        body.addView(box,itemLp())
    }
    private fun card()=LinearLayout(this).apply {
        orientation=LinearLayout.VERTICAL; background=round(Color.rgb(24,32,52),16)
        setPadding(dp(7),dp(5),dp(7),dp(5))
    }
    private fun itemLp()=LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=dp(8) }
    private fun lp()=LinearLayout.LayoutParams(-1,-2)

    private fun connectPlayer() {
        val token=SessionToken(this,android.content.ComponentName(this,RadioPlaybackService::class.java))
        val future=MediaController.Builder(this,token).buildAsync()
        future.addListener({
            try { controller=future.get(); playPause.isEnabled=true; refreshButton() }
            catch(_:Exception) { nowPlaying.text="اتصال به پخش‌کننده ناموفق بود" }
        },ContextCompat.getMainExecutor(this))
    }
    private fun playStation(s:Station) {
        val p=controller ?: run { nowPlaying.text="پخش‌کننده در حال آماده‌سازی است…"; return }
        val metadata=MediaMetadata.Builder().setTitle(s.name).setArtist("آوای خاطره · رادیوی فارسی").build()
        p.setMediaItem(MediaItem.Builder().setUri(s.url).setMediaMetadata(metadata).build())
        p.prepare(); p.play(); nowPlaying.text="در حال اتصال به: "+s.name; refreshButton()
    }
    private fun refreshButton() { playPause.text=if(controller?.isPlaying==true) "توقف پخش" else "ادامه پخش" }
    override fun onDestroy() { controller?.release(); controller=null; super.onDestroy() }
    private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
    private fun round(c:Int,r:Int)=GradientDrawable().apply { setColor(c); cornerRadius=dp(r).toFloat() }
}