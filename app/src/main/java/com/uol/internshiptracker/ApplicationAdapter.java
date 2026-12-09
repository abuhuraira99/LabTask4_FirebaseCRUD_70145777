package com.uol.internshiptracker;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;
import java.util.Locale;

/**
 * Binds the student's applications to item_application.xml cards
 * (Scenario 2, step 1). The list is owned by MainActivity and refilled by
 * onDataChange(); the adapter only draws it.
 */
public class ApplicationAdapter extends RecyclerView.Adapter<ApplicationAdapter.ViewHolder> {

    /** Tap opens the edit screen, long-press asks to delete. */
    public interface OnApplicationClickListener {
        void onApplicationClick(InternshipApplication application);

        void onApplicationLongClick(InternshipApplication application);
    }

    private final List<InternshipApplication> applications;
    private final OnApplicationClickListener listener;

    public ApplicationAdapter(List<InternshipApplication> applications,
                              OnApplicationClickListener listener) {
        this.applications = applications;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_application, parent, false);
        return new ViewHolder(view, applications, listener);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(applications.get(position));
    }

    @Override
    public int getItemCount() {
        return applications.size();
    }

    /**
     * Static, so it holds no hidden reference to the adapter. The click and
     * long-click listeners are attached once here, not in onBindViewHolder(),
     * and look the item up with getBindingAdapterPosition() at click time.
     */
    static class ViewHolder extends RecyclerView.ViewHolder {

        private final TextView tvMonogram;
        private final TextView tvCompany;
        private final TextView tvStatus;
        private final TextView tvRole;
        private final TextView tvAppliedOn;
        private final TextView tvNotes;

        ViewHolder(@NonNull View itemView,
                   List<InternshipApplication> applications,
                   OnApplicationClickListener listener) {
            super(itemView);
            tvMonogram = itemView.findViewById(R.id.tvMonogram);
            tvCompany = itemView.findViewById(R.id.tvCompany);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            tvRole = itemView.findViewById(R.id.tvRole);
            tvAppliedOn = itemView.findViewById(R.id.tvAppliedOn);
            tvNotes = itemView.findViewById(R.id.tvNotes);

            itemView.setOnClickListener(v -> {
                int position = getBindingAdapterPosition();
                if (position != RecyclerView.NO_POSITION) {
                    listener.onApplicationClick(applications.get(position));
                }
            });

            itemView.setOnLongClickListener(v -> {
                int position = getBindingAdapterPosition();
                if (position != RecyclerView.NO_POSITION) {
                    listener.onApplicationLongClick(applications.get(position));
                    return true;
                }
                return false;
            });
        }

        void bind(InternshipApplication app) {
            String company = app.getCompany() == null ? "" : app.getCompany();
            tvCompany.setText(company);
            tvRole.setText(app.getRole());
            tvAppliedOn.setText(itemView.getContext()
                    .getString(R.string.applied_on_format, Ui.prettyDate(app.getAppliedOn())));

            Ui.styleStatus(tvStatus, app.getStatus());
            tvMonogram.setText(company.isEmpty() ? "?" : company.substring(0, 1).toUpperCase(Locale.US));
            tvMonogram.setTextColor(Ui.statusTint(itemView.getContext(), app.getStatus()));
            tvMonogram.setBackgroundTintList(Ui.statusBackground(itemView.getContext(), app.getStatus()));

            if (TextUtils.isEmpty(app.getNotes())) {
                tvNotes.setVisibility(View.GONE);
            } else {
                tvNotes.setVisibility(View.VISIBLE);
                tvNotes.setText(app.getNotes());
            }
            itemView.setContentDescription(company + ", " + app.getRole() + ", " + app.getStatus());
        }
    }
}
