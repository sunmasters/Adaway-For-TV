package org.adaway.ui.hosts;

import android.content.Context;
import android.content.res.Resources;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import org.adaway.R;
import org.adaway.db.entity.HostsSource;

import java.time.Duration;
import java.time.ZonedDateTime;

public class TvHostsSourcesAdapter extends ListAdapter<HostsSource, TvHostsSourcesAdapter.ViewHolder> {

    private final Context context;
    private final OnItemClickListener onItemClickListener;

    public interface OnItemClickListener {
        void onItemClick(HostsSource source);
    }

    public TvHostsSourcesAdapter(Context context, OnItemClickListener onItemClickListener) {
        super(new DiffCallback());
        this.context = context;
        this.onItemClickListener = onItemClickListener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.tv_item_hosts_source, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        HostsSource source = getItem(position);
        holder.bind(source);
    }

    private String getUpdateText(HostsSource source) {
        if (!source.isEnabled()) {
            return context.getString(R.string.hosts_source_disabled);
        }
        boolean lastOnlineModificationDefined = source.getOnlineModificationDate() != null;
        boolean lastLocalModificationDefined = source.getLocalModificationDate() != null;
        if (lastOnlineModificationDefined) {
            String approximateDelay = getApproximateDelay(source.getOnlineModificationDate());
            if (!lastLocalModificationDefined) {
                return context.getString(R.string.hosts_source_last_update, approximateDelay);
            } else if (source.getOnlineModificationDate().isAfter(source.getLocalModificationDate())) {
                return context.getString(R.string.hosts_source_need_update, approximateDelay);
            } else {
                return context.getString(R.string.hosts_source_up_to_date, approximateDelay);
            }
        } else {
            if (lastLocalModificationDefined) {
                String approximateDelay = getApproximateDelay(source.getLocalModificationDate());
                return context.getString(R.string.hosts_source_installed, approximateDelay);
            } else {
                return context.getString(R.string.hosts_source_unknown_status);
            }
        }
    }

    private String getApproximateDelay(ZonedDateTime from) {
        Resources resources = context.getResources();
        ZonedDateTime now = ZonedDateTime.now();
        long delay = Duration.between(from, now).toMinutes();
        if (delay < 60) {
            return resources.getString(R.string.hosts_source_few_minutes);
        }
        delay /= 60;
        if (delay < 24) {
            int hours = (int) delay;
            return resources.getQuantityString(R.plurals.hosts_source_hours, hours, hours);
        }
        delay /= 24;
        if (delay < 30) {
            int days = (int) delay;
            return resources.getQuantityString(R.plurals.hosts_source_days, days, days);
        }
        int months = (int) delay / 30;
        return resources.getQuantityString(R.plurals.hosts_source_months, months, months);
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        private final ImageView statusIcon;
        private final TextView labelText;
        private final TextView urlText;
        private final TextView statusText;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            statusIcon = itemView.findViewById(R.id.iv_status_icon);
            labelText = itemView.findViewById(R.id.tv_source_label);
            urlText = itemView.findViewById(R.id.tv_source_url);
            statusText = itemView.findViewById(R.id.tv_source_status);

            itemView.setOnClickListener(v -> {
                int position = getBindingAdapterPosition();
                if (position != RecyclerView.NO_POSITION) {
                    onItemClickListener.onItemClick(getItem(position));
                }
            });
        }

        public void bind(HostsSource source) {
            labelText.setText(source.getLabel());
            urlText.setText(source.getUrl());
            statusText.setText(getUpdateText(source));

            if (source.isEnabled()) {
                statusIcon.setImageResource(R.drawable.baseline_check_24);
                statusIcon.setColorFilter(context.getResources().getColor(R.color.allowed, null));
            } else {
                statusIcon.setImageResource(R.drawable.baseline_block_24);
                statusIcon.setColorFilter(context.getResources().getColor(R.color.blocked, null));
            }
        }
    }

    static class DiffCallback extends DiffUtil.ItemCallback<HostsSource> {
        @Override
        public boolean areItemsTheSame(@NonNull HostsSource oldItem, @NonNull HostsSource newItem) {
            return oldItem.getUrl().equals(newItem.getUrl());
        }

        @Override
        public boolean areContentsTheSame(@NonNull HostsSource oldItem, @NonNull HostsSource newItem) {
            return oldItem.equals(newItem);
        }
    }
}
