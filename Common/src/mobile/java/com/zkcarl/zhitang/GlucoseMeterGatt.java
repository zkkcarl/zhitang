/*      This file is part of Zhitang (知糖), a proprietary Android CGM application.   */
/*      Copyright (c) zkcarl. All rights reserved.                                   */
/*                                                                                   */
package com.zkcarl.zhitang;


import static android.bluetooth.BluetoothDevice.BOND_BONDED;
import static android.bluetooth.BluetoothDevice.BOND_NONE;
import static android.bluetooth.BluetoothGatt.GATT_INSUFFICIENT_AUTHENTICATION;
import static android.bluetooth.BluetoothGatt.GATT_SUCCESS;
import static android.webkit.ConsoleMessage.MessageLevel.LOG;
import static com.zkcarl.zhitang.AccuGattCallback.ManufacturerNameCharUUID;
//import static com.zkcarl.zhitang.BluetoothGlucoseMeter.bondString;
import static com.zkcarl.zhitang.Applic.app;
import static com.zkcarl.zhitang.BluetoothGlucoseMeter.mBluetoothAdapter;
import static com.zkcarl.zhitang.Libre2GattCallback.showCharacter;
import static com.zkcarl.zhitang.Log.doLog;
import static com.zkcarl.zhitang.Natives.showbytes;
import static com.zkcarl.zhitang.SuperGattCallback.bondString;
import static com.zkcarl.zhitang.SuperGattCallback.enableIndicationnote;
import static com.zkcarl.zhitang.SuperGattCallback.enableNotificationnote;
import static com.zkcarl.zhitang.util.sleep;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothGatt;
import android.bluetooth.BluetoothGattCallback;
import android.bluetooth.BluetoothGattCharacteristic;
import android.bluetooth.BluetoothGattDescriptor;
import android.bluetooth.BluetoothProfile;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;

import androidx.annotation.NonNull;

import java.util.List;
import java.util.concurrent.TimeUnit;

import com.zkcarl.zhitang.glucosemeter.MeterClockSync;
import com.zkcarl.zhitang.glucosemeter.MeterLinkOutcome;
import com.zkcarl.zhitang.glucosemeter.MeterLinkPacer;
import com.zkcarl.zhitang.glucosemeter.MeterSyncPacing;
import com.zkcarl.zhitang.glucosemeter.SatelliteMeterCredentials;
import com.zkcarl.zhitang.glucosemeter.SatelliteMeterProtocol;
import com.zkcarl.zhitang.glucosemeter.SatelliteMeterSession;
import com.zkcarl.zhitang.glucosemeter.SatelliteSessionUpdate;
import com.zkcarl.zhitang.glucosemeter.VerioSession;
import com.zkcarl.zhitang.glucosemeter.VivaChekMeterSession;

public  class GlucoseMeterGatt  extends BluetoothGattCallback {
    MeterList.MeterView view=null;
    final static private String LOG_ID="GlucoseMeterGatt";
    // Direct connect (false) right after we've just seen the device advertise -
    // from the picker or from MeterScanner matching a configured meter - then
    // back to the whitelist-based background connect (true) once we're in.
    // Meters like the Contour Plus advertise in sub-second bursts with long
    // gaps; the whitelist scan behind autoConnect=true is nowhere near
    // aggressive enough to catch that window, so a fresh sighting always
    // needs a direct connectGatt() to have a real chance of landing.
    private boolean autoConnect=true;
    protected BluetoothGatt mBluetoothGatt;
    public BluetoothDevice mActiveBluetoothDevice;
    public final int meterIndex;
    static private final boolean useConnect=(Build.VERSION.SDK_INT >26);
    /** Framework-facing wrapper; never pass {@code this} raw to connectGatt. */
    private volatile BluetoothGattCallback guardedCallback;
    public GlucoseMeterGatt(int index) {  
       meterIndex=index;

        }

    final BluetoothGattCallback asGuardedCallback() {
        BluetoothGattCallback existing = guardedCallback;
        if (existing == null) {
            synchronized (this) {
                existing = guardedCallback;
                if (existing == null) {
                    existing = new GuardedGattCallback(this, this::onGattCallbackFailure);
                    guardedCallback = existing;
                }
            }
        }
        return existing;
    }

