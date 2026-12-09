package com.uol.internshiptracker;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Small helpers shared by the three screens: status colours, date formatting
 * and edge-to-edge window insets. Kept outside the model class so Firebase
 * does not try to store any of it.
 */
final class Ui {

    static final String DATE_PATTERN = "yyyy-MM-dd";

    private Ui() {
    }

    /** Colours one status label: tonal background with a matching text colour. */
    static void styleStatus(TextView label, String status) {
        Context c = label.getContext();
        int fg;
        int bg;
        String s = status == null ? "Applied" : status;
        switch (s) {
            case "Interview":
                fg = R.color.status_interview_fg;
                bg = R.color.status_interview_bg;
                break;
            case "Offer":
                fg = R.color.status_offer_fg;
                bg = R.color.status_offer_bg;
                break;
            case "Rejected":
                fg = R.color.status_rejected_fg;
                bg = R.color.status_rejected_bg;
                break;
            default:
                fg = R.color.status_applied_fg;
                bg = R.color.status_applied_bg;
                break;
        }
        label.setText(s);
        label.setTextColor(ContextCompat.getColor(c, fg));
        GradientDrawable pill = new GradientDrawable();
        pill.setCornerRadius(100f * c.getResources().getDisplayMetrics().density);
        pill.setColor(ContextCompat.getColor(c, bg));
        label.setBackground(pill);
    }

    /** The text colour of a status, used for the card monogram. */
    static ColorStateList statusTint(Context c, String status) {
        int fg;
        if ("Interview".equals(status)) {
            fg = R.color.status_interview_fg;
        } else if ("Offer".equals(status)) {
            fg = R.color.status_offer_fg;
        } else if ("Rejected".equals(status)) {
            fg = R.color.status_rejected_fg;
        } else {
            fg = R.color.status_applied_fg;
        }
        return ColorStateList.valueOf(ContextCompat.getColor(c, fg));
    }

    static ColorStateList statusBackground(Context c, String status) {
        int bg;
        if ("Interview".equals(status)) {
            bg = R.color.status_interview_bg;
        } else if ("Offer".equals(status)) {
            bg = R.color.status_offer_bg;
        } else if ("Rejected".equals(status)) {
            bg = R.color.status_rejected_bg;
        } else {
            bg = R.color.status_applied_bg;
        }
        return ColorStateList.valueOf(ContextCompat.getColor(c, bg));
    }

    /** "2026-11-18" becomes "18 Nov 2026"; anything unparsable is shown as stored. */
    static String prettyDate(String stored) {
        if (stored == null || stored.isEmpty()) {
            return "";
        }
        try {
            Date d = new SimpleDateFormat(DATE_PATTERN, Locale.US).parse(stored);
            return d == null ? stored : new SimpleDateFormat("d MMM yyyy", Locale.US).format(d);
        } catch (ParseException e) {
            return stored;
        }
    }

    static String today() {
        return new SimpleDateFormat(DATE_PATTERN, Locale.US).format(new Date());
    }

    /** Pads a view by the status bar height so content sits below it. */
    static void padForStatusBar(View view) {
        final int top = view.getPaddingTop();
        ViewCompat.setOnApplyWindowInsetsListener(view, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(v.getPaddingLeft(), top + bars.top, v.getPaddingRight(), v.getPaddingBottom());
            return insets;
        });
    }

    /** Pads a view by the navigation bar and keyboard height. */
    static void padForNavigationBar(View view) {
        final int bottom = view.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(view, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(), bottom + bars.bottom);
            return insets;
        });
    }

    /** Lifts a floating view (the FAB) above the navigation bar. */
    static void marginForNavigationBar(View view) {
        final ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) view.getLayoutParams();
        final int bottom = lp.bottomMargin;
        ViewCompat.setOnApplyWindowInsetsListener(view, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            ViewGroup.MarginLayoutParams p = (ViewGroup.MarginLayoutParams) v.getLayoutParams();
            p.bottomMargin = bottom + bars.bottom;
            v.setLayoutParams(p);
            return insets;
        });
    }
}
