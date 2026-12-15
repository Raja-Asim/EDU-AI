
package com.edusmart.ai.activities;

import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.edusmart.ai.R;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

public class StudentResultsActivity extends AppCompatActivity {

    private FirebaseAuth auth;
    private FirebaseFirestore firestore;

    private ProgressBar progressResults;
    private TextView tvResultsEmpty;
    private TextView tvResultsCount;
    private LinearLayout resultsContainer;

    private final int navy = Color.rgb(23, 43, 77);
    private final int blue = Color.rgb(37, 99, 235);
    private final int muted = Color.rgb(107, 114, 128);
    private final int border = Color.rgb(226, 232, 240);
    private final int lightBlue = Color.rgb(239, 246, 255);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_results);

        auth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();

        progressResults = findViewById(R.id.progressResults);
        tvResultsEmpty = findViewById(R.id.tvResultsEmpty);
        tvResultsCount = findViewById(R.id.tvResultsCount);
        resultsContainer = findViewById(R.id.resultsContainer);

        findViewById(R.id.btnResultsBack).setOnClickListener(v -> finish());

        loadPublishedResults();
    }

    private void loadPublishedResults() {

        FirebaseUser user = auth.getCurrentUser();

        if (user == null) {
            showError("Please log in to view your results.");
            return;
        }

        progressResults.setVisibility(View.VISIBLE);
        tvResultsEmpty.setVisibility(View.GONE);
        resultsContainer.removeAllViews();

        String studentUid = user.getUid();

        firestore.collection("semester_results")
                .whereEqualTo("studentId", studentUid)
                .whereEqualTo("status", "published")
                .get()
                .addOnSuccessListener(snapshot -> {

                    if (isFinishing() || isDestroyed()) return;

                    progressResults.setVisibility(View.GONE);

                    List<DocumentSnapshot> documents =
                            new ArrayList<>(snapshot.getDocuments());

                    if (documents.isEmpty()) {
                        tvResultsCount.setText("Published results: 0");

                        tvResultsEmpty.setText(
                                "No published results are available yet."
                        );

                        tvResultsEmpty.setVisibility(View.VISIBLE);
                        return;
                    }

                    tvResultsCount.setText(
                            "Published results: " + documents.size()
                    );

                    displayResults(documents);
                })
                .addOnFailureListener(e -> {

                    if (isFinishing() || isDestroyed()) return;

                    progressResults.setVisibility(View.GONE);

                    tvResultsEmpty.setText(
                            "Unable to load results. Please try again."
                    );

                    tvResultsEmpty.setVisibility(View.VISIBLE);

                    Toast.makeText(
                            this,
                            "Could not retrieve published results: "
                                    + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }

    private void displayResults(List<DocumentSnapshot> documents) {

        Map<Integer, List<DocumentSnapshot>> groupedResults =
                new TreeMap<>(Collections.reverseOrder());

        for (DocumentSnapshot document : documents) {

            Number semesterValue =
                    (Number) document.get("semesterNumber");

            int semesterNumber =
                    semesterValue == null
                            ? 0
                            : semesterValue.intValue();

            if (!groupedResults.containsKey(semesterNumber)) {
                groupedResults.put(
                        semesterNumber,
                        new ArrayList<>()
                );
            }

            groupedResults.get(semesterNumber).add(document);
        }

        for (Map.Entry<Integer, List<DocumentSnapshot>> entry
                : groupedResults.entrySet()) {

            List<DocumentSnapshot> semesterResults = entry.getValue();

            semesterResults.sort(
                    Comparator.comparing(
                            d -> safeString(d.getString("courseName")),
                            String.CASE_INSENSITIVE_ORDER
                    )
            );

            addSemesterHeader(
                    semesterResults.get(0),
                    entry.getKey(),
                    semesterResults.size()
            );

            // Calculate and display overall semester grade.
            addOverallGradeCard(semesterResults);

            // Display individual course results.
            for (DocumentSnapshot result : semesterResults) {
                addResultCard(result);
            }
        }
    }

    private void addSemesterHeader(
            DocumentSnapshot firstResult,
            int semesterNumber,
            int resultCount) {

        String semesterName =
                firstResult.getString("semesterName");

        String academicSession =
                firstResult.getString("academicSession");

        if (semesterName == null || semesterName.trim().isEmpty()) {
            semesterName = semesterNumber > 0
                    ? "Semester " + semesterNumber
                    : "Academic Semester";
        }

        TextView header = new TextView(this);
        header.setText(semesterName);
        header.setTextColor(navy);
        header.setTextSize(17);
        header.setTypeface(null, Typeface.BOLD);

        LinearLayout.LayoutParams headerParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        headerParams.topMargin = dp(22);
        headerParams.bottomMargin = dp(4);

        resultsContainer.addView(header, headerParams);

        TextView subtitle = new TextView(this);

        String subtitleText =
                resultCount + " published course result(s)";

        if (academicSession != null
                && !academicSession.trim().isEmpty()) {
            subtitleText += "  •  " + academicSession;
        }

        subtitle.setText(subtitleText);
        subtitle.setTextColor(muted);
        subtitle.setTextSize(12);

        LinearLayout.LayoutParams subtitleParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        subtitleParams.bottomMargin = dp(12);

        resultsContainer.addView(subtitle, subtitleParams);
    }

    // ==========================================
    // OVERALL SEMESTER GRADE
    // ==========================================

    private void addOverallGradeCard(
            List<DocumentSnapshot> semesterResults) {

        double totalGradePoints = 0;
        int validGradeCount = 0;

        for (DocumentSnapshot result : semesterResults) {

            Object value = result.get("gradePoints");

            if (value instanceof Number) {
                totalGradePoints += ((Number) value).doubleValue();
                validGradeCount++;
            }
        }

        double averageGradePoints = validGradeCount > 0
                ? totalGradePoints / validGradeCount
                : 0;

        MaterialCardView card = new MaterialCardView(this);

        card.setRadius(dp(16));
        card.setCardElevation(0);
        card.setCardBackgroundColor(lightBlue);
        card.setStrokeWidth(dp(1));
        card.setStrokeColor(Color.rgb(191, 219, 254));

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        cardParams.bottomMargin = dp(16);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(18), dp(17), dp(18), dp(17));

        TextView label = new TextView(this);
        label.setText("OVERALL SEMESTER GRADE");
        label.setTextColor(navy);
        label.setTextSize(11);
        label.setTypeface(null, Typeface.BOLD);

        content.addView(label);

        TextView grade = new TextView(this);

        if (validGradeCount > 0) {
            grade.setText(getLetterGrade(averageGradePoints));
        } else {
            grade.setText("—");
        }

        grade.setTextColor(blue);
        grade.setTextSize(30);
        grade.setTypeface(null, Typeface.BOLD);

        LinearLayout.LayoutParams gradeParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        gradeParams.topMargin = dp(7);

        content.addView(grade, gradeParams);

        TextView points = new TextView(this);

        if (validGradeCount > 0) {
            points.setText(
                    "Average grade points: "
                            + String.format(
                            Locale.US,
                            "%.2f / 4.00",
                            averageGradePoints
                    )
            );
        } else {
            points.setText("Grade points are not available.");
        }

        points.setTextColor(navy);
        points.setTextSize(13);
        points.setTypeface(null, Typeface.BOLD);

        LinearLayout.LayoutParams pointsParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        pointsParams.topMargin = dp(5);

        content.addView(points, pointsParams);

        TextView courseCount = new TextView(this);

        courseCount.setText(
                "Calculated from "
                        + semesterResults.size()
                        + " published course(s)"
        );

        courseCount.setTextColor(muted);
        courseCount.setTextSize(11);

        LinearLayout.LayoutParams countParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        countParams.topMargin = dp(8);

        content.addView(courseCount, countParams);

        TextView note = new TextView(this);

        note.setText(
                "Based on the average of available course grade points."
        );

        note.setTextColor(muted);
        note.setTextSize(10);

        LinearLayout.LayoutParams noteParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        noteParams.topMargin = dp(4);

        content.addView(note, noteParams);

        card.addView(content);
        resultsContainer.addView(card, cardParams);
    }

    // ==========================================
    // GRADE POINT TO LETTER GRADE CONVERSION
    // ==========================================

    private String getLetterGrade(double points) {

        if (points >= 4.0) return "A";
        if (points >= 3.7) return "A-";
        if (points >= 3.3) return "B+";
        if (points >= 3.0) return "B";
        if (points >= 2.7) return "B-";
        if (points >= 2.3) return "C+";
        if (points >= 2.0) return "C";
        if (points >= 1.0) return "D";

        return "F";
    }

    // ==========================================
    // INDIVIDUAL COURSE RESULT CARD
    // ==========================================

    private void addResultCard(DocumentSnapshot result) {

        MaterialCardView card = new MaterialCardView(this);

        card.setRadius(dp(16));
        card.setCardElevation(0);
        card.setCardBackgroundColor(Color.WHITE);
        card.setStrokeWidth(dp(1));
        card.setStrokeColor(border);

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        cardParams.bottomMargin = dp(12);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(17), dp(16), dp(17), dp(16));

        String courseName =
                safeString(result.getString("courseName"));

        String courseCode =
                safeString(result.getString("courseCode"));

        String letterGrade =
                safeString(result.getString("letterGrade"));

        String department =
                safeString(result.getString("department"));

        double marksObtained = getNumber(result, "marksObtained");
        double totalMarks = getNumber(result, "totalMarks");
        double gradePoints = getNumber(result, "gradePoints");

        TextView title = new TextView(this);
        title.setText(courseName.isEmpty() ? "Course" : courseName);
        title.setTextColor(navy);
        title.setTextSize(15);
        title.setTypeface(null, Typeface.BOLD);

        content.addView(title);

        TextView code = new TextView(this);
        code.setText(courseCode);
        code.setTextColor(muted);
        code.setTextSize(12);

        LinearLayout.LayoutParams codeParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        codeParams.topMargin = dp(4);
        content.addView(code, codeParams);

        View divider = new View(this);
        divider.setBackgroundColor(border);

        LinearLayout.LayoutParams dividerParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        dp(1)
                );

        dividerParams.topMargin = dp(14);
        dividerParams.bottomMargin = dp(14);

        content.addView(divider, dividerParams);

        LinearLayout stats = new LinearLayout(this);
        stats.setOrientation(LinearLayout.HORIZONTAL);
        stats.setWeightSum(3);

        stats.addView(
                createStat(
                        "MARKS",
                        formatNumber(marksObtained) + " / "
                                + formatNumber(totalMarks)
                ),
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1
                )
        );

        stats.addView(
                createStat(
                        "GRADE",
                        letterGrade.isEmpty() ? "—" : letterGrade
                ),
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1
                )
        );

        stats.addView(
                createStat(
                        "GRADE POINTS",
                        formatNumber(gradePoints)
                ),
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1
                )
        );

        content.addView(stats);

        if (!department.isEmpty()) {

            TextView departmentView = new TextView(this);
            departmentView.setText("Department: " + department);
            departmentView.setTextColor(muted);
            departmentView.setTextSize(11);

            LinearLayout.LayoutParams departmentParams =
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                    );

            departmentParams.topMargin = dp(14);
            content.addView(departmentView, departmentParams);
        }

        card.addView(content);
        resultsContainer.addView(card, cardParams);
    }

    @NonNull
    private LinearLayout createStat(String label, String value) {

        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);

        TextView labelView = new TextView(this);
        labelView.setText(label);
        labelView.setTextColor(muted);
        labelView.setTextSize(9);
        labelView.setTypeface(null, Typeface.BOLD);

        TextView valueView = new TextView(this);
        valueView.setText(value);
        valueView.setTextColor(blue);
        valueView.setTextSize(15);
        valueView.setTypeface(null, Typeface.BOLD);

        LinearLayout.LayoutParams valueParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        valueParams.topMargin = dp(6);

        column.addView(labelView);
        column.addView(valueView, valueParams);

        return column;
    }

    private double getNumber(
            DocumentSnapshot document,
            String field) {

        Object value = document.get(field);

        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }

        return 0;
    }

    private String formatNumber(double value) {

        if (value == Math.floor(value)) {
            return String.valueOf((int) value);
        }

        return String.format(Locale.US, "%.2f", value);
    }

    private String safeString(String value) {
        return value == null ? "" : value.trim();
    }

    private int dp(int value) {
        return (int) (
                value * getResources().getDisplayMetrics().density
        );
    }

    private void showError(String message) {

        progressResults.setVisibility(View.GONE);
        tvResultsEmpty.setText(message);
        tvResultsEmpty.setVisibility(View.VISIBLE);

        Toast.makeText(
                this,
                message,
                Toast.LENGTH_LONG
        ).show();
    }
}
