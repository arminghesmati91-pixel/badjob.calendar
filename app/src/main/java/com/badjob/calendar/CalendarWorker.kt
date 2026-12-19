package com.badjob.calendar

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.Worker
import androidx.work.WorkerParameters
import android.widget.RemoteViews
import java.util.Calendar

class CalendarWorker(ctx: Context, params: WorkerParameters) : Worker(ctx, params) {

    override fun doWork(): Result {
        val now = Calendar.getInstance()
        val gy = now.get(Calendar.YEAR)
        val gm = now.get(Calendar.MONTH) + 1
        val gd = now.get(Calendar.DAY_OF_MONTH)

        val (jy, jm, jd) = toJalali(gy, gm, gd)
        val (hy, hm, hd) = toHijri(gy, gm, gd)

        val faMonths = arrayOf("فروردین","اردیبهشت","خرداد","تیر","مرداد","شهریور","مهر","آبان","آذر","دی","بهمن","اسفند")
        val hijriMonths = arrayOf("محرم","صفر","ربیع‌الاول","ربیع‌الثانی","جمادی‌الاول","جمادی‌الثانی","رجب","شعبان","رمضان","شوال","ذی‌القعده","ذی‌الحجه")
        val weekDays = arrayOf("یکشنبه","دوشنبه","سه‌شنبه","چهارشنبه","پنجشنبه","جمعه","شنبه")
        val gregMonths = arrayOf("January","February","March","April","May","June","July","August","September","October","November","December")

        val wd = weekDays[now.get(Calendar.DAY_OF_WEEK) - 1]
        val persianDate = "$wd $jd ${faMonths[jm-1]} $jy"
        val gregDate = "$gd ${gregMonths[gm-1]} $gy"
        val hijriDate = "$hd ${hijriMonths[hm-1]} $hy"

        val rv = RemoteViews(applicationContext.packageName, R.layout.notification_calendar)
        rv.setTextViewText(R.id.tvDayNumber, toPersianDigits(jd.toString()))
        rv.setTextViewText(R.id.tvPersianDate, toPersianDigits(persianDate))
        rv.setTextViewText(R.id.tvGregorianDate, gregDate)
        rv.setTextViewText(R.id.tvHijriDate, toPersianDigits(hijriDate))
        rv.setImageViewResource(R.id.ivBanner, R.drawable.calendar_banner)

        val channelId = "calendar_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "تقویم", NotificationManager.IMPORTANCE_LOW)
            val nm = applicationContext.getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }

        val notif = NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(R.drawable.ic_calendar)
            .setCustomContentView(rv)
            .setCustomBigContentView(rv)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setOngoing(true)
            .build()

        val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(1001, notif)

        return Result.success()
    }

    private fun toPersianDigits(s: String): String {
        val p = charArrayOf('۰','۱','۲','۳','۴','۵','۶','۷','۸','۹')
        return s.map { if (it in '0'..'9') p[it - '0'] else it }.joinToString("")
    }

    private fun toJalali(gy: Int, gm: Int, gd: Int): Triple<Int, Int, Int> {
        val g_d_m = intArrayOf(0,31,59,90,120,151,181,212,243,273,304,334)
        var jy = if (gy <= 1600) 0 else 979
        var y = gy - (if (gy <= 1600) 621 else 1600)
        val gy2 = if (gm > 2) y + 1 else y
        var days = 365 * y + (gy2 + 3) / 4 - (gy2 + 99) / 100 + (gy2 + 399) / 400 - 80 + gd + g_d_m[gm - 1]
        jy += 33 * (days / 12053)
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            jy += (days - 1) / 365
            days = (days - 1) % 365
        }
        val jm = if (days < 186) 1 + days / 31 else 7 + (days - 186) / 30
        val jd = 1 + (if (days < 186) days % 31 else (days - 186) % 30)
        return Triple(jy, jm, jd)
    }

    private fun toHijri(gy: Int, gm: Int, gd: Int): Triple<Int, Int, Int> {
        val m = gm; val y = gy; val d = gd
        var jd = (1461 * (y + 4800 + (m - 14) / 12)) / 4 +
                (367 * (m - 2 - 12 * ((m - 14) / 12))) / 12 -
                (3 * ((y + 4900 + (m - 14) / 12) / 100)) / 4 + d - 32075
        var l = jd - 1948440 + 10632
        val n = (l - 1) / 10631
        l = l - 10631 * n + 354
        val j = ((10985 - l) / 5316) * ((50 * l) / 17719) + (l / 5670) * ((43 * l) / 15238)
        l = l - ((30 - j) / 15) * ((17719 * j) / 50) - (j / 16) * ((15238 * j) / 43) + 29
        val hm = (24 * l) / 709
        val hd = l - (709 * hm) / 24
        val hy = 30 * n + j - 30
        return Triple(hy, hm, hd)
    }
}