    /** Controlled exit for a BLE binder-thread failure. Never rethrows. */
    final void onGattCallbackFailure(String what, Throwable t) {
        try {
            CrashGuard.recordFailure(LOG_ID + "#" + meterIndex, what, t);
            Log.stack(LOG_ID, meterIndex + " " + what, t);
            close();
            if (t instanceof SecurityException) {
                String uit = (Build.VERSION.SDK_INT > 30)
                        ? Applic.getContext().getString(R.string.turn_on_nearby_devices_permission)
                        : (t.getMessage() != null ? t.getMessage() : "");
                Applic.Toaster(uit);
            } else if (!stop) {
                connectActiveOrScan(0L);
            }
        } catch (Throwable recovery) {
            Log.stack(LOG_ID, meterIndex + " onGattCallbackFailure recovery after " + what, recovery);
        }
    }
void updateview() {
        if(view!=null) {
            ((MainActivity)view.getContext()).runOnUiThread(()-> view.setdata(view.meterIndex));
                } 
        }
        /*
public GlucoseMeterGatt(String deviceName) {  
   this(Natives.GlucoseMeterGetIndex(deviceName));
    } */
public String getDeviceAddress() {
        return Natives.GlucoseMeterDeviceAddress(meterIndex);
        }
public boolean setDeviceAddress(String address) {
        return Natives.GlucoseMeterSetDeviceAddress(meterIndex,address);
        }
public String getDeviceName() {
        return Natives.GlucoseMeterDeviceName(meterIndex);
        }
    public void setDevice(BluetoothDevice device) {
        mActiveBluetoothDevice = device;
        if(device!=null) {
            String address = device.getAddress();
            setDeviceAddress(address);
            // We were just handed this device from a scan result (picker pairing or
            // MeterScanner matching a configured meter), so it is advertising right
            // now - connect directly instead of waiting on the whitelist scan.
            autoConnect=false;
            }
        }
long foundtime=0L;
 private static final String TimeCharUUID = "00002a2b-0000-1000-8000-00805f9b34fb";
 private static final String GlucoseCharUUID = "00002a18-0000-1000-8000-00805f9b34fb";
 private static final String ContextCharUUID = "00002a34-0000-1000-8000-00805f9b34fb";
 private static final String RecordsCharUUID = "00002a52-0000-1000-8000-00805f9b34fb";
 private static final String DateTimeCharUUID = "00002a08-0000-1000-8000-00805f9b34fb";
 private static final String IsensTimeCharUUID ="0000fff1-0000-1000-8000-00805f9b34fb";
 private static final String SatelliteRxCharUUID = "6e400002-b5a3-f393-e0a9-e50e24dcca9e";
 private static final String SatelliteTxCharUUID = "6e400003-b5a3-f393-e0a9-e50e24dcca9e";
 private static final String VerioWriteCharUUID = "af9df7a2-e595-11e3-96b4-0002a5d5c51b";
 private static final String VerioNotifyCharUUID = "af9df7a3-e595-11e3-96b4-0002a5d5c51b";
 private static final String VivaChekWriteCharUUID = "0003cdd2-0000-1000-8000-00805f9b0131";
 private static final String VivaChekNotifyCharUUID = "0003cdd1-0000-1000-8000-00805f9b0131";
 private static final String GlucoseServiceUUID = "00001808-0000-1000-8000-00805f9b34fb";



private  BluetoothGattCharacteristic TimeChar;
private  BluetoothGattCharacteristic DateTimeChar;
private  BluetoothGattCharacteristic IsensTimeChar;
private  BluetoothGattCharacteristic GlucoseChar;
private  BluetoothGattCharacteristic ContextChar;
private  BluetoothGattCharacteristic RecordsChar;
private  BluetoothGattCharacteristic ManufacturerNameChar;
private BluetoothGattCharacteristic SatelliteRxChar;
private BluetoothGattCharacteristic SatelliteTxChar;
private SatelliteMeterSession satelliteSession;
private boolean satelliteMode=false;

// Reconnect pacing (MeterSyncPacing), all guarded by this. A link is answered once the meter
// has replied to the record request, cleanly (it may have had nothing new) or with an error.
private boolean linkAnswered=false;
private boolean linkFailed=false;
private boolean linkBroughtNew=false;
private final MeterLinkPacer pacer=new MeterLinkPacer();
// A MeterRecheckAlarm is set for this meter.
private boolean pacedWaiting=false;
// Bumped by every cancel, so an alarm already being delivered sees it is stale.
private long pacedTicket=0L;
// GATT whose link we explicitly disconnected before a paced wait. On API <= 26 (useConnect=false),
// disconnect() also cancels Android's background autoConnect request, so if STATE_DISCONNECTED
// ends up waiting 0 ms (e.g. pacing changed to Right away mid-disconnect) we must re-arm connect().
private BluetoothGatt pacedDisconnectGatt=null;
private synchronized void markLinkAnswered() { linkAnswered=true; }
private synchronized void markLinkFailed() { linkAnswered=linkFailed=true; }
private synchronized void markLinkBroughtNew() { linkBroughtNew=true; }
private synchronized void resetLink() { linkAnswered=linkFailed=linkBroughtNew=false; }
/** The last link found a meter that never sleeps (only the Satellite, so far). */
boolean staysOn() { return satelliteMode; }
synchronized void cancelPacedReconnect() {
    ++pacedTicket;
    if(!pacedWaiting) return;
    pacedWaiting=false;
    MeterRecheckAlarm.cancel(meterIndex);
}
private synchronized MeterLinkOutcome currentLinkOutcome() {
    return linkBroughtNew?MeterLinkOutcome.NEW_READINGS
        :linkFailed?MeterLinkOutcome.FAILED
        :linkAnswered?MeterLinkOutcome.NOTHING_NEW
        :MeterLinkOutcome.UNANSWERED;
}
private synchronized long pacedReconnectDelay() {
    return pacedReconnectDelay(MeterSyncPacing.minutes());
}
private synchronized long pacedReconnectDelay(int intervalMinutes) {
    final MeterLinkOutcome outcome=currentLinkOutcome();
    resetLink();
    return pacer.linkEnded(outcome,staysOn(),intervalMinutes);
}
private synchronized boolean shouldDisconnectBeforePacedWait() {
    return !stop && connected && pacer.wouldWait(currentLinkOutcome(),staysOn(),MeterSyncPacing.minutes());
}
// Satellite holds an idle BLE link open for ~30s before dropping it. Once a sync finishes
// and will enter a paced wait, disconnect cleanly right away instead of keeping the meter's
// radio active and holding an extra ACL link alongside sensors. Never disconnect early when
// the recheck interval is 0 (or on new readings), or it would spin every couple of seconds.
private void disconnectIfPaced(BluetoothGatt gatt) {
    synchronized(this) {
        if(gatt==null || gatt!=mBluetoothGatt || gatt==pacedDisconnectGatt || !shouldDisconnectBeforePacedWait())
            return;
        pacedDisconnectGatt=gatt;
        if(doLog) Log.i(LOG_ID,meterIndex+" sync complete, disconnecting before paced wait");
        gatt.disconnect();
    }
}
private synchronized boolean consumePacedDisconnect(BluetoothGatt gatt) {
    final boolean matched = !stop && gatt!=null && gatt==pacedDisconnectGatt && gatt==mBluetoothGatt;
    if(gatt==pacedDisconnectGatt)
        pacedDisconnectGatt=null;
    return matched;
}
private synchronized void schedulePacedReconnect(long wait) {
    cancelPacedReconnect();
    pacedWaiting=true;
    MeterRecheckAlarm.set(meterIndex,pacedTicket,wait);
}
synchronized void runPacedReconnect(long ticket) {
    // Cancelled, removed, or connected some other way since: never touch a newer link.
    if(ticket!=pacedTicket || stop || mBluetoothGatt!=null) return;
    pacedWaiting=false;
    openGatt();
}
/** The interval was changed: a meter waiting under the old one is dialled now. */
synchronized void pacingChanged() {
    if(!pacedWaiting) return;
    cancelPacedReconnect();
    if(mBluetoothGatt==null && !stop) openGatt();
}
private BluetoothGattCharacteristic VerioWriteChar;
private BluetoothGattCharacteristic VerioNotifyChar;
private final VerioSession verioSession=new VerioSession();
private BluetoothGattCharacteristic VivaChekWriteChar;
private BluetoothGattCharacteristic VivaChekNotifyChar;
private final VivaChekMeterSession vivaChekSession=new VivaChekMeterSession();
private boolean vivaChekMode=false;
private int vivaChekGeneration=0;



private boolean discovered=false;
private int glucosePacketsSeen=0;
private int glucosePacketsStored=0;
private int recordRequestGeneration=0;
volatile String transferNote="";
volatile String gattMap="";
private final java.util.ArrayDeque<BluetoothGattCharacteristic> vendorNotifyQueue=new java.util.ArrayDeque<>();
private boolean isPasskeyMeter() {
    final String live=mActiveBluetoothDevice!=null ? mActiveBluetoothDevice.getName() : null;
    return com.zkcarl.zhitang.glucosemeter.MeterAdvertisement.wantsSystemPasskey(live)
            || com.zkcarl.zhitang.glucosemeter.MeterAdvertisement.wantsSystemPasskey(getDeviceName());
    }
private boolean discover(BluetoothGatt bluetoothGatt) {
    var services=bluetoothGatt.getServices();
    boolean success=false;
    final boolean passkeyMeter=isPasskeyMeter();
    allRecordsOnly=passkeyMeter;
    firstRecordonly=false;
    satelliteMode=false;
    SatelliteRxChar=null;
    SatelliteTxChar=null;
    satelliteSession=null;
    VerioWriteChar=null;
    VerioNotifyChar=null;
    verioSession.reset();
    VivaChekWriteChar=null;
    VivaChekNotifyChar=null;
    vivaChekSession.reset();
    vivaChekMode=false;
    // Clock characteristics decide the sync path, so never carry them over from an
    // earlier discovery.
    TimeChar=null;
    DateTimeChar=null;
    IsensTimeChar=null;
    GlucoseChar=null;
    ContextChar=null;
    RecordsChar=null;
    ManufacturerNameChar=null;
    for(var ser:services) {
        if(doLog) Log.i(LOG_ID,"service: "+ser.getUuid().toString());
        final boolean satelliteService=ser.getUuid().equals(SatelliteMeterProtocol.SERVICE_UUID);
        final boolean verioService=ser.getUuid().equals(VerioSession.SERVICE_UUID);
        // Some meters (Accu-Chek Instant confirmed by an HCI capture) carry a second,
        // vendor-private service with its own characteristic that reuses the standard
        // Record Access Control Point UUID. Without this guard the vendor one is
        // discovered last and silently overwrites the real one, so every RACP write
        // lands on the wrong attribute and the meter rejects it with ATT error 0x81.
        final boolean glucoseService=ser.getUuid().toString().equals(GlucoseServiceUUID);
        var chars=ser.getCharacteristics();
        for(var s:chars) {
            var uuid=s.getUuid().toString();
            if(doLog) Log.i(LOG_ID,"Characteristic: "+uuid);
            switch(uuid) {
                case ManufacturerNameCharUUID: ManufacturerNameChar=s;break;
                case TimeCharUUID: TimeChar=s;break;
                case DateTimeCharUUID: DateTimeChar=s;break;
                case IsensTimeCharUUID: IsensTimeChar=s;break;
                case GlucoseCharUUID: GlucoseChar=s;success=true;break;
                case ContextCharUUID: ContextChar=s;break;
                case RecordsCharUUID: if(glucoseService || RecordsChar==null) RecordsChar=s;break;
                case SatelliteRxCharUUID: if(satelliteService) SatelliteRxChar=s;break;
                case SatelliteTxCharUUID: if(satelliteService) SatelliteTxChar=s;break;
                case VerioWriteCharUUID: if(verioService) VerioWriteChar=s;break;
                case VerioNotifyCharUUID: if(verioService) VerioNotifyChar=s;break;
                case VivaChekWriteCharUUID: VivaChekWriteChar=s;break;
                case VivaChekNotifyCharUUID: VivaChekNotifyChar=s;break;
                }
            }
        }
    if(SatelliteRxChar!=null && SatelliteTxChar!=null) {
        satelliteMode=true;
        success=true;
        if(doLog) Log.i(LOG_ID,"Satellite Nordic UART service discovered");
        beginSatelliteSession(bluetoothGatt);
    }
    else if(VerioWriteChar!=null && VerioNotifyChar!=null) {
        // OneTouch Verio Flex: no glucose service at all, just this vendor pair
        success=true;
        if(doLog) Log.i(LOG_ID,"OneTouch Verio service discovered");
        if(!enableNotification(bluetoothGatt,VerioNotifyChar)) {
            Log.e(LOG_ID,"Could not enable Verio notifications");
            success=false;
            }
        }
    else if(VivaChekNotifyChar!=null && VivaChekWriteChar!=null) {
        vivaChekMode=true;
        success=true;
        gattMap=gattDump(bluetoothGatt);
        setTransferNote(R.string.vgm_meter_reading);
        if(doLog) Log.i(LOG_ID,"VivaChek UART service discovered");
        if(!enableNotification(bluetoothGatt,VivaChekNotifyChar)) {
            Log.e(LOG_ID,"Could not enable VivaChek notifications");
            success=false;
            }
        }
    else if(success)  {
        if(doLog) Log.i(LOG_ID,"discover succesfull");
        if(passkeyMeter) {
            Log.i(LOG_ID,"VivaChek/Ottai meter: read stored records without a system pair");
            if(GlucoseChar==null) {
                markNoStandardRecords(bluetoothGatt);
                probeVendorMeter(bluetoothGatt);
                success=false;
                }
            else {
                setTransferNote(R.string.vgm_meter_reading);
                enableRecordNotifications(bluetoothGatt);
                }
            }
        else if(ManufacturerNameChar==null) {
            // Some meters expose Glucose Service 1808 without Device Information.
            // The records are still the public Glucose Measurement packets.
            Log.i(LOG_ID,"no manufacturer name characteristic, records without manufacturer");
            handleManufactory(bluetoothGatt,"");
            }
        else {
            tryer( ()->
                {
                return bluetoothGatt.readCharacteristic(ManufacturerNameChar);
                });
            }
        }
    else {
        Log.i(LOG_ID,"discover failed");
        if(passkeyMeter) {
            markNoStandardRecords(bluetoothGatt);
            probeVendorMeter(bluetoothGatt);
            }
        else {
            markNoPublicGlucoseService(bluetoothGatt);
            }
        }
    discovered=success;
    return success;
    }

private void beginVerioSession(BluetoothGatt gatt) {
    verioSession.begin();
    writeNextVerioCommand(gatt);
    }

private void writeNextVerioCommand(BluetoothGatt gatt) {
    final byte[] command=verioSession.take();
    if(command==null)
        return;
    if(doLog) Log.showbytes(LOG_ID+": verio write",command);
    if(!writeVerio(gatt,command)) {
        // no write callback will follow, so keep the command for the next try
        Log.e(LOG_ID,"verio write failed, command kept");
        verioSession.putBack(command);
        }
    }

private void processVerioResponse(BluetoothGatt gatt, byte[] value) {
    if(doLog) Log.showbytes(LOG_ID+": verio notification",value);
    verioSession.onNotification(value,Natives.GlucoseMeterGetLastPos(meterIndex));
    final var readings=verioSession.takeReadings();
    if(!readings.isEmpty())
        persistVerioReadings(readings);
    if(verioSession.isDone()) {
        if(verioSession.isFailed()) markLinkFailed();
        else markLinkAnswered();
        }
    // the answer queues the ack and the next request, and no write is in
    // flight any more, so drain it here
    writeNextVerioCommand(gatt);
    }

private void persistVerioReadings(List<VerioSession.Reading> readings) {
    for(final var reading:readings) {
        final long[] saved=Natives.GlucoseMeterSaveDecodedResult(
            meterIndex,reading.getTimestampMillis(),reading.getMgdlTenths());
        if(saved==null || saved.length<2) continue;
        GlucoseMeterJournalBridge.record(meterIndex,saved[0],saved[1]);
        // Stored at all means newer than the meter's last reading; saved[2] only says it is
        // recent and has a legacy label.
        markLinkBroughtNew();
        if(saved.length>=3 && saved[2]!=0L)
            newvalues=true;
        final int stored=Natives.GlucoseMeterGetLastPos(meterIndex);
        if(reading.getRecord()>stored)
            Natives.GlucoseMeterSetLastPos(meterIndex,reading.getRecord());
        }
    receivedTime=System.currentTimeMillis();
    updateview();
    Applic.app.redraw();
    }

private void beginSatelliteSession(BluetoothGatt gatt) {
    final String pin=SatelliteMeterProtocol.resolvePin(SatelliteMeterCredentials.load());
    if(pin==null) {
        Log.e(LOG_ID,"Satellite meter code is missing or invalid");
        Applic.argToaster(app, R.string.satellite_meter_code_missing, android.widget.Toast.LENGTH_LONG);
        // A failed link: never redialled and toasted twice a minute; saving a code retries at once.
        markLinkFailed();
        disconnectIfPaced(gatt);
        return;
    }
    satelliteSession=new SatelliteMeterSession(pin,System.currentTimeMillis());
    if(!enableNotification(gatt,SatelliteTxChar)) {
        Log.e(LOG_ID,"Could not enable Satellite notifications");
    }
}

long receivedTime=0L;
boolean newvalues=false;
    @Override
    public void onCharacteristicChanged(BluetoothGatt gatt, BluetoothGattCharacteristic characteristic) {
        final var value=characteristic.getValue();
        final var uuid=characteristic.getUuid().toString();
        if(doLog)
            Log.showbytes("Meter: onCharacteristicChanged "+uuid,value);
        switch(uuid) {
            case SatelliteTxCharUUID:
                processSatelliteResponse(gatt,value);
                break;
            case VerioNotifyCharUUID:
                processVerioResponse(gatt,value);
                break;
            case VivaChekNotifyCharUUID:
                processVivaChekResponse(gatt,value);
                break;
            case GlucoseCharUUID:
                if(isPasskeyMeter())
                    glucosePacketsSeen++;
                final long[] saved = Natives.GlucoseMeterSaveResult(meterIndex,value);
                if(saved != null && saved.length >= 2) {
                    if(isPasskeyMeter()) {
                        glucosePacketsStored++;
                        setTransferNote("");
                        }
                    GlucoseMeterJournalBridge.record(meterIndex, saved[0], saved[1]);
                    markLinkBroughtNew();
                }
                if(saved != null && saved.length >= 3 && saved[2] != 0L) {
                    newvalues=true;
                    receivedTime=System.currentTimeMillis();
                    updateview();
                    Applic.app.redraw();
                    }
                break;
            case RecordsCharUUID:
                // The RACP response closes the transfer: records sent, none stored, or an error.
                if(isPasskeyMeter() && glucosePacketsSeen>0 && glucosePacketsStored==0) {
                    setTransferNote(R.string.vgm_meter_records_unreadable);
                    Applic.argToaster(app, R.string.vgm_meter_records_unreadable, android.widget.Toast.LENGTH_LONG);
                    }
                else if(isPasskeyMeter() && glucosePacketsStored==0 && value!=null && value.length>=4
                        && value[0]==6 && value[2]==1 && value[3]==6) {
                    setTransferNote(R.string.vgm_meter_no_records_yet);
                    }
                if(MeterSyncPacing.racpReportSucceeded(value)) markLinkAnswered();
                else markLinkFailed();
                if(Natives.recordCharacteristicChanged(value)) {
                    newvalues=true;
                    Applic.app.redraw();
                    }
                else
                    newvalues=false;
                receivedTime=System.currentTimeMillis();
               updateview();
                break;
            default:
                if(isPasskeyMeter())
                    handleVendorMeterNotify(uuid,value);
                break;
            }

    }

private synchronized void processSatelliteResponse(BluetoothGatt gatt, byte[] value) {
    final SatelliteMeterSession session=satelliteSession;
    if(session==null) {
        Log.e(LOG_ID,"Ignoring Satellite response without an active session");
        return;
    }
    final SatelliteSessionUpdate update=session.onNotification(value);
    if(update.getError()!=null) {
        Log.e(LOG_ID,update.getError());
    }
    if(update.getComplete()) {
        persistSatelliteReadings(update.getReadings());
        satelliteSession=null;
        if(update.getError()!=null) markLinkFailed();
        else markLinkAnswered();
        disconnectIfPaced(gatt);
        return;
    }
    final byte[] command=update.getCommand();
    if(command!=null) {
        tryer(()->writeSatellite(gatt,command));
    }
}

private void persistSatelliteReadings(List<SatelliteMeterProtocol.Reading> readings) {
    boolean stored=false;
    for(final SatelliteMeterProtocol.Reading reading:readings) {
        final long[] saved=Natives.GlucoseMeterSaveDecodedResult(
            meterIndex,reading.getTimestampMillis(),reading.getMgdlTenths());
        if(saved==null || saved.length<2) continue;
        stored=true;
        GlucoseMeterJournalBridge.record(meterIndex,saved[0],saved[1]);
        // Stored at all means newer than the meter's last reading; saved[2] only says it is
        // recent and has a legacy label.
        markLinkBroughtNew();
        if(saved.length>=3 && saved[2]!=0L)
            newvalues=true;
    }
    if(stored) {
        receivedTime=System.currentTimeMillis();
        updateview();
        Applic.app.redraw();
    }
}


private boolean firstRecordonly=false;
// Roche meters (Accu-Chek Instant confirmed by trace) accept the write of a
// filtered RACP "records >= sequence" request but then never answer and drop
// the link, unlike xDrip which only ever sends them the plain ALL_RECORDS
// request. newerRecords stays on for every other manufacturer.
private boolean allRecordsOnly=false;
static private final boolean newerRecords=true;

protected  final boolean enableNotification(BluetoothGatt bluetoothGatt1, BluetoothGattCharacteristic bluetoothGattCharacteristic) {
        return  enableNotificationnote(""+meterIndex, bluetoothGatt1,  bluetoothGattCharacteristic);
        }
protected  final boolean enableIndication(BluetoothGatt bluetoothGatt1, BluetoothGattCharacteristic bluetoothGattCharacteristic) {
        return  enableIndicationnote(""+meterIndex, bluetoothGatt1, bluetoothGattCharacteristic) ;
        }
private void tryer(Supplier<Boolean> worked) {
        tryer(worked,null);
        }
// gaveUp runs when every attempt was refused while still connected.
private void tryer(Supplier<Boolean> worked,Runnable gaveUp) {
        if(worked.get())
            return;
        Applic.scheduler.schedule(() -> { 
             for(int i=0;i<16;i++) {
                  if(!connected) {
                       {if(doLog) {Log.i(LOG_ID,"tryer stops not connected");};};
                      return;
                      }
                  if(worked.get()) return; 
                  sleep(20) ;
                 }
             if(gaveUp!=null && connected)
                 gaveUp.run();
             }, 20, TimeUnit.MILLISECONDS);
       } 
private void handleManufactory(BluetoothGatt gatt,String manufacturer) {
        if(doLog)
            Log.i(LOG_ID,"handleManufactory "+ manufacturer);
        if(isPasskeyMeter() && GlucoseChar==null) {
            if(manufacturer!=null && !manufacturer.trim().isEmpty()) {
                final String trimmed=manufacturer.trim();
                if(gattMap==null || gattMap.isEmpty())
                    gattMap=trimmed;
                else
                    gattMap=gattMap+"\n"+trimmed;
                }
            drainVendorProbe(gatt);
            return;
            }
        if(manufacturer.startsWith("Roche")) {
                allRecordsOnly=true;
                }
        if(manufacturer.startsWith("TaiDoc")) {
                firstRecordonly=true;
                tryer(()->enableNotification(gatt, GlucoseChar));
                return;
                }
        // Only touch clock characteristics the meter exposes: some i-SENS meters
        // (CareSens, discussion #787) have no FFF1, and enabling notifications on the
        // missing characteristic threw on every retry so no record was ever requested.
        switch(MeterClockSync.step(manufacturer,DateTimeChar!=null,IsensTimeChar!=null,TimeChar!=null)) {
            case READ_DATE_TIME:
                if(doLog) Log.i(LOG_ID,"read DateTime");
                readClock(gatt,DateTimeChar);
                break;
            case WRITE_ISENS_TIME:
                tryer(()->enableNotification(gatt, IsensTimeChar));
                break;
            case READ_CURRENT_TIME:
                readClock(gatt,TimeChar);
                break;
            default:
                Log.i(LOG_ID,"no usable clock characteristic, records without clock");
                enableRecordNotifications(gatt);
                break;
            }
       }
// The clock only corrects record times, so a read Android will not queue still
// leads on to the records.
private void readClock(BluetoothGatt gatt,BluetoothGattCharacteristic clock) {
        tryer(()->gatt.readCharacteristic(clock),()->{
            Log.i(LOG_ID,"clock read not queued, records without clock");
            enableRecordNotifications(gatt);
            });
        }
private void enableRecordNotifications(BluetoothGatt gatt) {
        if(isPasskeyMeter()) {
            if(GlucoseChar!=null) {
                tryer(()->enableNotification(gatt, GlucoseChar),()->{
                    if(RecordsChar!=null)
                        requestAllStoredRecords(gatt);
                    else
                        markNoStandardRecords(gatt);
                    });
                }
            else if(RecordsChar!=null)
                requestAllStoredRecords(gatt);
            else
                markNoStandardRecords(gatt);
            return;
            }
        if(ContextChar!=null) {
            tryer(()->enableNotification(gatt, ContextChar));
            }
        else {
            tryer(()->enableNotification(gatt, GlucoseChar));
            }
        }
    @Override
    public void onCharacteristicRead(@NonNull BluetoothGatt bluetoothGatt,@NonNull  BluetoothGattCharacteristic bluetoothGattCharacteristic, int status) {
        final var value=bluetoothGattCharacteristic.getValue();
        final var uuid=bluetoothGattCharacteristic.getUuid().toString();
        if(doLog) {Log.d(LOG_ID, bluetoothGatt.getDevice().getAddress() + " onCharacteristicRead, status:" + status + " UUID:" + uuid);};;

      if(status!=GATT_SUCCESS) {
            if(isPasskeyMeter() && GlucoseChar==null) {
                Log.i(LOG_ID,"vendor DIS read failed status="+status);
                drainVendorProbe(bluetoothGatt);
                return;
                }
            final boolean clock=uuid.equals(TimeCharUUID)||uuid.equals(DateTimeCharUUID);
            final boolean bonded=bluetoothGatt.getDevice().getBondState()==BOND_BONDED;
            if(clock && (bonded || status != GATT_INSUFFICIENT_AUTHENTICATION)) {
                // Optional step: a meter that refuses its clock still hands over records.
                Log.i(LOG_ID,"clock read failed status="+status+", records without clock");
                enableRecordNotifications(bluetoothGatt);
                return;
                }
            if(status == GATT_INSUFFICIENT_AUTHENTICATION) { 
                if(doLog)
                    Log.i(LOG_ID,"onCharacteristicRead GATT_INSUFFICIENT_AUTHENTICATION");
                if(isPasskeyMeter()) {
                    enableRecordNotifications(bluetoothGatt);
                    return;
                    }
                return;
                }
            if(doLog) {
               String message = "CharacteristicRead "+bluetoothGattCharacteristic.getUuid().toString();
               Log.i(LOG_ID,message);
               }
            disconnect();
            return;
            }
        switch(uuid) {
            case ManufacturerNameCharUUID: handleManufactory(bluetoothGatt,new String(value));break;
            case DateTimeCharUUID: 
            case TimeCharUUID: 
                Natives.GlucoseMeterSaveTime(meterIndex,value);
                enableRecordNotifications(bluetoothGatt);
                break;
                 
            default: Log.e(LOG_ID,"onCharacteristicRead: Unknown UUID "+uuid);break;
            };
    }

