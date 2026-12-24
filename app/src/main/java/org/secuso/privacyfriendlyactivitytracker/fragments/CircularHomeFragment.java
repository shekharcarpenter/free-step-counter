package org.secuso.privacyfriendlyactivitytracker.fragments;

import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.ServiceConnection;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.IBinder;
import android.preference.PreferenceManager;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import org.secuso.privacyfriendlyactivitytracker.Factory;
import org.secuso.privacyfriendlyactivitytracker.R;
import org.secuso.privacyfriendlyactivitytracker.activities.MainActivity;
import org.secuso.privacyfriendlyactivitytracker.activities.PermissionRequestActivity;
import org.secuso.privacyfriendlyactivitytracker.models.StepCount;
import org.secuso.privacyfriendlyactivitytracker.models.WalkingMode;
import org.secuso.privacyfriendlyactivitytracker.persistence.StepCountPersistenceHelper;
import org.secuso.privacyfriendlyactivitytracker.persistence.WalkingModePersistenceHelper;
import org.secuso.privacyfriendlyactivitytracker.services.AbstractStepDetectorService;
import org.secuso.privacyfriendlyactivitytracker.utils.StepDetectionServiceHelper;
import org.secuso.privacyfriendlyactivitytracker.utils.UnitHelper;
import org.secuso.privacyfriendlyactivitytracker.views.CircularStepProgressView;

import java.text.NumberFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * Glowing circular home screen that animates step counts smoothly in real time
 * as the pedometer service detects steps.
 */
public class CircularHomeFragment extends Fragment implements SharedPreferences.OnSharedPreferenceChangeListener {

    private CircularStepProgressView circularProgressView;
    private TextView stepsCountText;
    private TextView caloriesText;
    private TextView distanceText;
    private TextView motivationBanner;
    private TextView sheetModeValue;
    private TextView sheetAvgValue;
    private TextView sheetGoalValue;
    private TextView sheetStatusLabel;
    private View sheetExpandedArea;
    private ImageButton sheetToggleBtn;

    private boolean isSheetExpanded = false;
    private boolean receiversRegistered = false;
    private double lastMetersPerStep = 0.5;
    private int currentDailyGoal = 10000;

