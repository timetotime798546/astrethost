package com.smarthotelmanager.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {

    private DatabaseHelper dbHelper;
    private LinearLayout contentContainer;
    private TextView tvHeaderHotelName;
    private Button btnQuickCheckIn;

    private Button navDashboard, navRooms, navCheckIn, navCheckOut, navCustomers, navStaff, navReports, navSettings;
    private String currencySymbol = "₹";
    private String currentTab = "Dashboard";
    private String selectedRoomFilter = "ALL"; // ALL, Available, Occupied, Maintenance

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        dbHelper = new DatabaseHelper(this);

        contentContainer = (LinearLayout) findViewById(R.id.contentContainer);
        tvHeaderHotelName = (TextView) findViewById(R.id.tvHeaderHotelName);
        btnQuickCheckIn = (Button) findViewById(R.id.btnQuickCheckIn);

        // Style header quick check-in button
        btnQuickCheckIn.setBackground(createPillDrawable(Color.parseColor("#10B981"), 20));

        navDashboard = (Button) findViewById(R.id.navDashboard);
        navRooms = (Button) findViewById(R.id.navRooms);
        navCheckIn = (Button) findViewById(R.id.navCheckIn);
        navCheckOut = (Button) findViewById(R.id.navCheckOut);
        navCustomers = (Button) findViewById(R.id.navCustomers);
        navStaff = (Button) findViewById(R.id.navStaff);
        navReports = (Button) findViewById(R.id.navReports);
        navSettings = (Button) findViewById(R.id.navSettings);

        currencySymbol = dbHelper.getSetting("currency", "₹");
        tvHeaderHotelName.setText(dbHelper.getSetting("hotel_name", "Smart Hotel Manager"));

        setupNavigationListeners();
        btnQuickCheckIn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showCheckInView();
            }
        });

        // Load Default View
        showDashboardView();
    }

    private void setupNavigationListeners() {
        navDashboard.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { showDashboardView(); }
        });
        navRooms.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { showRoomsView(); }
        });
        navCheckIn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { showCheckInView(); }
        });
        navCheckOut.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { showCheckOutView(); }
        });
        navCustomers.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { showCustomersView(); }
        });
        navStaff.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { showStaffView(); }
        });
        navReports.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { showReportsView(); }
        });
        navSettings.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { showSettingsView(); }
        });
    }

    private void highlightTab(String tabName) {
        currentTab = tabName;

        Button[] tabs = new Button[]{navDashboard, navRooms, navCheckIn, navCheckOut, navCustomers, navStaff, navReports, navSettings};
        String[] names = new String[]{"Dashboard", "Rooms", "CheckIn", "CheckOut", "Customers", "Staff", "Reports", "Settings"};

        for (int i = 0; i < tabs.length; i++) {
            if (names[i].equals(tabName)) {
                tabs[i].setTextColor(Color.parseColor("#2563EB"));
                tabs[i].setTypeface(null, Typeface.BOLD);
                tabs[i].setBackground(createPillDrawable(Color.parseColor("#EFF6FF"), 19));
            } else {
                tabs[i].setTextColor(Color.parseColor("#64748B"));
                tabs[i].setTypeface(null, Typeface.NORMAL);
                tabs[i].setBackgroundColor(Color.TRANSPARENT);
            }
        }
    }

    // -------------------------------------------------------------
    // PROGRAMMATIC CUSTOM DRAWABLE CREATOR HELPERS
    // -------------------------------------------------------------
    private GradientDrawable createCardDrawable(int backgroundColor, int strokeColor, float cornerRadiusDp) {
        GradientDrawable shape = new GradientDrawable();
        shape.setShape(GradientDrawable.RECTANGLE);
        shape.setColor(backgroundColor);
        if (strokeColor != 0) {
            shape.setStroke(dpToPx(1), strokeColor);
        }
        shape.setCornerRadius(dpToPx(cornerRadiusDp));
        return shape;
    }

    private GradientDrawable createPillDrawable(int backgroundColor, float cornerRadiusDp) {
        GradientDrawable shape = new GradientDrawable();
        shape.setShape(GradientDrawable.RECTANGLE);
        shape.setColor(backgroundColor);
        shape.setCornerRadius(dpToPx(cornerRadiusDp));
        return shape;
    }

    private int dpToPx(float dp) {
        float density = getResources().getDisplayMetrics().density;
        return Math.round(dp * density);
    }

    // -------------------------------------------------------------
    // 1. DASHBOARD OVERVIEW VIEW (NEXT-LEVEL)
    // -------------------------------------------------------------
    private void showDashboardView() {
        highlightTab("Dashboard");
        contentContainer.removeAllViews();

        int totalRooms = dbHelper.getCount("rooms", null);
        int availableRooms = dbHelper.getCount("rooms", "status = 'Available'");
        int occupiedRooms = dbHelper.getCount("rooms", "status = 'Occupied'");
        int maintenanceRooms = dbHelper.getCount("rooms", "status = 'Maintenance'");
        int todayCheckIns = dbHelper.getTodayCheckInsCount();
        int todayCheckOuts = dbHelper.getTodayCheckOutsCount();
        double todayRevenue = dbHelper.getTodayRevenue();

        // Hero Welcome Card
        LinearLayout heroCard = new LinearLayout(this);
        heroCard.setOrientation(LinearLayout.VERTICAL);
        heroCard.setBackground(createCardDrawable(Color.parseColor("#0F172A"), 0, 16));
        heroCard.setPadding(dpToPx(20), dpToPx(20), dpToPx(20), dpToPx(20));

        LinearLayout.LayoutParams heroLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        heroLp.setMargins(0, 0, 0, dpToPx(16));
        heroCard.setLayoutParams(heroLp);

        TextView tvWelcome = new TextView(this);
        tvWelcome.setText("Good Day, Manager 👋");
        tvWelcome.setTextSize(14);
        tvWelcome.setTextColor(Color.parseColor("#94A3B8"));

        TextView tvHotel = new TextView(this);
        tvHotel.setText(dbHelper.getSetting("hotel_name", "Smart Hotel Manager"));
        tvHotel.setTextSize(22);
        tvHotel.setTypeface(null, Typeface.BOLD);
        tvHotel.setTextColor(Color.WHITE);

        // Occupancy Rate Bar
        int occupancyPercent = totalRooms > 0 ? (occupiedRooms * 100) / totalRooms : 0;
        TextView tvOccLabel = new TextView(this);
        tvOccLabel.setText("Current Occupancy Rate: " + occupancyPercent + "%");
        tvOccLabel.setTextSize(13);
        tvOccLabel.setTypeface(null, Typeface.BOLD);
        tvOccLabel.setTextColor(Color.parseColor("#E2E8F0"));
        tvOccLabel.setPadding(0, dpToPx(14), 0, dpToPx(6));

        // Visual Progress Bar Container
        LinearLayout progressTrack = new LinearLayout(this);
        progressTrack.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dpToPx(8)));
        progressTrack.setBackground(createPillDrawable(Color.parseColor("#334155"), 4));
        progressTrack.setOrientation(LinearLayout.HORIZONTAL);

        if (occupancyPercent > 0) {
            View progressFill = new View(this);
            LinearLayout.LayoutParams fillLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, (float) occupancyPercent);
            progressFill.setLayoutParams(fillLp);
            progressFill.setBackground(createPillDrawable(Color.parseColor("#10B981"), 4));
            progressTrack.addView(progressFill);

            if (100 - occupancyPercent > 0) {
                View spaceFill = new View(this);
                spaceFill.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, (float) (100 - occupancyPercent)));
                progressTrack.addView(spaceFill);
            }
        }

        heroCard.addView(tvWelcome);
        heroCard.addView(tvHotel);
        heroCard.addView(tvOccLabel);
        heroCard.addView(progressTrack);
        contentContainer.addView(heroCard);

        // Metric Grid Row 1 (Total & Available)
        LinearLayout row1 = createHorizontalRow();
        row1.addView(createNextLevelMetricCard("Total Rooms", String.valueOf(totalRooms), "Capacity", "#2563EB", "#EFF6FF"));
        row1.addView(createNextLevelMetricCard("Available", String.valueOf(availableRooms), "Ready to book", "#059669", "#D1FAE5"));
        contentContainer.addView(row1);

        // Metric Grid Row 2 (Occupied & Revenue)
        LinearLayout row2 = createHorizontalRow();
        row2.addView(createNextLevelMetricCard("Occupied", String.valueOf(occupiedRooms), maintenanceRooms + " in service", "#DC2626", "#FEE2E2"));
        row2.addView(createNextLevelMetricCard("Today's Rev", currencySymbol + String.format(Locale.getDefault(), "%.0f", todayRevenue), "Live earnings", "#D97706", "#FEF3C7"));
        contentContainer.addView(row2);

        // Check-In / Check-Out Daily Metrics
        LinearLayout row3 = createHorizontalRow();
        row3.addView(createSubMetricCard("Today Check-Ins", String.valueOf(todayCheckIns), "#2563EB"));
        row3.addView(createSubMetricCard("Today Check-Outs", String.valueOf(todayCheckOuts), "#7C3AED"));
        contentContainer.addView(row3);

        // Quick Operations Button Bar
        contentContainer.addView(createSectionHeader("Quick Operations"));

        LinearLayout actionsRow = createHorizontalRow();
        Button btnAddRoom = createNextLevelActionButton("+ Manage Rooms", "#0F172A", "#FFFFFF");
        btnAddRoom.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { showRoomsView(); }
        });
        Button btnNewCheckIn = createNextLevelActionButton("+ New Check-In", "#10B981", "#FFFFFF");
        btnNewCheckIn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { showCheckInView(); }
        });
        actionsRow.addView(btnAddRoom);
        actionsRow.addView(btnNewCheckIn);
        contentContainer.addView(actionsRow);

        // Recent Bookings Stream
        contentContainer.addView(createSectionHeader("Recent Guest Activity"));
        Cursor cursor = dbHelper.getAllBookings();
        if (cursor != null && cursor.moveToFirst()) {
            int count = 0;
            do {
                int id = cursor.getInt(0);
                String roomNum = cursor.getString(2);
                String name = cursor.getString(3);
                String phone = cursor.getString(4);
                String date = cursor.getString(7);
                String status = cursor.getString(18);

                contentContainer.addView(createBookingListItem(id, roomNum, name, phone, date, status));
                count++;
                if (count >= 5) break;
            } while (cursor.moveToNext());
            cursor.close();
        } else {
            contentContainer.addView(createEmptyStateText("No guest stays logged yet. Tap '+ New Check-In' to start."));
        }
    }

    // -------------------------------------------------------------
    // 2. ROOM MANAGEMENT VIEW WITH DYNAMIC FILTER CHIPS
    // -------------------------------------------------------------
    private void showRoomsView() {
        highlightTab("Rooms");
        contentContainer.removeAllViews();

        // Top Title & Add Room Action
        LinearLayout headerRow = createHorizontalRow();
        headerRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(this);
        title.setText("Rooms Directory");
        title.setTextSize(18);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(Color.parseColor("#0F172A"));
        title.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        Button btnAddRoom = createNextLevelActionButton("+ Add Room", "#2563EB", "#FFFFFF");
        btnAddRoom.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { showAddRoomDialog(null); }
        });

        headerRow.addView(title);
        headerRow.addView(btnAddRoom);
        contentContainer.addView(headerRow);

        // Dynamic Filter Chips Row (ALL, Available, Occupied, Maintenance)
        LinearLayout chipRow = new LinearLayout(this);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        chipRow.setPadding(0, dpToPx(12), 0, dpToPx(16));

        final String[] filters = new String[]{"ALL", "Available", "Occupied", "Maintenance"};
        for (int i = 0; i < filters.length; i++) {
            final String filterName = filters[i];
            Button chip = new Button(this);
            chip.setText(filterName);
            chip.setTextSize(11);
            LinearLayout.LayoutParams lpChip = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dpToPx(34));
            lpChip.setMargins(0, 0, dpToPx(8), 0);
            chip.setLayoutParams(lpChip);

            if (selectedRoomFilter.equals(filterName)) {
                chip.setBackground(createPillDrawable(Color.parseColor("#0F172A"), 17));
                chip.setTextColor(Color.WHITE);
                chip.setTypeface(null, Typeface.BOLD);
            } else {
                chip.setBackground(createCardDrawable(Color.WHITE, Color.parseColor("#CBD5E1"), 17));
                chip.setTextColor(Color.parseColor("#64748B"));
            }

            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectedRoomFilter = filterName;
                    showRoomsView();
                }
            });
            chipRow.addView(chip);
        }
        contentContainer.addView(chipRow);

        // Fetch Rooms according to Filter
        Cursor cursor;
        if (selectedRoomFilter.equals("Available")) {
            cursor = dbHelper.getAvailableRooms();
        } else if (selectedRoomFilter.equals("Occupied")) {
            cursor = dbHelper.getOccupiedRooms();
        } else {
            cursor = dbHelper.getAllRooms();
        }

        boolean found = false;
        if (cursor != null && cursor.moveToFirst()) {
            do {
                final int id = cursor.getInt(0);
                final String roomNum = cursor.getString(1);
                final String type = cursor.getString(2);
                final double price = cursor.getDouble(3);
                final String status = cursor.getString(4);

                if (!selectedRoomFilter.equals("ALL") && !selectedRoomFilter.equals("Available") && !selectedRoomFilter.equals("Occupied")) {
                    if (!status.equalsIgnoreCase(selectedRoomFilter)) continue;
                }

                found = true;
                LinearLayout card = new LinearLayout(this);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setBackground(createCardDrawable(Color.WHITE, Color.parseColor("#E2E8F0"), 12));
                card.setPadding(dpToPx(16), dpToPx(16), dpToPx(16), dpToPx(16));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.setMargins(0, 0, 0, dpToPx(12));
                card.setLayoutParams(lp);

                // Room Top Header Line
                LinearLayout topCardLine = new LinearLayout(this);
                topCardLine.setOrientation(LinearLayout.HORIZONTAL);
                topCardLine.setGravity(Gravity.CENTER_VERTICAL);

                // Room Icon Box
                TextView tvIcon = new TextView(this);
                tvIcon.setText(roomNum);
                tvIcon.setTextSize(14);
                tvIcon.setTypeface(null, Typeface.BOLD);
                tvIcon.setTextColor(Color.parseColor("#2563EB"));
                tvIcon.setBackground(createPillDrawable(Color.parseColor("#EFF6FF"), 8));
                tvIcon.setPadding(dpToPx(12), dpToPx(8), dpToPx(12), dpToPx(8));

                LinearLayout titleCol = new LinearLayout(this);
                titleCol.setOrientation(LinearLayout.VERTICAL);
                titleCol.setPadding(dpToPx(12), 0, 0, 0);
                titleCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

                TextView tvNum = new TextView(this);
                tvNum.setText("Room " + roomNum);
                tvNum.setTextSize(16);
                tvNum.setTypeface(null, Typeface.BOLD);
                tvNum.setTextColor(Color.parseColor("#0F172A"));

                TextView tvType = new TextView(this);
                tvType.setText(type);
                tvType.setTextSize(12);
                tvType.setTextColor(Color.parseColor("#64748B"));

                titleCol.addView(tvNum);
                titleCol.addView(tvType);

                // Status Pill Badge
                TextView tvStatusPill = new TextView(this);
                tvStatusPill.setText(status);
                tvStatusPill.setTextSize(11);
                tvStatusPill.setTypeface(null, Typeface.BOLD);
                tvStatusPill.setPadding(dpToPx(10), dpToPx(4), dpToPx(10), dpToPx(4));

                if (status.equalsIgnoreCase("Available")) {
                    tvStatusPill.setTextColor(Color.parseColor("#059669"));
                    tvStatusPill.setBackground(createPillDrawable(Color.parseColor("#D1FAE5"), 12));
                } else if (status.equalsIgnoreCase("Occupied")) {
                    tvStatusPill.setTextColor(Color.parseColor("#DC2626"));
                    tvStatusPill.setBackground(createPillDrawable(Color.parseColor("#FEE2E2"), 12));
                } else {
                    tvStatusPill.setTextColor(Color.parseColor("#D97706"));
                    tvStatusPill.setBackground(createPillDrawable(Color.parseColor("#FEF3C7"), 12));
                }

                topCardLine.addView(tvIcon);
                topCardLine.addView(titleCol);
                topCardLine.addView(tvStatusPill);
                card.addView(topCardLine);

                // Divider line
                View divider = new View(this);
                LinearLayout.LayoutParams divLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dpToPx(1));
                divLp.setMargins(0, dpToPx(12), 0, dpToPx(12));
                divider.setLayoutParams(divLp);
                divider.setBackgroundColor(Color.parseColor("#F1F5F9"));
                card.addView(divider);

                // Price and Actions
                LinearLayout btmLine = new LinearLayout(this);
                btmLine.setOrientation(LinearLayout.HORIZONTAL);
                btmLine.setGravity(Gravity.CENTER_VERTICAL);

                TextView tvPrice = new TextView(this);
                tvPrice.setText(currencySymbol + price + " / day");
                tvPrice.setTextSize(14);
                tvPrice.setTypeface(null, Typeface.BOLD);
                tvPrice.setTextColor(Color.parseColor("#0F172A"));
                tvPrice.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

                Button btnEdit = new Button(this);
                btnEdit.setText("Edit");
                btnEdit.setTextSize(12);
                btnEdit.setBackground(createCardDrawable(Color.WHITE, Color.parseColor("#CBD5E1"), 6));
                btnEdit.setTextColor(Color.parseColor("#0F172A"));
                LinearLayout.LayoutParams lpBtn1 = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dpToPx(34));
                lpBtn1.setMargins(0, 0, dpToPx(6), 0);
                btnEdit.setLayoutParams(lpBtn1);
                btnEdit.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showEditRoomDialog(id, roomNum, type, price, status);
                    }
                });

                Button btnDelete = new Button(this);
                btnDelete.setText("Delete");
                btnDelete.setTextSize(12);
                btnDelete.setBackground(createCardDrawable(Color.WHITE, Color.parseColor("#FCA5A5"), 6));
                btnDelete.setTextColor(Color.parseColor("#DC2626"));
                LinearLayout.LayoutParams lpBtn2 = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dpToPx(34));
                btnDelete.setLayoutParams(lpBtn2);
                btnDelete.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (dbHelper.deleteRoom(id)) {
                            Toast.makeText(MainActivity.this, "Room Removed", Toast.LENGTH_SHORT).show();
                            showRoomsView();
                        }
                    }
                });

                btmLine.addView(tvPrice);
                btmLine.addView(btnEdit);
                btmLine.addView(btnDelete);
                card.addView(btmLine);

                contentContainer.addView(card);
            } while (cursor.moveToNext());
            cursor.close();
        }

        if (!found) {
            contentContainer.addView(createEmptyStateText("No rooms matching current filter (" + selectedRoomFilter + ")."));
        }
    }

    private void showAddRoomDialog(final String prefillRoomNum) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Add New Room");

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dpToPx(24), dpToPx(16), dpToPx(24), dpToPx(16));

        final EditText etRoomNum = createFormInput("Room Number (e.g. 101)");
        if (prefillRoomNum != null) etRoomNum.setText(prefillRoomNum);

        final EditText etType = createFormInput("Room Type (e.g. Executive Suite)");

        final EditText etPrice = createFormInput("Price per Night (" + currencySymbol + ")");
        etPrice.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);

        layout.addView(etRoomNum);
        layout.addView(etType);
        layout.addView(etPrice);
        builder.setView(layout);

        builder.setPositiveButton("Save Room", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                String num = etRoomNum.getText().toString().trim();
                String type = etType.getText().toString().trim();
                String priceStr = etPrice.getText().toString().trim();

                if (TextUtils.isEmpty(num) || TextUtils.isEmpty(type) || TextUtils.isEmpty(priceStr)) {
                    Toast.makeText(MainActivity.this, "Please fill all details", Toast.LENGTH_SHORT).show();
                    return;
                }

                double price = Double.parseDouble(priceStr);
                if (dbHelper.addRoom(num, type, price)) {
                    Toast.makeText(MainActivity.this, "Room Created Successfully", Toast.LENGTH_SHORT).show();
                    showRoomsView();
                } else {
                    Toast.makeText(MainActivity.this, "Error: Room Number already exists!", Toast.LENGTH_SHORT).show();
                }
            }
        });
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void showEditRoomDialog(final int id, String roomNum, String type, double price, final String status) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Edit Room " + roomNum);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dpToPx(24), dpToPx(16), dpToPx(24), dpToPx(16));

        final EditText etRoomNum = createFormInput("Room Number");
        etRoomNum.setText(roomNum);

        final EditText etType = createFormInput("Room Type");
        etType.setText(type);

        final EditText etPrice = createFormInput("Price per Night");
        etPrice.setText(String.valueOf(price));
        etPrice.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);

        layout.addView(etRoomNum);
        layout.addView(etType);
        layout.addView(etPrice);
        builder.setView(layout);

        builder.setPositiveButton("Update", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                String num = etRoomNum.getText().toString().trim();
                String t = etType.getText().toString().trim();
                String pStr = etPrice.getText().toString().trim();

                if (TextUtils.isEmpty(num) || TextUtils.isEmpty(t) || TextUtils.isEmpty(pStr)) {
                    Toast.makeText(MainActivity.this, "Please fill all fields", Toast.LENGTH_SHORT).show();
                    return;
                }

                double p = Double.parseDouble(pStr);
                if (dbHelper.updateRoom(id, num, t, p, status)) {
                    Toast.makeText(MainActivity.this, "Room Updated", Toast.LENGTH_SHORT).show();
                    showRoomsView();
                }
            }
        });
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    // -------------------------------------------------------------
    // 3. CHECK-IN OPERATION VIEW
    // -------------------------------------------------------------
    private void showCheckInView() {
        highlightTab("CheckIn");
        contentContainer.removeAllViews();

        contentContainer.addView(createSectionHeader("Guest Check-In Form"));

        final Cursor roomCursor = dbHelper.getAvailableRooms();
        final List<String> roomNumbers = new ArrayList<String>();
        final List<Double> roomPrices = new ArrayList<Double>();

        if (roomCursor != null && roomCursor.moveToFirst()) {
            do {
                roomNumbers.add(roomCursor.getString(1) + " (" + roomCursor.getString(2) + " - " + currencySymbol + roomCursor.getDouble(3) + ")");
                roomPrices.add(roomCursor.getDouble(3));
            } while (roomCursor.moveToNext());
            roomCursor.close();
        }

        if (roomNumbers.isEmpty()) {
            contentContainer.addView(createEmptyStateText("No available rooms! Please mark existing rooms as available or perform Check-Outs."));
            return;
        }

        LinearLayout formCard = new LinearLayout(this);
        formCard.setOrientation(LinearLayout.VERTICAL);
        formCard.setBackground(createCardDrawable(Color.WHITE, Color.parseColor("#E2E8F0"), 16));
        formCard.setPadding(dpToPx(20), dpToPx(20), dpToPx(20), dpToPx(20));

        TextView lblRoom = createFormLabel("Select Available Room");
        final Spinner spinnerRooms = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, roomNumbers);
        spinnerRooms.setAdapter(adapter);
        spinnerRooms.setBackground(createCardDrawable(Color.parseColor("#F8FAFC"), Color.parseColor("#CBD5E1"), 8));
        spinnerRooms.setPadding(dpToPx(12), dpToPx(12), dpToPx(12), dpToPx(12));

        final EditText etName = createFormInput("Guest Full Name");
        final EditText etPhone = createFormInput("Mobile / WhatsApp Number");
        etPhone.setInputType(InputType.TYPE_CLASS_PHONE);

        final EditText etIdProof = createFormInput("ID Proof Details (Aadhaar / Passport / DL)");
        final EditText etAddress = createFormInput("Address / City");

        final EditText etAdvance = createFormInput("Advance Deposit Paid (" + currencySymbol + ")");
        etAdvance.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        etAdvance.setText("0");

        final String todayDate = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date());

        Button btnSubmitCheckIn = createNextLevelActionButton("Confirm Guest Check-In", "#10B981", "#FFFFFF");
        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dpToPx(48));
        btnLp.setMargins(0, dpToPx(16), 0, 0);
        btnSubmitCheckIn.setLayoutParams(btnLp);

        btnSubmitCheckIn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int selectedIdx = spinnerRooms.getSelectedItemPosition();
                if (selectedIdx < 0 || selectedIdx >= roomNumbers.size()) return;

                String fullRoomText = roomNumbers.get(selectedIdx);
                String roomNum = fullRoomText.split(" ")[0];
                double pricePerDay = roomPrices.get(selectedIdx);

                String name = etName.getText().toString().trim();
                String phone = etPhone.getText().toString().trim();
                String idProof = etIdProof.getText().toString().trim();
                String address = etAddress.getText().toString().trim();
                String advanceStr = etAdvance.getText().toString().trim();

                if (TextUtils.isEmpty(name) || TextUtils.isEmpty(phone)) {
                    Toast.makeText(MainActivity.this, "Please enter Guest Name & Phone", Toast.LENGTH_SHORT).show();
                    return;
                }

                double advance = 0;
                if (!TextUtils.isEmpty(advanceStr)) {
                    advance = Double.parseDouble(advanceStr);
                }

                long bookingId = dbHelper.checkInCustomer(roomNum, name, phone, idProof, address, todayDate, pricePerDay, advance);
                if (bookingId != -1) {
                    Toast.makeText(MainActivity.this, "Check-In Completed!", Toast.LENGTH_SHORT).show();

                    showWhatsAppConfirmationDialog(phone, name, roomNum, todayDate);
                    showDashboardView();
                } else {
                    Toast.makeText(MainActivity.this, "Failed to Check-In. Try again.", Toast.LENGTH_SHORT).show();
                }
            }
        });

        formCard.addView(lblRoom);
        formCard.addView(spinnerRooms);
        formCard.addView(createFormLabel("Guest Details"));
        formCard.addView(etName);
        formCard.addView(etPhone);
        formCard.addView(etIdProof);
        formCard.addView(etAddress);
        formCard.addView(createFormLabel("Payment Deposit"));
        formCard.addView(etAdvance);
        formCard.addView(btnSubmitCheckIn);

        contentContainer.addView(formCard);
    }

    // -------------------------------------------------------------
    // 4. CHECK-OUT & BILLING VIEW
    // -------------------------------------------------------------
    private void showCheckOutView() {
        highlightTab("CheckOut");
        contentContainer.removeAllViews();

        contentContainer.addView(createSectionHeader("Check-Out & Final Billing"));

        Cursor cursor = dbHelper.getOccupiedRooms();
        final List<String> occupiedRoomsList = new ArrayList<String>();

        if (cursor != null && cursor.moveToFirst()) {
            do {
                occupiedRoomsList.add(cursor.getString(1) + " - " + cursor.getString(2));
            } while (cursor.moveToNext());
            cursor.close();
        }

        if (occupiedRoomsList.isEmpty()) {
            contentContainer.addView(createEmptyStateText("No rooms are currently occupied."));
            return;
        }

        LinearLayout formCard = new LinearLayout(this);
        formCard.setOrientation(LinearLayout.VERTICAL);
        formCard.setBackground(createCardDrawable(Color.WHITE, Color.parseColor("#E2E8F0"), 16));
        formCard.setPadding(dpToPx(20), dpToPx(20), dpToPx(20), dpToPx(20));

        TextView lblSelect = createFormLabel("Select Occupied Room");

        final Spinner spinnerOccupied = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, occupiedRoomsList);
        spinnerOccupied.setAdapter(adapter);
        spinnerOccupied.setBackground(createCardDrawable(Color.parseColor("#F8FAFC"), Color.parseColor("#CBD5E1"), 8));
        spinnerOccupied.setPadding(dpToPx(12), dpToPx(12), dpToPx(12), dpToPx(12));

        Button btnLoadDetails = createNextLevelActionButton("Calculate Final Bill", "#2563EB", "#FFFFFF");
        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dpToPx(44));
        btnLp.setMargins(0, dpToPx(12), 0, 0);
        btnLoadDetails.setLayoutParams(btnLp);

        formCard.addView(lblSelect);
        formCard.addView(spinnerOccupied);
        formCard.addView(btnLoadDetails);

        final LinearLayout checkoutDetailsContainer = new LinearLayout(this);
        checkoutDetailsContainer.setOrientation(LinearLayout.VERTICAL);
        checkoutDetailsContainer.setPadding(0, dpToPx(16), 0, 0);

        formCard.addView(checkoutDetailsContainer);
        contentContainer.addView(formCard);

        btnLoadDetails.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int pos = spinnerOccupied.getSelectedItemPosition();
                if (pos < 0) return;

                String selectedRoom = occupiedRoomsList.get(pos).split(" ")[0];
                renderCheckOutCalculationForm(selectedRoom, checkoutDetailsContainer);
            }
        });
    }

    private void renderCheckOutCalculationForm(final String roomNum, final LinearLayout container) {
        container.removeAllViews();

        Cursor bookingCursor = dbHelper.getActiveBookingForRoom(roomNum);
        if (bookingCursor == null || !bookingCursor.moveToFirst()) {
            Toast.makeText(this, "Active booking record not found", Toast.LENGTH_SHORT).show();
            return;
        }

        final int bookingId = bookingCursor.getInt(0);
        final String customerName = bookingCursor.getString(3);
        final String customerPhone = bookingCursor.getString(4);
        final String checkInDate = bookingCursor.getString(7);
        final double pricePerDay = bookingCursor.getDouble(9);
        final double advancePayment = bookingCursor.getDouble(13);
        bookingCursor.close();

        final String checkoutDateStr = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date());

        // Guest Summary Banner inside Card
        LinearLayout infoBanner = new LinearLayout(this);
        infoBanner.setOrientation(LinearLayout.VERTICAL);
        infoBanner.setBackground(createCardDrawable(Color.parseColor("#F1F5F9"), 0, 8));
        infoBanner.setPadding(dpToPx(14), dpToPx(14), dpToPx(14), dpToPx(14));

        TextView tvGuestInfo = new TextView(this);
        tvGuestInfo.setText("Guest: " + customerName + "\nMobile: " + customerPhone + "\nCheck-In: " + checkInDate);
        tvGuestInfo.setTextSize(13);
        tvGuestInfo.setTextColor(Color.parseColor("#0F172A"));
        tvGuestInfo.setTypeface(null, Typeface.BOLD);

        infoBanner.addView(tvGuestInfo);
        container.addView(infoBanner);

        final EditText etDays = createFormInput("Duration of Stay (Nights/Days)");
        etDays.setInputType(InputType.TYPE_CLASS_NUMBER);
        etDays.setText("1");

        final EditText etExtraCharges = createFormInput("Extra Charges (Food / Laundry)");
        etExtraCharges.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        etExtraCharges.setText("0");

        TextView lblPay = createFormLabel("Payment Method");
        final Spinner spinnerPaymentMethod = new Spinner(this);
        ArrayAdapter<String> methodAdapter = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, new String[]{"Cash", "UPI / GPay", "Credit Card", "Net Banking"});
        spinnerPaymentMethod.setAdapter(methodAdapter);
        spinnerPaymentMethod.setBackground(createCardDrawable(Color.parseColor("#F8FAFC"), Color.parseColor("#CBD5E1"), 8));
        spinnerPaymentMethod.setPadding(dpToPx(12), dpToPx(12), dpToPx(12), dpToPx(12));

        // Live Calculation Summary Card
        final LinearLayout calcCard = new LinearLayout(this);
        calcCard.setOrientation(LinearLayout.VERTICAL);
        calcCard.setBackground(createCardDrawable(Color.parseColor("#EFF6FF"), Color.parseColor("#BFDBFE"), 10));
        calcCard.setPadding(dpToPx(16), dpToPx(16), dpToPx(16), dpToPx(16));
        LinearLayout.LayoutParams calcLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        calcLp.setMargins(0, dpToPx(12), 0, dpToPx(12));
        calcCard.setLayoutParams(calcLp);

        final TextView tvCalculationSummary = new TextView(this);
        tvCalculationSummary.setTextSize(13);
        tvCalculationSummary.setTypeface(null, Typeface.BOLD);
        tvCalculationSummary.setTextColor(Color.parseColor("#1E40AF"));

        calcCard.addView(tvCalculationSummary);

        // Calculation Runner
        Runnable updateCalculations = new Runnable() {
            @Override
            public void run() {
                String dStr = etDays.getText().toString().trim();
                String eStr = etExtraCharges.getText().toString().trim();

                int days = TextUtils.isEmpty(dStr) ? 1 : Math.max(1, Integer.parseInt(dStr));
                double extra = TextUtils.isEmpty(eStr) ? 0.0 : Double.parseDouble(eStr);

                double totalRoomCharge = pricePerDay * days;
                double finalTotal = totalRoomCharge + extra;
                double remainingBalance = finalTotal - advancePayment;

                tvCalculationSummary.setText("Live Bill Calculation:\n" +
                        "• Room Rate (" + days + " nights @ " + currencySymbol + pricePerDay + "): " + currencySymbol + totalRoomCharge + "\n" +
                        "• Extra Services: " + currencySymbol + extra + "\n" +
                        "• Total Bill Amount: " + currencySymbol + finalTotal + "\n" +
                        "• Advance Deposit Paid: -" + currencySymbol + advancePayment + "\n" +
                        "-----------------------------------------\n" +
                        "Net Payable at Check-Out: " + currencySymbol + String.format(Locale.getDefault(), "%.2f", remainingBalance));
            }
        };

        etDays.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) { updateCalculations.run(); }
        });

        updateCalculations.run();

        Button btnCompleteCheckOut = createNextLevelActionButton("Generate Receipt & Check-Out", "#DC2626", "#FFFFFF");
        LinearLayout.LayoutParams completeLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dpToPx(48));
        btnCompleteCheckOut.setLayoutParams(completeLp);

        btnCompleteCheckOut.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String dStr = etDays.getText().toString().trim();
                String eStr = etExtraCharges.getText().toString().trim();

                int days = TextUtils.isEmpty(dStr) ? 1 : Math.max(1, Integer.parseInt(dStr));
                double extra = TextUtils.isEmpty(eStr) ? 0.0 : Double.parseDouble(eStr);

                double totalRoomCharge = pricePerDay * days;
                double finalTotal = totalRoomCharge + extra;
                double remainingBalance = finalTotal - advancePayment;
                String payMethod = spinnerPaymentMethod.getSelectedItem().toString();

                boolean success = dbHelper.checkOutCustomer(bookingId, roomNum, checkoutDateStr, days, extra, finalTotal, remainingBalance, payMethod);

                if (success) {
                    Toast.makeText(MainActivity.this, "Check-Out Complete!", Toast.LENGTH_SHORT).show();
                    showInvoiceReceiptDialog(customerName, customerPhone, roomNum, checkInDate, checkoutDateStr, days, pricePerDay, extra, advancePayment, finalTotal, remainingBalance, payMethod);
                }
            }
        });

        container.addView(etDays);
        container.addView(etExtraCharges);
        container.addView(lblPay);
        container.addView(spinnerPaymentMethod);
        container.addView(calcCard);
        container.addView(btnCompleteCheckOut);
    }

    // -------------------------------------------------------------
    // 5. CUSTOMER DIRECTORY VIEW
    // -------------------------------------------------------------
    private void showCustomersView() {
        highlightTab("Customers");
        contentContainer.removeAllViews();

        contentContainer.addView(createSectionHeader("Customer History Directory"));

        Cursor cursor = dbHelper.getAllCustomers();
        if (cursor != null && cursor.moveToFirst()) {
            do {
                String name = cursor.getString(1);
                final String phone = cursor.getString(2);
                String address = cursor.getString(3);
                String idProof = cursor.getString(4);

                LinearLayout card = new LinearLayout(this);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setBackground(createCardDrawable(Color.WHITE, Color.parseColor("#E2E8F0"), 12));
                card.setPadding(dpToPx(16), dpToPx(16), dpToPx(16), dpToPx(16));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.setMargins(0, 0, 0, dpToPx(12));
                card.setLayoutParams(lp);

                LinearLayout topRow = new LinearLayout(this);
                topRow.setOrientation(LinearLayout.HORIZONTAL);
                topRow.setGravity(Gravity.CENTER_VERTICAL);

                // Avatar Circle with initial
                TextView tvAvatar = new TextView(this);
                String initial = !TextUtils.isEmpty(name) ? String.valueOf(name.charAt(0)).toUpperCase() : "G";
                tvAvatar.setText(initial);
                tvAvatar.setTextSize(16);
                tvAvatar.setTypeface(null, Typeface.BOLD);
                tvAvatar.setTextColor(Color.parseColor("#2563EB"));
                tvAvatar.setGravity(Gravity.CENTER);
                tvAvatar.setBackground(createPillDrawable(Color.parseColor("#EFF6FF"), 20));
                LinearLayout.LayoutParams avLp = new LinearLayout.LayoutParams(dpToPx(40), dpToPx(40));
                tvAvatar.setLayoutParams(avLp);

                LinearLayout infoCol = new LinearLayout(this);
                infoCol.setOrientation(LinearLayout.VERTICAL);
                infoCol.setPadding(dpToPx(12), 0, 0, 0);
                infoCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

                TextView tvName = new TextView(this);
                tvName.setText(name);
                tvName.setTextSize(16);
                tvName.setTypeface(null, Typeface.BOLD);
                tvName.setTextColor(Color.parseColor("#0F172A"));

                TextView tvPhone = new TextView(this);
                tvPhone.setText("Mobile: " + phone);
                tvPhone.setTextSize(12);
                tvPhone.setTextColor(Color.parseColor("#64748B"));

                infoCol.addView(tvName);
                infoCol.addView(tvPhone);

                Button btnHistory = new Button(this);
                btnHistory.setText("History");
                btnHistory.setTextSize(12);
                btnHistory.setBackground(createCardDrawable(Color.parseColor("#F8FAFC"), Color.parseColor("#CBD5E1"), 8));
                btnHistory.setTextColor(Color.parseColor("#0F172A"));
                btnHistory.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showCustomerHistoryDialog(phone);
                    }
                });

                topRow.addView(tvAvatar);
                topRow.addView(infoCol);
                topRow.addView(btnHistory);
                card.addView(topRow);

                TextView tvDetails = new TextView(this);
                tvDetails.setText("ID Proof: " + idProof + " | Address: " + address);
                tvDetails.setTextSize(12);
                tvDetails.setTextColor(Color.parseColor("#64748B"));
                tvDetails.setPadding(0, dpToPx(8), 0, 0);

                card.addView(tvDetails);
                contentContainer.addView(card);
            } while (cursor.moveToNext());
            cursor.close();
        } else {
            contentContainer.addView(createEmptyStateText("No customer records registered yet."));
        }
    }

    private void showCustomerHistoryDialog(String phone) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Booking History - " + phone);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dpToPx(24), dpToPx(16), dpToPx(24), dpToPx(16));

        Cursor c = dbHelper.getCustomerBookings(phone);
        if (c != null && c.moveToFirst()) {
            do {
                String room = c.getString(2);
                String checkin = c.getString(7);
                String checkout = c.getString(8);
                double total = c.getDouble(14);
                String status = c.getString(18);

                TextView tv = new TextView(this);
                tv.setText("• Room " + room + " (" + status + ")\n  Check-In: " + checkin + "\n  Check-Out: " + checkout + "\n  Total Paid: " + currencySymbol + total + "\n");
                tv.setTextSize(13);
                tv.setTextColor(Color.parseColor("#0F172A"));
                layout.addView(tv);
            } while (c.moveToNext());
            c.close();
        } else {
            TextView empty = new TextView(this);
            empty.setText("No previous bookings found for this number.");
            empty.setTextColor(Color.parseColor("#64748B"));
            layout.addView(empty);
        }

        builder.setView(layout);
        builder.setPositiveButton("Close", null);
        builder.show();
    }

    // -------------------------------------------------------------
    // 6. STAFF MANAGEMENT VIEW
    // -------------------------------------------------------------
    private void showStaffView() {
        highlightTab("Staff");
        contentContainer.removeAllViews();

        LinearLayout headerRow = createHorizontalRow();
        headerRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText("Staff & Payroll");
        title.setTextSize(18);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(Color.parseColor("#0F172A"));
        title.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        Button btnAddStaff = createNextLevelActionButton("+ Add Staff", "#2563EB", "#FFFFFF");
        btnAddStaff.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { showAddStaffDialog(); }
        });

        headerRow.addView(title);
        headerRow.addView(btnAddStaff);
        contentContainer.addView(headerRow);

        Cursor cursor = dbHelper.getAllStaff();
        if (cursor != null && cursor.moveToFirst()) {
            do {
                final int id = cursor.getInt(0);
                String name = cursor.getString(1);
                String phone = cursor.getString(2);
                String role = cursor.getString(3);
                double monthlySalary = cursor.getDouble(4);
                double salaryPaid = cursor.getDouble(5);
                double pending = cursor.getDouble(6);

                LinearLayout card = new LinearLayout(this);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setBackground(createCardDrawable(Color.WHITE, Color.parseColor("#E2E8F0"), 12));
                card.setPadding(dpToPx(16), dpToPx(16), dpToPx(16), dpToPx(16));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.setMargins(0, 0, 0, dpToPx(12));
                card.setLayoutParams(lp);

                TextView tvName = new TextView(this);
                tvName.setText(name + " (" + role + ")");
                tvName.setTextSize(16);
                tvName.setTypeface(null, Typeface.BOLD);
                tvName.setTextColor(Color.parseColor("#0F172A"));

                TextView tvInfo = new TextView(this);
                tvInfo.setText("Mobile: " + phone + "\nMonthly Salary: " + currencySymbol + monthlySalary + "\nPaid This Month: " + currencySymbol + salaryPaid + "\nPending Salary: " + currencySymbol + pending);
                tvInfo.setTextSize(13);
                tvInfo.setTextColor(Color.parseColor("#64748B"));
                tvInfo.setPadding(0, dpToPx(4), 0, dpToPx(12));

                Button btnPay = createNextLevelActionButton("Record Salary Payout", "#059669", "#FFFFFF");
                btnPay.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showPaySalaryDialog(id);
                    }
                });

                card.addView(tvName);
                card.addView(tvInfo);
                card.addView(btnPay);

                contentContainer.addView(card);
            } while (cursor.moveToNext());
            cursor.close();
        } else {
            contentContainer.addView(createEmptyStateText("No staff members registered."));
        }
    }

    private void showAddStaffDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Add Staff Member");

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dpToPx(24), dpToPx(16), dpToPx(24), dpToPx(16));

        final EditText etName = createFormInput("Staff Full Name");
        final EditText etPhone = createFormInput("Mobile Number");
        final EditText etRole = createFormInput("Role (e.g. Receptionist, Housekeeping)");
        final EditText etSalary = createFormInput("Monthly Salary (" + currencySymbol + ")");
        etSalary.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);

        layout.addView(etName);
        layout.addView(etPhone);
        layout.addView(etRole);
        layout.addView(etSalary);
        builder.setView(layout);

        builder.setPositiveButton("Save Staff", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                String name = etName.getText().toString().trim();
                String phone = etPhone.getText().toString().trim();
                String role = etRole.getText().toString().trim();
                String salaryStr = etSalary.getText().toString().trim();

                if (TextUtils.isEmpty(name) || TextUtils.isEmpty(salaryStr)) {
                    Toast.makeText(MainActivity.this, "Fill required fields", Toast.LENGTH_SHORT).show();
                    return;
                }

                double salary = Double.parseDouble(salaryStr);
                if (dbHelper.addStaff(name, phone, role, salary)) {
                    Toast.makeText(MainActivity.this, "Staff Member Added", Toast.LENGTH_SHORT).show();
                    showStaffView();
                }
            }
        });
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void showPaySalaryDialog(final int staffId) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Record Salary Payout");

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dpToPx(24), dpToPx(16), dpToPx(24), dpToPx(16));

        final EditText etAmount = createFormInput("Payout Amount (" + currencySymbol + ")");
        etAmount.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);

        layout.addView(etAmount);
        builder.setView(layout);
        builder.setPositiveButton("Record Payout", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                String amtStr = etAmount.getText().toString().trim();
                if (!TextUtils.isEmpty(amtStr)) {
                    double amt = Double.parseDouble(amtStr);
                    dbHelper.recordSalaryPayment(staffId, amt);
                    Toast.makeText(MainActivity.this, "Salary Payout Recorded!", Toast.LENGTH_SHORT).show();
                    showStaffView();
                }
            }
        });
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    // -------------------------------------------------------------
    // 7. REPORTS & ANALYTICS VIEW
    // -------------------------------------------------------------
    private void showReportsView() {
        highlightTab("Reports");
        contentContainer.removeAllViews();

        contentContainer.addView(createSectionHeader("Hotel Financial & Occupancy Analytics"));

        double todayRevenue = dbHelper.getTodayRevenue();
        double monthlyRevenue = dbHelper.getMonthlyRevenue();
        int totalBookings = dbHelper.getCount("bookings", null);
        int activeBookings = dbHelper.getCount("bookings", "booking_status = 'CheckedIn'");

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(createCardDrawable(Color.WHITE, Color.parseColor("#E2E8F0"), 16));
        card.setPadding(dpToPx(20), dpToPx(20), dpToPx(20), dpToPx(20));

        // Visual Bar Chart Representation
        TextView chartTitle = new TextView(this);
        chartTitle.setText("Revenue Comparison Visualizer");
        chartTitle.setTextSize(14);
        chartTitle.setTypeface(null, Typeface.BOLD);
        chartTitle.setTextColor(Color.parseColor("#0F172A"));

        LinearLayout chartArea = new LinearLayout(this);
        chartArea.setOrientation(LinearLayout.HORIZONTAL);
        chartArea.setGravity(Gravity.BOTTOM);
        chartArea.setPadding(dpToPx(16), dpToPx(20), dpToPx(16), dpToPx(20));
        chartArea.setBackground(createCardDrawable(Color.parseColor("#F8FAFC"), 0, 10));

        // Today Bar
        LinearLayout bar1Col = new LinearLayout(this);
        bar1Col.setOrientation(LinearLayout.VERTICAL);
        bar1Col.setGravity(Gravity.CENTER_HORIZONTAL);
        bar1Col.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        View bar1 = new View(this);
        int bar1Height = todayRevenue > 0 ? Math.min(dpToPx(100), Math.max(dpToPx(20), (int)(todayRevenue / 50))) : dpToPx(10);
        bar1.setLayoutParams(new LinearLayout.LayoutParams(dpToPx(36), bar1Height));
        bar1.setBackground(createPillDrawable(Color.parseColor("#2563EB"), 6));

        TextView lbl1 = new TextView(this);
        lbl1.setText("Today\n" + currencySymbol + String.format(Locale.getDefault(), "%.0f", todayRevenue));
        lbl1.setTextSize(11);
        lbl1.setGravity(Gravity.CENTER);
        lbl1.setPadding(0, dpToPx(6), 0, 0);

        bar1Col.addView(bar1);
        bar1Col.addView(lbl1);

        // Monthly Bar
        LinearLayout bar2Col = new LinearLayout(this);
        bar2Col.setOrientation(LinearLayout.VERTICAL);
        bar2Col.setGravity(Gravity.CENTER_HORIZONTAL);
        bar2Col.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        View bar2 = new View(this);
        int bar2Height = monthlyRevenue > 0 ? Math.min(dpToPx(120), Math.max(dpToPx(30), (int)(monthlyRevenue / 200))) : dpToPx(10);
        bar2.setLayoutParams(new LinearLayout.LayoutParams(dpToPx(36), bar2Height));
        bar2.setBackground(createPillDrawable(Color.parseColor("#10B981"), 6));

        TextView lbl2 = new TextView(this);
        lbl2.setText("This Month\n" + currencySymbol + String.format(Locale.getDefault(), "%.0f", monthlyRevenue));
        lbl2.setTextSize(11);
        lbl2.setGravity(Gravity.CENTER);
        lbl2.setPadding(0, dpToPx(6), 0, 0);

        bar2Col.addView(bar2);
        bar2Col.addView(lbl2);

        chartArea.addView(bar1Col);
        chartArea.addView(bar2Col);

        TextView tvSummary = new TextView(this);
        tvSummary.setText("\nKey Metrics Summary:\n" +
                "• Lifetime Bookings Processed: " + totalBookings + "\n" +
                "• Active Stays Currently Checked-In: " + activeBookings + "\n" +
                "• Today's Revenue: " + currencySymbol + String.format(Locale.getDefault(), "%.2f", todayRevenue) + "\n" +
                "• Monthly Total Revenue: " + currencySymbol + String.format(Locale.getDefault(), "%.2f", monthlyRevenue));
        tvSummary.setTextSize(13);
        tvSummary.setTextColor(Color.parseColor("#0F172A"));

        card.addView(chartTitle);
        card.addView(chartArea);
        card.addView(tvSummary);

        contentContainer.addView(card);
    }

    // -------------------------------------------------------------
    // 8. SETTINGS & OFFLINE BACKUP VIEW
    // -------------------------------------------------------------
    private void showSettingsView() {
        highlightTab("Settings");
        contentContainer.removeAllViews();

        contentContainer.addView(createSectionHeader("Hotel Configuration"));

        LinearLayout formCard = new LinearLayout(this);
        formCard.setOrientation(LinearLayout.VERTICAL);
        formCard.setBackground(createCardDrawable(Color.WHITE, Color.parseColor("#E2E8F0"), 16));
        formCard.setPadding(dpToPx(20), dpToPx(20), dpToPx(20), dpToPx(20));

        final EditText etHotelName = createFormInput("Hotel Name");
        etHotelName.setText(dbHelper.getSetting("hotel_name", "Grand Palace Hotel"));

        final EditText etAddress = createFormInput("Hotel Address");
        etAddress.setText(dbHelper.getSetting("hotel_address", "City Center"));

        final EditText etPhone = createFormInput("Contact Phone");
        etPhone.setText(dbHelper.getSetting("hotel_phone", "+91 9876543210"));

        final EditText etGst = createFormInput("GST / Tax Registration Number");
        etGst.setText(dbHelper.getSetting("hotel_gst", "GST12345678"));

        final EditText etCurrency = createFormInput("Currency Symbol (e.g. ₹ or $)");
        etCurrency.setText(dbHelper.getSetting("currency", "₹"));

        Button btnSaveSettings = createNextLevelActionButton("Save Configuration", "#0F172A", "#FFFFFF");
        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dpToPx(44));
        btnLp.setMargins(0, dpToPx(16), 0, 0);
        btnSaveSettings.setLayoutParams(btnLp);

        btnSaveSettings.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dbHelper.setSetting("hotel_name", etHotelName.getText().toString().trim());
                dbHelper.setSetting("hotel_address", etAddress.getText().toString().trim());
                dbHelper.setSetting("hotel_phone", etPhone.getText().toString().trim());
                dbHelper.setSetting("hotel_gst", etGst.getText().toString().trim());
                dbHelper.setSetting("currency", etCurrency.getText().toString().trim());

                currencySymbol = etCurrency.getText().toString().trim();
                tvHeaderHotelName.setText(etHotelName.getText().toString().trim());

                Toast.makeText(MainActivity.this, "Settings Saved Successfully", Toast.LENGTH_SHORT).show();
            }
        });

        formCard.addView(etHotelName);
        formCard.addView(etAddress);
        formCard.addView(etPhone);
        formCard.addView(etGst);
        formCard.addView(etCurrency);
        formCard.addView(btnSaveSettings);

        contentContainer.addView(formCard);

        // Backup Block
        contentContainer.addView(createSectionHeader("Offline Data Backup & Restore"));
        LinearLayout backupCard = new LinearLayout(this);
        backupCard.setOrientation(LinearLayout.VERTICAL);
        backupCard.setBackground(createCardDrawable(Color.WHITE, Color.parseColor("#E2E8F0"), 16));
        backupCard.setPadding(dpToPx(20), dpToPx(20), dpToPx(20), dpToPx(20));

        Button btnBackup = createNextLevelActionButton("Export Backup (JSON)", "#2563EB", "#FFFFFF");
        Button btnRestore = createNextLevelActionButton("Restore Data from Backup", "#475569", "#FFFFFF");
        LinearLayout.LayoutParams resLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dpToPx(44));
        resLp.setMargins(0, dpToPx(8), 0, 0);
        btnRestore.setLayoutParams(resLp);

        btnBackup.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String json = dbHelper.exportJSON();
                if (json != null) {
                    showTextExportDialog(json);
                } else {
                    Toast.makeText(MainActivity.this, "Failed to export data", Toast.LENGTH_SHORT).show();
                }
            }
        });

        btnRestore.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showRestoreDialog();
            }
        });

        backupCard.addView(btnBackup);
        backupCard.addView(btnRestore);
        contentContainer.addView(backupCard);
    }

    // -------------------------------------------------------------
    // DIALOGS & MESSAGING UTILITIES
    // -------------------------------------------------------------
    private void showInvoiceReceiptDialog(final String guestName, final String phone, final String roomNum, final String checkIn, final String checkOut, final int days, final double rate, final double extra, final double advance, final double total, final double balance, final String payMethod) {
        final String hotelName = dbHelper.getSetting("hotel_name", "Grand Palace Hotel");
        final String hotelAddress = dbHelper.getSetting("hotel_address", "City Center");
        final String hotelGst = dbHelper.getSetting("hotel_gst", "GST12345678");

        final StringBuilder invoice = new StringBuilder();
        invoice.append("=====================================\n");
        invoice.append("         ").append(hotelName.toUpperCase()).append("\n");
        invoice.append("   ").append(hotelAddress).append("\n");
        invoice.append("   GSTIN: ").append(hotelGst).append("\n");
        invoice.append("=====================================\n");
        invoice.append("GUEST INVOICE / RECEIPT\n");
        invoice.append("Guest Name : ").append(guestName).append("\n");
        invoice.append("Mobile     : ").append(phone).append("\n");
        invoice.append("Room No    : ").append(roomNum).append("\n");
        invoice.append("Check-In   : ").append(checkIn).append("\n");
        invoice.append("Check-Out  : ").append(checkOut).append("\n");
        invoice.append("Duration   : ").append(days).append(" Night(s)\n");
        invoice.append("-------------------------------------\n");
        invoice.append("Room Charge (").append(days).append(" x ").append(currencySymbol).append(rate).append("): ").append(currencySymbol).append(days * rate).append("\n");
        invoice.append("Extra Services         : ").append(currencySymbol).append(extra).append("\n");
        invoice.append("-------------------------------------\n");
        invoice.append("Total Bill Amount      : ").append(currencySymbol).append(total).append("\n");
        invoice.append("Advance Paid           : -").append(currencySymbol).append(advance).append("\n");
        invoice.append("Net Balance Paid       : ").append(currencySymbol).append(balance <= 0 ? (total - advance) : balance).append("\n");
        invoice.append("Payment Mode           : ").append(payMethod).append("\n");
        invoice.append("=====================================\n");
        invoice.append("Thank you for staying with us!\n");

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Check-Out Receipt Created");

        TextView tvInvoice = new TextView(this);
        tvInvoice.setText(invoice.toString());
        tvInvoice.setTypeface(Typeface.MONOSPACE);
        tvInvoice.setPadding(dpToPx(20), dpToPx(20), dpToPx(20), dpToPx(20));

        builder.setView(tvInvoice);
        builder.setPositiveButton("Share Receipt", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                Intent shareIntent = new Intent(Intent.ACTION_SEND);
                shareIntent.setType("text/plain");
                shareIntent.putExtra(Intent.EXTRA_TEXT, invoice.toString());
                startActivity(Intent.createChooser(shareIntent, "Share Receipt Via"));
                showDashboardView();
            }
        });

        builder.setNegativeButton("Close", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                showDashboardView();
            }
        });
        builder.show();
    }

    private void showWhatsAppConfirmationDialog(final String phone, final String name, final String roomNum, final String date) {
        final String msg = "Dear " + name + ",\nWelcome to " + dbHelper.getSetting("hotel_name", "Smart Hotel") + "! Your check-in for Room " + roomNum + " on " + date + " is confirmed. Wish you a pleasant stay!";

        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setTitle("Send WhatsApp Confirmation?");
        b.setMessage("Dispatch welcome notification to guest (" + phone + ")?");
        b.setPositiveButton("Send WhatsApp", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                try {
                    Intent i = new Intent(Intent.ACTION_VIEW);
                    String url = "https://api.whatsapp.com/send?phone=" + phone + "&text=" + URLEncoder.encode(msg, "UTF-8");
                    i.setData(Uri.parse(url));
                    startActivity(i);
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this, "WhatsApp not installed.", Toast.LENGTH_SHORT).show();
                }
            }
        });
        b.setNegativeButton("Skip", null);
        b.show();
    }

    private void showTextExportDialog(final String jsonText) {
        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setTitle("Backup Output");
        EditText et = new EditText(this);
        et.setText(jsonText);
        b.setView(et);
        b.setPositiveButton("Share", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                Intent sendIntent = new Intent(Intent.ACTION_SEND);
                sendIntent.setType("text/plain");
                sendIntent.putExtra(Intent.EXTRA_TEXT, jsonText);
                startActivity(Intent.createChooser(sendIntent, "Share Backup File"));
            }
        });
        b.setNegativeButton("Close", null);
        b.show();
    }

    private void showRestoreDialog() {
        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setTitle("Restore Data from Backup");
        final EditText et = createFormInput("Paste Backup JSON here...");
        b.setView(et);
        b.setPositiveButton("Restore Now", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                String input = et.getText().toString().trim();
                if (!TextUtils.isEmpty(input)) {
                    if (dbHelper.restoreJSON(input)) {
                        Toast.makeText(MainActivity.this, "Database Restored Successfully!", Toast.LENGTH_SHORT).show();
                        showDashboardView();
                    } else {
                        Toast.makeText(MainActivity.this, "Invalid Backup Format!", Toast.LENGTH_SHORT).show();
                    }
                }
            }
        });
        b.setNegativeButton("Cancel", null);
        b.show();
    }

    // -------------------------------------------------------------
    // UI BUILDER COMPONENT HELPERS
    // -------------------------------------------------------------
    private TextView createSectionHeader(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(16);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextColor(Color.parseColor("#0F172A"));
        tv.setPadding(0, dpToPx(16), 0, dpToPx(12));
        return tv;
    }

    private TextView createFormLabel(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(12);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextColor(Color.parseColor("#475569"));
        tv.setPadding(0, dpToPx(8), 0, dpToPx(4));
        return tv;
    }

    private EditText createFormInput(String hint) {
        EditText et = new EditText(this);
        et.setHint(hint);
        et.setHintTextColor(Color.parseColor("#94A3B8"));
        et.setTextSize(14);
        et.setTextColor(Color.parseColor("#0F172A"));
        et.setBackground(createCardDrawable(Color.parseColor("#F8FAFC"), Color.parseColor("#CBD5E1"), 8));
        et.setPadding(dpToPx(14), dpToPx(12), dpToPx(14), dpToPx(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dpToPx(8));
        et.setLayoutParams(lp);
        return et;
    }

    private LinearLayout createHorizontalRow() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return row;
    }

    private View createNextLevelMetricCard(String label, String value, String subtext, String themeColorHex, String bgPillHex) {
        LinearLayout card = new LinearLayout(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        lp.setMargins(dpToPx(4), dpToPx(4), dpToPx(4), dpToPx(4));
        card.setLayoutParams(lp);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(createCardDrawable(Color.WHITE, Color.parseColor("#E2E8F0"), 14));
        card.setPadding(dpToPx(16), dpToPx(16), dpToPx(16), dpToPx(16));

        TextView tvVal = new TextView(this);
        tvVal.setText(value);
        tvVal.setTextSize(22);
        tvVal.setTypeface(null, Typeface.BOLD);
        tvVal.setTextColor(Color.parseColor(themeColorHex));

        TextView tvLbl = new TextView(this);
        tvLbl.setText(label);
        tvLbl.setTextSize(13);
        tvLbl.setTypeface(null, Typeface.BOLD);
        tvLbl.setTextColor(Color.parseColor("#0F172A"));

        TextView tvSub = new TextView(this);
        tvSub.setText(subtext);
        tvSub.setTextSize(11);
        tvSub.setTextColor(Color.parseColor("#64748B"));
        tvSub.setPadding(0, dpToPx(2), 0, 0);

        card.addView(tvVal);
        card.addView(tvLbl);
        card.addView(tvSub);
        return card;
    }

    private View createSubMetricCard(String label, String value, String colorHex) {
        LinearLayout card = new LinearLayout(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        lp.setMargins(dpToPx(4), dpToPx(4), dpToPx(4), dpToPx(4));
        card.setLayoutParams(lp);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(createCardDrawable(Color.WHITE, Color.parseColor("#E2E8F0"), 12));
        card.setPadding(dpToPx(14), dpToPx(12), dpToPx(14), dpToPx(12));

        TextView tvVal = new TextView(this);
        tvVal.setText(value);
        tvVal.setTextSize(18);
        tvVal.setTypeface(null, Typeface.BOLD);
        tvVal.setTextColor(Color.parseColor(colorHex));

        TextView tvLbl = new TextView(this);
        tvLbl.setText(label);
        tvLbl.setTextSize(12);
        tvLbl.setTextColor(Color.parseColor("#64748B"));

        card.addView(tvVal);
        card.addView(tvLbl);
        return card;
    }

    private Button createNextLevelActionButton(String text, String bgHex, String textHex) {
        Button btn = new Button(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dpToPx(44), 1);
        lp.setMargins(dpToPx(4), dpToPx(4), dpToPx(4), dpToPx(4));
        btn.setLayoutParams(lp);
        btn.setText(text);
        btn.setTextSize(12);
        btn.setTypeface(null, Typeface.BOLD);
        btn.setBackground(createPillDrawable(Color.parseColor(bgHex), 8));
        btn.setTextColor(Color.parseColor(textHex));
        return btn;
    }

    private View createBookingListItem(int id, String roomNum, String name, String phone, String date, String status) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setBackground(createCardDrawable(Color.WHITE, Color.parseColor("#E2E8F0"), 10));
        row.setPadding(dpToPx(14), dpToPx(12), dpToPx(14), dpToPx(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dpToPx(8));
        row.setLayoutParams(lp);
        row.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        left.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        TextView tvTitle = new TextView(this);
        tvTitle.setText("Room " + roomNum + " • " + name);
        tvTitle.setTextSize(14);
        tvTitle.setTypeface(null, Typeface.BOLD);
        tvTitle.setTextColor(Color.parseColor("#0F172A"));

        TextView tvSub = new TextView(this);
        tvSub.setText(phone + " | " + date);
        tvSub.setTextSize(11);
        tvSub.setTextColor(Color.parseColor("#64748B"));

        left.addView(tvTitle);
        left.addView(tvSub);

        TextView tvBadge = new TextView(this);
        tvBadge.setText(status);
        tvBadge.setTextSize(11);
        tvBadge.setTypeface(null, Typeface.BOLD);
        tvBadge.setPadding(dpToPx(10), dpToPx(4), dpToPx(10), dpToPx(4));

        if (status.equalsIgnoreCase("CheckedIn")) {
            tvBadge.setTextColor(Color.parseColor("#059669"));
            tvBadge.setBackground(createPillDrawable(Color.parseColor("#D1FAE5"), 10));
        } else {
            tvBadge.setTextColor(Color.parseColor("#64748B"));
            tvBadge.setBackground(createPillDrawable(Color.parseColor("#F1F5F9"), 10));
        }

        row.addView(left);
        row.addView(tvBadge);

        return row;
    }

    private TextView createEmptyStateText(String msg) {
        TextView tv = new TextView(this);
        tv.setText(msg);
        tv.setPadding(dpToPx(16), dpToPx(32), dpToPx(16), dpToPx(32));
        tv.setGravity(Gravity.CENTER);
        tv.setTextSize(13);
        tv.setTextColor(Color.parseColor("#64748B"));
        return tv;
    }
}