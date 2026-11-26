package com.example.data.qr

import java.nio.charset.StandardCharsets

data class QrMatrix(
    val size: Int,
    val modules: Array<BooleanArray>
) {
    operator fun get(row: Int, col: Int): Boolean = modules[row][col]

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is QrMatrix) return false
        return size == other.size && modules.contentDeepEquals(other.modules)
    }

    override fun hashCode(): Int {
        var result = size
        result = 31 * result + modules.contentDeepHashCode()
        return result
    }
}

/**
 * Pure-Kotlin ISO/IEC 18004 QR Code Model 2 encoder (Byte mode, Error Correction Level M, Versions 1..9).
 * Avoids external runtime dependencies while generating standard scannable UPI & payment QR codes.
 */
object QrCodeEncoder {

    private data class VersionSpec(
        val version: Int,
        val size: Int,
        val dataCodewords: Int,
        val ecPerBlock: Int,
        val g1Blocks: Int,
        val g1DataLen: Int,
        val g2Blocks: Int,
        val g2DataLen: Int,
        val remainderBits: Int,
        val alignmentCenters: IntArray
    )

    // ISO/IEC 18004 Table 9 - Error Correction Level M (Versions 1..9)
    private val VERSION_SPECS = listOf(
        VersionSpec(1, 21, 16, 10, 1, 16, 0, 0, 0, intArrayOf()),
        VersionSpec(2, 25, 28, 16, 1, 28, 0, 0, 7, intArrayOf(6, 18)),
        VersionSpec(3, 29, 44, 26, 1, 44, 0, 0, 7, intArrayOf(6, 22)),
        VersionSpec(4, 33, 64, 18, 2, 32, 0, 0, 7, intArrayOf(6, 26)),
        VersionSpec(5, 37, 86, 24, 2, 43, 0, 0, 7, intArrayOf(6, 30)),
        VersionSpec(6, 41, 108, 16, 4, 27, 0, 0, 7, intArrayOf(6, 34)),
        VersionSpec(7, 45, 124, 18, 4, 31, 0, 0, 0, intArrayOf(6, 22, 38)),
        VersionSpec(8, 49, 154, 22, 2, 38, 2, 39, 0, intArrayOf(6, 24, 42)),
        VersionSpec(9, 53, 182, 22, 3, 36, 2, 37, 0, intArrayOf(6, 26, 46))
    )

    private val GF_EXP = IntArray(512)
    private val GF_LOG = IntArray(256)

    init {
        var value = 1
        for (i in 0 until 255) {
            GF_EXP[i] = value
            GF_LOG[value] = i
            value = value shl 1
            if ((value and 0x100) != 0) {
                value = value xor 0x11D
            }
        }
        for (i in 255 until 512) {
            GF_EXP[i] = GF_EXP[i - 255]
        }
    }

    fun encode(content: String): QrMatrix {
        val rawBytes = content.toByteArray(StandardCharsets.UTF_8)
        val payload = if (rawBytes.size > 180) rawBytes.copyOf(180) else rawBytes

        val spec = VERSION_SPECS.firstOrNull { 2 + payload.size <= it.dataCodewords }
            ?: VERSION_SPECS.last()

        val dataCodewords = encodeDataCodewords(payload, spec)
        val finalCodewords = interleaveAndAddEc(dataCodewords, spec)

        val size = spec.size
        val baseModules = Array(size) { BooleanArray(size) }
        val isFunction = Array(size) { BooleanArray(size) }

        drawFunctionPatterns(spec, baseModules, isFunction)
        placeCodewords(finalCodewords, spec.remainderBits, size, baseModules, isFunction)

        var bestMask = 0
        var bestPenalty = Int.MAX_VALUE
        var bestModules = baseModules

        for (mask in 0..7) {
            val candidate = Array(size) { r -> baseModules[r].copyOf() }
            applyMask(mask, size, candidate, isFunction)
            drawFormatBits(mask, size, candidate)
            val penalty = computePenalty(candidate, size)
            if (penalty < bestPenalty) {
                bestPenalty = penalty
                bestMask = mask
                bestModules = candidate
            }
        }

        // Ensure bestMask format bits are finalized (already drawn in candidate)
        return QrMatrix(size = size, modules = bestModules)
    }

