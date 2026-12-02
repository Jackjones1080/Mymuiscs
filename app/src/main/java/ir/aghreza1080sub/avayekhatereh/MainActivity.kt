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

data class Station(val id: String, val name: String, val detail: String, val category: String) {
    val url: String get() = "https://atlasbeats.ir/radio/$id.mp3"
}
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

    private val categories = listOf("همه", "پاپ فارسی", "رپ فارسی", "موسیقی سنتی", "ریمیکس", "خاطرات و دوران طلایی", "خوانندگان خاطره‌انگیز", "انتخاب اطلس")
    // These are the 14 stations listed on the user's radio page. Each has a permanent MP3 endpoint.
    private val stations = listOf(
        Station("hayedeh", "رادیو هایده", "آهنگ‌های ماندگار هایده", "خوانندگان خاطره‌انگیز"),
        Station("moein", "رادیو معین", "ترانه‌های معین", "خوانندگان خاطره‌انگیز"),
        Station("ebi", "رادیو ابی", "آهنگ‌های ابی", "خوانندگان خاطره‌انگیز"),
        Station("dariush", "رادیو داریوش", "ترانه‌های داریوش", "خوانندگان خاطره‌انگیز"),
        Station("googoosh", "رادیو گوگوش", "آهنگ‌های گوگوش", "خوانندگان خاطره‌انگیز"),
        Station("khaterat", "خاطرات دهه ۸۰", "پاپ فارسی و خاطره‌انگیز", "خاطرات و دوران طلایی"),
        Station("golden-era", "دوران طلایی موسیقی فارسی", "کلاسیک‌های پاپ فارسی", "خاطرات و دوران طلایی"),
        Station("persian-hits", "گلچین آهنگ‌های فارسی", "هیت‌های فارسی", "پاپ فارسی"),
        Station("persian-pop", "پاپ فارسی", "موسیقی پاپ جدید فارسی", "پاپ فارسی"),
        Station("sofreh-khooneh", "موسیقی سنتی فارسی", "آواز و موسیقی سنتی ایرانی", "موسیقی سنتی"),
        Station("atlas-pick", "انتخاب اطلس", "گزیده موسیقی اطلس", "انتخاب اطلس"),
        Station("persian-rap", "رپ فارسی", "هیپ‌هاپ و رپ فارسی", "رپ فارسی"),
        Station("shooti", "شوتی و لات‌بیس", "ریتم‌های شوتی و لات‌بیس", "ریمیکس"),
        Station("remix-bazaar", "ریمیکس فارسی", "ریمیکس و نسخه‌های متفاوت", "ریمیکس")
    )
    private var selectedStation: Station = stations.first { it.id == "persian-pop" }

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
            text="رادیوهای زنده فارسی · پخش ۲۴ ساعته"
            textSize=13f; gravity=Gravity.CENTER; setTextColor(Color.rgb(217,164,65))
            setPadding(0,dp(5),0,dp(12))
        },lp())

        val playerBox = LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL; gravity=Gravity.CENTER
            setPadding(dp(12),dp(10),dp(12),dp(10)); background=round(Color.rgb(24,32,52),18)
        }
        nowPlaying=TextView(this).apply {
            text="ایستگاه انتخاب‌شده: ${selectedStation.name}"; textSize=16f
            gravity=Gravity.CENTER; setTextColor(Color.WHITE); typeface=Typeface.DEFAULT_BOLD
        }
        playerBox.addView(nowPlaying,lp())
        playPause=Button(this).apply {
            text="پخش رادیوی انتخاب‌شده"; isEnabled=false; isAllCaps=false
            setOnClickListener {
                val p = controller ?: return@setOnClickListener
                if (p.isPlaying) p.pause()
                else if (p.currentMediaItem == null) playStation(selectedStation)
                else p.play()
                refreshButton()
            }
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
                note("۱۴ ایستگاه زنده فارسی؛ پخش مستقیم با امکان ادامه در پس‌زمینه.")
                action("رفتن به رادیوها","رادیوها")
                action("دیدن فهرست آهنگ‌ها","آهنگ‌ها")
                action("مشاهده سبک‌ها و دسته‌ها","دسته‌ها")
                heading("رادیوی منتخب")
                stationCard(selectedStation)
                heading("ایستگاه‌های محبوب")
                stations.filter { it.category=="خوانندگان خاطره‌انگیز" }.take(3).forEach { stationCard(it) }
            }
            "رادیوها" -> {
                heading("۱۴ ایستگاه رادیویی")
                note("برای شروع پخش، روی دکمه هر ایستگاه بزنید.")
                val filtered=stations.filter { matches(it.name+" "+it.detail+" "+it.category) && (category=="همه" || it.category==category) }
                filtered.forEach { stationCard(it) }
                if(filtered.isEmpty()) note("ایستگاهی با این جست‌وجو یا دسته پیدا نشد.")
            }
            "آهنگ‌ها" -> {
                heading("آرشیو آهنگ‌ها")
                note("در سایت فعلی نام آهنگ‌ها دیده می‌شود، اما فایل صوتی جداگانه برای پخش در دسترس نیست. برای شنیدن موسیقی از رادیوهای زنده استفاده کنید.")
                val filtered=tracks.filter { matches(it.title+" "+it.artist) }
                filtered.forEach { t ->
                    val box=card()
                    box.addView(TextView(this).apply {
                        text="♫  "+t.title+"\n"+t.artist+"\nفایل صوتی موجود نیست"; textSize=15f
                        setTextColor(Color.LTGRAY); setPadding(dp(12),dp(10),dp(12),dp(10))
                    },lp())
                    body.addView(box,itemLp())
                }
                if(filtered.isEmpty()) note("آهنگی پیدا نشد.")
            }
            else -> {
                heading("دسته‌بندی‌های موسیقی")
                note("یک دسته را انتخاب کنید تا ایستگاه‌های مرتبط نمایش داده شوند.")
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
            text=if(selectedStation.id==s.id && controller?.isPlaying==true) "در حال پخش" else "پخش این رادیو"
            isAllCaps=false; setOnClickListener { playStation(s) }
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
            try {
                controller=future.get()
                playPause.isEnabled=true
                refreshButton()
                nowPlaying.text="آماده پخش: ${selectedStation.name}"
            } catch(_:Exception) { nowPlaying.text="اتصال به پخش‌کننده ناموفق بود" }
        },ContextCompat.getMainExecutor(this))
    }
    private fun playStation(s:Station) {
        val p=controller ?: run { nowPlaying.text="پخش‌کننده در حال آماده‌سازی است…"; return }
        selectedStation=s
        val metadata=MediaMetadata.Builder().setTitle(s.name).setArtist("آوای خاطره · رادیوی زنده").build()
        p.setMediaItem(MediaItem.Builder().setUri(s.url).setMediaMetadata(metadata).build())
        p.prepare()
        p.play()
        nowPlaying.text="در حال اتصال به: "+s.name
        refreshButton()
        render()
    }
    private fun refreshButton() {
        playPause.text=when {
            controller?.isPlaying==true -> "مکث پخش"
            controller?.currentMediaItem!=null -> "ادامه پخش"
            else -> "پخش رادیوی انتخاب‌شده"
        }
    }
    override fun onDestroy() { controller?.release(); controller=null; super.onDestroy() }
    private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
    private fun round(c:Int,r:Int)=GradientDrawable().apply { setColor(c); cornerRadius=dp(r).toFloat() }
}
