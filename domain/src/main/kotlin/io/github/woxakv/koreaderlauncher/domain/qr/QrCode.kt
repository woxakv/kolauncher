package io.github.woxakv.koreaderlauncher.domain.qr

/**
 * A small QR code encoder: byte mode, error correction level L, versions 1 to 5 (up to 106 bytes), which
 * is enough for a local address. No dependency, so it works the same on every device.
 */
class QrCode private constructor(val size: Int, private val dark: BooleanArray) {

    fun isDark(x: Int, y: Int): Boolean = dark[y * size + x]

    companion object {
        const val MAX_BYTES = 106

        // Per version 1..5 at level L: total codewords, data codewords, error correction codewords (one block each).
        private val TOTAL = intArrayOf(26, 44, 70, 100, 134)
        private val DATA = intArrayOf(19, 34, 55, 80, 108)
        private val ALIGNMENT = arrayOf(intArrayOf(), intArrayOf(6, 18), intArrayOf(6, 22), intArrayOf(6, 26), intArrayOf(6, 30))

        /** The code for [text] (UTF-8), or null when it is longer than [MAX_BYTES]. */
        fun encode(text: String): QrCode? {
            val bytes = text.toByteArray(Charsets.UTF_8)
            val index = DATA.indexOfFirst { bytes.size + 2 <= it }
            if (index < 0) return null
            val version = index + 1
            val codewords = withErrorCorrection(dataCodewords(bytes, DATA[index]), TOTAL[index] - DATA[index])
            return build(version, codewords)
        }

        private fun dataCodewords(bytes: ByteArray, capacity: Int): IntArray {
            val bits = ArrayList<Boolean>()
            fun put(value: Int, count: Int) { for (i in count - 1 downTo 0) bits.add((value shr i) and 1 == 1) }
            put(0b0100, 4)
            put(bytes.size, 8)
            bytes.forEach { put(it.toInt() and 0xFF, 8) }
            put(0, minOf(4, capacity * 8 - bits.size))
            while (bits.size % 8 != 0) bits.add(false)
            val words = ArrayList<Int>()
            for (i in bits.indices step 8) {
                var w = 0
                for (j in 0 until 8) w = (w shl 1) or (if (bits[i + j]) 1 else 0)
                words.add(w)
            }
            var pad = 0xEC
            while (words.size < capacity) {
                words.add(pad)
                pad = if (pad == 0xEC) 0x11 else 0xEC
            }
            return words.toIntArray()
        }

        private val EXP = IntArray(512)
        private val LOG = IntArray(256)

        init {
            var x = 1
            for (i in 0 until 255) {
                EXP[i] = x
                LOG[x] = i
                x = x shl 1
                if (x and 0x100 != 0) x = x xor 0x11D
            }
            for (i in 255 until 512) EXP[i] = EXP[i - 255]
        }

        private fun multiply(a: Int, b: Int) = if (a == 0 || b == 0) 0 else EXP[LOG[a] + LOG[b]]

        private fun withErrorCorrection(data: IntArray, eccCount: Int): IntArray {
            var generator = intArrayOf(1)
            for (i in 0 until eccCount) {
                val next = IntArray(generator.size + 1)
                for (j in generator.indices) {
                    next[j] = next[j] xor generator[j]
                    next[j + 1] = next[j + 1] xor multiply(generator[j], EXP[i])
                }
                generator = next
            }
            val remainder = IntArray(eccCount)
            for (word in data) {
                val factor = word xor remainder[0]
                for (i in 0 until eccCount - 1) remainder[i] = remainder[i + 1]
                remainder[eccCount - 1] = 0
                for (i in 0 until eccCount) remainder[i] = remainder[i] xor multiply(generator[i + 1], factor)
            }
            return data + remainder
        }

        private fun build(version: Int, codewords: IntArray): QrCode {
            val size = 17 + 4 * version
            val dark = BooleanArray(size * size)
            val function = BooleanArray(size * size)
            fun set(x: Int, y: Int, value: Boolean) {
                dark[y * size + x] = value
                function[y * size + x] = true
            }

            for (i in 0 until size) {
                set(6, i, i % 2 == 0)
                set(i, 6, i % 2 == 0)
            }
            for ((cx, cy) in listOf(3 to 3, size - 4 to 3, 3 to size - 4)) {
                for (dy in -4..4) for (dx in -4..4) {
                    val x = cx + dx
                    val y = cy + dy
                    if (x !in 0 until size || y !in 0 until size) continue
                    val d = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy))
                    set(x, y, d != 2 && d != 4)
                }
            }
            val centres = ALIGNMENT[version - 1]
            for (cx in centres) for (cy in centres) {
                val overFinder = (cx == 6 && cy == 6) || (cx == 6 && cy == centres.last()) || (cx == centres.last() && cy == 6)
                if (overFinder) continue
                for (dy in -2..2) for (dx in -2..2) {
                    set(cx + dx, cy + dy, maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy)) != 1)
                }
            }
            // Reserve the format areas; the real bits are written once the mask is chosen.
            for (i in 0..8) {
                if (!function[8 * size + i]) set(i, 8, false)
                if (!function[i * size + 8]) set(8, i, false)
            }
            for (i in 0 until 8) {
                set(size - 1 - i, 8, false)
                if (i < 7) set(8, size - 1 - i, false)
            }
            set(8, size - 8, true)

            // Data bits, zigzag from the bottom right in two-column strips, skipping the timing column.
            val bits = ArrayList<Boolean>()
            codewords.forEach { w -> for (i in 7 downTo 0) bits.add((w shr i) and 1 == 1) }
            val remainderBits = if (version == 1) 0 else 7
            repeat(remainderBits) { bits.add(false) }
            var bit = 0
            var upward = true
            var x = size - 1
            while (x > 0) {
                if (x == 6) x--
                for (step in 0 until size) {
                    val y = if (upward) size - 1 - step else step
                    for (dx in 0..1) {
                        val xx = x - dx
                        if (!function[y * size + xx]) {
                            dark[y * size + xx] = if (bit < bits.size) bits[bit] else false
                            bit++
                        }
                    }
                }
                upward = !upward
                x -= 2
            }

            var best: BooleanArray? = null
            var bestPenalty = Int.MAX_VALUE
            for (mask in 0..7) {
                val candidate = dark.copyOf()
                for (y in 0 until size) for (xx in 0 until size) {
                    if (!function[y * size + xx] && maskApplies(mask, xx, y)) candidate[y * size + xx] = !candidate[y * size + xx]
                }
                writeFormat(candidate, size, mask)
                val penalty = penalty(candidate, size)
                if (penalty < bestPenalty) {
                    bestPenalty = penalty
                    best = candidate
                }
            }
            return QrCode(size, best!!)
        }

        private fun maskApplies(mask: Int, x: Int, y: Int) = when (mask) {
            0 -> (x + y) % 2 == 0
            1 -> y % 2 == 0
            2 -> x % 3 == 0
            3 -> (x + y) % 3 == 0
            4 -> (y / 2 + x / 3) % 2 == 0
            5 -> (x * y) % 2 + (x * y) % 3 == 0
            6 -> ((x * y) % 2 + (x * y) % 3) % 2 == 0
            else -> ((x + y) % 2 + (x * y) % 3) % 2 == 0
        }

        private fun writeFormat(cells: BooleanArray, size: Int, mask: Int) {
            val data = (0b01 shl 3) or mask // level L
            var rem = data
            repeat(10) { rem = (rem shl 1) xor ((rem shr 9) * 0x537) }
            val bits = ((data shl 10) or rem) xor 0x5412
            fun bitAt(i: Int) = (bits shr i) and 1 == 1
            for (i in 0..5) cells[i * size + 8] = bitAt(i)
            cells[7 * size + 8] = bitAt(6)
            cells[8 * size + 8] = bitAt(7)
            cells[8 * size + 7] = bitAt(8)
            for (i in 9..14) cells[8 * size + (14 - i)] = bitAt(i)
            for (i in 0..7) cells[8 * size + (size - 1 - i)] = bitAt(i)
            for (i in 8..14) cells[(size - 15 + i) * size + 8] = bitAt(i)
            cells[(size - 8) * size + 8] = true
        }

        private fun penalty(cells: BooleanArray, size: Int): Int {
            fun at(x: Int, y: Int) = cells[y * size + x]
            var total = 0
            for (horizontal in listOf(true, false)) {
                for (a in 0 until size) {
                    var run = 1
                    for (b in 1 until size) {
                        val same = if (horizontal) at(b, a) == at(b - 1, a) else at(a, b) == at(a, b - 1)
                        if (same) run++ else { if (run >= 5) total += run - 2; run = 1 }
                    }
                    if (run >= 5) total += run - 2
                    val pattern = booleanArrayOf(true, false, true, true, true, false, true)
                    for (b in 0..size - 7) {
                        var match = true
                        for (k in 0 until 7) {
                            val v = if (horizontal) at(b + k, a) else at(a, b + k)
                            if (v != pattern[k]) { match = false; break }
                        }
                        if (!match) continue
                        fun light(from: Int, to: Int): Boolean {
                            for (k in from until to) {
                                if (k !in 0 until size) continue
                                val v = if (horizontal) at(k, a) else at(a, k)
                                if (v) return false
                            }
                            return true
                        }
                        if (light(b - 4, b) || light(b + 7, b + 11)) total += 40
                    }
                }
            }
            for (y in 0 until size - 1) for (x in 0 until size - 1) {
                val v = at(x, y)
                if (v == at(x + 1, y) && v == at(x, y + 1) && v == at(x + 1, y + 1)) total += 3
            }
            val darkCount = cells.count { it }
            total += (kotlin.math.abs(darkCount * 20 - size * size * 10) / (size * size)) * 10
            return total
        }
    }
}
