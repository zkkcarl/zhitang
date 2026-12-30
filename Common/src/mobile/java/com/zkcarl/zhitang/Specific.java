/*      This file is part of Zhitang (知糖), a proprietary Android CGM application.   */
/*      Copyright (c) zkcarl. All rights reserved.                                   */
/*                                                                                   */
package com.zkcarl.zhitang;

import android.content.IntentFilter;

public class Specific {
	// Hand the shared code this variant's implementations before anything can draw an
	// arrow, evaluate a reading or broadcast a rate. Explicit registration, not a runtime
	// name lookup: R8 renames these in release builds (see TrendAccess/CustomAlertAccess).
	// Called from Applic.onCreate(), NOT from start(): start() runs at the end of
	// initproc(), behind numio.setlibrary() and the sensor restore, and after a reboot
	// the reading pipeline (boot receiver, service restart) can evaluate a value before
	// initproc() gets that far -- the forecast alerts then fired on the two-point
	// fallback slope. Registration stores singletons and needs nothing from initproc.
	static void registerBridges() {
		TrendAccess.register(com.zkcarl.zhitang.logic.TrendEngineVelocityProvider.INSTANCE);
		ForecastProjectionAccess.register(
			com.zkcarl.zhitang.data.prediction.analysis.AdaptiveForecastAlertBridge.INSTANCE);
		NoiseAccess.register(com.zkcarl.zhitang.logic.TrendEngineNoiseProvider.INSTANCE);
		CustomAlertAccess.register(com.zkcarl.zhitang.logic.CustomAlertManagerController.INSTANCE);
		JournalAccess.register(com.zkcarl.zhitang.data.journal.WearJournalBridge.INSTANCE);
		JournalTreatmentUploadAccess.register(com.zkcarl.zhitang.data.journal.JournalTreatmentUploader.INSTANCE);
		NightscoutTreatmentImportAccess.register(com.zkcarl.zhitang.data.journal.NightscoutJournalFollowerImporter.INSTANCE);
		com.zkcarl.zhitang.data.eventlog.EventLogStore.INSTANCE.init(com.zkcarl.zhitang.Applic.app);
		EventLogAccess.register(com.zkcarl.zhitang.data.eventlog.EventLogStore.INSTANCE);
		com.zkcarl.zhitang.alerts.AlarmDeliveryJournal.noteProcessStart();
		com.zkcarl.zhitang.license.LicenseManager.INSTANCE.init(com.zkcarl.zhitang.Applic.app);
		com.zkcarl.zhitang.ui.ComposeHostAccess.register(com.zkcarl.zhitang.ui.MobileComposeHost.INSTANCE);
		JournalSnapshotAccess.register(com.zkcarl.zhitang.OutboundApiJournalSnapshot.INSTANCE);
		NotificationPredictionAccess.register(com.zkcarl.zhitang.NotificationPredictionOverlay.INSTANCE);
		ForegroundNotices.register(com.zkcarl.zhitang.hyperos.HyperOsForegroundHide.INSTANCE);
		PredictionAnalysisAccess.register(com.zkcarl.zhitang.data.prediction.analysis.PredictionRecorder.INSTANCE);
		GlucoseUncertaintyAccess.register(com.zkcarl.zhitang.data.GlucoseUncertaintyStore.INSTANCE);
		CalibrationProfileAccess.register(com.zkcarl.zhitang.data.calibration.MobileCalibrationProfileBridge.INSTANCE);
		CalibrationAccess.register(com.zkcarl.zhitang.data.calibration.MobileCalibrationProvider.INSTANCE);
		com.zkcarl.zhitang.ui.AlarmActivityAccess.register(com.zkcarl.zhitang.ui.MobileAlarmActivityHost.INSTANCE);
		if (!SetColorsScreenAccess.isRegistered())
			SetColorsScreenAccess.register(new com.zkcarl.zhitang.settings.MobileSetColors());
		GlucoseAlarmsAccess.register(new com.zkcarl.zhitang.GlucoseAlarmsAccess.Factory() {
		    @Override
		    public com.zkcarl.zhitang.GlucoseAlarmHandler create(android.app.Application application) {
		        return new com.zkcarl.zhitang.MobileGlucoseAlarms(application);
		    }
		});
		LibreviewJournalEntriesAccess.register(com.zkcarl.zhitang.data.journal.LibreviewJournalEntries.INSTANCE);
		ClarityJournalAccess.register(com.zkcarl.zhitang.data.journal.ClarityJournalEntries.INSTANCE);
		HistoryRepositoryAccess.register(com.zkcarl.zhitang.data.MobileHistoryRepositoryBridge.INSTANCE);
		HistorySyncBridgeAccess.register(com.zkcarl.zhitang.data.MobileHistorySyncBridge.INSTANCE);
		CloneRecoveryAccessBridge.register(com.zkcarl.zhitang.data.MobileCloneRecoveryBridge.INSTANCE);
		CloneOutgoingRecoveryAccessBridge.register(com.zkcarl.zhitang.data.MobileCloneOutgoingRecoveryBridge.INSTANCE);
		LegacyScreensAccess.register(com.zkcarl.zhitang.settings.MobileLegacyScreens.INSTANCE);
		BluetoothMeterAccess.register(com.zkcarl.zhitang.MobileBluetoothMeters.INSTANCE);
		NovoPenAccess.register(com.zkcarl.zhitang.MobileNovoPenScan.INSTANCE);
		LibreNumbersAccess.register(com.zkcarl.zhitang.settings.MobileLibreNumbersLayout.INSTANCE);
		HealthConnectAccess.register(com.zkcarl.zhitang.MobileHealthConnect.INSTANCE);
		HealthPermissionsAccess.register(com.zkcarl.zhitang.MobileHealthPermissions.INSTANCE);
		// start() calls this again as a safety net, so anything built here must be built
		// once: a second AllData would split the ConnectIQ state between two hubs.
		if (!FloatingConfigScreenAccess.isRegistered())
			FloatingConfigScreenAccess.register(new com.zkcarl.zhitang.MobileFloatingConfig());
		if (!NumberDataAccess.isRegistered())
			NumberDataAccess.register(new com.zkcarl.zhitang.nums.AllData());
		VariantBootstrapAccess.register(new VariantBootstrapAccess.Factory() {
			@Override
			public VariantBootstrap create() {
				return new MobileVariantBootstrap();
			}
		});
	}
}
