package ai.deepar.deepar_example;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class FilterAdapter extends RecyclerView.Adapter<FilterAdapter.FilterViewHolder> {

    private final List<FilterItem> filters;
    private final OnFilterClickListener listener;
    private int selectedPosition = 0;

    public interface OnFilterClickListener {
        void onFilterClick(FilterItem filter);
    }

    public FilterAdapter(List<FilterItem> filters, OnFilterClickListener listener) {
        this.filters = filters;
        this.listener = listener;
    }

    @NonNull
    @Override
    public FilterViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_filter, parent, false);
        return new FilterViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull FilterViewHolder holder, int position) {
        holder.bind(filters.get(position), position == selectedPosition);
    }

    @Override
    public int getItemCount() {
        return filters.size();
    }

    class FilterViewHolder extends RecyclerView.ViewHolder {
        private final ImageView thumbnail;

        public FilterViewHolder(@NonNull View itemView) {
            super(itemView);
            thumbnail = itemView.findViewById(R.id.filter_thumbnail);

            itemView.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (position != RecyclerView.NO_POSITION && listener != null) {
                    notifyItemChanged(selectedPosition);
                    selectedPosition = position;
                    notifyItemChanged(selectedPosition);
                    listener.onFilterClick(filters.get(position));
                }
            });
        }

        void bind(FilterItem filter, boolean isSelected) {
            thumbnail.setImageResource(filter.getThumbnailResId());
            thumbnail.setSelected(isSelected);
        }
    }
}