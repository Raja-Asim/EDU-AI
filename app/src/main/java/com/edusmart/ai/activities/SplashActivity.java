
package com.edusmart.ai.activities;


import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.edusmart.ai.R;
import com.edusmart.ai.auth.LoginActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class SplashActivity extends AppCompatActivity {

    private ImageView outerRing, innerRing, ivSplashLogo;
    private TextView tvSplashTitle, tvSplashTagline, tvSplashLoading;
    private ProgressBar splashProgress;

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    private final Handler handler = new Handler(Looper.getMainLooper());

    private boolean navigationStarted = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        initializeViews();
        startAnimations();

        // Keep the splash visible briefly before checking the session.
        handler.postDelayed(this::checkSession, 3500);
    }

    private void initializeViews() {

        outerRing = findViewById(R.id.outerRing);
        innerRing = findViewById(R.id.innerRing);
        ivSplashLogo = findViewById(R.id.ivSplashLogo);

        tvSplashTitle = findViewById(R.id.tvSplashTitle);
        tvSplashTagline = findViewById(R.id.tvSplashTagline);
        tvSplashLoading = findViewById(R.id.tvSplashLoading);

        splashProgress = findViewById(R.id.splashProgress);
    }

    private void startAnimations() {

        ivSplashLogo.setAlpha(0f);
        ivSplashLogo.setScaleX(0.5f);
        ivSplashLogo.setScaleY(0.5f);

        tvSplashTitle.setAlpha(0f);
        tvSplashTitle.setTranslationY(25f);

        tvSplashTagline.setAlpha(0f);
        tvSplashLoading.setAlpha(0f);
        splashProgress.setAlpha(0f);

        ObjectAnimator outerRotation =
                ObjectAnimator.ofFloat(outerRing, View.ROTATION, 0f, 360f);

        outerRotation.setDuration(10000);
        outerRotation.setRepeatCount(ValueAnimator.INFINITE);
        outerRotation.setInterpolator(new LinearInterpolator());
        outerRotation.start();

        ObjectAnimator innerRotation =
                ObjectAnimator.ofFloat(innerRing, View.ROTATION, 360f, 0f);

        innerRotation.setDuration(7000);
        innerRotation.setRepeatCount(ValueAnimator.INFINITE);
        innerRotation.setInterpolator(new LinearInterpolator());
        innerRotation.start();

        ivSplashLogo.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(1000)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .start();

        ObjectAnimator pulse = ObjectAnimator.ofPropertyValuesHolder(
                ivSplashLogo,
                PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.06f, 1f),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.06f, 1f)
        );

        pulse.setStartDelay(1100);
        pulse.setDuration(2800);
        pulse.setRepeatCount(ValueAnimator.INFINITE);
        pulse.setInterpolator(new AccelerateDecelerateInterpolator());
        pulse.start();

        tvSplashTitle.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(500)
                .setDuration(900)
                .start();

        tvSplashTagline.animate()
                .alpha(1f)
                .setStartDelay(1000)
                .setDuration(800)
                .start();

        tvSplashLoading.animate()
                .alpha(1f)
                .setStartDelay(1400)
                .setDuration(700)
                .start();

        splashProgress.animate()
                .alpha(1f)
                .setStartDelay(1400)
                .setDuration(700)
                .start();
    }

    // CHECK EXISTING FIREBASE SESSION
    private void checkSession() {

        if (isFinishing() || isDestroyed() || navigationStarted) {
            return;
        }

        FirebaseUser user = auth.getCurrentUser();

        if (user == null) {
            openLogin(null);
            return;
        }

        user.reload().addOnCompleteListener(reloadTask -> {

            if (isFinishing() || isDestroyed() || navigationStarted) {
                return;
            }

            FirebaseUser refreshedUser = auth.getCurrentUser();

            if (!reloadTask.isSuccessful() || refreshedUser == null) {
                auth.signOut();
                openLogin("Please sign in again.");
                return;
            }

            if (!refreshedUser.isEmailVerified()) {
                auth.signOut();
                openLogin("Please verify your email before signing in.");
                return;
            }

            refreshedUser.getIdToken(true)
                    .addOnCompleteListener(tokenTask -> {

                        if (isFinishing() || isDestroyed()
                                || navigationStarted) {
                            return;
                        }

                        if (!tokenTask.isSuccessful()) {
                            auth.signOut();
                            openLogin("Unable to verify your session. Please sign in again.");
                            return;
                        }

                        loadUserProfile(refreshedUser.getUid());
                    });
        });
    }

    // CHECK APPROVED FIRESTORE PROFILE
    private void loadUserProfile(String uid) {

        db.collection("users")
                .document(uid)
                .get()
                .addOnSuccessListener(document -> {

                    if (isFinishing() || isDestroyed()
                            || navigationStarted) {
                        return;
                    }

                    if (!document.exists()) {
                        auth.signOut();
                        openLogin("Account profile not found. Please sign in again.");
                        return;
                    }

                    String role = document.getString("role");
                    String status = document.getString("status");

                    if (!"approved".equals(status)) {

                        auth.signOut();

                        if ("pending".equals(status)) {
                            openLogin("Your account is waiting for administrative approval.");
                        } else if ("rejected".equals(status)) {
                            openLogin("Your registration was rejected. Please contact administration.");
                        } else {
                            openLogin("Unable to verify your account status. Please sign in again.");
                        }

                        return;
                    }

                    if ("admin".equals(role)) {
                        openDashboard(AdminDashboardActivity.class);

                    } else if ("faculty".equals(role)) {
                        openDashboard(FacultyDashboardActivity.class);

                    } else if ("student".equals(role)) {
                        openDashboard(StudentDashboardActivity.class);

                    } else {
                        auth.signOut();
                        openLogin("Account role could not be verified. Please sign in again.");
                    }
                })
                .addOnFailureListener(e -> {

                    if (isFinishing() || isDestroyed()
                            || navigationStarted) {
                        return;
                    }

                    // Do not grant dashboard access if Firestore
                    // cannot verify the account.
                    auth.signOut();

                    openLogin("Unable to verify your account. Please check your connection and sign in again.");
                });
    }

    private void openDashboard(Class<?> destination) {

        if (navigationStarted || isFinishing() || isDestroyed()) {
            return;
        }

        navigationStarted = true;

        Intent intent = new Intent(this, destination);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TASK);

        startActivity(intent);
        finish();
    }

    private void openLogin(String message) {

        if (navigationStarted || isFinishing() || isDestroyed()) {
            return;
        }

        navigationStarted = true;

        if (message != null && !message.isEmpty()) {
            Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        }

        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TASK);

        startActivity(intent);
        finish();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