    private AbstractStepDetectorService.StepDetectorBinder stepBinder;
    private final ServiceConnection serviceConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            stepBinder = (AbstractStepDetectorService.StepDetectorBinder) service;
            refreshStepData(true);
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            stepBinder = null;
        }
    };

    private final BroadcastReceiver stepBroadcastReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            refreshStepData(true);
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_circular_home, container, false);

        circularProgressView = view.findViewById(R.id.circular_step_progress);
        stepsCountText = view.findViewById(R.id.home_steps_count);
        caloriesText = view.findViewById(R.id.home_calories_text);
        distanceText = view.findViewById(R.id.home_distance_text);
        motivationBanner = view.findViewById(R.id.home_motivation_banner);
        sheetModeValue = view.findViewById(R.id.home_sheet_mode_value);
        sheetAvgValue = view.findViewById(R.id.home_sheet_avg_value);
        sheetGoalValue = view.findViewById(R.id.home_sheet_goal_value);
        sheetStatusLabel = view.findViewById(R.id.home_sheet_status_label);
        sheetExpandedArea = view.findViewById(R.id.home_sheet_expanded_area);
        sheetToggleBtn = view.findViewById(R.id.home_sheet_toggle);

        Button openReportsBtn = view.findViewById(R.id.home_open_reports_btn);
        View walkingCol = view.findViewById(R.id.home_sheet_walking_col);

        circularProgressView.setOnStepAnimationListener(animatedSteps -> {
            Context ctx = getContext();
            if (ctx == null) return;
            NumberFormat nf = NumberFormat.getIntegerInstance(Locale.getDefault());
            stepsCountText.setText(nf.format(animatedSteps));
            updateDistanceAndCaloriesUI(ctx, animatedSteps);
        });

        sheetToggleBtn.setOnClickListener(v -> {
            isSheetExpanded = !isSheetExpanded;
            sheetExpandedArea.setVisibility(isSheetExpanded ? View.VISIBLE : View.GONE);
            sheetToggleBtn.setRotation(isSheetExpanded ? 180f : 0f);
        });

        openReportsBtn.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openReportsPage();
            }
        });

        walkingCol.setOnClickListener(v -> cycleActiveWalkingMode());

        StepDetectionServiceHelper.startAllIfEnabled(true, requireContext().getApplicationContext());
        refreshStepData(false);
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (getActivity() instanceof PermissionRequestActivity) {
            ((PermissionRequestActivity) getActivity()).askPermissions();
        }
        registerReceivers();
        bindStepService();
        refreshStepData(true);
    }

    @Override
    public void onPause() {
        unbindStepService();
        unregisterReceivers();
        super.onPause();
    }

    private void registerReceivers() {
        Context ctx = getContext();
        if (ctx == null || receiversRegistered) return;
        IntentFilter filter = new IntentFilter();
        filter.addAction(StepCountPersistenceHelper.BROADCAST_ACTION_STEPS_SAVED);
        filter.addAction(AbstractStepDetectorService.BROADCAST_ACTION_STEPS_DETECTED);
        filter.addAction(StepCountPersistenceHelper.BROADCAST_ACTION_STEPS_INSERTED);
        filter.addAction(StepCountPersistenceHelper.BROADCAST_ACTION_STEPS_UPDATED);
        LocalBroadcastManager.getInstance(ctx).registerReceiver(stepBroadcastReceiver, filter);
        PreferenceManager.getDefaultSharedPreferences(ctx).registerOnSharedPreferenceChangeListener(this);
        receiversRegistered = true;
    }

    private void unregisterReceivers() {
        Context ctx = getContext();
        if (ctx == null || !receiversRegistered) return;
        LocalBroadcastManager.getInstance(ctx).unregisterReceiver(stepBroadcastReceiver);
        PreferenceManager.getDefaultSharedPreferences(ctx).unregisterOnSharedPreferenceChangeListener(this);
        receiversRegistered = false;
    }

    private void bindStepService() {
        Context ctx = getContext();
        if (ctx == null || stepBinder != null) return;
        if (StepDetectionServiceHelper.isStepDetectionEnabled(ctx)) {
            Intent intent = new Intent(ctx, Factory.getStepDetectorServiceClass(ctx));
            ctx.getApplicationContext().bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE);
            StepDetectionServiceHelper.startAllIfEnabled(true, ctx.getApplicationContext());
        }
    }

    private void unbindStepService() {
        Context ctx = getContext();
        if (ctx == null || stepBinder == null) return;
        try {
            ctx.getApplicationContext().unbindService(serviceConnection);
        } catch (IllegalArgumentException ignored) {
        }
        stepBinder = null;
    }

    private int getTodayTotalSteps(Context ctx) {
        int steps = StepCountPersistenceHelper.getStepCountForDay(Calendar.getInstance(), ctx);
        if (stepBinder != null) {
            steps += stepBinder.stepsSinceLastSave();
        }
        return Math.max(0, steps);
    }

    public void refreshStepData(boolean animate) {
        Context ctx = getContext();
        if (ctx == null || circularProgressView == null) return;

        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(ctx);
        try {
            currentDailyGoal = Math.max(1, Integer.parseInt(prefs.getString(getString(R.string.pref_daily_step_goal), "10000")));
        } catch (NumberFormatException e) {
            currentDailyGoal = 10000;
        }

        WalkingMode activeMode = WalkingModePersistenceHelper.getActiveMode(ctx);
        if (activeMode != null && activeMode.getStepLength() > 0) {
            lastMetersPerStep = activeMode.getStepLength();
            sheetModeValue.setText(activeMode.getName());
        } else {
            lastMetersPerStep = 0.5;
            sheetModeValue.setText(R.string.home_sheet_walking);
        }

        int totalSteps = getTodayTotalSteps(ctx);
        circularProgressView.setSteps(totalSteps, currentDailyGoal, animate);

        NumberFormat nf = NumberFormat.getIntegerInstance(Locale.getDefault());
        sheetAvgValue.setText(getString(R.string.home_avg_per_hour, Math.round(totalSteps / 24f)));
        sheetGoalValue.setText(getString(R.string.home_step_goal_pair, nf.format(totalSteps), nf.format(currentDailyGoal)));
        motivationBanner.setText(totalSteps >= currentDailyGoal ? R.string.home_goal_achieved_banner : R.string.home_reward_banner);

        boolean enabled = StepDetectionServiceHelper.isStepDetectionEnabled(ctx);
        sheetStatusLabel.setText(enabled ? R.string.home_service_active : R.string.home_service_paused);
    }

    private void updateDistanceAndCaloriesUI(Context ctx, int steps) {
        double distanceMeters = steps * lastMetersPerStep;
        StepCount tmp = new StepCount();
        tmp.setStepCount(steps);
        tmp.setWalkingMode(WalkingModePersistenceHelper.getActiveMode(ctx));
        if (tmp.getWalkingMode() == null) {
            WalkingMode fallback = new WalkingMode();
            fallback.setStepLength(lastMetersPerStep);
            tmp.setWalkingMode(fallback);
        }
        double calories = tmp.getCalories(ctx);

        UnitHelper.FormattedUnitPair distPair = UnitHelper.formatKilometers(UnitHelper.metersToKilometers(distanceMeters), ctx);
        UnitHelper.FormattedUnitPair calPair = UnitHelper.formatCalories(calories, ctx);
        distanceText.setText(String.format(Locale.getDefault(), "%s %s", distPair.getValue(), distPair.getUnit()));
        caloriesText.setText(String.format(Locale.getDefault(), "%s %s", calPair.getValue(), calPair.getUnit()));
    }

    private void cycleActiveWalkingMode() {
        Context ctx = getContext();
        if (ctx == null) return;
        List<WalkingMode> modes = WalkingModePersistenceHelper.getAllItems(ctx);
        if (modes == null || modes.size() <= 1) return;
        int activeIdx = 0;
        for (int i = 0; i < modes.size(); i++) {
            if (modes.get(i).isActive()) {
                activeIdx = i;
                break;
            }
        }
        WalkingMode next = modes.get((activeIdx + 1) % modes.size());
        WalkingModePersistenceHelper.setActiveMode(next, ctx);
        refreshStepData(false);
    }

    public void showCorrectStepsDialog() {
        Context ctx = getContext();
        if (ctx == null || getActivity() == null) return;
        Calendar today = Calendar.getInstance();
        AlertDialog.Builder alert = new AlertDialog.Builder(ctx, R.style.AppTheme_Dialog);
        View dialogLayout = getActivity().getLayoutInflater().inflate(R.layout.dialog_correct_steps, null);
        EditText editText = dialogLayout.findViewById(R.id.steps);
        editText.setText(String.valueOf(getTodayTotalSteps(ctx)));
        alert.setTitle(R.string.correct_steps_dialog_title);
        alert.setMessage(R.string.correct_steps_dialog_message);
        alert.setView(dialogLayout);
        alert.setPositiveButton(R.string.save, (dialog, which) -> {
            try {
                int stepsNew = Math.max(0, Integer.parseInt(editText.getText().toString().trim()));
                int stepsSaved = getTodayTotalSteps(ctx);
                int diff = stepsNew - stepsSaved;
                StepCount stepCount = StepCountPersistenceHelper.getLastStepCountEntryForDay(today, ctx);
                if (stepCount == null) {
                    stepCount = new StepCount();
                    stepCount.setStartTime(today.getTime().getTime());
                    stepCount.setEndTime(today.getTime().getTime());
                    stepCount.setStepCount(diff);
                    stepCount.setWalkingMode(WalkingModePersistenceHelper.getActiveMode(ctx));
                    StepCountPersistenceHelper.storeStepCount(stepCount, ctx);
                } else {
                    stepCount.setStepCount(Math.max(0, stepCount.getStepCount() + diff));
                    StepCountPersistenceHelper.updateStepCount(stepCount, ctx);
                }
                refreshStepData(true);
            } catch (NumberFormatException ignored) {
            }
        });
        alert.setNegativeButton(android.R.string.cancel, null);
        alert.show();
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, String key) {
        if (getString(R.string.pref_step_counter_enabled).equals(key)
                || getString(R.string.pref_daily_step_goal).equals(key)
                || getString(R.string.pref_unit_of_length).equals(key)
                || getString(R.string.pref_unit_of_energy).equals(key)
                || getString(R.string.pref_weight).equals(key)) {
            refreshStepData(true);
        }
    }
}
