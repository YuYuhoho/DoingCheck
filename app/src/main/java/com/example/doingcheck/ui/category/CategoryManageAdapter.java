package com.example.doingcheck.ui.category;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.doingcheck.R;
import com.example.doingcheck.model.Category;

import java.util.ArrayList;
import java.util.List;

/**
 * Decoupled RecyclerView Adapter for CategoryManageActivity (Chapter 108).
 * Communicates user delete clicks solely via OnDeleteClickListener callback.
 */
public class CategoryManageAdapter extends RecyclerView.Adapter<CategoryManageAdapter.CategoryViewHolder> {

    public static class CategoryItem {
        public final Category category;
        public final int usageCount;

        public CategoryItem(Category category, int usageCount) {
            this.category = category;
            this.usageCount = usageCount;
        }
    }

    public interface OnDeleteClickListener {
        void onDeleteClick(CategoryItem item);
    }

    private List<CategoryItem> items = new ArrayList<>();
    private final OnDeleteClickListener deleteClickListener;

    public CategoryManageAdapter(OnDeleteClickListener deleteClickListener) {
        this.deleteClickListener = deleteClickListener;
    }

    public void submitList(List<CategoryItem> newItems) {
        this.items = newItems == null ? new ArrayList<>() : newItems;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public CategoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_category_manage, parent, false);
        return new CategoryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CategoryViewHolder holder, int position) {
        Context ctx = holder.itemView.getContext();
        CategoryItem item = items.get(position);
        Category cat = item.category;

        holder.tvName.setText(cat.getName());
        holder.tvDefaultBadge.setVisibility(cat.isDefault() ? View.VISIBLE : View.GONE);
        holder.tvUsage.setText(ctx.getString(R.string.cat_manage_usage_count, item.usageCount));

        int tintColor = ContextCompat.getColor(ctx,
                cat.isDefault() ? R.color.status_missed : R.color.status_danger);
        holder.ivDelete.setColorFilter(tintColor);
        holder.ivDelete.setAlpha(cat.isDefault() ? 0.55f : 1.0f);
        holder.ivDelete.setOnClickListener(v -> {
            if (deleteClickListener != null) {
                deleteClickListener.onDeleteClick(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class CategoryViewHolder extends RecyclerView.ViewHolder {
        final TextView tvName;
        final TextView tvDefaultBadge;
        final TextView tvUsage;
        final ImageView ivDelete;

        CategoryViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tv_category_name);
            tvDefaultBadge = itemView.findViewById(R.id.tv_default_badge);
            tvUsage = itemView.findViewById(R.id.tv_category_usage);
            ivDelete = itemView.findViewById(R.id.iv_delete_category);
        }
    }
}