    @Override
    public void onCharacteristicWrite(BluetoothGatt gatt, BluetoothGattCharacteristic characteristic, int status) {
        final var uuid=characteristic.getUuid().toString();
 //       final var value=characteristic.getValue();
        if(doLog) {
            showCharacter("onCharacteristicWrite",characteristic);
            }
        switch(uuid) {
            case IsensTimeCharUUID: tryer(()->enableNotification(gatt, GlucoseChar));break;

            case VerioWriteCharUUID:
                // the meter takes one command at a time, so send the next queued one
                if(status!=GATT_SUCCESS)
                    Log.e(LOG_ID,"verio write status: "+status);
                writeNextVerioCommand(gatt);
                break;

            case RecordsCharUUID:
                if(status!=GATT_SUCCESS)
                    Log.i(LOG_ID,"record write failed status="+status);
                break;
            default:
            }
    }
boolean connected=false;
 boolean stop=false;
 long connectedTime=0L;
 long disconnectedTime=0L;
 boolean isBonded=false;
    @Override
    public void onConnectionStateChange(BluetoothGatt bluetoothGatt, int status, int newState) {
        long tim = System.currentTimeMillis();
        final var bondstate = bluetoothGatt.getDevice().getBondState();
        if (doLog) {
                final String[] state = {"DISCONNECTED", "CONNECTING", "CONNECTED", "DISCONNECTING"};
                Log.i(LOG_ID, meterIndex + " onConnectionStateChange, status:" + status + ", state: " + (newState < state.length ? state[newState] : newState) + " bondstate= "+bondString(bondstate) +" "+ bondstate);
             }
       if(newState == BluetoothProfile.STATE_CONNECTED) {
         isBonded=bondstate==BOND_BONDED;
         connectedTime=tim;
         updateview();
         // The fresh-sighting direct connect (if that is what got us here) has done
         // its job; go back to the battery-friendly whitelist reconnect for whenever
         // this link drops later.
         autoConnect=true;
         resetLink();
         consumePacedDisconnect(bluetoothGatt);
         // Connected some other way while a paced reconnect waited.
         cancelPacedReconnect();
        if(stop) {
            close();
            return;
            }
          discovered=false;
          glucosePacketsSeen=0;
          glucosePacketsStored=0;
          gattMap="";
          vendorNotifyQueue.clear();
          vivaChekGeneration++;
          recordRequestGeneration++;
          connected=true;
          if(isPasskeyMeter()) {
              setTransferNote(R.string.vgm_meter_reading);
              armRecordWatchdog();
              }
          // VGM56 never appears as a system-paired device. A leftover BOND_BONDING
          // from an earlier createBond() used to skip discovery, so no record
          // request and no timeout toast ever ran.
          final boolean waitForBond=bondstate==BluetoothDevice.BOND_BONDING && !isPasskeyMeter();
          if(waitForBond) {
              {if(doLog) {Log.i(LOG_ID, "wait BOND_BONDING");};};
              }
          else if(bondstate == BOND_NONE || bondstate == BOND_BONDED || isPasskeyMeter()) {
                  if(!bluetoothGatt.discoverServices()) {
                         final String mess="bluetoothGatt.discoverServices()  failed";
                         Log.e(LOG_ID, mess);
                         if(isPasskeyMeter())
                             setTransferNote(R.string.vgm_meter_no_standard_records);
                         disconnect();
                        }    
                   else
                     Log.i(LOG_ID,"discoverServices() called");
            } else {
                Log.e(LOG_ID, "getBondState() returns unknown state " + bondstate);
                disconnect();
                }
        } else {
           disconnectedTime=tim;
           updateview();
           connected=false;
           satelliteSession=null;
            if(bondstate == BluetoothDevice.BOND_BONDING) {
                   {if(doLog) {Log.i(LOG_ID, "BOND_BONDING");};};
                   }
            if(newState == BluetoothProfile.STATE_DISCONNECTED) {
                if(stop) {
                        if(doLog)
                           Log.i(LOG_ID,"stopping");
                      close();
                        }
                  else {
                     if(autoConnect)  {
                        final boolean paced;
                        final boolean rearmDisconnect;
                        // One hold of the lock pacingChanged takes, so an interval change
                        // cannot slip between reading the interval and arming the alarm.
                        synchronized(this) {
                            rearmDisconnect=consumePacedDisconnect(bluetoothGatt);
                            final MeterLinkOutcome outcome=currentLinkOutcome();
                            final int intervalMinutes=MeterSyncPacing.minutes();
                            final long wait=pacedReconnectDelay(intervalMinutes);
                            paced=wait>0L;
                            if(paced) {
                                if(doLog) Log.i(LOG_ID,meterIndex+" stays on, "+outcome+", reconnect in "+wait/1000+"s");
                                close();
                                schedulePacedReconnect(wait);
                                }
                            else if(staysOn() && doLog) {
                                Log.i(LOG_ID,meterIndex+" stays on, reconnecting at once (outcome="+outcome+", interval="+intervalMinutes+"m)");
                                }
                            }
                        if(!paced && (useConnect || rearmDisconnect))
                            bluetoothGatt.connect();
                        }
                    else {
                        consumePacedDisconnect(bluetoothGatt);
                        // The one direct attempt a fresh sighting earns did not land.
                        // Fall back to the whitelist connect: retrying directly would
                        // keep the radio dialing for as long as the meter stays silent,
                        // which for a meter is most of the day. The next sighting
                        // (MeterScanner or the picker, via setDevice) earns another try.
                        autoConnect=true;
                        connectActiveOrScan(0);
                        }
                      }
                 }
         }
    }

