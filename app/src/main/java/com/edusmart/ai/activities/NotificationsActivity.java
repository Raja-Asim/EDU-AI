
package com.edusmart.ai.activities;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.edusmart.ai.R;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.SetOptions;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class NotificationsActivity extends AppCompatActivity {

    private FirebaseFirestore db;
    private FirebaseAuth auth;

    private RecyclerView rvNotifications;
    private ProgressBar progressBar;
    private TextView tvEmpty, tvUnreadCount;

    private final List<Announcement> announcementList =
            new ArrayList<>();

    private final Set<String> readAnnouncementIds =
            new HashSet<>();

    private AnnouncementAdapter adapter;

    private ListenerRegistration announcementListener;
    private ListenerRegistration readListener;

    private String currentUid;
    private String currentRole;
    private String currentDepartment;

    private boolean announcementsLoaded = false;
    private boolean readsLoaded = false;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notifications);

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        rvNotifications = findViewById(R.id.rvNotifications);
        progressBar = findViewById(R.id.notificationProgress);
        tvEmpty = findViewById(R.id.tvNotificationEmpty);
        tvUnreadCount = findViewById(R.id.tvUnreadCount);

        rvNotifications.setLayoutManager(
                new LinearLayoutManager(this)
        );

        adapter = new AnnouncementAdapter();
        rvNotifications.setAdapter(adapter);

        if (auth.getCurrentUser() == null) {
            Toast.makeText(
                    this,
                    "Please log in again.",
                    Toast.LENGTH_LONG
            ).show();
            finish();
            return;
        }

        currentUid = auth.getCurrentUser().getUid();

        showLoading(true);
        loadUserProfile();
    }

    private void loadUserProfile() {

        db.collection("users")
                .document(currentUid)
                .get()
                .addOnSuccessListener(document -> {

                    if (!document.exists()) {
                        showLoading(false);
                        showError("User profile was not found.");
                        return;
                    }

                    String status = document.getString("status");
                    currentRole = document.getString("role");
                    currentDepartment =
                            document.getString("department");

                    if (!"approved".equals(status)
                            || (!"student".equals(currentRole)
                            && !"faculty".equals(currentRole))) {

                        showLoading(false);
                        showError(
                                "Your account is not authorized to view notifications."
                        );
                        return;
                    }

                    if (currentDepartment == null
                            || currentDepartment.trim().isEmpty()) {

                        showLoading(false);
                        showError("Your department is missing.");
                        return;
                    }

                    TextView subtitle =
                            findViewById(R.id.tvNotificationSubtitle);

                    subtitle.setText(
                            currentRole.equals("student")
                                    ? "Announcements for students"
                                    : "Announcements for faculty"
                    );

                    startAnnouncementListener();
                    startReadListener();
                })
                .addOnFailureListener(e -> {
                    showLoading(false);
                    showError("Unable to load profile: " + e.getMessage());
                });
    }

    private void startAnnouncementListener() {

        List<String> roles = new ArrayList<>();
        roles.add(currentRole);
        roles.add("both");

        List<String> departments = new ArrayList<>();
        departments.add(currentDepartment);
        departments.add("All Departments");

        announcementListener = db.collection("announcements")
                .whereEqualTo("status", "published")
                .whereEqualTo("isActive", true)
                .whereIn("targetRole", roles)
                .whereIn("department", departments)
                .addSnapshotListener((snapshot, error) -> {

                    if (error != null) {
                        showLoading(false);
                        showError(
                                "Unable to load announcements: "
                                        + error.getMessage()
                        );
                        return;
                    }

                    if (snapshot == null) {
                        return;
                    }

                    announcementList.clear();

                    for (DocumentSnapshot document
                            : snapshot.getDocuments()) {

                        Announcement announcement =
                                new Announcement();

                        announcement.id = document.getId();
                        announcement.title =
                                document.getString("title");
                        announcement.message =
                                document.getString("message");
                        announcement.category =
                                document.getString("category");

                        Timestamp timestamp =
                                document.getTimestamp("publishedAt");

                        announcement.publishedAt =
                                timestamp == null
                                        ? null
                                        : timestamp.toDate();

                        if (announcement.title != null
                                && announcement.message != null) {
                            announcementList.add(announcement);
                        }
                    }

                    Collections.sort(
                            announcementList,
                            (a, b) -> {
                                if (a.publishedAt == null) return 1;
                                if (b.publishedAt == null) return -1;

                                return b.publishedAt.compareTo(
                                        a.publishedAt
                                );
                            }
                    );

                    announcementsLoaded = true;
                    refreshScreen();
                });
    }

    private void startReadListener() {

        readListener = db.collection("announcement_reads")
                .whereEqualTo("userId", currentUid)
                .addSnapshotListener((snapshot, error) -> {

                    if (error != null) {
                        showLoading(false);
                        showError(
                                "Unable to load read status: "
                                        + error.getMessage()
                        );
                        return;
                    }

                    if (snapshot == null) {
                        return;
                    }

                    readAnnouncementIds.clear();

                    for (DocumentSnapshot document
                            : snapshot.getDocuments()) {

                        String announcementId =
                                document.getString("announcementId");

                        if (announcementId != null) {
                            readAnnouncementIds.add(announcementId);
                        }
                    }

                    readsLoaded = true;
                    refreshScreen();
                });
    }

    private void refreshScreen() {

        if (!announcementsLoaded || !readsLoaded) {
            return;
        }

        showLoading(false);

        adapter.notifyDataSetChanged();

        int unread = 0;

        for (Announcement announcement : announcementList) {
            if (!readAnnouncementIds.contains(announcement.id)) {
                unread++;
            }
        }

        tvUnreadCount.setText(unread + " unread");

        boolean empty = announcementList.isEmpty();

        tvEmpty.setVisibility(
                empty ? View.VISIBLE : View.GONE
        );

        rvNotifications.setVisibility(
                empty ? View.GONE : View.VISIBLE
        );
    }

    private void markAsRead(Announcement announcement) {

        if (readAnnouncementIds.contains(announcement.id)) {
            showAnnouncementDialog(announcement);
            return;
        }

        String readDocumentId =
                currentUid + "_" + announcement.id;

        Map<String, Object> readData = new HashMap<>();

        readData.put("userId", currentUid);
        readData.put("announcementId", announcement.id);
        readData.put("readAt",
                com.google.firebase.firestore.FieldValue.serverTimestamp());

        db.collection("announcement_reads")
                .document(readDocumentId)
                .set(readData)
                .addOnSuccessListener(unused ->
                        showAnnouncementDialog(announcement)
                )
                .addOnFailureListener(e ->
                        Toast.makeText(
                                this,
                                "Unable to update read status: "
                                        + e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show()
                );
    }

    private void showAnnouncementDialog(
            Announcement announcement) {

        new AlertDialog.Builder(this)
                .setTitle(
                        announcement.title == null
                                ? "Announcement"
                                : announcement.title
                )
                .setMessage(
                        announcement.message == null
                                ? ""
                                : announcement.message
                )
                .setPositiveButton("Close", (dialog, which) ->
                        dialog.dismiss()
                )
                .show();
    }

    private void showLoading(boolean loading) {
        progressBar.setVisibility(
                loading ? View.VISIBLE : View.GONE
        );
    }

    private void showError(String message) {
        tvEmpty.setText(message);
        tvEmpty.setVisibility(View.VISIBLE);
        rvNotifications.setVisibility(View.GONE);

        Toast.makeText(
                this,
                message,
                Toast.LENGTH_LONG
        ).show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (announcementListener != null) {
            announcementListener.remove();
        }

        if (readListener != null) {
            readListener.remove();
        }
    }

    private static class Announcement {
        String id;
        String title;
        String message;
        String category;
        Date publishedAt;
    }

    private class AnnouncementAdapter
            extends RecyclerView.Adapter<AnnouncementAdapter.ViewHolder> {

        @Override
        public ViewHolder onCreateViewHolder(
                android.view.ViewGroup parent,
                int viewType) {

            MaterialCardView card =
                    new MaterialCardView(NotificationsActivity.this);

            RecyclerView.LayoutParams cardParams =
                    new RecyclerView.LayoutParams(
                            RecyclerView.LayoutParams.MATCH_PARENT,
                            RecyclerView.LayoutParams.WRAP_CONTENT
                    );

            cardParams.bottomMargin = dp(13);
            card.setLayoutParams(cardParams);
            card.setRadius(dp(17));
            card.setCardElevation(dp(2));
            card.setCardBackgroundColor(0xFFFFFFFF);
            card.setStrokeWidth(dp(1));
            card.setStrokeColor(0xFFE3EBF7);
            card.setClickable(true);
            card.setFocusable(true);

            LinearLayout container =
                    new LinearLayout(NotificationsActivity.this);

            container.setOrientation(LinearLayout.VERTICAL);
            container.setPadding(
                    dp(17), dp(16), dp(17), dp(16)
            );

            LinearLayout heading =
                    new LinearLayout(NotificationsActivity.this);

            heading.setOrientation(LinearLayout.HORIZONTAL);
            heading.setGravity(Gravity.CENTER_VERTICAL);

            TextView category =
                    new TextView(NotificationsActivity.this);

            category.setTextColor(0xFF2563EB);
            category.setTextSize(11);
            category.setTypeface(null, android.graphics.Typeface.BOLD);

            heading.addView(category,
                    new LinearLayout.LayoutParams(
                            0,
                            dp(30),
                            1
                    ));


            TextView unread =
                    new TextView(NotificationsActivity.this);

            unread.setText("NEW");
            unread.setTextColor(0xFFFFFFFF);
            unread.setTextSize(10);
            unread.setTypeface(null, android.graphics.Typeface.BOLD);
            unread.setGravity(Gravity.CENTER);
            unread.setPadding(dp(10), dp(5), dp(10), dp(5));

            android.graphics.drawable.GradientDrawable badgeBackground =
                    new android.graphics.drawable.GradientDrawable();

            badgeBackground.setShape(
                    android.graphics.drawable.GradientDrawable.RECTANGLE
            );

            badgeBackground.setColor(0xFF2563EB);
            badgeBackground.setCornerRadius(dp(20));

            unread.setBackground(badgeBackground);

            heading.addView(unread);


            TextView title =
                    new TextView(NotificationsActivity.this);

            title.setTextColor(0xFF172B4D);
            title.setTextSize(16);
            title.setTypeface(null, android.graphics.Typeface.BOLD);
            title.setPadding(0, dp(8), 0, dp(5));

            TextView message =
                    new TextView(NotificationsActivity.this);

            message.setTextColor(0xFF64748B);
            message.setTextSize(13);
            message.setMaxLines(3);

            TextView date =
                    new TextView(NotificationsActivity.this);

            date.setTextColor(0xFF94A3B8);
            date.setTextSize(11);
            date.setPadding(0, dp(12), 0, 0);

            container.addView(heading);
            container.addView(title);
            container.addView(message);
            container.addView(date);

            card.addView(container);

            return new ViewHolder(
                    card, category, unread, title, message, date
            );
        }

        @Override
        public void onBindViewHolder(
                ViewHolder holder,
                int position) {

            Announcement item = announcementList.get(position);

            boolean isRead =
                    readAnnouncementIds.contains(item.id);

            holder.category.setText(
                    item.category == null
                            ? "GENERAL"
                            : item.category.toUpperCase(Locale.ROOT)
            );

            holder.title.setText(item.title);
            holder.message.setText(item.message);

            holder.unread.setVisibility(
                    isRead ? View.GONE : View.VISIBLE
            );

            holder.date.setText(
                    item.publishedAt == null
                            ? "Recently published"
                            : new SimpleDateFormat(
                            "dd MMM yyyy, hh:mm a",
                            Locale.getDefault()
                    ).format(item.publishedAt)
            );

            holder.itemView.setOnClickListener(v ->
                    markAsRead(item)
            );
        }

        @Override
        public int getItemCount() {
            return announcementList.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {

            TextView category, unread, title, message, date;

            ViewHolder(
                    View itemView,
                    TextView category,
                    TextView unread,
                    TextView title,
                    TextView message,
                    TextView date) {

                super(itemView);

                this.category = category;
                this.unread = unread;
                this.title = title;
                this.message = message;
                this.date = date;
            }
        }
    }

    private int dp(float value) {
        return (int) (value * getResources()
                .getDisplayMetrics().density + 0.5f);
    }
}
