/*      This file is part of Zhitang (知糖), a proprietary Android CGM application.   */
/*      Copyright (c) zkcarl. All rights reserved.                                   */
/*                                                                                   */
package com.zkcarl.zhitang;

import android.app.Application;

import static com.zkcarl.zhitang.Natives.hasalarmloss;

/**
 * Abstract since it implements GlucoseAlarmHandler without handlealarm(): the base is never
 * instantiated on its own (nothing news it up), and requiring the override at compile time is
 * the point -- today a flavour could forget handlealarm() and nothing would say so until the
 * alarm fired.
 */
public abstract class SuperGlucoseAlarms implements GlucoseAlarmHandler {
    final private static String LOG_ID="SuperGlucoseAlarms";
public SuperGlucoseAlarms(Application context) {
	Notify.init(context);
	com.zkcarl.zhitang.alerts.AlertRuntimeManager.INSTANCE.ensureMonitoring();
	// An unanswered alarm may already be outstanding from before a restart, so the
	// SMS watchdog has to come up with the alert runtime rather than on first edit.
	com.zkcarl.zhitang.sms.SmsWatchdog.ensureRunning(context);
	}

//static final long showtime = Notify.glucosetimeout;


public	static long waitmmsec() {
	final short minutes = Natives.readalarmsuspension(4);
	final long mmsec = (minutes * 60 - 20) * 1000L;
	return mmsec;
	}


boolean saidloss = false;

    @Override
public  void setLossAlarm() {
    if(hasalarmloss()) {
         saidloss = false;
         final long nu = System.currentTimeMillis();
         SuperGattCallback.lastfoundL=nu;
//         Libre2GattCallback.oldtime = nu + Notify.glucosetimeout;
         LossOfSensorAlarm.setalarm(Applic.app, nu + waitmmsec());
       }
}

/**
 * A sensor sends data that gives no reading yet, so {@link #setagealarm} was never called for
 * it. Has its silence noticed as well. An outage that is already counted keeps its start: if it
 * is overdue, the next check is one interval away, in which a joined sensor can load its history.
 */
public static void expectReading() {
    if (!hasalarmloss()) return;
    long lastReading = SuperGattCallback.lastfoundL;
    if (lastReading <= 0L) {
        lastReading = Natives.lastglucosetime();
    }
    final long now = System.currentTimeMillis();
    if (lastReading + waitmmsec() > now) {
        LossOfSensorAlarm.setalarm(Applic.app, Math.max(now, lastReading + Notify.glucosetimeout));
    } else if (lastReading > 0L) {
        LossOfSensorAlarm.setalarm(Applic.app, now + Notify.glucosetimeout);
    } else if (SuperGattCallback.glucosealarms != null) {
        SuperGattCallback.glucosealarms.setLossAlarm();
    }
}

    @Override
public void setagealarm(final long numsec,long showtime) {
    Notify.stoplossalarm();

    saidloss = false;
    SuperGattCallback.lastfoundL=numsec;
   // Libre2GattCallback.oldtime = numsec + showtime;
    var oldtime = numsec + showtime;
    LossOfSensorAlarm.setalarm(Applic.app, oldtime);
    }



		}
