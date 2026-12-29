package com.zkcarl.zhitang.xiaomi

/**
 * SPP v2 data packets are accepted strictly in sequence and acknowledged
 * cumulatively. A frame that arrives ahead of the expected sequence is dropped
 * together with everything sent after it until that frame is resent.
 */
internal class XiaomiBandSendWindow {
    data class Frame(val sequence: Int, val bytes: ByteArray)

    private val unacked = ArrayDeque<Frame>()
    private var nextSequence = 0

    @Synchronized
    fun nextSequence(): Int {
        val sequence = nextSequence
        nextSequence = (nextSequence + 1) and 0xff
        return sequence
    }

    @Synchronized
    fun onSent(sequence: Int, bytes: ByteArray) {
        unacked.addLast(Frame(sequence, bytes))
        while (unacked.size > MAX_TRACKED) unacked.removeFirst()
    }

    /** @return how many frames this cumulative ack released */
    @Synchronized
    fun onAck(sequence: Int): Int {
        if (unacked.none { it.sequence == sequence }) return 0
        var released = 0
        while (unacked.isNotEmpty()) {
            val frame = unacked.removeFirst()
            released++
            if (frame.sequence == sequence) break
        }
        return released
    }

    /**
     * NACK carries the next sequence the band expects. Everything before it is
     * already accepted.
     */
    @Synchronized
    fun onNack(expectedSequence: Int): Int = onAck((expectedSequence - 1) and 0xff)

    @Synchronized
    fun unackedCount(): Int = unacked.size

    @Synchronized
    fun oldestSequence(): Int = unacked.firstOrNull()?.sequence ?: -1

    @Synchronized
    fun unackedFrames(): List<Frame> = unacked.toList()

    @Synchronized
    fun clear() {
        unacked.clear()
        nextSequence = 0
    }

    companion object {
        const val MAX_TRACKED = 128
    }
}
