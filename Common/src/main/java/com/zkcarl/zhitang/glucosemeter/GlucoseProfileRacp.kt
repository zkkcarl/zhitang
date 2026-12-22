package com.zkcarl.zhitang.glucosemeter

/** Public Glucose Service Record Access Control Point opcodes. */
object GlucoseProfileRacp {
    const val REPORT_STORED_RECORDS = 0x01
    const val OPERATOR_ALL = 0x01
    const val OPERATOR_LAST = 0x06
    const val RESPONSE_CODE = 0x06
    const val SUCCESS = 0x01
    const val NO_RECORDS = 0x06

    @JvmField
    val REPORT_ALL: ByteArray = byteArrayOf(REPORT_STORED_RECORDS.toByte(), OPERATOR_ALL.toByte())

    @JvmField
    val REPORT_LAST: ByteArray = byteArrayOf(REPORT_STORED_RECORDS.toByte(), OPERATOR_LAST.toByte())

    fun isSuccess(response: ByteArray?): Boolean =
        response != null &&
            response.size >= 4 &&
            (response[0].toInt() and 0xFF) == RESPONSE_CODE &&
            (response[3].toInt() and 0xFF) == SUCCESS

    fun isEmpty(response: ByteArray?): Boolean =
        response != null &&
            response.size >= 4 &&
            (response[0].toInt() and 0xFF) == RESPONSE_CODE &&
            (response[3].toInt() and 0xFF) == NO_RECORDS
}
