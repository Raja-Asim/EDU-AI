
package com.edusmart.ai.activities;

import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.edusmart.ai.R;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class AdminAnnouncementActivity extends AppCompatActivity {

    private EditText etTitle, etMessage;

    private Spinner spinnerAudience;
    private Spinner spinnerDepartment;
    private Spinner spinnerCategory;

    private MaterialButton btnPublish;
    private ProgressBar progressBar;

    private FirebaseFirestore db;
    private FirebaseAuth auth;

    private final String[] audiences = {
            "Students",
            "Faculty",
            "Students and Faculty"
    };

    private final String[] departments = {
            "All Departments",
            "Computer Science",
            "Software Engineering",
            "Information Technology",
            "Electrical Engineering"
    };

    private final String[] categories = {
            "General",
            "Academic",
            "Examination",
            "Events",
            "Urgent"
    };

    private final int NAVY = Color.rgb(20, 36, 59);
    private final int BLUE = Color.rgb(37, 99, 235);
    private final int WHITE = Color.WHITE;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_announcement);

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        initializeViews();
        setupSpinners();

        btnPublish.setOnClickListener(v -> publishAnnouncement());
    }

    private void initializeViews() {

        etTitle = findViewById(R.id.etAnnouncementTitle);
        etMessage = findViewById(R.id.etAnnouncementMessage);

        spinnerAudience = findViewById(R.id.spinnerAudience);
        spinnerDepartment = findViewById(R.id.spinnerDepartment);
        spinnerCategory = findViewById(R.id.spinnerCategory);

        btnPublish = findViewById(R.id.btnPublishAnnouncement);
        progressBar = findViewById(R.id.announcementProgress);
    }

    private void setupSpinners() {

        setSpinnerAdapter(spinnerAudience, audiences);
        setSpinnerAdapter(spinnerDepartment, departments);
        setSpinnerAdapter(spinnerCategory, categories);
    }

    private void setSpinnerAdapter(
            Spinner spinner,
            String[] items
    ) {

        ArrayAdapter<String> adapter =
                new ArrayAdapter<String>(
                        this,
                        android.R.layout.simple_spinner_item,
                        items
                ) {

                    @Override
                    public View getView(
                            int position,
                            View convertView,
                            ViewGroup parent
                    ) {

                        TextView text = (TextView)
                                super.getView(
                                        position,
                                        convertView,
                                        parent
                                );

                        styleSpinnerText(text, false);

                        return text;
                    }

                    @Override
                    public View getDropDownView(
                            int position,
                            View convertView,
                            ViewGroup parent
                    ) {

                        TextView text;

                        if (convertView instanceof TextView) {
                            text = (TextView) convertView;
                        } else {
                            text = new TextView(
                                    AdminAnnouncementActivity.this
                            );
                        }

                        text.setText(getItem(position));

                        styleSpinnerText(text, true);

                        if (position % 2 == 0) {
                            text.setBackgroundColor(WHITE);
                        } else {
                            text.setBackgroundColor(
                                    Color.rgb(248, 250, 252)
                            );
                        }

                        return text;
                    }
                };

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinner.setAdapter(adapter);

        spinner.setBackground(createSpinnerBackground());

        spinner.setPopupBackgroundDrawable(
                new GradientDrawable() {{
                    setColor(WHITE);
                    setCornerRadius(dp(12));
                    setStroke(dp(1), Color.rgb(226, 232, 240));
                }}
        );

        spinner.setPadding(
                dp(12),
                0,
                dp(12),
                0
        );

        spinner.setDropDownVerticalOffset(dp(5));
    }

    private void styleSpinnerText(
            TextView text,
            boolean dropdownItem
    ) {

        text.setTextColor(NAVY);
        text.setTextSize(15);
        text.setTypeface(
                Typeface.create("sans-serif", Typeface.BOLD)
        );

        text.setGravity(Gravity.CENTER_VERTICAL);

        text.setPadding(
                dp(16),
                dp(dropdownItem ? 14 : 0),
                dp(16),
                dp(dropdownItem ? 14 : 0)
        );

        if (dropdownItem) {
            text.setMinHeight(dp(48));
        }
    }

    private GradientDrawable createSpinnerBackground() {

        GradientDrawable background =
                new GradientDrawable();

        background.setShape(GradientDrawable.RECTANGLE);
        background.setColor(WHITE);
        background.setCornerRadius(dp(12));
        background.setStroke(dp(1.5f), BLUE);

        return background;
    }

    private int dp(float value) {

        return (int) (
                value * getResources()
                        .getDisplayMetrics().density + 0.5f
        );
    }

    private void publishAnnouncement() {

        FirebaseUser user = auth.getCurrentUser();

        if (user == null) {
            Toast.makeText(
                    this,
                    "Please log in again.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        String title = etTitle.getText().toString().trim();
        String message = etMessage.getText().toString().trim();

        if (TextUtils.isEmpty(title)) {
            etTitle.setError("Enter announcement title");
            etTitle.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(message)) {
            etMessage.setError("Enter announcement message");
            etMessage.requestFocus();
            return;
        }

        String selectedAudience =
                spinnerAudience.getSelectedItem().toString();

        String targetRole;

        if (selectedAudience.equals("Students")) {
            targetRole = "student";
        } else if (selectedAudience.equals("Faculty")) {
            targetRole = "faculty";
        } else {
            targetRole = "both";
        }

        String department =
                spinnerDepartment.getSelectedItem().toString();

        String category =
                spinnerCategory.getSelectedItem().toString();

        Map<String, Object> announcement = new HashMap<>();

        announcement.put("title", title);
        announcement.put("message", message);
        announcement.put("targetRole", targetRole);
        announcement.put("department", department);
        announcement.put("category", category);

        announcement.put("status", "published");
        announcement.put("isActive", true);

        announcement.put("createdBy", user.getUid());

        announcement.put(
                "createdByEmail",
                user.getEmail() == null ? "" : user.getEmail()
        );

        announcement.put("createdAt", FieldValue.serverTimestamp());
        announcement.put("publishedAt", FieldValue.serverTimestamp());

        setPublishing(true);

        db.collection("announcements")
                .add(announcement)
                .addOnSuccessListener(documentReference -> {

                    setPublishing(false);

                    Toast.makeText(
                            this,
                            "Announcement published successfully!",
                            Toast.LENGTH_LONG
                    ).show();

                    etTitle.setText("");
                    etMessage.setText("");

                    spinnerAudience.setSelection(0);
                    spinnerDepartment.setSelection(0);
                    spinnerCategory.setSelection(0);
                })
                .addOnFailureListener(e -> {

                    setPublishing(false);

                    Toast.makeText(
                            this,
                            "Unable to publish: " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }

    private void setPublishing(boolean publishing) {

        btnPublish.setEnabled(!publishing);

        btnPublish.setText(
                publishing
                        ? "Publishing..."
                        : "Publish Announcement"
        );

        progressBar.setVisibility(
                publishing ? View.VISIBLE : View.GONE
        );
    }
}
