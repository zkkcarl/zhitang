package com.zkcarl.zhitang.xiaomi

/**
 * MASS file bytes for a Band 9 Pro install.
 *
 * The first block is a 22-byte header, the remaining file bytes, and a CRC-32
 * of that header plus those file bytes. Each channel-2 part starts with the
 * little-endian part count and a 1-based part index. [segmentLength] includes
 * those four bytes.
 */
object XiaomiBandMass {
    const val TYPE_WATCHFACE = 0x10
    const val TYPE_QUICK_APP = 0x40
    const val DEFAULT_SLICE = 4096
    private const val HEADER = 22
    private const val CHUNK = 10 * 1024 * 1024

    fun md5(bytes: ByteArray): ByteArray =
        java.security.MessageDigest.getInstance("MD5").digest(bytes)

    fun header(dataType: Int, fileMd5: ByteArray, fileLength: Int, sentLength: Int): ByteArray {
        require(fileMd5.size == 16)
        require(sentLength in 0..fileLength)
        val head = ByteArray(HEADER)
        head[0] = 0
        head[1] = dataType.toByte()
        fileMd5.copyInto(head, 2)
        val remain = fileLength - sentLength
        head[18] = (remain and 0xff).toByte()
        head[19] = ((remain ushr 8) and 0xff).toByte()
        head[20] = ((remain ushr 16) and 0xff).toByte()
        head[21] = ((remain ushr 24) and 0xff).toByte()
        return head
    }

    fun crc32(data: ByteArray, offset: Int = 0, length: Int = data.size - offset): Int {
        var crc = 0xffffffff.toInt()
        val end = offset + length
        var i = offset
        while (i < end) {
            crc = crc xor (data[i].toInt() and 0xff)
            repeat(8) {
                crc = if (crc and 1 != 0) (crc ushr 1) xor 0xEDB88320.toInt() else crc ushr 1
            }
            i++
        }
        return crc xor 0xffffffff.toInt()
    }

    fun parts(
        fileBytes: ByteArray,
        dataType: Int,
        fileMd5: ByteArray,
        segmentLength: Int,
        sentLength: Int = 0,
    ): List<ByteArray> {
        require(fileBytes.isNotEmpty())
        require(segmentLength > 4)
        require(sentLength in 0 until fileBytes.size)
        val head = header(dataType, fileMd5, fileBytes.size, sentLength)
        val crc = crcHeaderAndFile(head, fileBytes, sentLength)
        val bodyCapacity = segmentLength - 4
        val remaining = fileBytes.size - sentLength
        val pendingCount = (remaining + CHUNK - 1) / CHUNK
        var total = 0
        for (pendingIndex in 0 until pendingCount) {
            val chunkLength = minOf(CHUNK, remaining - pendingIndex * CHUNK)
            val bodyLength = chunkLength +
                (if (pendingIndex == 0) head.size else 0) +
                (if (pendingIndex == pendingCount - 1) 4 else 0)
            total += (bodyLength + bodyCapacity - 1) / bodyCapacity
        }
        require(total in 1..0xffff)
        val out = ArrayList<ByteArray>(total)
        var sequence = 1
        for (pendingIndex in 0 until pendingCount) {
            val fileStart = sentLength + pendingIndex * CHUNK
            val fileEnd = minOf(fileStart + CHUNK, fileBytes.size)
            val prefix = if (pendingIndex == 0) head else ByteArray(0)
            val suffix = if (pendingIndex == pendingCount - 1) {
                byteArrayOf(
                    (crc and 0xff).toByte(),
                    ((crc ushr 8) and 0xff).toByte(),
                    ((crc ushr 16) and 0xff).toByte(),
                    ((crc ushr 24) and 0xff).toByte(),
                )
            } else {
                ByteArray(0)
            }
            val bodyLength = prefix.size + (fileEnd - fileStart) + suffix.size
            var bodyOffset = 0
            while (bodyOffset < bodyLength) {
                val take = minOf(bodyCapacity, bodyLength - bodyOffset)
                val packet = ByteArray(4 + take)
                packet[0] = (total and 0xff).toByte()
                packet[1] = ((total ushr 8) and 0xff).toByte()
                packet[2] = (sequence and 0xff).toByte()
                packet[3] = ((sequence ushr 8) and 0xff).toByte()
                for (i in 0 until take) {
                    val bodyIndex = bodyOffset + i
                    packet[4 + i] = when {
                        bodyIndex < prefix.size -> prefix[bodyIndex]
                        bodyIndex < prefix.size + (fileEnd - fileStart) ->
                            fileBytes[fileStart + bodyIndex - prefix.size]
                        else -> suffix[bodyIndex - prefix.size - (fileEnd - fileStart)]
                    }
                }
                out.add(packet)
                sequence++
                bodyOffset += take
            }
        }
        return out
    }

    /**
     * [negotiated] is the device L2 body limit: channel, opcode, part header,
     * and fragment. The returned part length leaves those two channel bytes out.
     */
    fun segmentLength(negotiated: Int, maxPacketSize: Int): Int {
        val slice = if (negotiated > 6) negotiated else DEFAULT_SLICE
        val part = slice - 2
        val packetCap = if (maxPacketSize > 6) maxPacketSize - 2 else part
        return part.coerceAtMost(packetCap).coerceAtLeast(22)
    }

    private fun crcHeaderAndFile(header: ByteArray, fileBytes: ByteArray, sentLength: Int): Int {
        var crc = 0xffffffff.toInt()
        fun add(byte: Int) {
            crc = crc xor byte
            repeat(8) {
                crc = if (crc and 1 != 0) (crc ushr 1) xor 0xEDB88320.toInt() else crc ushr 1
            }
        }
        for (b in header) add(b.toInt() and 0xff)
        for (i in sentLength until fileBytes.size) add(fileBytes[i].toInt() and 0xff)
        return crc xor 0xffffffff.toInt()
    }
}
