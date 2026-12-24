/*
    Privacy Friendly Pedometer is licensed under the GPLv3.
    Copyright (C) 2017  Tobias Neidig

    This program is free software: you can redistribute it and/or modify
    it under the terms of the GNU General Public License as published by
    the Free Software Foundation, either version 3 of the License, or
    (at your option) any later version.

    This program is distributed in the hope that it will be useful,
    but WITHOUT ANY WARRANTY; without even the implied warranty of
    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
    GNU General Public License for more details.

    You should have received a copy of the GNU General Public License
    along with this program. If not, see <http://www.gnu.org/licenses/>.
*/
package org.secuso.privacyfriendlyactivitytracker.activities;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

import org.secuso.privacyfriendlyactivitytracker.R;
import org.secuso.privacyfriendlyactivitytracker.fragments.CircularHomeFragment;
import org.secuso.privacyfriendlyactivitytracker.fragments.DailyReportFragment;
import org.secuso.privacyfriendlyactivitytracker.fragments.DrinkWaterFragment;
import org.secuso.privacyfriendlyactivitytracker.fragments.MainFragment;
import org.secuso.privacyfriendlyactivitytracker.fragments.MonthlyReportFragment;
import org.secuso.privacyfriendlyactivitytracker.fragments.WeeklyReportFragment;
import org.secuso.privacyfriendlyactivitytracker.receivers.WaterReminderReceiver;
import org.secuso.privacyfriendlyactivitytracker.tutorial.TutorialActivity;
import org.secuso.privacyfriendlyactivitytracker.utils.StepDetectionServiceHelper;
import org.secuso.privacyfriendlyactivitytracker.utils.WaterReminderScheduler;

/**
 * Main view incl. navigation drawer, Circular Home, Drink Water Scale, and Reports fragments.
 */