    private fun encodeDataCodewords(payload: ByteArray, spec: VersionSpec): IntArray {
        val totalBits = spec.dataCodewords * 8
        val bits = ArrayList<Int>(totalBits)

        fun appendBits(value: Int, count: Int) {
            for (i in (count - 1) downTo 0) {
                bits.add((value ushr i) and 1)
            }
        }

        // Mode 0100 (Byte), 8-bit character count (Versions 1..9)
        appendBits(0b0100, 4)
        appendBits(payload.size, 8)
        for (b in payload) {
            appendBits(b.toInt() and 0xFF, 8)
        }

        // Terminator up to 4 zeros
        val terminatorLen = minOf(4, totalBits - bits.size)
        repeat(terminatorLen) { bits.add(0) }

        // Pad to byte boundary
        while (bits.size % 8 != 0) {
            bits.add(0)
        }

        val result = IntArray(spec.dataCodewords)
        val byteCount = bits.size / 8
        for (i in 0 until byteCount) {
            var byteVal = 0
            for (bit in 0 until 8) {
                byteVal = (byteVal shl 1) or bits[i * 8 + bit]
            }
            result[i] = byteVal
        }

        // Pad bytes alternating 0xEC, 0x11
        var padByte = 0xEC
        for (i in byteCount until spec.dataCodewords) {
            result[i] = padByte
            padByte = if (padByte == 0xEC) 0x11 else 0xEC
        }

        return result
    }

    private fun interleaveAndAddEc(dataCodewords: IntArray, spec: VersionSpec): IntArray {
        val totalBlocks = spec.g1Blocks + spec.g2Blocks
        val dataBlocks = ArrayList<IntArray>(totalBlocks)
        val ecBlocks = ArrayList<IntArray>(totalBlocks)
        val generator = reedSolomonGenerator(spec.ecPerBlock)

        var offset = 0
        for (i in 0 until spec.g1Blocks) {
            val block = dataCodewords.copyOfRange(offset, offset + spec.g1DataLen)
            offset += spec.g1DataLen
            dataBlocks.add(block)
            ecBlocks.add(reedSolomonRemainder(block, generator, spec.ecPerBlock))
        }
        for (i in 0 until spec.g2Blocks) {
            val block = dataCodewords.copyOfRange(offset, offset + spec.g2DataLen)
            offset += spec.g2DataLen
            dataBlocks.add(block)
            ecBlocks.add(reedSolomonRemainder(block, generator, spec.ecPerBlock))
        }

        val maxDataLen = maxOf(spec.g1DataLen, spec.g2DataLen)
        val totalCodewords = spec.dataCodewords + totalBlocks * spec.ecPerBlock
        val interleaved = IntArray(totalCodewords)
        var outIdx = 0

        for (col in 0 until maxDataLen) {
            for (b in 0 until totalBlocks) {
                if (col < dataBlocks[b].size) {
                    interleaved[outIdx++] = dataBlocks[b][col]
                }
            }
        }
        for (col in 0 until spec.ecPerBlock) {
            for (b in 0 until totalBlocks) {
                interleaved[outIdx++] = ecBlocks[b][col]
            }
        }

        return interleaved
    }

    private fun gfMul(a: Int, b: Int): Int {
        if (a == 0 || b == 0) return 0
        return GF_EXP[GF_LOG[a] + GF_LOG[b]]
    }

    private fun reedSolomonGenerator(degree: Int): IntArray {
        var g = intArrayOf(1)
        var r = 1
        for (i in 0 until degree) {
            val factor = intArrayOf(1, r)
            val prod = IntArray(g.size + 1)
            for (a in g.indices) {
                for (b in factor.indices) {
                    prod[a + b] = prod[a + b] xor gfMul(g[a], factor[b])
                }
            }
            g = prod
            r = gfMul(r, 2)
        }
        return g
    }

    private fun reedSolomonRemainder(data: IntArray, generator: IntArray, ecCount: Int): IntArray {
        val rem = IntArray(ecCount)
        for (b in data) {
            val factor = b xor rem[0]
            System.arraycopy(rem, 1, rem, 0, ecCount - 1)
            rem[ecCount - 1] = 0
            for (j in 0 until ecCount) {
                rem[j] = rem[j] xor gfMul(generator[j + 1], factor)
            }
        }
        return rem
    }

