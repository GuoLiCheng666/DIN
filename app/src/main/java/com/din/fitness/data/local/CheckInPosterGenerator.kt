package com.din.fitness.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 原生渲染 1080x1350 温暖极简风打卡海报图（可直接分享到微信朋友圈 / 小红书 / 相册）
 */
object CheckInPosterGenerator {
    suspend fun generatePoster(
        context: Context,
        nickname: String,
        dateText: String,
        streakDays: Int,
        totalDays: Int,
        mood: String,
        note: String,
        summaryLine: String
    ): File = withContext(Dispatchers.IO) {
        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // 1. 温暖米白背景
        canvas.drawColor(Color.parseColor("#FAF8F4"))

        // 2. 顶部珊瑚橙暖心渐变卡
        val heroRect = RectF(72f, 96f, width - 72f, 670f)
        val heroPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                heroRect.left, heroRect.top, heroRect.right, heroRect.bottom,
                Color.parseColor("#F5815D"),
                Color.parseColor("#E65A39"),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(heroRect, 56f, 56f, heroPaint)

        // 装饰柔光圆
        val decoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(38, 255, 255, 255)
        }
        canvas.drawCircle(width - 170f, 220f, 150f, decoPaint)
        canvas.drawCircle(180f, 580f, 90f, decoPaint)

        // 品牌与日期
        val whiteMedium = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(230, 255, 255, 255)
            textSize = 40f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("DIN · 动印  每日坚持印记", 132f, 190f, whiteMedium)

        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(215, 255, 255, 255)
            textSize = 36f
        }
        canvas.drawText("$dateText · $mood", 132f, 250f, datePaint)

        // 连续打卡大数字
        val bigNumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 156f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("第 $streakDays 天", 132f, 470f, bigNumPaint)

        val subHeroPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(235, 255, 255, 255)
            textSize = 38f
        }
        canvas.drawText("累计已完成 $totalDays 次打卡 · 慢慢来，保持节奏就是胜利", 132f, 565f, subHeroPaint)

        // 3. 中部白色内容卡片
        val cardRect = RectF(72f, 720f, width - 72f, 1140f)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#EBE5DC")
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(cardRect, 48f, 48f, cardPaint)
        canvas.drawRoundRect(cardRect, 48f, 48f, borderPaint)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2F9E77")
            textSize = 38f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("今日亮点", 132f, 815f, labelPaint)

        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1F1D1B")
            textSize = 42f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        canvas.drawText(summaryLine.take(28), 132f, 895f, bodyPaint)

        val noteText = note.ifBlank { "不追求完美打卡，只和昨天的自己温柔击掌。" }
        val notePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6B655E")
            textSize = 38f
        }
        val line1 = noteText.take(22)
        val line2 = if (noteText.length > 22) noteText.drop(22).take(22) else ""
        canvas.drawText("“$line1${if (line2.isEmpty()) "”" else ""}", 132f, 995f, notePaint)
        if (line2.isNotEmpty()) {
            canvas.drawText("$line2”", 132f, 1055f, notePaint)
        }

        // 4. 底部签名栏
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#9C948B")
            textSize = 34f
        }
        canvas.drawText("打卡人：$nickname   |   DIN 动印 · 温暖陪伴每一小步", 132f, 1245f, footerPaint)

        val outDir = File(context.filesDir, "backups").apply {
            if (!exists()) mkdirs()
        }
        val outFile = File(outDir, "din_checkin_poster_${System.currentTimeMillis()}.png")
        outFile.outputStream().use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, stream)
        }
        bitmap.recycle()
        outFile
    }
}