    @Override
    public void onDescriptorRead(BluetoothGatt gatt, BluetoothGattDescriptor descriptor, int status) {
        if(doLog)
            Log.i(LOG_ID,"onDescriptorRead/3 "+status);
    }

    @Override
    public void onDescriptorRead(@NonNull BluetoothGatt gatt, @NonNull BluetoothGattDescriptor descriptor, int status, @NonNull byte[] value) {
        if(doLog)
                Log.i(LOG_ID,"onDescriptorRead/4 "+status);
    }

  private boolean writer(BluetoothGatt mBluetoothGatt,BluetoothGattCharacteristic cha, byte[] data) {
        if (!cha.setValue(data)) {
            {if(doLog){Log.showbytes(LOG_ID + ": " +cha.getUuid().toString() + " cha.setValue failed", data);};}
            return false;
        }
        if (!mBluetoothGatt.writeCharacteristic(cha)) {
            {if(doLog){Log.showbytes(LOG_ID + ": " +cha.getUuid().toString() + " writeCharacteristic failed", data);};}
            return false;
        }
        {if(doLog){Log.showbytes(LOG_ID + " writeCharacteristic: "+cha.getUuid().toString(), data);};}
        return true;
    }

private boolean writeSatellite(BluetoothGatt gatt,byte[] command) {
    final BluetoothGattCharacteristic characteristic=SatelliteRxChar;
    if(characteristic==null || !characteristic.setValue(command)) {
        Log.e(LOG_ID,"Could not prepare Satellite command");
        return false;
    }
    final boolean written=gatt.writeCharacteristic(characteristic);
    if(doLog) Log.i(LOG_ID,written ? "Satellite command written" : "Satellite command write failed");
    return written;
}

private boolean writeVerio(BluetoothGatt gatt,byte[] command) {
    final BluetoothGattCharacteristic characteristic=VerioWriteChar;
    if(characteristic==null || !characteristic.setValue(command)) {
        Log.e(LOG_ID,"Could not prepare Verio command");
        return false;
        }
    return gatt.writeCharacteristic(characteristic);
}

private void beginVivaChekSession(BluetoothGatt gatt) {
    if(gatt==null || !connected || VivaChekWriteChar==null)
        return;
    vivaChekSession.begin();
    writeNextVivaChekCommand(gatt);
    }

private void writeNextVivaChekCommand(BluetoothGatt gatt) {
    final byte[] command=vivaChekSession.take();
    if(command==null)
        return;
    if(doLog) Log.showbytes(LOG_ID+": vivaChek write",command);
    if(!writeVivaChek(gatt,command)) {
        Log.e(LOG_ID,"vivaChek write failed");
        return;
        }
    final VivaChekMeterSession.Stage stage=vivaChekSession.getStage();
    final int seconds=stage==VivaChekMeterSession.Stage.RECORDS ? 5 : 8;
    armVivaChekTimeout(seconds);
    }

private boolean writeVivaChek(BluetoothGatt gatt,byte[] command) {
    final BluetoothGattCharacteristic characteristic=VivaChekWriteChar;
    if(characteristic==null || !characteristic.setValue(command)) {
        Log.e(LOG_ID,"Could not prepare VivaChek command");
        return false;
        }
    final int props=characteristic.getProperties();
    if((props&BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE)!=0)
        characteristic.setWriteType(BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE);
    else
        characteristic.setWriteType(BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
    return gatt.writeCharacteristic(characteristic);
    }

private void processVivaChekResponse(BluetoothGatt gatt, byte[] value) {
    glucosePacketsSeen++;
    vivaChekSession.onNotification(value);
    final int seen=vivaChekSession.getGlucoseSeen();
    if(seen>0 && !vivaChekSession.isDone())
        setTransferNote(app.getString(R.string.vgm_meter_vivachek_progress, seen));
    if(vivaChekSession.getStage()==VivaChekMeterSession.Stage.RECORDS && !vivaChekSession.isDone())
        armVivaChekTimeout(5);
    writeNextVivaChekCommand(gatt);
    if(vivaChekSession.isDone())
        finishVivaChek();
    }

private void persistVivaChekReadings(List<VivaChekMeterSession.Reading> readings) {
    if(readings==null || readings.isEmpty())
        return;
    // First dump after pairing (or after Forget) resets lastTime so older
    // history is not skipped because one newest record was already stored.
    com.zkcarl.zhitang.glucosemeter.VivaChekHistoryCheckpoint.prepareImport(
            meterIndex, getDeviceAddress());
    final int storedBefore=glucosePacketsStored;
    long lastStamp=0L;
    for(final var reading:readings) {
        long stamp=reading.getTimestampMillis();
        if(stamp<=lastStamp)
            stamp=lastStamp+1000L;
        lastStamp=stamp;
        final long[] saved=Natives.GlucoseMeterSaveDecodedResult(
            meterIndex,stamp,reading.getMgdlTenths());
        if(saved==null || saved.length<2)
            continue;
        glucosePacketsStored++;
        GlucoseMeterJournalBridge.record(meterIndex,saved[0],saved[1]);
        markLinkBroughtNew();
        if(saved.length>=3 && saved[2]!=0L)
            newvalues=true;
        }
    if(glucosePacketsStored>storedBefore)
        com.zkcarl.zhitang.glucosemeter.VivaChekHistoryCheckpoint.markFullImportDone(getDeviceAddress());
    receivedTime=System.currentTimeMillis();
    updateview();
    Applic.app.redraw();
    }

private void finishVivaChek() {
    vivaChekGeneration++;
    final int seen=vivaChekSession.getGlucoseSeen();
    persistVivaChekReadings(vivaChekSession.takeReadingsOldestFirst());
    if(glucosePacketsStored>0) {
        setTransferNote(app.getString(R.string.vgm_meter_vivachek_done, glucosePacketsStored, seen));
        markLinkAnswered();
        }
    else if(seen>0) {
        setTransferNote(app.getString(R.string.vgm_meter_vivachek_none_new, seen));
        markLinkAnswered();
        }
    else if(vivaChekSession.getUnknownTypes()>0) {
        setTransferNote(app.getString(R.string.vgm_meter_vivachek_unknown, vivaChekSession.getFramesSeen()));
        markLinkFailed();
        }
    else {
        setTransferNote(R.string.vgm_meter_vivachek_timeout);
        markLinkFailed();
        }
    }

private void armVivaChekTimeout(int seconds) {
    final int generation=++vivaChekGeneration;
    Applic.scheduler.schedule(() -> {
        if(generation!=vivaChekGeneration || !connected || vivaChekSession.isDone())
            return;
        vivaChekSession.onTimeout();
        writeNextVivaChekCommand(mBluetoothGatt);
        if(vivaChekSession.isDone())
            finishVivaChek();
        }, seconds, TimeUnit.SECONDS);
    }
//s/\<\([a-zA-Z0-9]*\).writeCharacteristic(\([^,]*\),\([^)]*\))/writer(\1,\2,\3)

private void setCareSenseTime(BluetoothGatt bluetoothGatt) {
    byte[] cmd=Natives.careSenseTimeCMD();
    tryer(()-> writer(bluetoothGatt,IsensTimeChar,cmd));
    }
    @Override
    public void onDescriptorWrite(BluetoothGatt bluetoothGatt, BluetoothGattDescriptor bluetoothGattDescriptor, int status) {
        BluetoothGattCharacteristic characteristic = bluetoothGattDescriptor.getCharacteristic();
        var uuid=characteristic.getUuid().toString();
        if (doLog) {
            byte[] value = bluetoothGattDescriptor.getValue();
            {if(doLog){showbytes("GlucoseMeter: onDescriptorWrite char: " + uuid + " desc: " + bluetoothGattDescriptor.getUuid().toString() + " status=" + status, value);};}
            }
        switch(uuid) {
           case SatelliteTxCharUUID:
                if(status!=GATT_SUCCESS) {
                    Log.e(LOG_ID,"Satellite notification descriptor failed: "+status);
                    satelliteSession=null;
                    break;
                }
                final SatelliteMeterSession session=satelliteSession;
                if(session!=null) {
                    final byte[] command=session.notificationsEnabled().getCommand();
                    if(command!=null) tryer(()->writeSatellite(bluetoothGatt,command));
                }
                break;
           case VerioNotifyCharUUID:
                if(status!=GATT_SUCCESS) {
                    Log.e(LOG_ID,"Verio notification descriptor failed: "+status);
                    break;
                    }
                beginVerioSession(bluetoothGatt);
                break;
           case VivaChekNotifyCharUUID:
                if(status!=GATT_SUCCESS) {
                    Log.e(LOG_ID,"VivaChek notification descriptor failed: "+status);
                    setTransferNote(R.string.vgm_meter_vivachek_timeout);
                    break;
                    }
                Applic.scheduler.schedule(() -> beginVivaChekSession(bluetoothGatt), 400, TimeUnit.MILLISECONDS);
                break;
           case GlucoseCharUUID:
                if(status!=GATT_SUCCESS) {
                    Log.i(LOG_ID,"glucose notify failed status="+status);
                    if(isPasskeyMeter() && RecordsChar!=null)
                        requestAllStoredRecords(bluetoothGatt);
                    else if(isPasskeyMeter())
                        markNoStandardRecords(bluetoothGatt);
                    break;
                    }
                if(RecordsChar!=null)
                    tryer(()->enableIndication(bluetoothGatt, RecordsChar),
                            ()-> { if(isPasskeyMeter()) requestAllStoredRecords(bluetoothGatt); });
                else if(isPasskeyMeter())
                    Log.i(LOG_ID,"glucose notify on, no record control point");
                break;
           case ContextCharUUID:
                if(status!=GATT_SUCCESS) {
                    Log.i(LOG_ID,"context notify failed status="+status);
                    if(isPasskeyMeter())
                        tryer(()->enableNotification(bluetoothGatt, GlucoseChar));
                    break;
                    }
                    tryer(()->enableNotification(bluetoothGatt, GlucoseChar));
                    break;
           case RecordsCharUUID:
                if(status!=GATT_SUCCESS) {
                    Log.i(LOG_ID,"record indicate failed status="+status);
                    if(isPasskeyMeter())
                        requestAllStoredRecords(bluetoothGatt);
                    break;
                    }
                if(firstRecordonly) {
                      byte[] cmd={1,(byte)0x5};
                      tryer(()->writer(bluetoothGatt, RecordsChar,cmd));
                      }
                else if(allRecordsOnly) {
                      requestAllStoredRecords(bluetoothGatt);
                      }
                else {
                    if(newerRecords) {
                        byte[] cmd=Natives.getGlucoseMeterNewCMD(meterIndex);
                        if(cmd!=null) {
                            tryer(()->writer(bluetoothGatt, RecordsChar,cmd));
                            }
                        else {
                              disconnect();
                               }
                        }
                    else {
                       byte[] cmd={1,(byte)0x1};
                       tryer(()->writer(bluetoothGatt, RecordsChar,cmd));
                    }
                    }
                    break;
          case IsensTimeCharUUID:
                    setCareSenseTime(bluetoothGatt);
                    break;
            default:
                if(isPasskeyMeter())
                    drainVendorProbe(bluetoothGatt);
                break;
            }
    }

    @Override
    public void onMtuChanged(BluetoothGatt gatt, int mtu, int status) {
        if(doLog) {
            Log.i(LOG_ID,"onMtuChanged mtu="+mtu+" status="+ status);
            }
    }

    @Override
    public void onPhyRead(BluetoothGatt gatt, int txPhy, int rxPhy, int status) {
        if(doLog) {
            Log.i(LOG_ID,"onPhyRead txPhy="+ txPhy+"  rxPhy="+rxPhy+" status="+ status);
            }
    }

    @Override
    public void onPhyUpdate(BluetoothGatt gatt, int txPhy, int rxPhy, int status) {
        if(doLog) {
            Log.i(LOG_ID,"onPhyUpdate txPhy="+ txPhy+"  rxPhy="+rxPhy+" status="+ status);
            }
       }

    @Override
    public void onReadRemoteRssi(BluetoothGatt gatt, int rssi, int status) {
        if(doLog) {
            Log.i(LOG_ID,"onReadRemoteRssi rssi"+ rssi+" status"+status);
            }
    }

    @Override
    public void onReliableWriteCompleted(BluetoothGatt gatt, int status) {
        if(doLog) {
            Log.i(LOG_ID,"onReliableWriteCompleted "+status);
            }
    }

    @Override
    public void onServiceChanged(@NonNull BluetoothGatt gatt) {
       if(doLog)
        Log.i(LOG_ID,"onServiceChanged ");
    }

    @Override
    public void onServicesDiscovered(BluetoothGatt gatt, int status) {
        if(doLog)
            Log.i(LOG_ID,"onServicesDiscovered "+status);
        if(status==GATT_SUCCESS && requestBond(gatt))
            // bonded() calls discoverServices() again once BOND_BONDED arrives
            return;
        discover(gatt);
    }

    // Classic BLE bonding, like xDrip does for the same meters. Glucose meters
    // keep their glucose characteristic encrypted, so without a bond every read
    // fails with GATT_INSUFFICIENT_AUTHENTICATION and the meter stays silent.
    // A meter that is not in pairing mode simply never answers, so fall back to
    // an unbonded attempt via bonded()'s BOND_NONE branch.
    private boolean requestBond(BluetoothGatt gatt) {
        if(hasNordicUartService(gatt))
            return false; // Satellite does its own PIN authentication over NUS and rejects bonding
        final var device=gatt.getDevice();
        // The official Ottai app talks to VGM56 without a system Bluetooth pair.
        // createBond() is what produced "已拒绝配对" and then parked the screen.
        if(isPasskeyMeter())
            return false;
        final int bondstate=device.getBondState();
        if(bondstate==BOND_BONDED)
            return false;
        if(bondstate==BluetoothDevice.BOND_BONDING)
            return true; // wait for BOND_BONDED
        if(doLog) {Log.i(LOG_ID, "createBond(), the meter must be in pairing mode");};
        return device.createBond();
    }

    private void setTransferNote(int resId) {
        transferNote=app.getString(resId);
        updateview();
        }
    private void setTransferNote(String text) {
        transferNote=text==null ? "" : text;
        updateview();
        }
    private void markNoStandardRecords(BluetoothGatt gatt) {
        gattMap=gattDump(gatt);
        setTransferNote(app.getString(R.string.vgm_meter_no_glucose_service));
        Applic.argToaster(app, R.string.vgm_meter_no_glucose_service, android.widget.Toast.LENGTH_LONG);
        }
    /** Public Glucose Service is missing. Dump what the meter actually exposes; do not open a private protocol. */
    private void markNoPublicGlucoseService(BluetoothGatt gatt) {
        gattMap=gattDump(gatt);
        setTransferNote(app.getString(R.string.vgm_meter_no_glucose_service));
        Applic.argToaster(app, R.string.vgm_meter_no_glucose_service, android.widget.Toast.LENGTH_LONG);
        markLinkFailed();
        }
    private static String shortUuid(String uuid) {
        if(uuid!=null && uuid.length()>=8 && uuid.startsWith("0000") && uuid.contains("-0000-1000-8000-00805f9b34fb"))
            return uuid.substring(4,8);
        return uuid;
        }
    private static String gattDump(BluetoothGatt gatt) {
        if(gatt==null)
            return "";
        final var services=gatt.getServices();
        if(services==null || services.isEmpty())
            return "";
        final StringBuilder out=new StringBuilder();
        for(var service:services) {
            if(out.length()>0)
                out.append('\n');
            out.append(shortUuid(service.getUuid().toString()));
            for(var ch:service.getCharacteristics()) {
                final int p=ch.getProperties();
                out.append("\n  ").append(shortUuid(ch.getUuid().toString()));
                if((p&BluetoothGattCharacteristic.PROPERTY_READ)!=0) out.append('R');
                if((p&BluetoothGattCharacteristic.PROPERTY_WRITE)!=0
                        || (p&BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE)!=0) out.append('W');
                if((p&BluetoothGattCharacteristic.PROPERTY_NOTIFY)!=0) out.append('N');
                if((p&BluetoothGattCharacteristic.PROPERTY_INDICATE)!=0) out.append('I');
                }
            }
        return out.toString();
        }
    private void probeVendorMeter(BluetoothGatt gatt) {
        vendorNotifyQueue.clear();
        final var services=gatt.getServices();
        if(services==null)
            return;
        for(var service:services) {
            final String su=service.getUuid().toString();
            if(su.equals("00001800-0000-1000-8000-00805f9b34fb")
                    || su.equals("00001801-0000-1000-8000-00805f9b34fb"))
                continue;
            for(var ch:service.getCharacteristics()) {
                final int p=ch.getProperties();
                if((p&BluetoothGattCharacteristic.PROPERTY_NOTIFY)!=0
                        || (p&BluetoothGattCharacteristic.PROPERTY_INDICATE)!=0)
                    vendorNotifyQueue.add(ch);
                }
            }
        Log.i(LOG_ID,"vendor notify queue "+vendorNotifyQueue.size());
        if(ManufacturerNameChar!=null)
            tryer(()->gatt.readCharacteristic(ManufacturerNameChar),()->drainVendorProbe(gatt));
        else
            drainVendorProbe(gatt);
        }
    private void drainVendorProbe(BluetoothGatt gatt) {
        if(gatt==null || !connected)
            return;
        final var ch=vendorNotifyQueue.poll();
        if(ch==null)
            return;
        final boolean indicate=(ch.getProperties()&BluetoothGattCharacteristic.PROPERTY_INDICATE)!=0;
        Log.i(LOG_ID,"vendor enable "+shortUuid(ch.getUuid().toString())+(indicate?" I":" N"));
        tryer(()->indicate?enableIndication(gatt,ch):enableNotification(gatt,ch),
                ()->drainVendorProbe(gatt));
        }
    private void handleVendorMeterNotify(String uuid, byte[] value) {
        glucosePacketsSeen++;
        Log.i(LOG_ID,"vendor notify "+shortUuid(uuid)+" len="+(value==null?0:value.length));
        setTransferNote(app.getString(R.string.vgm_meter_private_data, shortUuid(uuid),
                value==null?0:value.length));
        }
    private void armRecordWatchdog() {
        final int generation=++recordRequestGeneration;
        Applic.scheduler.schedule(() -> {
            if(generation!=recordRequestGeneration || !connected || glucosePacketsStored>0)
                return;
            if(RecordsChar!=null && glucosePacketsSeen==0) {
                Log.i(LOG_ID,"watchdog: ask for the last stored record");
                final byte[] last={1,(byte)0x6};
                tryer(()->writer(mBluetoothGatt, RecordsChar, last));
                Applic.scheduler.schedule(() -> finishRecordWatchdog(generation), 5, TimeUnit.SECONDS);
                return;
                }
            finishRecordWatchdog(generation);
            }, 8, TimeUnit.SECONDS);
        }
    private void finishRecordWatchdog(int generation) {
        if(generation!=recordRequestGeneration || !connected || glucosePacketsStored>0)
            return;
        if(vivaChekMode)
            return;
        if(GlucoseChar==null && RecordsChar==null) {
            if(transferNote==null || transferNote.isEmpty())
                setTransferNote(R.string.vgm_meter_no_glucose_service);
            return;
            }
        final int message=glucosePacketsSeen>0
                ? R.string.vgm_meter_records_unreadable
                : R.string.vgm_meter_no_records_yet;
        setTransferNote(message);
        Applic.argToaster(app, message, android.widget.Toast.LENGTH_LONG);
        }
    private void requestAllStoredRecords(BluetoothGatt gatt) {
        if(RecordsChar==null)
            return;
        RecordsChar.setWriteType(android.bluetooth.BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
        final byte[] cmd={1,(byte)0x1};
        Log.i(LOG_ID,"request all stored records");
        setTransferNote(R.string.vgm_meter_reading);
        tryer(()->writer(gatt, RecordsChar, cmd));
        }

    private boolean hasNordicUartService(BluetoothGatt gatt) {
        final var services=gatt.getServices();
        if(services==null)
            return false;
        for(var service:services) {
            if(service.getUuid().equals(SatelliteMeterProtocol.SERVICE_UUID))
                return true;
            }
        return false;
    }


    private Runnable getConnectDevice() {
        disconnect();
        return () -> {
            synchronized(this) {
                close();
                if(doLog) {Log.i(LOG_ID,"getConnectDevice Runnable "+ meterIndex);};
                // A delayed connect can outlive removal of the meter.
                if(!stop) openGatt();
                }
        };
    }

    // Callers hold this and have closed any previous transport.
    private void openGatt() {
        if(!BluetoothGlucoseMeter.bluetoothIsEnabled()) {
            Log.e(LOG_ID, "!bluetoothIsEnabled() ");
            return;
            }
        var device= mActiveBluetoothDevice;
        if(device==null) {
            Log.e(LOG_ID, meterIndex +" "+"device==null");
            return;
            }
        
        if (mBluetoothGatt != null) {
            if(doLog) {Log.d(LOG_ID, meterIndex + " mBluetoothGatt!=null");};
            return;
            }
        if(doLog) {
            var devname=device.getName();
            if(devname!=null) {
                    if(doLog)
                        Log.d(LOG_ID, meterIndex + " Try connection to " + device.getAddress()+ " "+devname);;
                    }
            }
        final BluetoothGattCallback guarded = asGuardedCallback();
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                mBluetoothGatt = device.connectGatt(app, autoConnect, guarded, BluetoothDevice.TRANSPORT_LE);
            } else {
                mBluetoothGatt = device.connectGatt(app, autoConnect, guarded);
                }

        if(doLog) {Log.i(LOG_ID,meterIndex+" after connectGatt ="+mBluetoothGatt);};
        } catch (SecurityException se) {
            var mess = se.getMessage();
            mess = mess == null ? "" : mess;
            String uit = ((Build.VERSION.SDK_INT > 30) ? Applic.getContext().getString(R.string.turn_on_nearby_devices_permission)  : mess) ;
            Applic.Toaster(uit);

            Log.stack(LOG_ID, meterIndex +" "+ "connectGatt", se);
        } catch (Throwable e) {
            Log.stack(LOG_ID, meterIndex +" "+ "connectGatt", e);

            }
    }