public class MainActivity extends BaseActivity implements
        DailyReportFragment.OnFragmentInteractionListener,
        WeeklyReportFragment.OnFragmentInteractionListener,
        MonthlyReportFragment.OnFragmentInteractionListener {

    public static final String EXTRA_OPEN_REPORTS_PAGE = "open_reports_page";

    private enum Page {
        STEPS_HOME,
        DRINK_WATER,
        REPORTS
    }

    private Page currentPage = Page.STEPS_HOME;
    private TextView toolbarTitleView;
    private View toolbarSepView;
    private ImageButton toolbarEditBtn;
    private ImageButton toolbarBellBtn;
    private Button pillSteps;
    private Button pillWater;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!hasActivityRecognitionPermission()) {
            startActivity(new Intent(MainActivity.this, TutorialActivity.class));
            finish();
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            getWindow().setStatusBarColor(Color.parseColor("#05060A"));
        }

        setContentView(R.layout.activity_main);
        PreferenceManager.setDefaultValues(this, R.xml.pref_general, false);
        PreferenceManager.setDefaultValues(this, R.xml.pref_notification, false);

        // Schedule Drink Water 10-min reminders (10:00 AM - 8:00 PM) if enabled
        WaterReminderScheduler.scheduleIfEnabled(this);

        toolbarTitleView = findViewById(R.id.main_toolbar_title);
        toolbarSepView = findViewById(R.id.main_toolbar_sep);
        toolbarEditBtn = findViewById(R.id.main_toolbar_edit);
        toolbarBellBtn = findViewById(R.id.main_toolbar_bell);
        pillSteps = findViewById(R.id.nav_pill_steps);
        pillWater = findViewById(R.id.nav_pill_water);
        ImageButton pillSettings = findViewById(R.id.nav_pill_settings);

        pillSteps.setOnClickListener(v -> openStepsHomePage());
        pillWater.setOnClickListener(v -> openDrinkWaterPage());
        pillSettings.setOnClickListener(v -> startActivity(new Intent(this, PreferencesActivity.class)));

        toolbarEditBtn.setOnClickListener(v -> onToolbarEditClicked());
        toolbarBellBtn.setOnClickListener(v -> onToolbarBellClicked());

        handleIntentNavigation(getIntent());
    }

    @Override
    protected void onPostCreate(Bundle savedInstanceState) {
        super.onPostCreate(savedInstanceState);
        updateChromeForCurrentPage();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIntentNavigation(intent);
    }

    private void handleIntentNavigation(Intent intent) {
        if (intent != null && intent.getBooleanExtra(WaterReminderReceiver.EXTRA_OPEN_WATER_PAGE, false)) {
            openDrinkWaterPage();
        } else if (intent != null && intent.getBooleanExtra(EXTRA_OPEN_REPORTS_PAGE, false)) {
            openReportsPage();
        } else {
            openStepsHomePage();
        }
    }

    public void openStepsHomePage() {
        currentPage = Page.STEPS_HOME;
        swapFragment(new CircularHomeFragment(), "CircularHomeFragment");
        updateChromeForCurrentPage();
    }

    public void openDrinkWaterPage() {
        currentPage = Page.DRINK_WATER;
        swapFragment(new DrinkWaterFragment(), "DrinkWaterFragment");
        updateChromeForCurrentPage();
    }

    public void openReportsPage() {
        currentPage = Page.REPORTS;
        swapFragment(new MainFragment(), "MainFragment");
        updateChromeForCurrentPage();
    }

    private void swapFragment(Fragment fragment, String tag) {
        FragmentTransaction ft = getSupportFragmentManager().beginTransaction();
        ft.replace(R.id.content_frame, fragment, tag);
        ft.commit();
    }

    private void updateChromeForCurrentPage() {
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }

        if (currentPage == Page.STEPS_HOME) {
            toolbarTitleView.setText(R.string.home_title);
            toolbarSepView.setVisibility(View.VISIBLE);
            toolbarEditBtn.setVisibility(View.VISIBLE);
            toolbarBellBtn.setVisibility(View.VISIBLE);
            pillSteps.setBackgroundResource(R.drawable.bg_pill_blue);
            pillWater.setBackgroundResource(R.drawable.bg_pill_glass);
        } else if (currentPage == Page.DRINK_WATER) {
            toolbarTitleView.setText(R.string.action_drink_water);
            toolbarSepView.setVisibility(View.VISIBLE);
            toolbarEditBtn.setVisibility(View.VISIBLE);
            toolbarBellBtn.setVisibility(View.VISIBLE);
            pillSteps.setBackgroundResource(R.drawable.bg_pill_glass);
            pillWater.setBackgroundResource(R.drawable.bg_pill_blue);
        } else {
            toolbarTitleView.setText(R.string.action_reports);
            toolbarSepView.setVisibility(View.GONE);
            toolbarEditBtn.setVisibility(View.GONE);
            toolbarBellBtn.setVisibility(View.VISIBLE);
            pillSteps.setBackgroundResource(R.drawable.bg_pill_glass);
            pillWater.setBackgroundResource(R.drawable.bg_pill_glass);
        }
    }

    private void onToolbarEditClicked() {
        Fragment current = getSupportFragmentManager().findFragmentById(R.id.content_frame);
        if (current instanceof CircularHomeFragment) {
            ((CircularHomeFragment) current).showCorrectStepsDialog();
        } else if (current instanceof DrinkWaterFragment) {
            ((DrinkWaterFragment) current).showEditGoalDialog();
        }
    }

    private void onToolbarBellClicked() {
        Fragment current = getSupportFragmentManager().findFragmentById(R.id.content_frame);
        if (current instanceof DrinkWaterFragment) {
            ((DrinkWaterFragment) current).toggleWaterReminder();
        } else {
            SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(this);
            boolean enabled = prefs.getBoolean(getString(R.string.pref_step_counter_enabled), true);
            boolean next = !enabled;
            prefs.edit().putBoolean(getString(R.string.pref_step_counter_enabled), next).apply();
            if (next) {
                askPermissions();
                StepDetectionServiceHelper.startAllIfEnabled(true, getApplicationContext());
                Toast.makeText(this, R.string.home_service_active, Toast.LENGTH_SHORT).show();
            } else {
                StepDetectionServiceHelper.stopAllIfNotRequired(getApplicationContext());
                Toast.makeText(this, R.string.home_service_paused, Toast.LENGTH_SHORT).show();
            }
            if (current instanceof CircularHomeFragment) {
                ((CircularHomeFragment) current).refreshStepData(false);
            }
        }
    }

    @Override
    protected int getNavigationDrawerID() {
        if (currentPage == Page.DRINK_WATER) return R.id.menu_drink_water;
        if (currentPage == Page.REPORTS) return R.id.menu_reports;
        return R.id.menu_home;
    }
}
