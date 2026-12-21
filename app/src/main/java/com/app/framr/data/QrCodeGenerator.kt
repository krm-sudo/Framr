package com.app.framr.data

/**
 * Pure-Kotlin ISO/IEC 18004 QR Code encoder (Byte mode, EC Level L, Versions 1..6, up to 134 bytes).
 * Zero external libraries — renders razor-sharp scannable QR codes on Compose Canvas.
 */
data class QrMatrix(
    val size: Int,
    val modules: BooleanArray
) {
    fun get(x: Int, y: Int): Boolean = modules[y * size + x]
}

object QrCodeGenerator {

    // Total data codewords & EC codewords per block for EC Level L, Versions 1..6 (all 1 block for L in V1..V5, 2 blocks for V6)
    private data class VersionSpec(
        val version: Int,
        val size: Int,
        val dataCodewords: Int,
        val ecPerBlock: Int,
        val numBlocks: Int,
        val alignCenters: IntArray
    )

    private val SPECS = arrayOf(
        VersionSpec(1, 21, 19, 7, 1, intArrayOf()),
        VersionSpec(2, 25, 34, 10, 1, intArrayOf(6, 18)),
        VersionSpec(3, 29, 55, 15, 1, intArrayOf(6, 22)),
        VersionSpec(4, 33, 80, 20, 1, intArrayOf(6, 26)),
        VersionSpec(5, 37, 108, 26, 1, intArrayOf(6, 30)),
        VersionSpec(6, 41, 136, 18, 2, intArrayOf(6, 34))
    )

    // Precomputed 15-bit format string for EC Level L (01) + Mask 0 (000) -> 0x77C4 (MSB first)
    private const val FORMAT_L_MASK0 = 0x77C4

