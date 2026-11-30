package com.carlauncher.pcm

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.view.View
import androidx.core.graphics.PathParser

/** Draws one line icon from SVG path data, scaled to fit the view. */
class IconView(context: Context) : View(context) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private var path: Path = Path()
    private var strokeUnits = 1.4f

    fun setIcon(pathData: String, color: Int, strokeUnits: Float = 1.4f) {
        path = try {
            PathParser.createPathFromPathData(pathData) ?: Path()
        } catch (e: Exception) {
            Path()
        }
        paint.color = color
        this.strokeUnits = strokeUnits
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val s = minOf(width, height) / 24f
        val dx = (width - 24f * s) / 2f
        val dy = (height - 24f * s) / 2f
        canvas.save()
        canvas.translate(dx, dy)
        canvas.scale(s, s)
        paint.strokeWidth = strokeUnits
        canvas.drawPath(path, paint)
        canvas.restore()
    }
}
