package com.vero.browser

import android.content.Context
import android.graphics.*
import android.view.View

class IconView(context: Context, var iconName: String, var tint: Int) : View(context) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val f = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val path = Path()

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val s = minOf(w, h)
        val cx = w / 2f
        val cy = h / 2f
        val r = s * 0.34f
        p.color = tint
        p.strokeWidth = maxOf(2.4f, s * 0.08f)
        f.color = tint
        path.reset()

        when (iconName) {
            "back" -> {
                path.moveTo(cx + r * 0.45f, cy - r * 0.75f)
                path.lineTo(cx - r * 0.45f, cy)
                path.lineTo(cx + r * 0.45f, cy + r * 0.75f)
                c.drawPath(path, p)
            }
            "forward" -> {
                path.moveTo(cx - r * 0.45f, cy - r * 0.75f)
                path.lineTo(cx + r * 0.45f, cy)
                path.lineTo(cx - r * 0.45f, cy + r * 0.75f)
                c.drawPath(path, p)
            }
            "reload" -> {
                val rect = RectF(cx - r * 0.85f, cy - r * 0.85f, cx + r * 0.85f, cy + r * 0.85f)
                c.drawArc(rect, -40f, 290f, false, p)
                path.moveTo(cx + r * 0.35f, cy - r * 0.95f)
                path.lineTo(cx + r * 0.85f, cy - r * 0.45f)
                path.lineTo(cx + r * 0.35f, cy - r * 0.25f)
                c.drawPath(path, p)
            }
            "home" -> {
                path.moveTo(cx - r, cy + r * 0.05f)
                path.lineTo(cx, cy - r * 0.85f)
                path.lineTo(cx + r, cy + r * 0.05f)
                c.drawPath(path, p)
                path.reset()
                path.moveTo(cx - r * 0.68f, cy - r * 0.1f)
                path.lineTo(cx - r * 0.68f, cy + r * 0.85f)
                path.lineTo(cx + r * 0.68f, cy + r * 0.85f)
                path.lineTo(cx + r * 0.68f, cy - r * 0.1f)
                c.drawPath(path, p)
            }
            "menu" -> {
                val d = r * 0.62f
                c.drawLine(cx - r * 0.85f, cy - d, cx + r * 0.85f, cy - d, p)
                c.drawLine(cx - r * 0.85f, cy, cx + r * 0.85f, cy, p)
                c.drawLine(cx - r * 0.85f, cy + d, cx + r * 0.85f, cy + d, p)
            }
            "shield" -> {
                path.moveTo(cx, cy - r)
                path.lineTo(cx + r * 0.85f, cy - r * 0.6f)
                path.lineTo(cx + r * 0.72f, cy + r * 0.2f)
                path.quadTo(cx + r * 0.45f, cy + r * 0.75f, cx, cy + r)
                path.quadTo(cx - r * 0.45f, cy + r * 0.75f, cx - r * 0.72f, cy + r * 0.2f)
                path.lineTo(cx - r * 0.85f, cy - r * 0.6f)
                path.close()
                c.drawPath(path, p)
                path.reset()
                path.moveTo(cx - r * 0.32f, cy)
                path.lineTo(cx - r * 0.05f, cy + r * 0.28f)
                path.lineTo(cx + r * 0.38f, cy - r * 0.25f)
                c.drawPath(path, p)
            }
            "pip" -> {
                val outer = RectF(cx - r, cy - r * 0.75f, cx + r, cy + r * 0.75f)
                c.drawRoundRect(outer, r * 0.2f, r * 0.2f, p)
                val inner = RectF(cx + r * 0.05f, cy + r * 0.05f, cx + r * 0.72f, cy + r * 0.52f)
                c.drawRoundRect(inner, r * 0.1f, r * 0.1f, f)
            }
            "audio" -> {
                path.moveTo(cx - r * 0.7f, cy + r * 0.1f)
                path.lineTo(cx - r * 0.7f, cy - r * 0.15f)
                path.quadTo(cx - r * 0.7f, cy - r * 0.9f, cx, cy - r * 0.9f)
                path.quadTo(cx + r * 0.7f, cy - r * 0.9f, cx + r * 0.7f, cy - r * 0.15f)
                path.lineTo(cx + r * 0.7f, cy + r * 0.1f)
                c.drawPath(path, p)
                c.drawRoundRect(RectF(cx - r * 0.9f, cy + r * 0.05f, cx - r * 0.45f, cy + r * 0.8f), r * 0.15f, r * 0.15f, f)
                c.drawRoundRect(RectF(cx + r * 0.45f, cy + r * 0.05f, cx + r * 0.9f, cy + r * 0.8f), r * 0.15f, r * 0.15f, f)
            }
            "sponsor" -> {
                c.drawCircle(cx, cy, r * 0.9f, p)
                path.moveTo(cx - r * 0.35f, cy - r * 0.4f)
                path.lineTo(cx + r * 0.12f, cy)
                path.lineTo(cx - r * 0.35f, cy + r * 0.4f)
                c.drawPath(path, p)
                c.drawLine(cx + r * 0.3f, cy - r * 0.4f, cx + r * 0.3f, cy + r * 0.4f, p)
            }
            "silence" -> {
                // Waveform with cut gap
                val ys = floatArrayOf(0.25f, 0.7f, 0.1f, 0.1f, 0.8f, 0.45f, 0.25f)
                val xs = floatArrayOf(-0.85f, -0.55f, -0.25f, 0.0f, 0.35f, 0.62f, 0.88f)
                for (i in ys.indices) {
                    if (i == 2 || i == 3) {
                        c.drawCircle(cx + xs[i] * r, cy, maxOf(2f, p.strokeWidth * 0.55f), f)
                    } else {
                        c.drawLine(cx + xs[i] * r, cy - ys[i] * r, cx + xs[i] * r, cy + ys[i] * r, p)
                    }
                }
            }
            "ytmusic" -> {
                c.drawCircle(cx, cy, r * 0.92f, p)
                c.drawCircle(cx, cy, r * 0.56f, p)
                path.moveTo(cx - r * 0.16f, cy - r * 0.28f)
                path.lineTo(cx + r * 0.30f, cy)
                path.lineTo(cx - r * 0.16f, cy + r * 0.28f)
                path.close()
                c.drawPath(path, f)
            }
            "spotify" -> {
                c.drawCircle(cx, cy, r * 0.92f, p)
                c.drawArc(RectF(cx - r * 0.65f, cy - r * 0.35f, cx + r * 0.65f, cy + r * 0.55f), -150f, 120f, false, p)
                c.drawArc(RectF(cx - r * 0.5f, cy - r * 0.05f, cx + r * 0.5f, cy + r * 0.65f), -150f, 120f, false, p)
                c.drawArc(RectF(cx - r * 0.35f, cy + r * 0.25f, cx + r * 0.35f, cy + r * 0.78f), -150f, 120f, false, p)
            }
            "dark" -> {
                path.addCircle(cx, cy, r * 0.82f, Path.Direction.CW)
                val cut = Path().apply { addCircle(cx + r * 0.38f, cy - r * 0.32f, r * 0.68f, Path.Direction.CW) }
                path.op(cut, Path.Op.DIFFERENCE)
                c.drawPath(path, f)
            }
            "desktop" -> {
                c.drawRoundRect(RectF(cx - r, cy - r * 0.7f, cx + r, cy + r * 0.42f), r * 0.16f, r * 0.16f, p)
                c.drawLine(cx, cy + r * 0.42f, cx, cy + r * 0.82f, p)
                c.drawLine(cx - r * 0.52f, cy + r * 0.82f, cx + r * 0.52f, cy + r * 0.82f, p)
            }
            "incognito" -> {
                c.drawLine(cx - r * 0.95f, cy + r * 0.05f, cx + r * 0.95f, cy + r * 0.05f, p)
                path.moveTo(cx - r * 0.55f, cy + r * 0.05f)
                path.lineTo(cx - r * 0.35f, cy - r * 0.72f)
                path.lineTo(cx + r * 0.35f, cy - r * 0.72f)
                path.lineTo(cx + r * 0.55f, cy + r * 0.05f)
                c.drawPath(path, p)
                c.drawCircle(cx - r * 0.42f, cy + r * 0.48f, r * 0.28f, p)
                c.drawCircle(cx + r * 0.42f, cy + r * 0.48f, r * 0.28f, p)
            }
            "bookmark" -> {
                for (i in 0 until 10) {
                    val ang = Math.toRadians((i * 36 - 90).toDouble())
                    val rad = if (i % 2 == 0) r * 0.95f else r * 0.42f
                    val px = cx + (Math.cos(ang) * rad).toFloat()
                    val py = cy + (Math.sin(ang) * rad).toFloat()
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
                c.drawPath(path, p)
            }
            "history" -> {
                c.drawCircle(cx, cy, r * 0.85f, p)
                c.drawLine(cx, cy, cx, cy - r * 0.48f, p)
                c.drawLine(cx, cy, cx + r * 0.38f, cy + r * 0.22f, p)
            }
            "reader" -> {
                c.drawRoundRect(RectF(cx - r * 0.75f, cy - r * 0.9f, cx + r * 0.75f, cy + r * 0.9f), r * 0.14f, r * 0.14f, p)
                c.drawLine(cx - r * 0.4f, cy - r * 0.4f, cx + r * 0.4f, cy - r * 0.4f, p)
                c.drawLine(cx - r * 0.4f, cy, cx + r * 0.4f, cy, p)
                c.drawLine(cx - r * 0.4f, cy + r * 0.4f, cx + r * 0.1f, cy + r * 0.4f, p)
            }
            "find" -> {
                c.drawCircle(cx - r * 0.15f, cy - r * 0.15f, r * 0.58f, p)
                c.drawLine(cx + r * 0.28f, cy + r * 0.28f, cx + r * 0.85f, cy + r * 0.85f, p)
            }
            "translate" -> {
                c.drawRoundRect(RectF(cx - r * 0.9f, cy - r * 0.72f, cx + r * 0.15f, cy + r * 0.18f), r * 0.12f, r * 0.12f, p)
                c.drawRoundRect(RectF(cx - r * 0.15f, cy - r * 0.18f, cx + r * 0.9f, cy + r * 0.72f), r * 0.12f, r * 0.12f, p)
                c.drawLine(cx - r * 0.58f, cy - r * 0.28f, cx - r * 0.18f, cy - r * 0.28f, p)
                c.drawLine(cx + r * 0.18f, cy + r * 0.28f, cx + r * 0.58f, cy + r * 0.28f, p)
            }
            "theme" -> {
                c.drawCircle(cx, cy, r * 0.88f, p)
                c.drawCircle(cx - r * 0.32f, cy - r * 0.22f, r * 0.14f, f)
                c.drawCircle(cx + r * 0.28f, cy - r * 0.28f, r * 0.14f, f)
                c.drawCircle(cx - r * 0.25f, cy + r * 0.32f, r * 0.14f, f)
                c.drawCircle(cx + r * 0.34f, cy + r * 0.2f, r * 0.14f, f)
            }
            "share" -> {
                c.drawCircle(cx + r * 0.58f, cy - r * 0.58f, r * 0.22f, p)
                c.drawCircle(cx - r * 0.58f, cy, r * 0.22f, p)
                c.drawCircle(cx + r * 0.58f, cy + r * 0.58f, r * 0.22f, p)
                c.drawLine(cx - r * 0.38f, cy - r * 0.12f, cx + r * 0.38f, cy - r * 0.48f, p)
                c.drawLine(cx - r * 0.38f, cy + r * 0.12f, cx + r * 0.38f, cy + r * 0.48f, p)
            }
            "engine" -> {
                c.drawCircle(cx, cy, r * 0.85f, p)
                c.drawOval(RectF(cx - r * 0.42f, cy - r * 0.85f, cx + r * 0.42f, cy + r * 0.85f), p)
                c.drawLine(cx - r * 0.85f, cy, cx + r * 0.85f, cy, p)
            }
            "clear" -> {
                c.drawLine(cx - r * 0.72f, cy - r * 0.52f, cx + r * 0.72f, cy - r * 0.52f, p)
                c.drawLine(cx - r * 0.25f, cy - r * 0.78f, cx + r * 0.25f, cy - r * 0.78f, p)
                path.moveTo(cx - r * 0.56f, cy - r * 0.52f)
                path.lineTo(cx - r * 0.42f, cy + r * 0.82f)
                path.lineTo(cx + r * 0.42f, cy + r * 0.82f)
                path.lineTo(cx + r * 0.56f, cy - r * 0.52f)
                c.drawPath(path, p)
            }
            "newtab" -> {
                c.drawRoundRect(RectF(cx - r * 0.8f, cy - r * 0.8f, cx + r * 0.8f, cy + r * 0.8f), r * 0.2f, r * 0.2f, p)
                c.drawLine(cx - r * 0.4f, cy, cx + r * 0.4f, cy, p)
                c.drawLine(cx, cy - r * 0.4f, cx, cy + r * 0.4f, p)
            }
        }
    }
}
