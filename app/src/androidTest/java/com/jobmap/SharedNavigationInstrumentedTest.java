package com.jobmap;

import android.content.Context;
import android.view.View;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.jobmap.ai.RecommendFragment;
import com.jobmap.application.ApplicationFragment;
import com.jobmap.core.session.SessionManager;
import com.jobmap.notification.NotificationFragment;

import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class SharedNavigationInstrumentedTest {
    @Test
    public void candidateTabsKeepExistingIndexAndOpenModuleFour() {
        Context app = InstrumentationRegistry.getInstrumentation().getTargetContext();
        // Tạo phiên local dành riêng cho kiểm thử điều hướng, không xác thực qua server.
        SessionManager.saveLogin(app, "navigation-test", SessionManager.ROLE_CANDIDATE, "Test", "");
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                assertEquals(View.VISIBLE, activity.findViewById(R.id.main_bottom_bar).getVisibility());
                activity.getSupportFragmentManager().executePendingTransactions();
                assertTrue(activity.getSupportFragmentManager().findFragmentById(R.id.fragmentContainer)
                        instanceof ApplicationFragment);
                activity.showTab(3);
                activity.getSupportFragmentManager().executePendingTransactions();
                assertTrue(activity.getSupportFragmentManager().findFragmentById(R.id.fragmentContainer)
                        instanceof NotificationFragment);
                activity.showTab(6);
                activity.getSupportFragmentManager().executePendingTransactions();
                assertTrue(activity.getSupportFragmentManager().findFragmentById(R.id.fragmentContainer)
                        instanceof RecommendFragment);
            });
        } finally {
            SessionManager.logout(app);
        }
    }
}
