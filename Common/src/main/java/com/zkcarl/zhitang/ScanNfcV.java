/*      This file is part of Zhitang (知糖), a proprietary Android CGM application.   */
/*      Copyright (c) zkcarl. All rights reserved.                                   */
/*                                                                                   */
package com.zkcarl.zhitang;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.nfc.Tag;
import android.os.VibrationAttributes;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.provider.CalendarContract;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Arrays;

import com.zkcarl.zhitang.settings.Settings;

import static android.content.Context.VIBRATOR_SERVICE;
import static android.view.View.GONE;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;
import static com.zkcarl.zhitang.Applic.isWearable;
import static com.zkcarl.zhitang.Applic.mgdLmult;
import static com.zkcarl.zhitang.Log.doLog;
import static com.zkcarl.zhitang.Log.showbytes;
import static com.zkcarl.zhitang.MainActivity.systembarBottom;
import static com.zkcarl.zhitang.MainActivity.systembarLeft;
import static com.zkcarl.zhitang.MainActivity.systembarRight;
import static com.zkcarl.zhitang.MainActivity.systembarTop;
import static com.zkcarl.zhitang.settings.Settings.removeContentView;
import static com.zkcarl.zhitang.util.getbutton;
import static com.zkcarl.zhitang.util.getlabel;

public class ScanNfcV {
    private static final String LOG_ID = "ScanNfcV";

    static private byte[] newdevice = null;

    @SuppressWarnings("deprecation")
    public static void failure(Vibrator vibrator) {
        final long[] vibrationPatternFailure = { 0, 500 }; // [ms]
        if (android.os.Build.VERSION.SDK_INT < 26)
            vibrator.vibrate(vibrationPatternFailure, -1);
        else
            vibrator.vibrate(VibrationEffect.createWaveform(vibrationPatternFailure, -1));
    }

    static boolean mayEnablestreaming(Tag tag, byte[] uid, byte[] info) {
        if (!Natives.streamingAllowed()) {
            {
                if (doLog) {
                    Log.d(LOG_ID, "!Natives.streamingAllowed()");
                }
                ;
            }
            ;
            return false;
        }
        if (!AlgNfcV.enableStreaming(tag, info)) {
            {
                if (doLog) {
                    Log.d(LOG_ID, "Enable streaming failed");
                }
                ;
            }
            ;
            return false;
        }

        String sensorident = Natives.getserial(uid, info);
        {
            if (doLog) {
                Log.d(LOG_ID, "Streaming enabled, resetDevice " + sensorident);
            }
            ;
        }
        ;
        if (SensorBluetooth.resetDevice(sensorident))
            askpermission = true;
        return true;
    }

    static AudioAttributes audioattributes;
    static {
        if (android.os.Build.VERSION.SDK_INT >= 21)
            audioattributes = new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build();
    };
    static VibrationAttributes vibrationattributes = android.os.Build.VERSION.SDK_INT < 33 ? null
            : new VibrationAttributes.Builder().setUsage(VibrationAttributes.USAGE_ALARM).build();

    static void vibrates(Vibrator vibrator, final long[] vibrationPatternstart, final int[] amplitude) {
        if (android.os.Build.VERSION.SDK_INT < 33) {
            vibrator.vibrate(VibrationEffect.createWaveform(vibrationPatternstart, amplitude, 1), audioattributes);
        } else {
            vibrator.vibrate(VibrationEffect.createWaveform(vibrationPatternstart, amplitude, 1), vibrationattributes);
        }
    }

    static private boolean askpermission = false;

