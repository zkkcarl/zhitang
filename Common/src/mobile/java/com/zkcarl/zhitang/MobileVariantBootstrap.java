package com.zkcarl.zhitang;

import android.app.Application;
import android.content.Context;

import com.zkcarl.zhitang.data.ScheduledBackupWorker;

/**
 * The phone's {@link VariantBootstrap}. Everything here used to be a static on
 * {@link Specific}, which is now a one-method shim; see {@link VariantBootstrap} for why the
 * shim is still there and what pins it.
 *
 * Four of these are no-ops on the phone and have always been, which is why they are kept
 * rather than dropped: the contract is shared, and the alternative to an empty body is the
 * shared caller branching on the variant, which is what the seam exists to remove.
 */
public class MobileVariantBootstrap implements VariantBootstrap {
    @Override
    public void start(Application application) {
        // Idempotent safety net; the real registration happens in onCreate.
        Specific.registerBridges();
        SuperGattCallback.doGadgetbridge = Natives.getgadgetbridge();
        // Persistent glucose notification stays on; the settings switch was removed.
        if (!Natives.getshowalways()) {
            com.zkcarl.zhitang.Notify.glucosestatus(true);
        }
        // Xiaomi Band 9 Pro Vela RPK: push latest glucose over xms-wearable interconnect.
        com.zkcarl.zhitang.xiaomi.XiaomiBandGlucosePush.start(application);
        // HyperOS Super Island / Focus: optional dedicated quiet notification (+ miui.focus.param).
        com.zkcarl.zhitang.hyperos.HyperOsIslandPush.start(application);
        // Re-arm the nightly backup chain from process start, not only from the
        // settings screen: a chain that died stays dead until someone re-enqueues it.
        ScheduledBackupWorker.initialize(application);
        com.zkcarl.zhitang.HealthConnectActivitySync.initialize(application);
        // AAPS reports its temp basal only in the status line it broadcasts for xDrip.
        com.zkcarl.zhitang.receivers.AapsStatusLineReceiver.register(application);
    }

    @Override
    public void splash(MainActivity activity) {
    }

    @Override
    public void initScreen(MainActivity activity) {
    }

    @Override
    public void wearnosensors(MainActivity activity) {
    }

    @Override
    public boolean historyDatabaseCompatible(Context context) {
        return com.zkcarl.zhitang.data.HistoryDatabase.isCompatibleAtStartup(context);
    }

    @Override
    public void settext(String text) {
    }

    @Override
    public void rmlayout() {
    }

    @Override
    public boolean useCloseButton() {
        return true;
    }

}