    public synchronized void close() {
       if(doLog) {Log.i(LOG_ID,"close "+meterIndex);};
        var tmpgatt=mBluetoothGatt ;
        if (tmpgatt != null) {
            try {
                tmpgatt.disconnect();
                tmpgatt.close();
            } catch (Throwable se) {
                var mess = se.getMessage();
                mess = mess == null ? "" : mess;
                String uit = ((Build.VERSION.SDK_INT > 30) ? Applic.getContext().getString(R.string.turn_on_nearby_devices_permission)  : mess) ;
                Applic.Toaster(uit);
                Log.stack(LOG_ID, meterIndex +" "+ "BluetoothGatt.close()", se);
            }
        finally {    
            mBluetoothGatt = null;
            pacedDisconnectGatt = null;
            }
        }
    else {
        {if(doLog) {Log.i(LOG_ID,"close mBluetoothGatt==null");};};
        }

    }

public void disconnect() {
    final var thegatt= mBluetoothGatt;
    if(thegatt!=null) {
        {if(doLog) {Log.i(LOG_ID,"Disconnect");};};
        thegatt.disconnect();
        }
     else  {
        {if(doLog) {Log.i(LOG_ID,"Disconnect mBluetoothGatt==null");};};
      }
    }

void retrySatelliteSession() {
    if(satelliteMode) {
        satelliteSession=null;
        resetLink();
        cancelPacedReconnect();
        if(mBluetoothGatt!=null) disconnect();
        else connectActiveDevice(0L);
    }
}
 public boolean connectActiveDevice(long delayMillis) {
    if(doLog) {Log.i(LOG_ID,"connectDevice("+delayMillis+") "+ meterIndex);};
    Runnable connect=getConnectDevice();
    if(connect==null) 
        return false;
    Applic.scheduler.schedule(connect, delayMillis, TimeUnit.MILLISECONDS);
    return true;
    }
 public void connectActiveOrScan(long delayMillis) {
         if(!connectActiveDevice(delayMillis)) {
               BluetoothGlucoseMeter.startScanner(delayMillis);
               }
        }
 public void connectOrScan(long delayMillis) {
         if(!connectDevice(delayMillis)) {
               BluetoothGlucoseMeter.startScanner(delayMillis);
               }
        }
 public boolean connectDevice(long delayMillis) {
        disconnect();
        if(askDevice()) {
                return connectActiveDevice(delayMillis);
                }
        return false;
        }

boolean askDevice() {
    String mActiveDeviceAddress=getDeviceAddress();
    if(mActiveDeviceAddress != null) {
        if(BluetoothAdapter.checkBluetoothAddress(mActiveDeviceAddress)) {
            if(doLog) {Log.i(LOG_ID,"getDevice "+ meterIndex+" checkBluetoothAddress(" +mActiveDeviceAddress +") succeeded");};
            mActiveBluetoothDevice = mBluetoothAdapter.getRemoteDevice(mActiveDeviceAddress);
            return true;
             } 
           if(doLog) {Log.i(LOG_ID, "getDevice "+ meterIndex+" checkBluetoothAddress(" +mActiveDeviceAddress +") failed");};
           setDeviceAddress(null);
           return false;
           }
    if(doLog) {Log.i(LOG_ID,"getDevice no address "+meterIndex);};
    return false;
    }

