
package com.reko8bp.aimassist

import kotlin.math.hypot

class BallTracker {

    private data class Track(
        var ball: DetectedBall,
        var hits: Int = 1,
        var missed: Int = 0
    )

    private val tracks = mutableListOf<Track>()

    fun update(detections: List<DetectedBall>): List<DetectedBall> {

        tracks.forEach { it.missed++ }

        val used = mutableSetOf<Int>()

        for (detection in detections) {
            var bestIndex = -1
            var bestDistance = Float.MAX_VALUE

            for (i in tracks.indices) {
                if (i in used) continue

                val old = tracks[i].ball
                val distance = hypot(
                    detection.x - old.x,
                    detection.y - old.y
                )

                val limit = maxOf(
                    18f,
                    old.radius * 1.5f
                )

                if (distance < limit && distance < bestDistance) {
                    bestDistance = distance
                    bestIndex = i
                }
            }

            if (bestIndex >= 0) {
                val track = tracks[bestIndex]
                val old = track.ball

                val alpha = 0.30f

                track.ball = DetectedBall(
                    x = old.x * (1f - alpha) +
                        detection.x * alpha,
                    y = old.y * (1f - alpha) +
                        detection.y * alpha,
                    radius = old.radius * 0.7f +
                        detection.radius * 0.3f,
                    isCue = old.isCue || detection.isCue
                )

                track.hits++
                track.missed = 0
                used.add(bestIndex)

            } else if (tracks.size < 16) {
                tracks.add(Track(detection))
                used.add(tracks.lastIndex)
            }
        }

        tracks.removeAll { it.missed > 4 }

        return tracks
            .filter { it.hits >= 2 }
            .take(16)
            .map { it.ball }
    }

    fun reset() {
        tracks.clear()
    }
}