    @SuppressWarnings("deprecation")
    public static Vibrator getvibrator(Context context) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            return ((VibratorManager) context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE)).getDefaultVibrator();
        } else
            return (Vibrator) context.getSystemService(VIBRATOR_SERVICE);

    }

    public static void startvibration(Vibrator vibrator) {
        if (android.os.Build.VERSION.SDK_INT < 26)
            vibrator.vibrate(new long[] { 0, 100, 10, 50, 50 }, 1);
        else {
            final long[] vibrationPatternstart = { 0, 70, 50, 50, 50, 50, 50 };
            final int[] amplitude = { 0, 255, 150, 0, 255, 50, 0 };
            vibrates(vibrator, vibrationPatternstart, amplitude);
        }
    }

    static private int[] libre3scan(GlucoseCurve curve, MainActivity main, Vibrator vibrator, Tag tag) {
        final int[] managed = com.zkcarl.zhitang.drivers.libre3.Libre3ManagedNfc.scanForUi(tag);
        vibrator.cancel();
        if (managed[0] == com.zkcarl.zhitang.drivers.libre3.Libre3ManagedNfc.RESULT_PAIRED) {
            askpermission = true;
            askcalendar = true;
            curve.render.badscan = managedCalendar(main,
                    com.zkcarl.zhitang.drivers.libre3.Libre3ManagedNfc.lastPairedSensorId());
        } else
            failure(vibrator);
        curve.requestRender();
        return managed;
    }

    static public synchronized boolean scan(GlucoseCurve curve, Tag tag, Runnable setup) {
        boolean completed = false;
        askpermission = false;
        MainActivity main = (MainActivity) (curve.getContext());
        final boolean isLibre3 = com.zkcarl.zhitang.drivers.libre3.Libre3ManagedNfc.isLibre3Tag(tag);
        if (isLibre3 && !main.isLibreScanStepActive(setup)) return false;
        if (!isWearable) {
            if (LegacyScreensAccess.getMenusOn()) {
                Applic.RunOnUiThread(() -> {
                    main.doonback();
                    LegacyScreensAccess.setMenusOn(true);
                });
            }
        }
        var vibrator = getvibrator(main);
        startvibration(vibrator);
        curve.render.stepresult = GlucoseCurve.STEPBACK;
        {
            // Libre 3 needs no library; this check is for Libre 1/2 only.
            if (!isLibre3 && !Natives.gethaslibrary()) {
                vibrator.cancel();
                failure(vibrator);
                return false;
            }
            int value = 0;
            int ret = 0x100000;
            try {
                byte[] uid = tag.getId();
                if (doLog) {
                    String sensid = "";
                    for (var e : uid) {
                        sensid = String.format("%02X", (0xFF & e)) + sensid;
                    }
                    {
                        if (doLog) {
                            Log.i(LOG_ID, "TAG::sensid=" + sensid);
                        }
                        ;
                    }
                    ;
                }
                /*
                 * if(uid.length==8&&uid[6]!=7) {
                 * int[] uit= libre3scan(curve,main,vibrator,tag);
                 * ret=uit[0];
                 * value=uit[1];
                 * }
                 * else
                 */
                {
                    byte[] info = AlgNfcV.nfcinfotimes(tag, (isLibre3 || doLog) ? 1 : 10);
                    // Restricted mode: a tap may still read a sensor this phone already has,
                    // but activating or adding one needs Libre on the adult's list.
                    final boolean restrictedRefusal = RestrictedMode.refusesNfcSensor(isLibre3,
                            (info != null && info.length == 6) ? Natives.getserial(uid, info) : null);
                    if (restrictedRefusal) {
                        ret = 17;
                        vibrator.cancel();
                        Applic.argToaster(main, main.getString(R.string.restricted_sensors_locked),
                                android.widget.Toast.LENGTH_LONG);
                    } else if (info == null || info.length != 6) {
                        if (isLibre3) {
                            // The user can leave setup during the initial NFC probe.
                            if (!main.isLibreScanStepActive(setup)) {
                                vibrator.cancel();
                                return false;
                            }
                            int[] uit = libre3scan(curve, main, vibrator, tag);
                            ret = uit[0];
                            value = uit[1];
                        } else {
                            ret = 17;
                            {
                                if (doLog) {
                                    Log.i(LOG_ID, "Read Tag Info Error");
                                }
                                ;
                            }
                            ;
                            vibrator.cancel();
                        }
                    } else {
                        byte[] data;
                        if ((data = AlgNfcV.readNfcTag(tag, uid, info)) != null) {
                            curve.render.badscan = 0xff;
                            curve.requestRender();
                            if (doLog) {
                                Log.d(LOG_ID, "Read Tag");
                            }
                            ;
                            /*
                             * showbytes("uid",uid);};}
                             * {if(doLog){showbytes("info",info);};}
                             * {if(doLog){showbytes("data",data);
                             */
                            int uit = Natives.nfcdata(uid, info, data);
                            value = uit & 0xFFFF;
                            Log.format("glucose=%.1f\n", (float) value / mgdLmult);
                            ret = uit >> 16;
                            String scannedSensorIdent = Natives.getserial(uid, info);
                            if ((ret & RESTART_BLE_FLAG) != 0) {
                                // The scan rebuilt the sensor's state without a glucose value;
                                // BLE never started without that state.
                                ret &= ~RESTART_BLE_FLAG;
                                if (doLog) {
                                    Log.d(LOG_ID, "State rebuilt, resetDevice " + scannedSensorIdent);
                                }
                                if (SensorBluetooth.resetDevice(scannedSensorIdent))
                                    askpermission = true;
                            }
                            if (shouldSyncDecodedHistory(ret, value)) {
                                HistorySyncAccess.mergeFullSyncForSensor(scannedSensorIdent);
                            }
                            if (newdevice != null && Arrays.equals(newdevice, uid) && Applic.app.canusebluetooth()) {
                                if (value != 0 || (ret & 0xFF) == 5 || (ret & 0xFF) == 7) {
                                    if (SensorBluetooth.resetDevice(scannedSensorIdent))
                                        askpermission = true;
                                    newdevice = null;
                                }
                            }
                            {
                                if (doLog) {
                                    Log.d(LOG_ID, "Badscan " + ret);
                                }
                                ;
                            }
                            ;
                            vibrator.cancel();
                            switch (ret & 0xFF) {
                                case 8: {
                                    mayEnablestreaming(tag, uid, info);
                                    ret = 0;
                                    break;
                                }
                                case 9: {
                                    String sensorident = Natives.getserial(uid, info);
                                    {
                                        if (doLog) {
                                            Log.d(LOG_ID, "Streaming enabled, resetDevice " + sensorident);
                                        }
                                        ;
                                    }
                                    ;
                                    if (SensorBluetooth.resetDevice(sensorident))
                                        askpermission = true;
                                }
                                    ret = 0;
                                    break;
                                case 4:
                                    SensorBluetooth.sensorEnded(Natives.getserial(uid, info));
                                    ;
                                    break;
                                case 3: {
                                    if (value == 0) {

                                        boolean actsuccess = AlgNfcV.activate(tag, info, uid);
                                        if (actsuccess) {
                                            final long[] needsactivationthrill = { 20, 10, 40, 5, 2, 15, 35, 7, 12 }; // [ms]
                                            if (android.os.Build.VERSION.SDK_INT < 26) {
                                                vibrator.vibrate(needsactivationthrill, -1);
                                            } else {
                                                final int[] needsactivationthrillamp = { 0, 255, 0, 255, 0, 255, 0, 255,
                                                        0 }; //
                                                vibrator.vibrate(VibrationEffect.createWaveform(needsactivationthrill,
                                                        needsactivationthrillamp, -1));
                                            }
                                            newdevice = uid;
                                        } else {
                                            failure(vibrator);
                                        }
                                        main.runOnUiThread(() -> {
                                            main.activateresult(actsuccess);

                                        });

                                        ret = 0;
                                    }
                                    ;
                                }
                                    ;
                                    break;
                                case 0x85:
                                    mayEnablestreaming(tag, uid, info);
                                    ret &= ~0x80;

                                case 5: {
                                    final long[] newsensorwait = { 50, 300, 100, 10 };
                                    if (android.os.Build.VERSION.SDK_INT < 26)
                                        vibrator.vibrate(newsensorwait, -1);
                                    else
                                        vibrator.vibrate(VibrationEffect.createWaveform(newsensorwait, -1));
                                    String sensorident = Natives.getserial(uid, info);
                                    curve.render.badscan = calendar(main, ret, sensorident, 0L);
                                }
                                    ;
                                    break;
                                case 0x87:
                                    mayEnablestreaming(tag, uid, info);
                                    ret &= ~0x80;
                                case 7:
                                    final long[] newsensorVib = { 50, 150, 50, 50, 12, 8, 15, 73 };
                                    if (android.os.Build.VERSION.SDK_INT < 26)
                                        vibrator.vibrate(newsensorVib, -1);
                                    else
                                        vibrator.vibrate(VibrationEffect.createWaveform(newsensorVib, -1));
                                    String sensorident = Natives.getserial(uid, info);
                                    curve.render.badscan = calendar(main, ret, sensorident, 0L);
                                    // ret=0;
                                    break;
                            }
                            ;
                        }

                        else {
                            ret = 18;
                            vibrator.cancel();
                            {
                                if (doLog) {
                                    Log.i(LOG_ID, "Read Tag Data Error");
                                }
                                ;
                            }
                            ;
                        }
                    }
                }
            } catch (Throwable error) {
                ret = 19;
                vibrator.cancel();
                String mess = error.getMessage();
                if (mess == null)
                    mess = "unknown error";
                Log.stack(LOG_ID, mess, error);

                failure(vibrator);

            }
            // A successful pairing, reading or warm-up finishes setup. Leave failures
            // and a first activation needing another tap on the scan step.
            completed = completesSetup(ret, value);
            if (value == 0) {
                curve.render.badscan = ret;
                failure(vibrator);
            }
        }
        curve.requestRender();
        if (curve.waitnfc) {
            curve.waitnfc = false;
            ((MainActivity) curve.getContext()).setnfc();
        }
        main.runOnUiThread(() -> {
            if (main.curve.numcontrol != null)
                main.curve.numcontrol.setVisibility(GONE);
            main.curve.numberview.closenumview();
            Settings.closeview();
            if (askpermission)
                main.finepermission();
        });
        return completed;
    }

    static boolean completesSetup(int resultCode, int value) {
        // After the streaming flags are handled, the high byte still carries warm-up minutes.
        int status = resultCode & 0xFF;
        return value > 0 || status == 5 || status == 7;
    }

    /** Set by {@code Natives.nfcdata} (g.cpp {@code restartBleFlag}), after the shift by 16. */
    static final int RESTART_BLE_FLAG = 0x40;

    static boolean shouldSyncDecodedHistory(int resultCode, int glucoseValue) {
        return glucoseValue > 0 || (resultCode & 0x7F) <= 9;
    }

    static private void newsensor(Activity act, String text, String name, long accountid) {
        if (!isWearable) {
            XInfuus.sendSensorActivateBroadcast(act, name, Natives.laststarttime());
        }

        var metrics = act.getResources().getDisplayMetrics();
        int width = metrics.widthPixels;
        int pad = width / 30;
        {
            if (doLog) {
                Log.i(LOG_ID, "newsensor " + name);
            }
            ;
        }
        ;
        act.runOnUiThread(() -> {
            TextView nameview = getlabel(act, name);
            nameview.setTextSize(TypedValue.COMPLEX_UNIT_PX, Applic.largefontsize);
            TextView tv = getlabel(act, text);
            if (!isWearable)
                tv.setTextSize(TypedValue.COMPLEX_UNIT_PX, Applic.largefontsize);

            CheckBox calBox = new CheckBox(act);
            calBox.setPadding(0, pad, 0, pad);
            long timedata = Natives.getSensorEndData(name);
            final var endtime = (timedata & 0xFFFFFFFFL) * 1000L;
            calBox.setChecked((timedata >> 32) != 0L);
            calBox.setText(R.string.addsensorenddate);
            final boolean stillused = endtime > System.currentTimeMillis();
            if (!stillused)
                calBox.setVisibility(GONE);

            Button ok = getbutton(act, R.string.ok);

            Layout lay = new Layout(act, (l, w, h) -> {
                return new int[] { w, h };
            }, new View[] { nameview }, new View[] { tv }, new View[] { calBox }, new View[] { ok });
            ok.setOnClickListener(v -> {
                removeContentView(lay);
                if (stillused && calBox.isChecked()) {
                    insertcalendar(act, name, endtime, accountid);
                } else
                    askcalendar = false;
            });
            lay.setPadding(pad, pad, pad, pad);
            lay.setBackgroundColor(Applic.backgroundcolor);

            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                lay.setOnApplyWindowInsetsListener((v, insets) -> {
                    int top = insets.getSystemWindowInsetTop();
                    int bottom = insets.getSystemWindowInsetBottom();
                    v.setPadding(insets.getSystemWindowInsetLeft() + pad, top + pad,
                            insets.getSystemWindowInsetRight() + pad, bottom + pad);
                    return insets.consumeSystemWindowInsets();
                });
            }
            android.widget.FrameLayout.LayoutParams params = new android.widget.FrameLayout.LayoutParams(WRAP_CONTENT,
                    WRAP_CONTENT);
            params.gravity = android.view.Gravity.CENTER;
            act.addContentView(lay, params);
        });
    }

    static boolean askcalendar = true;

    static int managedCalendar(Activity act, String serial) {
        if (!askcalendar || serial == null)
            return 0;
        final var record = com.zkcarl.zhitang.drivers.libre3.Libre3Persistence.INSTANCE.loadSensor(act, serial);
        if (record == null)
            return 0;
        final long readyAt = record.getStartTimeMs() + record.getWarmupMinutes() * 60_000L;
        final long waitmin = (readyAt - System.currentTimeMillis() + 59_999L) / 60_000L;
        final String mess = (waitmin > 0)
                ? (act.getString(R.string.sensor) + " " + serial + act.getString(R.string.ready_in) + waitmin + " "
                        + act.getString(R.string.minutes))
                : act.getString(R.string.ready_for_use);
        if (!isWearable && com.zkcarl.zhitang.drivers.libre3.Libre3ManagedNfc.lastScanActivated()) {
            XInfuus.sendSensorActivateBroadcast(act, serial, record.getStartTimeMs() / 1000L);
        }
        final long account = Natives.getlibreAccountIDnumber();
        final long shownAccount = (account & 0xFFFFFFFFL) == record.getReceiverId() ? account : 0L;
        newsensor(act, mess, serial, shownAccount);
        return 0;
    }

    static int calendar(Activity act, int ret, String name, long accountid) {
        if (askcalendar) {
            int waitmin = (ret & 0xff) == 5 ? ret >> 8 : 0;
            String mess = (waitmin > 0)
                    ? (act.getString(R.string.sensor) + " " + name + act.getString(R.string.ready_in) + waitmin + " "
                            + act.getString(R.string.minutes))
                    : act.getString(R.string.ready_for_use);
            newsensor(act, mess, name, accountid);
            return 0;
        } else
            return ret;
    }

    private static void insertcalendar(Activity act, String name, long endtime, long accountid) {
        /*
         * long endtime=Natives.sensorends()*1000L;
         * if(endtime<= System.currentTimeMillis())
         * return;
         */

        try {
            Intent intent = new Intent(Intent.ACTION_INSERT)
                    .putExtra(CalendarContract.Events.TITLE, act.getString(R.string.enddatesensor) + name)
                    .putExtra(CalendarContract.Events.DESCRIPTION,
                            act.getString(R.string.sensor) + " " + name + act.getString(R.string.endstime)
                                    + (accountid > 0L
                                            ? "\n" + act.getString(R.string.libreview_account_id) + ": " + accountid
                                            : ""))
                    .setData(CalendarContract.Events.CONTENT_URI)
                    .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, endtime)
                    .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endtime + 1000L);
            {
                if (doLog) {
                    Log.i(LOG_ID, "start calendar app");
                }
                ;
            }
            ;
            act.startActivity(intent);
            askcalendar = false;
        } catch (Throwable error) {
            String mess = error.getMessage();
            if (mess == null)
                mess = "Exception";
            Log.stack(LOG_ID, mess, error);
            Toast.makeText(act, mess, Toast.LENGTH_LONG).show();
        }
    }
}
