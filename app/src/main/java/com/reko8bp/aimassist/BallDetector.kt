
package com.reko8bp.aimassist

import android.media.Image

data class DetectedBall(
    val x: Float,
    val y: Float,
    val radius: Float,
    val isCue: Boolean
)

object BallDetector {

    private const val STEP = 3

    fun detect(image: Image): List<DetectedBall> {
        val plane = image.planes[0]
        val buffer = plane.buffer
        val width = image.width
        val height = image.height
        val rowStride = plane.rowStride
        val pixelStride = plane.pixelStride

        val gw = (width + STEP - 1) / STEP
        val gh = (height + STEP - 1) / STEP

        val mask = BooleanArray(gw * gh)
        val whiteMask = BooleanArray(gw * gh)

        for (gy in 0 until gh) {
            for (gx in 0 until gw) {
                val x = gx * STEP
                val y = gy * STEP
                val offset = y * rowStride + x * pixelStride

                if (offset + 2 >= buffer.limit()) continue

                val r = buffer.get(offset).toInt() and 255
                val g = buffer.get(offset + 1).toInt() and 255
                val b = buffer.get(offset + 2).toInt() and 255

                val maximum = maxOf(r, g, b)
                val minimum = minOf(r, g, b)
                val difference = maximum - minimum

                val greenTable =
                    g > r * 1.12 &&
                    g > b * 1.08 &&
                    g > 55

                val colorful =
                    difference > 38 &&
                    maximum > 75 &&
                    !greenTable

                val white =
                    minimum > 170 &&
                    difference < 55

                val dark = maximum < 48

                val index = gy * gw + gx

                mask[index] = colorful || white || dark
                whiteMask[index] = white
            }
        }

        val visited = BooleanArray(mask.size)
        val queue = IntArray(mask.size)
        val balls = mutableListOf<DetectedBall>()

        for (start in mask.indices) {
            if (!mask[start] || visited[start]) continue

            var head = 0
            var tail = 0

            queue[tail++] = start
            visited[start] = true

            var minX = gw
            var maxX = 0
            var minY = gh
            var maxY = 0
            var whiteCount = 0

            while (head < tail) {
                val index = queue[head++]
                val x = index % gw
                val y = index / gw

                minX = minOf(minX, x)
                maxX = maxOf(maxX, x)
                minY = minOf(minY, y)
                maxY = maxOf(maxY, y)

                if (whiteMask[index]) whiteCount++

                for (dy in -1..1) {
                    for (dx in -1..1) {
                        if (dx == 0 && dy == 0) continue

                        val nx = x + dx
                        val ny = y + dy

                        if (nx !in 0 until gw ||
                            ny !in 0 until gh) continue

                        val next = ny * gw + nx

                        if (mask[next] && !visited[next]) {
                            visited[next] = true
                            queue[tail++] = next
                        }
                    }
                }
            }

            val boxWidth = maxX - minX + 1
            val boxHeight = maxY - minY + 1

            val ratio =
                boxWidth.toFloat() / boxHeight.coerceAtLeast(1)

            val compactness =
                tail.toFloat() /
                (boxWidth * boxHeight).coerceAtLeast(1)

            if (tail < 18 || tail > 900) continue
            if (boxWidth !in 7..48) continue
            if (boxHeight !in 7..48) continue
            if (ratio !in 0.68f..1.47f) continue
            if (compactness < 0.28f) continue

            balls.add(
                DetectedBall(
                    x = (minX + maxX) * 0.5f * STEP,
                    y = (minY + maxY) * 0.5f * STEP,
                    radius = maxOf(boxWidth, boxHeight) *
                        STEP * 0.5f,
                    isCue = whiteCount > tail * 0.55f
                )
            )
        }

        return balls
    }
}
