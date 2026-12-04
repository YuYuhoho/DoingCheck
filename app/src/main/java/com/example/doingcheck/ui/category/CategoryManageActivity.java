package com.example.doingcheck.ui.category;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.doingcheck.R;
import com.example.doingcheck.data.HabitRepository;
import com.example.doingcheck.model.Category;
import com.example.doingcheck.ui.BaseActivity;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Standalone, decoupled Category Management Activity (Add & Delete custom categories).
 * Uses Chapter 101 AlertDialog (default-tag protection & delete confirmation),
 * Chapter 108 RecyclerView, and Chapter 110 Snackbar feedback.
 */
public class CategoryManageActivity extends BaseActivity {

    private HabitRepository repository;
    private View rootView;
    private TextInputLayout tilNewCategory;
    private TextInputEditText etNewCategory;
    private CategoryManageAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_category_manage);

        repository = new HabitRepository(this);
        rootView = findViewById(R.id.category_manage_root);
        tilNewCategory = findViewById(R.id.til_new_category);
        etNewCategory = findViewById(R.id.et_new_category);

        findViewById(R.id.iv_cat_manage_back).setOnClickListener(v -> finish());
        findViewById(R.id.btn_add_new_category).setOnClickListener(v -> handleAddCategory());

        RecyclerView rvCategories = findViewById(R.id.rv_categories);
        adapter = new CategoryManageAdapter(this::handleDeleteClick);
        rvCategories.setLayoutManager(new LinearLayoutManager(this));
        rvCategories.setAdapter(adapter);

        loadCategories();
    }

    private void loadCategories() {
        List<Category> categories = repository.getAllCategories();
        Map<Long, Integer> usageMap = repository.getCategoryUsageCounts();
        List<CategoryManageAdapter.CategoryItem> items = new ArrayList<>();
        for (Category c : categories) {
            int count = usageMap.getOrDefault(c.getId(), 0);
            items.add(new CategoryManageAdapter.CategoryItem(c, count));
        }
        adapter.submitList(items);
    }

    private void handleAddCategory() {
        String name = etNewCategory.getText() == null ? "" : etNewCategory.getText().toString().trim();
        if (name.isEmpty()) {
            tilNewCategory.setError(getString(R.string.cat_manage_empty_error));
            return;
        }
        if (repository.categoryNameExists(name)) {
            tilNewCategory.setError(getString(R.string.cat_manage_duplicate_error, name));
            return;
        }
        tilNewCategory.setError(null);
        long id = repository.addCategory(name);
        if (id > 0) {
            etNewCategory.setText("");
            loadCategories();
            Snackbar.make(rootView, getString(R.string.cat_manage_added, name), Snackbar.LENGTH_SHORT).show();
        }
    }

    private void handleDeleteClick(CategoryManageAdapter.CategoryItem item) {
        Category cat = item.category;
        if (cat.isDefault()) {
            // Chapter 101: AlertDialog warning that default categories cannot be deleted
            new AlertDialog.Builder(this)
                    .setTitle(R.string.cat_manage_default_protected_title)
                    .setMessage(getString(R.string.cat_manage_default_protected_msg, cat.getName()))
                    .setPositiveButton(R.string.confirm, null)
                    .show();
            return;
        }

        // Chapter 101: AlertDialog confirmation showing usage count
        new AlertDialog.Builder(this)
                .setTitle(R.string.cat_manage_delete_confirm_title)
                .setMessage(getString(R.string.cat_manage_delete_confirm_msg, cat.getName(), item.usageCount))
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    if (repository.deleteCustomCategory(cat.getId())) {
                        loadCategories();
                        Snackbar.make(rootView,
                                getString(R.string.cat_manage_deleted, cat.getName()),
                                Snackbar.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