    fun encode(text: String): QrMatrix? {
        val bytes = text.toByteArray(Charsets.UTF_8)
        // Byte mode overhead: 4 bits mode + 8 bits length + 4 bits terminator = 16 bits = 2 bytes
        val spec = SPECS.firstOrNull { bytes.size + 2 <= it.dataCodewords } ?: return null

        // 1. Build data bit stream
        val bits = ArrayList<Int>(spec.dataCodewords * 8)
        appendBits(bits, 0b0100, 4) // Byte mode
        appendBits(bits, bytes.size, 8)
        for (b in bytes) {
            appendBits(bits, b.toInt() and 0xFF, 8)
        }
        val maxDataBits = spec.dataCodewords * 8
        val termLen = minOf(4, maxDataBits - bits.size)
        appendBits(bits, 0, termLen)
        while (bits.size % 8 != 0) bits.add(0)

        val dataBytes = ByteArray(spec.dataCodewords)
        var idx = 0
        var i = 0
        while (i < bits.size) {
            var v = 0
            for (k in 0 until 8) {
                v = (v shl 1) or bits[i + k]
            }
            dataBytes[idx++] = v.toByte()
            i += 8
        }
        var padToggle = true
        while (idx < spec.dataCodewords) {
            dataBytes[idx++] = (if (padToggle) 0xEC else 0x11).toByte()
            padToggle = !padToggle
        }

        // 2. Reed-Solomon EC & interleaving
        val blockDataLen = spec.dataCodewords / spec.numBlocks
        val dataBlocks = Array(spec.numBlocks) { b ->
            dataBytes.copyOfRange(b * blockDataLen, (b + 1) * blockDataLen)
        }
        val ecBlocks = Array(spec.numBlocks) { b ->
            reedSolomon(dataBlocks[b], spec.ecPerBlock)
        }

        val finalStream = ArrayList<Int>((spec.dataCodewords + spec.numBlocks * spec.ecPerBlock) * 8)
        for (pos in 0 until blockDataLen) {
            for (b in 0 until spec.numBlocks) {
                appendBits(finalStream, dataBlocks[b][pos].toInt() and 0xFF, 8)
            }
        }
        for (pos in 0 until spec.ecPerBlock) {
            for (b in 0 until spec.numBlocks) {
                appendBits(finalStream, ecBlocks[b][pos].toInt() and 0xFF, 8)
            }
        }

        // 3. Place function patterns
        val n = spec.size
        val modules = BooleanArray(n * n)
        val isFunc = BooleanArray(n * n)

        fun setFunc(x: Int, y: Int, dark: Boolean) {
            if (x in 0 until n && y in 0 until n) {
                modules[y * n + x] = dark
                isFunc[y * n + x] = true
            }
        }

        fun drawFinder(cx: Int, cy: Int) {
            for (dy in -4..4) {
                for (dx in -4..4) {
                    val x = cx + dx
                    val y = cy + dy
                    if (x in 0 until n && y in 0 until n) {
                        val d = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy))
                        setFunc(x, y, d != 2 && d != 4)
                    }
                }
            }
        }
        drawFinder(3, 3)
        drawFinder(n - 4, 3)
        drawFinder(3, n - 4)

        // Timing patterns
        for (k in 0 until n) {
            if (!isFunc[6 * n + k]) setFunc(k, 6, k % 2 == 0)
            if (!isFunc[k * n + 6]) setFunc(6, k, k % 2 == 0)
        }

        // Alignment patterns
        for (cy in spec.alignCenters) {
            for (cx in spec.alignCenters) {
                if (isFunc[cy * n + cx]) continue
                for (dy in -2..2) {
                    for (dx in -2..2) {
                        val d = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy))
                        setFunc(cx + dx, cy + dy, d != 1)
                    }
                }
            }
        }

        // Reserve format info areas + dark module
        setFunc(8, n - 8, true)
        for (k in 0..8) {
            if (k != 6) {
                if (!isFunc[8 * n + k]) setFunc(k, 8, false)
                if (!isFunc[k * n + 8]) setFunc(8, k, false)
            }
        }
        for (k in 0..7) {
            setFunc(n - 1 - k, 8, false)
            if (k < 7) setFunc(8, n - 1 - k, false)
        }

        // 4. Place data bits in zigzag + apply Mask 0: (r + c) % 2 == 0
        var bitIdx = 0
        var right = n - 1
        var upward = true
        while (right >= 1) {
            if (right == 6) right--
            for (vert in 0 until n) {
                val y = if (upward) n - 1 - vert else vert
                for (j in 0..1) {
                    val x = right - j
                    if (!isFunc[y * n + x]) {
                        val rawBit = if (bitIdx < finalStream.size) finalStream[bitIdx++] == 1 else false
                        val mask = (x + y) % 2 == 0
                        modules[y * n + x] = rawBit xor mask
                    }
                }
            }
            upward = !upward
            right -= 2
        }

        // 5. Write format bits (FORMAT_L_MASK0, bit 14 = MSB .. bit 0 = LSB)
        fun fmtBit(posFromLsb: Int): Boolean = ((FORMAT_L_MASK0 ushr posFromLsb) and 1) == 1
        // Top-left horizontal (0..5, 7) and vertical (8, 7, 5..0)
        for (k in 0..5) setFunc(8, k, fmtBit(k))
        setFunc(8, 7, fmtBit(6))
        setFunc(8, 8, fmtBit(7))
        setFunc(7, 8, fmtBit(8))
        for (k in 9..14) setFunc(14 - k, 8, fmtBit(k))

        // Bottom-left vertical (0..6) and top-right horizontal (7..14)
        for (k in 0..7) setFunc(n - 1 - k, 8, fmtBit(k))
        for (k in 8..14) setFunc(8, n - 15 + k, fmtBit(k))

        return QrMatrix(size = n, modules = modules)
    }

    private fun appendBits(out: ArrayList<Int>, value: Int, bitCount: Int) {
        for (shift in (bitCount - 1) downTo 0) {
            out.add((value ushr shift) and 1)
        }
    }

    private fun gfMul(a: Int, b: Int): Int {
        var x = a
        var y = b
        var res = 0
        while (y > 0) {
            if ((y and 1) != 0) res = res xor x
            x = x shl 1
            if ((x and 0x100) != 0) x = x xor 0x11D
            y = y ushr 1
        }
        return res
    }

    private fun reedSolomon(data: ByteArray, ecCount: Int): ByteArray {
        var gen = IntArray(1) { 1 }
        var root = 1
        for (i in 0 until ecCount) {
            val next = IntArray(gen.size + 1)
            for (j in gen.indices) {
                next[j] = next[j] xor gen[j]
                next[j + 1] = next[j + 1] xor gfMul(gen[j], root)
            }
            gen = next
            root = gfMul(root, 2)
        }

        val rem = IntArray(ecCount)
        for (b in data) {
            val factor = (b.toInt() and 0xFF) xor rem[0]
            System.arraycopy(rem, 1, rem, 0, ecCount - 1)
            rem[ecCount - 1] = 0
            for (j in 0 until ecCount) {
                rem[j] = rem[j] xor gfMul(gen[j + 1], factor)
            }
        }
        return ByteArray(ecCount) { rem[it].toByte() }
    }
}
