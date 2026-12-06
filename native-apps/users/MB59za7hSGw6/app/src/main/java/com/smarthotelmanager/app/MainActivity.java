package com.smarthotelmanager.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        dbHelper = new DatabaseHelper(this);

        contentContainer = (LinearLayout) findViewById(R.id.contentContainer);
        tvHeaderHotelName = (TextView) findViewById(R.id.tvHeaderHotelName);
        btnQuickCheckIn = (Button) findViewById(R.id.btnQuickCheckIn);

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
        int activeColor = Color.parseColor("#1A365D");
        int inactiveColor = Color.parseColor("#718096");

        navDashboard.setTextColor(tabName.equals("Dashboard") ? activeColor : inactiveColor);
        navRooms.setTextColor(tabName.equals("Rooms") ? activeColor : inactiveColor);
        navCheckIn.setTextColor(tabName.equals("CheckIn") ? activeColor : inactiveColor);
        navCheckOut.setTextColor(tabName.equals("CheckOut") ? activeColor : inactiveColor);
        navCustomers.setTextColor(tabName.equals("Customers") ? activeColor : inactiveColor);
        navStaff.setTextColor(tabName.equals("Staff") ? activeColor : inactiveColor);
        navReports.setTextColor(tabName.equals("Reports") ? activeColor : inactiveColor);
        navSettings.setTextColor(tabName.equals("Settings") ? activeColor : inactiveColor);
    }

    // -------------------------------------------------------------
    // 1. DASHBOARD VIEW
    // -------------------------------------------------------------
    private void showDashboardView() {
        highlightTab("Dashboard");
        contentContainer.removeAllViews();

        int totalRooms = dbHelper.getCount("rooms", null);
        int availableRooms = dbHelper.getCount("rooms", "status = 'Available'");
        int occupiedRooms = dbHelper.getCount("rooms", "status = 'Occupied'");
        int todayCheckIns = dbHelper.getTodayCheckInsCount();
        int todayCheckOuts = dbHelper.getTodayCheckOutsCount();
        double todayRevenue = dbHelper.getTodayRevenue();

        // Title
        contentContainer.addView(createSectionHeader("Hotel Dashboard Overview"));

        // Metric Grid Row 1
        LinearLayout row1 = createHorizontalRow();
        row1.addView(createMetricCard("Total Rooms", String.valueOf(totalRooms), "#2B6CB0"));
        row1.addView(createMetricCard("Available Rooms", String.valueOf(availableRooms), "#2F855A"));
        contentContainer.addView(row1);

        // Metric Grid Row 2
        LinearLayout row2 = createHorizontalRow();
        row2.addView(createMetricCard("Occupied Rooms", String.valueOf(occupiedRooms), "#C53030"));
        row2.addView(createMetricCard("Today Check-Ins", String.valueOf(todayCheckIns), "#DD6B20"));
        contentContainer.addView(row2);

        // Metric Grid Row 3
        LinearLayout row3 = createHorizontalRow();
        row3.addView(createMetricCard("Today Check-Outs", String.valueOf(todayCheckOuts), "#805AD5"));
        row3.addView(createMetricCard("Today's Revenue", currencySymbol + String.format(Locale.getDefault(), "%.2f", todayRevenue), "#2B6CB0"));
        contentContainer.addView(row3);

        // Quick Actions Section
        contentContainer.addView(createSectionHeader("Quick Operations"));

        LinearLayout actionsRow = createHorizontalRow();
        Button btnAddRoom = createActionButton("Manage Rooms", "#1A365D");
        btnAddRoom.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { showRoomsView(); }
        });
        Button btnNewCheckIn = createActionButton("New Check-In", "#2F855A");
        btnNewCheckIn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { showCheckInView(); }
        });
        actionsRow.addView(btnAddRoom);
        actionsRow.addView(btnNewCheckIn);
        contentContainer.addView(actionsRow);

        // Recent Bookings Summary
        contentContainer.addView(createSectionHeader("Recent Guest Bookings"));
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
                if (count >= 5) break; // Display top 5
            } while (cursor.moveToNext());
            cursor.close();
        } else {
            contentContainer.addView(createEmptyStateText("No active bookings recorded yet."));
        }
    }

    // -------------------------------------------------------------
    // 2. ROOM MANAGEMENT VIEW
    // -------------------------------------------------------------
    private void showRoomsView() {
        highlightTab("Rooms");
        contentContainer.removeAllViews();

        LinearLayout headerRow = createHorizontalRow();
        TextView title = new TextView(this);
        title.setText("Room Management");
        title.setTextSize(18);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(Color.parseColor("#1A365D"));
        title.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        Button btnAddRoom = new Button(this);
        btnAddRoom.setText("+ Add Room");
        btnAddRoom.setBackgroundColor(Color.parseColor("#1A365D"));
        btnAddRoom.setTextColor(Color.WHITE);
        btnAddRoom.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { showAddRoomDialog(null); }
        });

        headerRow.addView(title);
        headerRow.addView(btnAddRoom);
        contentContainer.addView(headerRow);

        Cursor cursor = dbHelper.getAllRooms();
        if (cursor != null && cursor.moveToFirst()) {
            do {
                final int id = cursor.getInt(0);
                final String roomNum = cursor.getString(1);
                final String type = cursor.getString(2);
                final double price = cursor.getDouble(3);
                final String status = cursor.getString(4);

                LinearLayout card = new LinearLayout(this);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setBackgroundColor(Color.WHITE);
                card.setPadding(16, 16, 16, 16);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.setMargins(0, 0, 0, 12);
                card.setLayoutParams(lp);

                TextView tvNum = new TextView(this);
                tvNum.setText("Room " + roomNum + " (" + type + ")");
                tvNum.setTextSize(16);
                tvNum.setTypeface(null, Typeface.BOLD);

                TextView tvPrice = new TextView(this);
                tvPrice.setText("Rate: " + currencySymbol + price + " / day");
                tvPrice.setTextColor(Color.parseColor("#718096"));

                TextView tvStatus = new TextView(this);
                tvStatus.setText("Status: " + status);
                if (status.equals("Available")) tvStatus.setTextColor(Color.parseColor("#2F855A"));
                else if (status.equals("Occupied")) tvStatus.setTextColor(Color.parseColor("#C53030"));
                else tvStatus.setTextColor(Color.parseColor("#DD6B20"));
                tvStatus.setTypeface(null, Typeface.BOLD);

                LinearLayout btnRow = new LinearLayout(this);
                btnRow.setOrientation(LinearLayout.HORIZONTAL);
                btnRow.setPadding(0, 8, 0, 0);

                Button btnEdit = new Button(this);
                btnEdit.setText("Edit");
                btnEdit.setTextSize(12);
                btnEdit.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showEditRoomDialog(id, roomNum, type, price, status);
                    }
                });

                Button btnDelete = new Button(this);
                btnDelete.setText("Delete");
                btnDelete.setTextSize(12);
                btnDelete.setTextColor(Color.RED);
                btnDelete.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (dbHelper.deleteRoom(id)) {
                            Toast.makeText(MainActivity.this, "Room Deleted", Toast.LENGTH_SHORT).show();
                            showRoomsView();
                        }
                    }
                });

                btnRow.addView(btnEdit);
                btnRow.addView(btnDelete);

                card.addView(tvNum);
                card.addView(tvPrice);
                card.addView(tvStatus);
                card.addView(btnRow);

                contentContainer.addView(card);

            } while (cursor.moveToNext());
            cursor.close();
        } else {
            contentContainer.addView(createEmptyStateText("No rooms created yet. Click '+ Add Room' to begin."));
        }
    }

    private void showAddRoomDialog(final String prefillRoomNum) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Add New Room");

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(32, 16, 32, 16);

        final EditText etRoomNum = new EditText(this);
        etRoomNum.setHint("Room Number (e.g. 101)");
        if (prefillRoomNum != null) etRoomNum.setText(prefillRoomNum);

        final EditText etType = new EditText(this);
        etType.setHint("Room Type (e.g. Deluxe Suite)");

        final EditText etPrice = new EditText(this);
        etPrice.setHint("Price per Day (" + currencySymbol + ")");
        etPrice.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);

        layout.addView(etRoomNum);
        layout.addView(etType);
        layout.addView(etPrice);
        builder.setView(layout);

        builder.setPositiveButton("Save", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                String num = etRoomNum.getText().toString().trim();
                String type = etType.getText().toString().trim();
                String priceStr = etPrice.getText().toString().trim();

                if (TextUtils.isEmpty(num) || TextUtils.isEmpty(type) || TextUtils.isEmpty(priceStr)) {
                    Toast.makeText(MainActivity.this, "Please fill all fields", Toast.LENGTH_SHORT).show();
                    return;
                }

                double price = Double.parseDouble(priceStr);
                if (dbHelper.addRoom(num, type, price)) {
                    Toast.makeText(MainActivity.this, "Room Added Successfully", Toast.LENGTH_SHORT).show();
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
        layout.setPadding(32, 16, 32, 16);

        final EditText etRoomNum = new EditText(this);
        etRoomNum.setText(roomNum);

        final EditText etType = new EditText(this);
        etType.setText(type);

        final EditText etPrice = new EditText(this);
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
            contentContainer.addView(createEmptyStateText("No available rooms for Check-In! Please make rooms available or check out existing rooms."));
            return;
        }

        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setBackgroundColor(Color.WHITE);
        form.setPadding(24, 24, 24, 24);

        TextView lblRoom = new TextView(this);
        lblRoom.setText("Select Room:");
        lblRoom.setTypeface(null, Typeface.BOLD);
        final Spinner spinnerRooms = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, roomNumbers);
        spinnerRooms.setAdapter(adapter);

        final EditText etName = new EditText(this);
        etName.setHint("Customer Name");

        final EditText etPhone = new EditText(this);
        etPhone.setHint("Mobile Number");
        etPhone.setInputType(InputType.TYPE_CLASS_PHONE);

        final EditText etIdProof = new EditText(this);
        etIdProof.setHint("ID Proof Details (Aadhaar / Passport / DL)");

        final EditText etAddress = new EditText(this);
        etAddress.setHint("Address / City");

        final EditText etAdvance = new EditText(this);
        etAdvance.setHint("Advance Payment (" + currencySymbol + ")");
        etAdvance.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        etAdvance.setText("0");

        final String todayDate = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date());

        Button btnSubmitCheckIn = new Button(this);
        btnSubmitCheckIn.setText("Confirm Guest Check-In");
        btnSubmitCheckIn.setBackgroundColor(Color.parseColor("#2F855A"));
        btnSubmitCheckIn.setTextColor(Color.WHITE);
        btnSubmitCheckIn.setPadding(0, 16, 0, 16);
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
                    Toast.makeText(MainActivity.this, "Please enter Guest Name & Mobile Number", Toast.LENGTH_SHORT).show();
                    return;
                }

                double advance = 0;
                if (!TextUtils.isEmpty(advanceStr)) {
                    advance = Double.parseDouble(advanceStr);
                }

                long bookingId = dbHelper.checkInCustomer(roomNum, name, phone, idProof, address, todayDate, pricePerDay, advance);
                if (bookingId != -1) {
                    Toast.makeText(MainActivity.this, "Check-In Completed Successfully!", Toast.LENGTH_LONG).show();

                    // Prompt WhatsApp Message
                    showWhatsAppConfirmationDialog(phone, name, roomNum, todayDate);
                    showDashboardView();
                } else {
                    Toast.makeText(MainActivity.this, "Failed to Check-In. Try again.", Toast.LENGTH_SHORT).show();
                }
            }
        });

        form.addView(lblRoom);
        form.addView(spinnerRooms);
        form.addView(etName);
        form.addView(etPhone);
        form.addView(etIdProof);
        form.addView(etAddress);
        form.addView(etAdvance);
        form.addView(btnSubmitCheckIn);

        contentContainer.addView(form);
    }

    // -------------------------------------------------------------
    // 4. CHECK-OUT OPERATION VIEW
    // -------------------------------------------------------------
    private void showCheckOutView() {
        highlightTab("CheckOut");
        contentContainer.removeAllViews();

        contentContainer.addView(createSectionHeader("Guest Check-Out & Billing"));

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

        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setBackgroundColor(Color.WHITE);
        form.setPadding(24, 24, 24, 24);

        TextView lblSelect = new TextView(this);
        lblSelect.setText("Select Occupied Room:");
        lblSelect.setTypeface(null, Typeface.BOLD);

        final Spinner spinnerOccupied = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, occupiedRoomsList);
        spinnerOccupied.setAdapter(adapter);

        Button btnLoadDetails = new Button(this);
        btnLoadDetails.setText("Calculate Final Bill");
        btnLoadDetails.setBackgroundColor(Color.parseColor("#1A365D"));
        btnLoadDetails.setTextColor(Color.WHITE);

        form.addView(lblSelect);
        form.addView(spinnerOccupied);
        form.addView(btnLoadDetails);

        final LinearLayout checkoutDetailsContainer = new LinearLayout(this);
        checkoutDetailsContainer.setOrientation(LinearLayout.VERTICAL);
        checkoutDetailsContainer.setPadding(0, 16, 0, 0);

        form.addView(checkoutDetailsContainer);
        contentContainer.addView(form);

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

        // Dynamic Calculation Inputs
        TextView tvGuestInfo = new TextView(this);
        tvGuestInfo.setText("Guest: " + customerName + "\nPhone: " + customerPhone + "\nCheck-In: " + checkInDate);
        tvGuestInfo.setPadding(0, 0, 0, 12);
        tvGuestInfo.setTypeface(null, Typeface.BOLD);

        final EditText etDays = new EditText(this);
        etDays.setHint("Stay Duration (Days)");
        etDays.setInputType(InputType.TYPE_CLASS_NUMBER);
        etDays.setText("1");

        final EditText etExtraCharges = new EditText(this);
        etExtraCharges.setHint("Extra Services / Food Charges (" + currencySymbol + ")");
        etExtraCharges.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        etExtraCharges.setText("0");

        final Spinner spinnerPaymentMethod = new Spinner(this);
        ArrayAdapter<String> methodAdapter = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, new String[]{"Cash", "UPI / GPay", "Credit Card", "Net Banking"});
        spinnerPaymentMethod.setAdapter(methodAdapter);

        final TextView tvCalculationSummary = new TextView(this);
        tvCalculationSummary.setTextSize(14);
        tvCalculationSummary.setPadding(0, 12, 0, 12);
        tvCalculationSummary.setTypeface(null, Typeface.BOLD);
        tvCalculationSummary.setTextColor(Color.parseColor("#1A365D"));

        // Calculation Engine Method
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

                tvCalculationSummary.setText("Bill Breakdown:\n" +
                        "• Room Charge (" + days + " days @ " + currencySymbol + pricePerDay + "): " + currencySymbol + totalRoomCharge + "\n" +
                        "• Extra Services: " + currencySymbol + extra + "\n" +
                        "• Total Bill Amount: " + currencySymbol + finalTotal + "\n" +
                        "• Advance Paid: -" + currencySymbol + advancePayment + "\n" +
                        "-----------------------------------\n" +
                        "Remaining Payable: " + currencySymbol + String.format(Locale.getDefault(), "%.2f", remainingBalance));
            }
        };

        etDays.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) { updateCalculations.run(); }
        });

        updateCalculations.run(); // Initial Calculation

        Button btnCompleteCheckOut = new Button(this);
        btnCompleteCheckOut.setText("Generate Receipt & Check-Out");
        btnCompleteCheckOut.setBackgroundColor(Color.parseColor("#C53030"));
        btnCompleteCheckOut.setTextColor(Color.WHITE);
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

                    // Generate Printable / Shareable Invoice
                    showInvoiceReceiptDialog(customerName, customerPhone, roomNum, checkInDate, checkoutDateStr, days, pricePerDay, extra, advancePayment, finalTotal, remainingBalance, payMethod);
                }
            }
        });

        container.addView(tvGuestInfo);
        container.addView(createLabel("Stay Duration in Days:"));
        container.addView(etDays);
        container.addView(createLabel("Extra Charges (Food / Laundry):"));
        container.addView(etExtraCharges);
        container.addView(createLabel("Payment Method:"));
        container.addView(spinnerPaymentMethod);
        container.addView(tvCalculationSummary);
        container.addView(btnCompleteCheckOut);
    }

    // -------------------------------------------------------------
    // 5. CUSTOMER MANAGEMENT VIEW
    // -------------------------------------------------------------
    private void showCustomersView() {
        highlightTab("Customers");
        contentContainer.removeAllViews();

        contentContainer.addView(createSectionHeader("Customer History & Directory"));

        Cursor cursor = dbHelper.getAllCustomers();
        if (cursor != null && cursor.moveToFirst()) {
            do {
                String name = cursor.getString(1);
                final String phone = cursor.getString(2);
                String address = cursor.getString(3);
                String idProof = cursor.getString(4);

                LinearLayout card = new LinearLayout(this);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setBackgroundColor(Color.WHITE);
                card.setPadding(16, 16, 16, 16);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.setMargins(0, 0, 0, 12);
                card.setLayoutParams(lp);

                TextView tvName = new TextView(this);
                tvName.setText(name);
                tvName.setTextSize(16);
                tvName.setTypeface(null, Typeface.BOLD);

                TextView tvDetails = new TextView(this);
                tvDetails.setText("Mobile: " + phone + "\nID Proof: " + idProof + "\nAddress: " + address);
                tvDetails.setTextColor(Color.parseColor("#718096"));

                Button btnHistory = new Button(this);
                btnHistory.setText("View Booking History");
                btnHistory.setTextSize(12);
                btnHistory.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showCustomerHistoryDialog(phone);
                    }
                });

                card.addView(tvName);
                card.addView(tvDetails);
                card.addView(btnHistory);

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
        layout.setPadding(32, 16, 32, 16);

        Cursor c = dbHelper.getCustomerBookings(phone);
        if (c != null && c.moveToFirst()) {
            do {
                String room = c.getString(2);
                String checkin = c.getString(7);
                String checkout = c.getString(8);
                double total = c.getDouble(14);
                String status = c.getString(18);

                TextView tv = new TextView(this);
                tv.setText("Room: " + room + " | " + status + "\nCheck-In: " + checkin + "\nCheck-Out: " + checkout + "\nTotal Paid: " + currencySymbol + total + "\n--------------------");
                layout.addView(tv);
            } while (c.moveToNext());
            c.close();
        } else {
            TextView empty = new TextView(this);
            empty.setText("No previous bookings found for this mobile number.");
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
        TextView title = new TextView(this);
        title.setText("Staff Management");
        title.setTextSize(18);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(Color.parseColor("#1A365D"));
        title.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        Button btnAddStaff = new Button(this);
        btnAddStaff.setText("+ Add Staff");
        btnAddStaff.setBackgroundColor(Color.parseColor("#1A365D"));
        btnAddStaff.setTextColor(Color.WHITE);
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
                card.setBackgroundColor(Color.WHITE);
                card.setPadding(16, 16, 16, 16);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.setMargins(0, 0, 0, 12);
                card.setLayoutParams(lp);

                TextView tvName = new TextView(this);
                tvName.setText(name + " (" + role + ")");
                tvName.setTextSize(16);
                tvName.setTypeface(null, Typeface.BOLD);

                TextView tvInfo = new TextView(this);
                tvInfo.setText("Phone: " + phone + "\nMonthly Salary: " + currencySymbol + monthlySalary + "\nPaid this Month: " + currencySymbol + salaryPaid + "\nPending Salary: " + currencySymbol + pending);

                Button btnPay = new Button(this);
                btnPay.setText("Record Salary Payout");
                btnPay.setTextSize(12);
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
            contentContainer.addView(createEmptyStateText("No staff members added yet."));
        }
    }

    private void showAddStaffDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Add Staff Member");

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(32, 16, 32, 16);

        final EditText etName = new EditText(this);
        etName.setHint("Staff Name");

        final EditText etPhone = new EditText(this);
        etPhone.setHint("Mobile Number");

        final EditText etRole = new EditText(this);
        etRole.setHint("Role (e.g. Receptionist, Housekeeping)");

        final EditText etSalary = new EditText(this);
        etSalary.setHint("Monthly Salary (" + currencySymbol + ")");
        etSalary.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);

        layout.addView(etName);
        layout.addView(etPhone);
        layout.addView(etRole);
        layout.addView(etSalary);
        builder.setView(layout);

        builder.setPositiveButton("Save", new DialogInterface.OnClickListener() {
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
                    Toast.makeText(MainActivity.this, "Staff Added", Toast.LENGTH_SHORT).show();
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

        final EditText etAmount = new EditText(this);
        etAmount.setHint("Payout Amount (" + currencySymbol + ")");
        etAmount.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);

        builder.setView(etAmount);
        builder.setPositiveButton("Record", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                String amtStr = etAmount.getText().toString().trim();
                if (!TextUtils.isEmpty(amtStr)) {
                    double amt = Double.parseDouble(amtStr);
                    dbHelper.recordSalaryPayment(staffId, amt);
                    Toast.makeText(MainActivity.this, "Salary Payout Recorded", Toast.LENGTH_SHORT).show();
                    showStaffView();
                }
            }
        });
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    // -------------------------------------------------------------
    // 7. REPORTS VIEW
    // -------------------------------------------------------------
    private void showReportsView() {
        highlightTab("Reports");
        contentContainer.removeAllViews();

        contentContainer.addView(createSectionHeader("Hotel Financial & Booking Reports"));

        double todayRevenue = dbHelper.getTodayRevenue();
        double monthlyRevenue = dbHelper.getMonthlyRevenue();
        int totalBookings = dbHelper.getCount("bookings", null);
        int activeBookings = dbHelper.getCount("bookings", "booking_status = 'CheckedIn'");

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundColor(Color.WHITE);
        card.setPadding(24, 24, 24, 24);

        TextView tvRep = new TextView(this);
        tvRep.setTextSize(15);
        tvRep.setText("• Today's Revenue: " + currencySymbol + String.format(Locale.getDefault(), "%.2f", todayRevenue) + "\n\n" +
                "• Monthly Revenue: " + currencySymbol + String.format(Locale.getDefault(), "%.2f", monthlyRevenue) + "\n\n" +
                "• Lifetime Bookings Processed: " + totalBookings + "\n\n" +
                "• Currently Active Stay Over: " + activeBookings);
        tvRep.setLineSpacing(1.2f, 1.2f);
        card.addView(tvRep);

        contentContainer.addView(card);
    }

    // -------------------------------------------------------------
    // 8. SETTINGS & BACKUP VIEW
    // -------------------------------------------------------------
    private void showSettingsView() {
        highlightTab("Settings");
        contentContainer.removeAllViews();

        contentContainer.addView(createSectionHeader("Hotel Configuration"));

        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setBackgroundColor(Color.WHITE);
        form.setPadding(24, 24, 24, 24);

        final EditText etHotelName = new EditText(this);
        etHotelName.setHint("Hotel Name");
        etHotelName.setText(dbHelper.getSetting("hotel_name", "Grand Palace Hotel"));

        final EditText etAddress = new EditText(this);
        etAddress.setHint("Hotel Address");
        etAddress.setText(dbHelper.getSetting("hotel_address", "City Center"));

        final EditText etPhone = new EditText(this);
        etPhone.setHint("Contact Phone");
        etPhone.setText(dbHelper.getSetting("hotel_phone", "+91 9876543210"));

        final EditText etGst = new EditText(this);
        etGst.setHint("GST / Tax Registration Number");
        etGst.setText(dbHelper.getSetting("hotel_gst", "GST12345678"));

        final EditText etCurrency = new EditText(this);
        etCurrency.setHint("Currency Symbol (e.g. ₹ or $)");
        etCurrency.setText(dbHelper.getSetting("currency", "₹"));

        Button btnSaveSettings = new Button(this);
        btnSaveSettings.setText("Save Configuration");
        btnSaveSettings.setBackgroundColor(Color.parseColor("#1A365D"));
        btnSaveSettings.setTextColor(Color.WHITE);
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

        form.addView(createLabel("Hotel Name:"));
        form.addView(etHotelName);
        form.addView(createLabel("Address:"));
        form.addView(etAddress);
        form.addView(createLabel("Contact Number:"));
        form.addView(etPhone);
        form.addView(createLabel("GST Number:"));
        form.addView(etGst);
        form.addView(createLabel("Currency Symbol:"));
        form.addView(etCurrency);
        form.addView(btnSaveSettings);

        contentContainer.addView(form);

        // Backup & Restore Block
        contentContainer.addView(createSectionHeader("Offline Data Backup & Restore"));
        LinearLayout backupCard = new LinearLayout(this);
        backupCard.setOrientation(LinearLayout.VERTICAL);
        backupCard.setBackgroundColor(Color.WHITE);
        backupCard.setPadding(24, 24, 24, 24);

        Button btnBackup = new Button(this);
        btnBackup.setText("Export Backup Data (JSON)");
        btnBackup.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String json = dbHelper.exportJSON();
                if (json != null) {
                    showTextExportDialog(json);
                } else {
                    Toast.makeText(MainActivity.this, "Failed to create backup", Toast.LENGTH_SHORT).show();
                }
            }
        });

        Button btnRestore = new Button(this);
        btnRestore.setText("Restore Data from JSON");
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
    // BILLING & MESSAGING UTILITIES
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
        invoice.append("Room Charges (").append(days).append(" x ").append(currencySymbol).append(rate).append("): ").append(currencySymbol).append(days * rate).append("\n");
        invoice.append("Extra Services         : ").append(currencySymbol).append(extra).append("\n");
        invoice.append("-------------------------------------\n");
        invoice.append("Total Amount           : ").append(currencySymbol).append(total).append("\n");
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
        tvInvoice.setPadding(24, 24, 24, 24);

        builder.setView(tvInvoice);
        builder.setPositiveButton("Share Invoice", new DialogInterface.OnClickListener() {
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
        b.setTitle("Send Booking Confirmation?");
        b.setMessage("Send WhatsApp confirmation message to guest (" + phone + ")?");
        b.setPositiveButton("Send WhatsApp", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                try {
                    Intent i = new Intent(Intent.ACTION_VIEW);
                    String url = "https://api.whatsapp.com/send?phone=" + phone + "&text=" + URLEncoder.encode(msg, "UTF-8");
                    i.setData(Uri.parse(url));
                    startActivity(i);
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this, "WhatsApp not installed. Directing to text share.", Toast.LENGTH_SHORT).show();
                }
            }
        });
        b.setNegativeButton("Skip", null);
        b.show();
    }

    private void showTextExportDialog(final String jsonText) {
        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setTitle("Backup JSON Output");
        EditText et = new EditText(this);
        et.setText(jsonText);
        b.setView(et);
        b.setPositiveButton("Copy / Share", new DialogInterface.OnClickListener() {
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
        final EditText et = new EditText(this);
        et.setHint("Paste JSON Backup content here...");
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
    // UI BUILDER HELPERS
    // -------------------------------------------------------------
    private TextView createSectionHeader(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(16);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextColor(Color.parseColor("#1A365D"));
        tv.setPadding(0, 16, 0, 12);
        return tv;
    }

    private TextView createLabel(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(12);
        tv.setTextColor(Color.parseColor("#718096"));
        tv.setPadding(0, 8, 0, 2);
        return tv;
    }

    private LinearLayout createHorizontalRow() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return row;
    }

    private View createMetricCard(String label, String value, String colorHex) {
        LinearLayout card = new LinearLayout(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        lp.setMargins(4, 4, 4, 4);
        card.setLayoutParams(lp);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundColor(Color.WHITE);
        card.setPadding(16, 16, 16, 16);

        TextView tvVal = new TextView(this);
        tvVal.setText(value);
        tvVal.setTextSize(20);
        tvVal.setTypeface(null, Typeface.BOLD);
        tvVal.setTextColor(Color.parseColor(colorHex));

        TextView tvLbl = new TextView(this);
        tvLbl.setText(label);
        tvLbl.setTextSize(12);
        tvLbl.setTextColor(Color.parseColor("#718096"));

        card.addView(tvVal);
        card.addView(tvLbl);
        return card;
    }

    private Button createActionButton(String text, String colorHex) {
        Button btn = new Button(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        lp.setMargins(4, 4, 4, 4);
        btn.setLayoutParams(lp);
        btn.setText(text);
        btn.setBackgroundColor(Color.parseColor(colorHex));
        btn.setTextColor(Color.WHITE);
        return btn;
    }

    private View createBookingListItem(int id, String roomNum, String name, String phone, String date, String status) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setBackgroundColor(Color.WHITE);
        row.setPadding(16, 12, 16, 12);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, 8);
        row.setLayoutParams(lp);
        row.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        left.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        TextView tvTitle = new TextView(this);
        tvTitle.setText("Room " + roomNum + " - " + name);
        tvTitle.setTypeface(null, Typeface.BOLD);

        TextView tvSub = new TextView(this);
        tvSub.setText(phone + " | " + date);
        tvSub.setTextSize(11);
        tvSub.setTextColor(Color.parseColor("#718096"));

        left.addView(tvTitle);
        left.addView(tvSub);

        TextView tvBadge = new TextView(this);
        tvBadge.setText(status);
        tvBadge.setTextSize(11);
        tvBadge.setTypeface(null, Typeface.BOLD);
        tvBadge.setPadding(8, 4, 8, 4);
        if (status.equalsIgnoreCase("CheckedIn")) {
            tvBadge.setTextColor(Color.parseColor("#2F855A"));
        } else {
            tvBadge.setTextColor(Color.parseColor("#718096"));
        }

        row.addView(left);
        row.addView(tvBadge);

        return row;
    }

    private TextView createEmptyStateText(String msg) {
        TextView tv = new TextView(this);
        tv.setText(msg);
        tv.setPadding(16, 32, 16, 32);
        tv.setGravity(Gravity.CENTER);
        tv.setTextColor(Color.parseColor("#718096"));
        return tv;
    }
}