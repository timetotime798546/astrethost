package com.taskpulse.app;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.ArrayAdapter;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {

    private BackendApi api;
    private TextView tvCompletionRate, tvTotalTasks, tvCompletedTasks, tvPendingTasks, tvPointsEarned;
    private ProgressBar pbCompletionProgress, pbLoading;
    private ListView lvTasks;
    private EditText etSearchTask;
    private Button btnAddTask, btnLogout, btnFilterAll, btnFilterPending, btnFilterCompleted, btnFilterHighPriority;

    private List<TaskModel> allTasks = new ArrayList<>();
    private List<TaskModel> displayedTasks = new ArrayList<>();
    private TaskAdapter adapter;
    private String currentFilter = "ALL"; // ALL, PENDING, COMPLETED, HIGH
    private String searchQuery = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        api = new BackendApi(this);

        if (!api.isLoggedIn()) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        tvCompletionRate = findViewById(R.id.tv_completion_rate);
        tvTotalTasks = findViewById(R.id.tv_total_tasks);
        tvCompletedTasks = findViewById(R.id.tv_completed_tasks);
        tvPendingTasks = findViewById(R.id.tv_pending_tasks);
        tvPointsEarned = findViewById(R.id.tv_points_earned);
        pbCompletionProgress = findViewById(R.id.pb_completion_progress);
        pbLoading = findViewById(R.id.pb_loading);

        etSearchTask = findViewById(R.id.et_search_task);
        lvTasks = findViewById(R.id.lv_tasks);
        btnAddTask = findViewById(R.id.btn_add_task);
        btnLogout = findViewById(R.id.btn_logout);

        btnFilterAll = findViewById(R.id.btn_filter_all);
        btnFilterPending = findViewById(R.id.btn_filter_pending);
        btnFilterCompleted = findViewById(R.id.btn_filter_completed);
        btnFilterHighPriority = findViewById(R.id.btn_filter_high);

        adapter = new TaskAdapter();
        lvTasks.setAdapter(adapter);

        btnAddTask.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAddTaskDialog();
            }
        });

        btnLogout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                api.clearToken();
                startActivity(new Intent(MainActivity.this, LoginActivity.class));
                finish();
            }
        });

        btnFilterAll.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                currentFilter = "ALL";
                updateFilterUI();
                applyFilterAndCalculateStats();
            }
        });

        btnFilterPending.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                currentFilter = "PENDING";
                updateFilterUI();
                applyFilterAndCalculateStats();
            }
        });

        btnFilterCompleted.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                currentFilter = "COMPLETED";
                updateFilterUI();
                applyFilterAndCalculateStats();
            }
        });

        btnFilterHighPriority.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                currentFilter = "HIGH";
                updateFilterUI();
                applyFilterAndCalculateStats();
            }
        });

        etSearchTask.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s.toString().trim().toLowerCase();
                applyFilterAndCalculateStats();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        updateFilterUI();
        loadTasksFromBackend();
    }

    private void loadTasksFromBackend() {
        pbLoading.setVisibility(View.VISIBLE);
        api.readRecords("tasks", new BackendApi.ArrayCallback() {
            @Override
            public void onSuccess(JSONArray records) {
                pbLoading.setVisibility(View.GONE);
                allTasks.clear();
                for (int i = 0; i < records.length(); i++) {
                    try {
                        JSONObject obj = records.getJSONObject(i);
                        TaskModel task = TaskModel.fromJsonRecord(obj);
                        if (task != null) {
                            allTasks.add(task);
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
                applyFilterAndCalculateStats();
            }

            @Override
            public void onError(String errorMessage) {
                pbLoading.setVisibility(View.GONE);
                Toast.makeText(MainActivity.this, "Error: " + errorMessage, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void applyFilterAndCalculateStats() {
        displayedTasks.clear();

        int totalCount = allTasks.size();
        int completedCount = 0;
        int pendingCount = 0;
        double totalPointsEarned = 0.0;

        for (int i = 0; i < allTasks.size(); i++) {
            TaskModel task = allTasks.get(i);
            if (task.isCompleted()) {
                completedCount++;
                totalPointsEarned += task.getPoints();
            } else {
                pendingCount++;
            }

            boolean matchesFilter = false;
            if ("ALL".equals(currentFilter)) {
                matchesFilter = true;
            } else if ("PENDING".equals(currentFilter) && !task.isCompleted()) {
                matchesFilter = true;
            } else if ("COMPLETED".equals(currentFilter) && task.isCompleted()) {
                matchesFilter = true;
            } else if ("HIGH".equals(currentFilter) && "High".equalsIgnoreCase(task.getPriority())) {
                matchesFilter = true;
            }

            boolean matchesSearch = searchQuery.isEmpty()
                    || task.getTitle().toLowerCase().contains(searchQuery)
                    || task.getCategory().toLowerCase().contains(searchQuery);

            if (matchesFilter && matchesSearch) {
                displayedTasks.add(task);
            }
        }

        // Native Java Calculation: Completion Rate = (completed / total) * 100
        double ratePercent = (totalCount == 0) ? 0.0 : ((double) completedCount / totalCount) * 100.0;

        tvTotalTasks.setText(String.valueOf(totalCount));
        tvCompletedTasks.setText(String.valueOf(completedCount));
        tvPendingTasks.setText(String.valueOf(pendingCount));
        tvPointsEarned.setText(String.format("%.0f pts", totalPointsEarned));
        tvCompletionRate.setText(String.format("%.1f%%", ratePercent));
        pbCompletionProgress.setProgress((int) Math.round(ratePercent));

        adapter.notifyDataSetChanged();
    }

    private void updateFilterUI() {
        btnFilterAll.setBackgroundResource("ALL".equals(currentFilter) ? R.drawable.bg_chip_selected : R.drawable.bg_chip_unselected);
        btnFilterAll.setTextColor("ALL".equals(currentFilter) ? Color.WHITE : Color.parseColor("#475569"));

        btnFilterPending.setBackgroundResource("PENDING".equals(currentFilter) ? R.drawable.bg_chip_selected : R.drawable.bg_chip_unselected);
        btnFilterPending.setTextColor("PENDING".equals(currentFilter) ? Color.WHITE : Color.parseColor("#475569"));

        btnFilterCompleted.setBackgroundResource("COMPLETED".equals(currentFilter) ? R.drawable.bg_chip_selected : R.drawable.bg_chip_unselected);
        btnFilterCompleted.setTextColor("COMPLETED".equals(currentFilter) ? Color.WHITE : Color.parseColor("#475569"));

        btnFilterHighPriority.setBackgroundResource("HIGH".equals(currentFilter) ? R.drawable.bg_chip_selected : R.drawable.bg_chip_unselected);
        btnFilterHighPriority.setTextColor("HIGH".equals(currentFilter) ? Color.WHITE : Color.parseColor("#475569"));
    }

    private void showAddTaskDialog() {
        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_add_task);
        dialog.setCancelable(true);

        final EditText etTitle = dialog.findViewById(R.id.et_task_title);
        final EditText etCategory = dialog.findViewById(R.id.et_task_category);
        final EditText etDueDate = dialog.findViewById(R.id.et_task_due);
        final Spinner spPriority = dialog.findViewById(R.id.sp_task_priority);
        final EditText etPoints = dialog.findViewById(R.id.et_task_points);
        final Button btnSave = dialog.findViewById(R.id.btn_save_task);

        String[] priorities = new String[]{"High", "Medium", "Low"};
        ArrayAdapter<String> priorityAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, priorities);
        priorityAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spPriority.setAdapter(priorityAdapter);
        spPriority.setSelection(1);

        btnSave.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String title = etTitle.getText().toString().trim();
                String category = etCategory.getText().toString().trim();
                String dueDate = etDueDate.getText().toString().trim();
                String priority = spPriority.getSelectedItem() != null ? spPriority.getSelectedItem().toString() : "Medium";
                String pointsStr = etPoints.getText().toString().trim();

                if (title.isEmpty()) {
                    Toast.makeText(MainActivity.this, "Task title is required", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (category.isEmpty()) category = "General";
                if (dueDate.isEmpty()) dueDate = "Today";

                double points = 10.0;
                if (!pointsStr.isEmpty()) {
                    try {
                        points = Double.parseDouble(pointsStr);
                    } catch (Exception e) {
                        points = 10.0;
                    }
                }

                JSONObject newTaskData = new JSONObject();
                try {
                    newTaskData.put("title", title);
                    newTaskData.put("category", category);
                    newTaskData.put("priority", priority);
                    newTaskData.put("points", points);
                    newTaskData.put("completed", false);
                    newTaskData.put("due_date", dueDate);
                } catch (Exception e) {
                    e.printStackTrace();
                }

                pbLoading.setVisibility(View.VISIBLE);
                dialog.dismiss();

                api.createRecord("tasks", newTaskData, new BackendApi.ApiCallback() {
                    @Override
                    public void onSuccess(JSONObject response) {
                        Toast.makeText(MainActivity.this, "New task created!", Toast.LENGTH_SHORT).show();
                        loadTasksFromBackend();
                    }

                    @Override
                    public void onError(String errorMessage) {
                        pbLoading.setVisibility(View.GONE);
                        Toast.makeText(MainActivity.this, "Error: " + errorMessage, Toast.LENGTH_LONG).show();
                    }
                });
            }
        });

        dialog.show();
    }

    private class TaskAdapter extends BaseAdapter {

        @Override
        public int getCount() {
            return displayedTasks.size();
        }

        @Override
        public Object getItem(int position) {
            return displayedTasks.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(MainActivity.this).inflate(R.layout.item_task, parent, false);
            }

            final TaskModel task = displayedTasks.get(position);

            final CheckBox cbTask = convertView.findViewById(R.id.cb_task_complete);
            TextView tvTitle = convertView.findViewById(R.id.tv_item_title);
            TextView tvCategory = convertView.findViewById(R.id.tv_item_category);
            TextView tvPriority = convertView.findViewById(R.id.tv_item_priority);
            TextView tvPoints = convertView.findViewById(R.id.tv_item_points);
            View btnDelete = convertView.findViewById(R.id.btn_delete_task);

            tvTitle.setText(task.getTitle());
            tvCategory.setText(task.getCategory() + " • Due: " + task.getDueDate());
            tvPoints.setText(String.format("+%.0f pts", task.getPoints()));

            if ("High".equalsIgnoreCase(task.getPriority())) {
                tvPriority.setText("HIGH");
                tvPriority.setTextColor(Color.parseColor("#991B1B"));
                tvPriority.setBackgroundResource(R.drawable.bg_priority_high);
            } else if ("Low".equalsIgnoreCase(task.getPriority())) {
                tvPriority.setText("LOW");
                tvPriority.setTextColor(Color.parseColor("#166534"));
                tvPriority.setBackgroundResource(R.drawable.bg_priority_low);
            } else {
                tvPriority.setText("MEDIUM");
                tvPriority.setTextColor(Color.parseColor("#9A3412"));
                tvPriority.setBackgroundResource(R.drawable.bg_priority_medium);
            }

            cbTask.setOnCheckedChangeListener(null);
            cbTask.setChecked(task.isCompleted());

            cbTask.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    final boolean newCompletedState = cbTask.isChecked();
                    task.setCompleted(newCompletedState);

                    JSONObject updateObj = task.toJsonObject();
                    api.updateRecord(task.getRecordId(), updateObj, new BackendApi.ApiCallback() {
                        @Override
                        public void onSuccess(JSONObject response) {
                            if (newCompletedState) {
                                api.executeAppAction("credit", task.getPoints(), "Completed task: " + task.getTitle(), "tasks", new BackendApi.ApiCallback() {
                                    @Override
                                    public void onSuccess(JSONObject res) {
                                        applyFilterAndCalculateStats();
                                    }

                                    @Override
                                    public void onError(String error) {
                                        applyFilterAndCalculateStats();
                                    }
                                });
                            } else {
                                applyFilterAndCalculateStats();
                            }
                        }

                        @Override
                        public void onError(String errorMessage) {
                            cbTask.setChecked(!newCompletedState);
                            task.setCompleted(!newCompletedState);
                            Toast.makeText(MainActivity.this, "Update failed: " + errorMessage, Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            });

            btnDelete.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    pbLoading.setVisibility(View.VISIBLE);
                    api.deleteRecord(task.getRecordId(), new BackendApi.ApiCallback() {
                        @Override
                        public void onSuccess(JSONObject response) {
                            Toast.makeText(MainActivity.this, "Task deleted", Toast.LENGTH_SHORT).show();
                            loadTasksFromBackend();
                        }

                        @Override
                        public void onError(String errorMessage) {
                            pbLoading.setVisibility(View.GONE);
                            Toast.makeText(MainActivity.this, "Delete failed: " + errorMessage, Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            });

            return convertView;
        }
    }
}