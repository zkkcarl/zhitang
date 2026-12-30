package com.zkcarl.zhitang.ui

import com.zkcarl.zhitang.drivers.nightscout.NightscoutModePreference

/**
 * Single place for Share-and-Follow navigation strings so the hub, search index,
 * and individual screens do not invent parallel spellings.
 */
internal object ShareFollowRoutes {
    const val HUB = "settings/share-and-follow"
    const val HUB_FOLLOW = "settings/share-and-follow/follow"

    const val NIGHTSCOUT = "settings/nightscout"
    const val NIGHTSCOUT_UPLOAD = "settings/nightscout/upload"
    const val NIGHTSCOUT_FOLLOW = "settings/nightscout/follow"
    const val NIGHTSCOUT_SEND_LOG = "settings/nightscout/send-log"

    const val DEXCOM_SHARE = "settings/dexcom-share"
    const val CLARITY = "settings/clarity"
    const val MQ_ACCOUNT = "settings/mq-account"
    const val MQ_FOLLOWER = "settings/mq-follower"
    const val OUTBOUND_API = "settings/outbound-api"
    const val API_SOURCE = "settings/api-source"
    const val WEB_SERVER = "settings/webserver"
    const val LIBREVIEW = "settings/libreview"
    const val LIBRE3 = "settings/libre3"
    const val MIRROR = "settings/mirror"
    const val PHONE_APPS = "settings/phone-apps"
    const val HEALTH_CONNECT = "settings/health-connect"

    fun hub(followTab: Boolean = false): String =
        if (followTab) HUB_FOLLOW else HUB

    fun nightscout(mode: NightscoutModePreference.Mode? = null): String = when (mode) {
        NightscoutModePreference.Mode.UPLOAD -> NIGHTSCOUT_UPLOAD
        NightscoutModePreference.Mode.FOLLOW -> NIGHTSCOUT_FOLLOW
        null -> NIGHTSCOUT
    }

    fun nightscoutModeOf(route: String?): NightscoutModePreference.Mode? = when (route) {
        NIGHTSCOUT_UPLOAD -> NightscoutModePreference.Mode.UPLOAD
        NIGHTSCOUT_FOLLOW -> NightscoutModePreference.Mode.FOLLOW
        else -> null
    }
}