    private fun drawFunctionPatterns(
        spec: VersionSpec,
        modules: Array<BooleanArray>,
        isFunction: Array<BooleanArray>
    ) {
        val size = spec.size

        fun setFunc(r: Int, c: Int, dark: Boolean) {
            if (r in 0 until size && c in 0 until size) {
                modules[r][c] = dark
                isFunction[r][c] = true
            }
        }

        fun drawFinder(top: Int, left: Int) {
            for (dr in -1..7) {
                for (dc in -1..7) {
                    val r = top + dr
                    val c = left + dc
                    if (r !in 0 until size || c !in 0 until size) continue
                    val dist = maxOf(kotlin.math.abs(dr - 3), kotlin.math.abs(dc - 3))
                    val dark = dist == 0 || dist == 1 || dist == 3
                    setFunc(r, c, dark)
                }
            }
        }

        drawFinder(0, 0)
        drawFinder(0, size - 7)
        drawFinder(size - 7, 0)

        // Timing patterns
        for (i in 8 until size - 8) {
            val dark = (i % 2) == 0
            setFunc(6, i, dark)
            setFunc(i, 6, dark)
        }

        // Alignment patterns
        val centers = spec.alignmentCenters
        for (rCenter in centers) {
            for (cCenter in centers) {
                // Skip if overlapping any of the 3 finder patterns
                if ((rCenter <= 8 && cCenter <= 8) ||
                    (rCenter <= 8 && cCenter >= size - 9) ||
                    (rCenter >= size - 9 && cCenter <= 8)
                ) {
                    continue
                }
                for (dr in -2..2) {
                    for (dc in -2..2) {
                        val dist = maxOf(kotlin.math.abs(dr), kotlin.math.abs(dc))
                        setFunc(rCenter + dr, cCenter + dc, dist != 1)
                    }
                }
            }
        }

        // Dark module
        setFunc(size - 8, 8, true)

        // Reserve format info cells
        for (i in 0..8) {
            if (i != 6) {
                isFunction[8][i] = true
                isFunction[i][8] = true
            }
        }
        for (i in (size - 8) until size) {
            isFunction[8][i] = true
        }
        for (i in (size - 7) until size) {
            isFunction[i][8] = true
        }

        // Version info for versions >= 7
        if (spec.version >= 7) {
            val versionBits = encodeVersionBits(spec.version)
            for (i in 0 until 18) {
                val bit = ((versionBits ushr i) and 1) != 0
                val a = size - 11 + (i % 3)
                val b = i / 3
                setFunc(b, a, bit)
                setFunc(a, b, bit)
            }
        }
    }

    private fun encodeVersionBits(version: Int): Int {
        var rem = version
        for (i in 0 until 12) {
            rem = (rem shl 1) xor ((rem ushr 11) * 0x1F25)
        }
        return (version shl 12) or rem
    }

    private fun placeCodewords(
        codewords: IntArray,
        remainderBits: Int,
        size: Int,
        modules: Array<BooleanArray>,
        isFunction: Array<BooleanArray>
    ) {
        val totalBits = codewords.size * 8 + remainderBits
        var bitIndex = 0
        var col = size - 1

        while (col >= 1) {
            if (col == 6) col--
            for (vert in 0 until size) {
                for (dx in 0..1) {
                    val c = col - dx
                    val upward = ((col + 1) and 2) == 0
                    val r = if (upward) size - 1 - vert else vert
                    if (!isFunction[r][c] && bitIndex < totalBits) {
                        val cwIndex = bitIndex ushr 3
                        val bit = if (cwIndex < codewords.size) {
                            ((codewords[cwIndex] ushr (7 - (bitIndex and 7))) and 1) != 0
                        } else {
                            false
                        }
                        modules[r][c] = bit
                        bitIndex++
                    }
                }
            }
            col -= 2
        }
    }

    private fun applyMask(
        mask: Int,
        size: Int,
        modules: Array<BooleanArray>,
        isFunction: Array<BooleanArray>
    ) {
        for (r in 0 until size) {
            for (c in 0 until size) {
                if (!isFunction[r][c]) {
                    val invert = when (mask) {
                        0 -> (r + c) % 2 == 0
                        1 -> r % 2 == 0
                        2 -> c % 3 == 0
                        3 -> (r + c) % 3 == 0
                        4 -> (r / 2 + c / 3) % 2 == 0
                        5 -> (r * c) % 2 + (r * c) % 3 == 0
                        6 -> ((r * c) % 2 + (r * c) % 3) % 2 == 0
                        else -> ((r + c) % 2 + (r * c) % 3) % 2 == 0
                    }
                    if (invert) {
                        modules[r][c] = !modules[r][c]
                    }
                }
            }
        }
    }

