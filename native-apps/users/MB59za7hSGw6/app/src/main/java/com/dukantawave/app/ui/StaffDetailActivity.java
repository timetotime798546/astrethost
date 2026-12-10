package com.dukantawave.app.ui;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.DialogInterface;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.TextView;

import com.dukantawave.app.R;
import com.dukantawave.app.api.WorkerApiClient;
import com.dukantawave.app.db.ShopRepository;
import com.dukantawave.app.model.Staff;
import com.dukantawave.app.model.StaffPayment;
import com.dukantawave.app.util.FormatUtils;

import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class StaffDetailActivity extends BaseActivity {

    public static final String EXTRA_STAFF_ID = "extra_staff_id";

    private long staffId;
    private Staff staff;

    private TextView tvHeaderName, tvCode, tvStatusBadge, tvMeta, tvPayCount, tvTotalPaid;
    private Button btnToggleStatus;
    private LinearLayout layoutPaymentHistory;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isStaffSession()) {
            showToast(t("केवल एडमिन अनुमति है", "Admin access only"));
            finish();
            return;
        }
        setContentView(R.layout.activity_staff_detail);

        staffId = getIntent().getLongExtra(EXTRA_STAFF_ID, 0);
        if (staffId <= 0) {
            finish();
            return;
        }

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        tvHeaderName = findViewById(R.id.tvStaffDetailHeaderName);
        tvCode = findViewById(R.id.tvStaffDetailCode);
        tvStatusBadge = findViewById(R.id.tvStaffDetailStatusBadge);
        tvMeta = findViewById(R.id.tvStaffDetailMeta);
        tvPayCount = findViewById(R.id.tvStaffDetailPayCount);
        tvTotalPaid = findViewById(R.id.tvStaffDetailTotalPaid);
        btnToggleStatus = findViewById(R.id.btnToggleStaffStatus);
        layoutPaymentHistory = findViewById(R.id.layoutStaffPaymentHistory);

        ((TextView) findViewById(R.id.lblStaffDetailPayCount)).setText(t("भुगतान संख्या", "Payments"));
        ((TextView) findViewById(R.id.lblStaffDetailTotalPaid)).setText(t("कुल भुगतान", "Total Paid"));
        ((TextView) findViewById(R.id.lblStaffPaymentsHeader)).setText(t("स्टाफ भुगतान इतिहास", "Staff Payments"));

        Button btnEditTop = findViewById(R.id.btnEditStaffTop);
        btnEditTop.setText(t("संपादित करें", "Edit"));
        btnEditTop.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (staff != null) {
                    StaffListActivity.showStaffFormDialog(StaffDetailActivity.this, staff, new Runnable() {
                        @Override
                        public void run() {
                            refreshStaff();
                        }
                    });
                }
            }
        });

        btnToggleStatus.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (staff == null) return;
                final String nextStatus = staff.isActive() ? Staff.STATUS_INACTIVE : Staff.STATUS_ACTIVE;
                staff.setStatus(nextStatus);
                repo.updateStaffStatus(staffId, nextStatus);
                if (staff.getRemoteId() > 0) {
                    WorkerApiClient.updateStaff(staff.getRemoteId(), staff, "", null);
                }
                refreshStaff();
                showToast(Staff.STATUS_ACTIVE.equals(nextStatus)
                        ? t("स्टाफ सक्रिय किया गया", "Staff marked Active")
                        : t("स्टाफ निष्क्रिय किया गया", "Staff marked Inactive"));
            }
        });

        Button btnCall = findViewById(R.id.btnCallStaff);
        btnCall.setText(t("कॉल करें", "Call"));
        btnCall.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                StaffListActivity.dialStaff(StaffDetailActivity.this, staff);
            }
        });

        Button btnWa = findViewById(R.id.btnWhatsAppStaff);
        btnWa.setText("WhatsApp");
        btnWa.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                StaffListActivity.openWhatsAppForStaff(StaffDetailActivity.this, staff);
            }
        });

        Button btnRemove = findViewById(R.id.btnRemoveStaff);
        btnRemove.setText(t("हटाएं", "Remove"));
        btnRemove.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (staff == null) return;
                confirmAction(
                        t("स्टाफ हटाएं?", "Remove Staff?"),
                        t("क्या आप " + staff.getName() + " को और उनके भुगतान रिकॉर्ड को हटाना चाहते हैं?",
                                "Are you sure you want to remove " + staff.getName() + " and all their payment entries?"),
                        new Runnable() {
                            @Override
                            public void run() {
                                if (staff.getRemoteId() > 0) {
                                    WorkerApiClient.deleteStaff(staff.getRemoteId(), new WorkerApiClient.ApiCallback() {
                                        @Override
                                        public void onComplete(WorkerApiClient.ApiResult result) {
                                            if (result.success || result.networkError) {
                                                repo.deleteStaff(staffId);
                                                showToast(t("स्टाफ हटाया गया", "Staff removed"));
                                                finish();
                                            } else {
                                                showToast(result.errorMessage.length() > 0
                                                        ? result.errorMessage
                                                        : t("स्टाफ हटाने में त्रुटि", "Failed to remove staff"));
                                            }
                                        }
                                    });
                                } else {
                                    repo.deleteStaff(staffId);
                                    showToast(t("स्टाफ हटाया गया", "Staff removed"));
                                    finish();
                                }
                            }
                        });
            }
        });

        Button btnAddPayment = findViewById(R.id.btnAddStaffPayment);
        btnAddPayment.setText(t("+ भुगतान दर्ज करें (Cash / Online)", "+ Record Payment (Cash / Online)"));
        btnAddPayment.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showRecordPaymentDialog();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!isFinishing()) {
            refreshStaff();
        }
    }

    private void refreshStaff() {
        staff = repo.getStaffById(staffId);
        if (staff == null) {
            finish();
            return;
        }
        String sym = appSettings.currencySymbol;
        tvHeaderName.setText(staff.getName());
        tvCode.setText(staff.getStaffCode().length() > 0 ? staff.getStaffCode() : ("#" + staff.getId()));

        boolean active = staff.isActive();
        tvStatusBadge.setText(active ? t("सक्रिय (Active)", "Active") : t("निष्क्रिय (Inactive)", "Inactive"));
        tvStatusBadge.setBackgroundResource(active ? R.drawable.bg_badge_green : R.drawable.bg_badge_red);
        tvStatusBadge.setTextColor(getResources().getColor(active ? R.color.jama_green : R.color.udhar_red));

        btnToggleStatus.setText(active ? t("निष्क्रिय करें", "Set Inactive") : t("सक्रिय करें", "Set Active"));

        StringBuilder meta = new StringBuilder();
        if (staff.getLoginId().length() > 0) {
            meta.append(t("लॉगिन ID: ", "Login ID: ")).append(staff.getLoginId()).append("\n");
        }
        if (staff.getMobile().length() > 0) {
            meta.append(t("मोबाइल: ", "Mobile: ")).append(staff.getMobile()).append("\n");
        }
        if (staff.getEmail().length() > 0) {
            meta.append(t("ईमेल: ", "Email: ")).append(staff.getEmail()).append("\n");
        }
        if (staff.getNotes().length() > 0) {
            meta.append(t("नोट: ", "Notes: ")).append(staff.getNotes());
        }
        String metaStr = meta.toString().trim();
        tvMeta.setText(metaStr.length() > 0 ? metaStr : t("मोबाइल या ईमेल जोड़ने के लिए 'संपादित करें' दबाएं", "Tap Edit to add mobile or email"));

        tvPayCount.setText(String.valueOf(staff.getPaymentCount()));
        tvTotalPaid.setText(FormatUtils.formatCurrency(sym, staff.getTotalPaid()));

        renderPayments();
    }

    private void renderPayments() {
        layoutPaymentHistory.removeAllViews();
        List<StaffPayment> payments = repo.getStaffPayments(staffId);
        if (payments.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText(t("अभी कोई भुगतान दर्ज नहीं है", "No staff payments recorded yet"));
            empty.setTextColor(getResources().getColor(R.color.text_muted));
            empty.setPadding(0, 16, 0, 16);
            layoutPaymentHistory.addView(empty);
            return;
        }

        float density = getResources().getDisplayMetrics().density;
        int pad = Math.round(12 * density);
        int gap = Math.round(8 * density);
        String sym = appSettings.currencySymbol;

        for (int i = 0; i < payments.size(); i++) {
            final StaffPayment sp = payments.get(i);

            LinearLayout card = new LinearLayout(this);
            card.setBackgroundResource(R.drawable.bg_card);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(pad, pad, pad, pad);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = gap;
            card.setLayoutParams(lp);

            LinearLayout left = new LinearLayout(this);
            left.setOrientation(LinearLayout.VERTICAL);
            left.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView tvAmt = new TextView(this);
            tvAmt.setText(FormatUtils.formatCurrency(sym, sp.getAmount()));
            tvAmt.setFontFeatureSettings("tnum");
            tvAmt.setTextSize(15.5f);
            tvAmt.setTypeface(null, Typeface.BOLD);
            tvAmt.setTextColor(getResources().getColor(R.color.text_primary));

            TextView tvDateNote = new TextView(this);
            tvDateNote.setText(sp.getPaymentDate() + (sp.getNote().length() > 0 ? "  ·  " + sp.getNote() : ""));
            tvDateNote.setTextSize(12);
            tvDateNote.setTextColor(getResources().getColor(R.color.text_secondary));

            left.addView(tvAmt);
            left.addView(tvDateNote);

            TextView tvModeBadge = new TextView(this);
            boolean isOnline = sp.isOnline();
            tvModeBadge.setText(isOnline ? t("ऑनलाइन (Online)", "Online") : t("नकद (Cash)", "Cash"));
            tvModeBadge.setBackgroundResource(isOnline ? R.drawable.bg_badge_blue : R.drawable.bg_badge_green);
            tvModeBadge.setTextColor(getResources().getColor(isOnline ? R.color.slate_blue : R.color.jama_green));
            tvModeBadge.setTextSize(11.5f);
            tvModeBadge.setTypeface(null, Typeface.BOLD);
            tvModeBadge.setPadding(Math.round(10 * density), Math.round(4 * density),
                    Math.round(10 * density), Math.round(4 * density));

            card.addView(left);
            card.addView(tvModeBadge);

            card.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    confirmAction(
                            t("भुगतान प्रविष्टि हटाएं?", "Delete Payment Entry?"),
                            FormatUtils.formatCurrency(appSettings.currencySymbol, sp.getAmount())
                                    + " (" + sp.getPaymentMode() + ") · " + sp.getPaymentDate(),
                            new Runnable() {
                                @Override
                                public void run() {
                                    repo.deleteStaffPayment(sp.getId());
                                    refreshStaff();
                                    showToast(t("भुगतान प्रविष्टि हटाई गई", "Payment deleted"));
                                }
                            });
                }
            });

            layoutPaymentHistory.addView(card);
        }
    }

    private void showRecordPaymentDialog() {
        if (staff == null) return;
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_staff_payment, null);

        ((TextView) view.findViewById(R.id.lblStaffPayAmt)).setText(t("राशि (₹) *", "Amount (₹) *"));
        ((TextView) view.findViewById(R.id.lblStaffPayMode)).setText(t("भुगतान माध्यम *", "Payment Mode *"));
        ((TextView) view.findViewById(R.id.lblStaffPayDate)).setText(t("तारीख", "Date"));
        ((TextView) view.findViewById(R.id.lblStaffPayNote)).setText(t("नोट (वैकल्पिक)", "Note (Optional)"));

        final EditText etAmt = view.findViewById(R.id.etStaffPayAmt);
        final RadioButton rbCash = view.findViewById(R.id.rbStaffPayCash);
        final RadioButton rbOnline = view.findViewById(R.id.rbStaffPayOnline);
        final Button btnDate = view.findViewById(R.id.btnStaffPayDate);
        final EditText etNote = view.findViewById(R.id.etStaffPayNote);

        rbCash.setText(t("नकद (Cash)", "Cash"));
        rbOnline.setText(t("ऑनलाइन (Online)", "Online"));
        rbCash.setChecked(true);
        etNote.setHint(t("वेतन / एडवांस / बोनस (वैकल्पिक)", "Salary / Advance / Bonus (Optional)"));

        final String[] chosenDate = new String[]{ShopRepository.todayIso()};
        btnDate.setText(chosenDate[0]);
        btnDate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Calendar c = Calendar.getInstance();
                new DatePickerDialog(StaffDetailActivity.this, new DatePickerDialog.OnDateSetListener() {
                    @Override
                    public void onDateSet(DatePicker view, int year, int month, int dayOfMonth) {
                        chosenDate[0] = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth);
                        btnDate.setText(chosenDate[0]);
                    }
                }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
            }
        });

        final AlertDialog dlg = new AlertDialog.Builder(this)
                .setTitle(t("स्टाफ भुगतान जोड़ें", "Add Staff Payment"))
                .setView(view)
                .setPositiveButton(t("सहेजें", "Save"), null)
                .setNegativeButton(t("रद्द करें", "Cancel"), null)
                .create();
        dlg.show();

        dlg.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                double amt = FormatUtils.parseDouble(etAmt.getText().toString(), 0);
                if (amt <= 0) {
                    etAmt.setError(t("सही राशि दर्ज करें", "Enter valid amount"));
                    etAmt.requestFocus();
                    return;
                }
                String mode = rbOnline.isChecked() ? StaffPayment.MODE_ONLINE : StaffPayment.MODE_CASH;
                String noteText = etNote.getText().toString().trim();
                repo.addStaffPayment(staffId, amt, mode, chosenDate[0], noteText);
                if (staff.getRemoteId() > 0) {
                    WorkerApiClient.recordStaffPayment(staff.getRemoteId(), amt, mode, chosenDate[0], noteText, null);
                }
                dlg.dismiss();
                refreshStaff();
                showToast(t("भुगतान सहेजा गया", "Payment recorded"));
            }
        });
    }
}
