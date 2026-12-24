package org.secuso.privacyfriendlyactivitytracker.fragments;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import org.secuso.privacyfriendlyactivitytracker.R;
import org.secuso.privacyfriendlyactivitytracker.receivers.WaterReminderReceiver;
import org.secuso.privacyfriendlyactivitytracker.utils.WaterIntakeHelper;
import org.secuso.privacyfriendlyactivitytracker.utils.WaterReminderScheduler;
import org.secuso.privacyfriendlyactivitytracker.views.CurvedArcSeekBar;
import org.secuso.privacyfriendlyactivitytracker.views.WaterTankView;

/**
 * Hydration tracking page featuring an animated vertical water scale,
 * curved intake slider, and 10-minute rotating reminder toggle (10 AM - 8 PM).
 */
public class DrinkWaterFragment extends Fragment {

    private WaterTankView waterTankView;
    private TextView percentText;
    private TextView goalText;
    private TextView consumedText;
    private TextView selectedAmountText;
    private TextView reminderStatusText;
    private CurvedArcSeekBar curvedSlider;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_drink_water, container, false);

        waterTankView = view.findViewById(R.id.water_tank_view);
        percentText = view.findViewById(R.id.water_percent_text);
        goalText = view.findViewById(R.id.water_goal_text);
        consumedText = view.findViewById(R.id.water_consumed_text);
        selectedAmountText = view.findViewById(R.id.water_selected_amount);
        reminderStatusText = view.findViewById(R.id.water_reminder_status);
        curvedSlider = view.findViewById(R.id.water_curved_slider);

        View goalCard = view.findViewById(R.id.water_goal_card);
        View reminderStrip = view.findViewById(R.id.water_reminder_strip);
        Button addButton = view.findViewById(R.id.water_add_button);
        ImageButton testNotifBtn = view.findViewById(R.id.water_test_notif_btn);

        curvedSlider.setOnValueChangeListener(valueOz ->
                selectedAmountText.setText(getString(R.string.water_oz_format, valueOz)));
        selectedAmountText.setText(getString(R.string.water_oz_format, curvedSlider.getValue()));

        addButton.setOnClickListener(v -> {
            Context ctx = getContext();
            if (ctx == null) return;
            int added = curvedSlider.getValue();
            int total = WaterIntakeHelper.addWaterOz(ctx, added);
            refreshUI(true);
            Toast.makeText(ctx, getString(R.string.water_added_toast, added, total), Toast.LENGTH_SHORT).show();
        });

        goalCard.setOnClickListener(v -> showEditGoalDialog());

        reminderStrip.setOnClickListener(v -> toggleWaterReminder());

        testNotifBtn.setOnClickListener(v -> {
            Context ctx = getContext();
            if (ctx == null) return;
            WaterReminderReceiver.showNextHydrationNotification(ctx);
            Toast.makeText(ctx, R.string.water_test_notif_sent, Toast.LENGTH_SHORT).show();
        });

        refreshUI(false);
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshUI(true);
    }

    public void showEditGoalDialog() {
        Context ctx = getContext();
        if (ctx == null || getActivity() == null) return;
        View dialogView = LayoutInflater.from(ctx).inflate(R.layout.dialog_water_goal, null);
        EditText input = dialogView.findViewById(R.id.water_goal_input);
        input.setText(String.valueOf(WaterIntakeHelper.getGoalOz(ctx)));

        new AlertDialog.Builder(ctx, R.style.AppTheme_Dialog)
                .setTitle(R.string.water_goal_dialog_title)
                .setView(dialogView)
                .setPositiveButton(R.string.save, (d, w) -> {
                    try {
                        int val = Integer.parseInt(input.getText().toString().trim());
                        WaterIntakeHelper.setGoalOz(ctx, val);
                        refreshUI(true);
                    } catch (NumberFormatException ignored) {
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    public void toggleWaterReminder() {
        Context ctx = getContext();
        if (ctx == null) return;
        boolean next = !WaterIntakeHelper.isWaterReminderEnabled(ctx);
        WaterIntakeHelper.setWaterReminderEnabled(ctx, next);
        if (next) {
            WaterReminderScheduler.scheduleNextReminder(ctx);
            Toast.makeText(ctx, R.string.water_reminder_enabled_toast, Toast.LENGTH_SHORT).show();
        } else {
            WaterReminderScheduler.cancelReminders(ctx);
            Toast.makeText(ctx, R.string.water_reminder_disabled_toast, Toast.LENGTH_SHORT).show();
        }
        refreshUI(false);
    }

    private void refreshUI(boolean animate) {
        Context ctx = getContext();
        if (ctx == null) return;

        int goal = WaterIntakeHelper.getGoalOz(ctx);
        int consumed = WaterIntakeHelper.getConsumedOz(ctx);
        int pct = Math.min(100, Math.round((consumed * 100f) / Math.max(1, goal)));

        percentText.setText(getString(R.string.water_percent_format, pct));
        goalText.setText(getString(R.string.water_oz_format, goal));
        consumedText.setText(getString(R.string.water_oz_format, consumed));
        waterTankView.setProgress(consumed, goal, animate);

        boolean enabled = WaterIntakeHelper.isWaterReminderEnabled(ctx);
        reminderStatusText.setText(enabled ? R.string.water_reminder_on : R.string.water_reminder_off);
        reminderStatusText.setTextColor(enabled ? 0xFF74C0FC : 0x80FFFFFF);
    }
}