    private fun drawFormatBits(mask: Int, size: Int, modules: Array<BooleanArray>) {
        // EC Level M = 00
        val data = (0b00 shl 3) or mask
        var rem = data
        for (i in 0 until 10) {
            rem = (rem shl 1) xor ((rem ushr 9) * 0x537)
        }
        val bits = ((data shl 10) or rem) xor 0x5412

        fun bitAt(pos: Int): Boolean = ((bits ushr pos) and 1) != 0

        // Copy 1: Top-left horizontal (bits 14..7) & vertical (bits 6..0)
        for (i in 0..5) {
            modules[8][i] = bitAt(14 - i)
        }
        modules[8][7] = bitAt(8)
        modules[8][8] = bitAt(7)
        modules[7][8] = bitAt(6)
        for (i in 0..5) {
            modules[5 - i][8] = bitAt(5 - i)
        }

        // Copy 2: Bottom-left vertical (bits 14..8) & Top-right horizontal (bits 7..0)
        for (i in 0..6) {
            modules[size - 1 - i][8] = bitAt(14 - i)
        }
        for (i in 0..7) {
            modules[8][size - 8 + i] = bitAt(7 - i)
        }
        modules[size - 8][8] = true
    }

    private fun computePenalty(modules: Array<BooleanArray>, size: Int): Int {
        var penalty = 0

        // N1: 5+ consecutive same-color modules in rows/cols
        for (r in 0 until size) {
            var runColor = modules[r][0]
            var runLen = 1
            for (c in 1 until size) {
                if (modules[r][c] == runColor) {
                    runLen++
                } else {
                    if (runLen >= 5) penalty += 3 + (runLen - 5)
                    runColor = modules[r][c]
                    runLen = 1
                }
            }
            if (runLen >= 5) penalty += 3 + (runLen - 5)
        }

        for (c in 0 until size) {
            var runColor = modules[0][c]
            var runLen = 1
            for (r in 1 until size) {
                if (modules[r][c] == runColor) {
                    runLen++
                } else {
                    if (runLen >= 5) penalty += 3 + (runLen - 5)
                    runColor = modules[r][c]
                    runLen = 1
                }
            }
            if (runLen >= 5) penalty += 3 + (runLen - 5)
        }

        // N2: 2x2 blocks
        for (r in 0 until size - 1) {
            for (c in 0 until size - 1) {
                val color = modules[r][c]
                if (modules[r][c + 1] == color &&
                    modules[r + 1][c] == color &&
                    modules[r + 1][c + 1] == color
                ) {
                    penalty += 3
                }
            }
        }

        // N3: finder-like 1:1:3:1:1 patterns
        fun hasPattern(line: BooleanArray, start: Int): Boolean {
            val patternA = booleanArrayOf(true, false, true, true, true, false, true, false, false, false, false)
            val patternB = booleanArrayOf(false, false, false, false, true, false, true, true, true, false, true)
            var matchA = true
            var matchB = true
            for (i in 0 until 11) {
                if (line[start + i] != patternA[i]) matchA = false
                if (line[start + i] != patternB[i]) matchB = false
            }
            return matchA || matchB
        }

        val colLine = BooleanArray(size)
        for (r in 0 until size) {
            for (c in 0..size - 11) {
                if (hasPattern(modules[r], c)) penalty += 40
            }
        }
        for (c in 0 until size) {
            for (r in 0 until size) colLine[r] = modules[r][c]
            for (r in 0..size - 11) {
                if (hasPattern(colLine, r)) penalty += 40
            }
        }

        // N4: dark module ratio
        var darkCount = 0
        for (r in 0 until size) {
            for (c in 0 until size) {
                if (modules[r][c]) darkCount++
            }
        }
        val total = size * size
        val percent = (darkCount * 100) / total
        val prev5 = (percent / 5) * 5
        val next5 = prev5 + 5
        penalty += minOf(kotlin.math.abs(prev5 - 50) / 5, kotlin.math.abs(next5 - 50) / 5) * 10

        return penalty
    }
}