    public void bonded() {
        final var bondstate = mActiveBluetoothDevice.getBondState();
        switch(bondstate) {
            case BluetoothDevice.BOND_BONDING: {
                if(doLog) {Log.i(LOG_ID,"bonding");};
                    try {
                        var uristr = "android.resource://" + app.getPackageName() + "/" + R.raw.bonded;
                        Uri uri = Uri.parse(uristr);
                        Ringtone ring = RingtoneManager.getRingtone(app, uri);
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                            ring.setLooping(false);
                        }
                        ring.play();

                    } catch (Throwable th) {
                            Log.stack(LOG_ID, "bonded sound", th);
                   }
                };break;
            case  BOND_BONDED:  {
                isBonded=true;
                updateview();
                if(!discovered) {
                  if(mBluetoothGatt==null) {
                     if(doLog)
                          Log.i(LOG_ID,"bonded: mBluetoothGatt");
                      disconnect();
                      return;
                      }
                  if(mBluetoothGatt.discoverServices()) {
                        if(doLog)
                             Log.i(LOG_ID,"bonded: bluetoothGatt.discoverServices()  called");
                        }
                  else {
                         final String mess="bonded: bluetoothGatt.discoverServices()  failed";
                         Log.e(LOG_ID, mess);
                         disconnect();
                        }    
                    } 
                };break;
            case BOND_NONE: {
                // createBond() did not take, try the unbonded reads anyway
                if(doLog) {Log.i(LOG_ID, "bonded: BOND_NONE");};
                if(!discovered && mBluetoothGatt!=null)
                    discover(mBluetoothGatt);
                };break;
        }
    }

}
