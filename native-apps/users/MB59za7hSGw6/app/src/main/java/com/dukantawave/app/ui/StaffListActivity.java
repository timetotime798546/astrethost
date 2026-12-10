package com.dukantawave.app.ui;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.RadioButton;
import android.widget.TextView;

import com.dukantawave.app.R;
import com.dukantawave.app.api.WorkerApiClient;
import com.dukantawave.app.model.AuthSession;
import com.dukantawave.app.model.ModuleSetting;
import com.dukantawave.app.model.Staff;
import com.dukantawave.app.util.FormatUtils;
import com.dukantawave.app.util.WhatsAppHelper;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class StaffListActivity extends BaseActivity {

    private EditText etSearch;
    private Button btnFilterAll, btnFilterActive, btnFilterInactive;
    private TextView tvSummaryTotal, tvSummaryActive, tvSummaryPaid, tvEmpty;
    private ListView lvStaff;

    private String statusFilter = "ALL";
    private final List<Staff> staffList = new ArrayList<Staff>();
    private StaffAdapter adapter;
    private int remoteTotalMembers = -1;
    private int remoteMaxMembers = WorkerApiClient.MAX_STAFF_MEMBERS;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isStaffSession()) {
            showToast(t("केवल एडमिन अनुमति है", "Admin access only"));
            finish();
            return;
        }
        setContentView(R.layout.activity_staff_list);

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        ModuleSetting mod = repo.getModule(ModuleSetting.MOD_STAFF);
        TextView tvTitle = findViewById(R.id.tvStaffListTitle);
        tvTitle.setText(mod != null ? mod.getDisplayLabel(isHindi) : t("स्टाफ (Staff)", "Staff"));

        Button btnAdd = findViewById(R.id.btnAddStaff);
        btnAdd.setText(t("+ स्टाफ जोड़ें", "+ Add Staff"));
        btnAdd.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int count = remoteTotalMembers >= 0
                        ? Math.max(remoteTotalMembers, repo.getStaffCount())
                        : repo.getStaffCount();
                if (count >= remoteMaxMembers) {
                    showStaffLimitReachedDialog(StaffListActivity.this);
                    return;
                }
                showStaffFormDialog(StaffListActivity.this, null, new Runnable() {
                    @Override
                    public void run() {
                        loadStaff();
                        syncStaffFromWorker();
                    }
                });
            }
        });

        etSearch = findViewById(R.id.etStaffSearch);
        etSearch.setHint(t("नाम, स्टाफ ID, मोबाइल या ईमेल खोजें...", "Search Staff Name, ID, Mobile, Email..."));
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                loadStaff();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        btnFilterAll = findViewById(R.id.btnStaffFilterAll);
        btnFilterActive = findViewById(R.id.btnStaffFilterActive);
        btnFilterInactive = findViewById(R.id.btnStaffFilterInactive);
        btnFilterAll.setText(t("सभी", "All"));
        btnFilterActive.setText(t("सक्रिय (Active)", "Active"));
        btnFilterInactive.setText(t("निष्क्रिय (Inactive)", "Inactive"));

        btnFilterAll.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                statusFilter = "ALL";
                updateFilterButtons();
                loadStaff();
            }
        });
        btnFilterActive.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                statusFilter = Staff.STATUS_ACTIVE;
                updateFilterButtons();
                loadStaff();
            }
        });
        btnFilterInactive.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                statusFilter = Staff.STATUS_INACTIVE;
                updateFilterButtons();
                loadStaff();
            }
        });

        ((TextView) findViewById(R.id.lblStaffSummaryTotal)).setText(t("कुल स्टाफ", "Total Staff"));
        ((TextView) findViewById(R.id.lblStaffSummaryActive)).setText(t("सक्रिय", "Active"));
        ((TextView) findViewById(R.id.lblStaffSummaryPaid)).setText(t("कुल भुगतान", "Total Paid"));

        tvSummaryTotal = findViewById(R.id.tvStaffSummaryTotal);
        tvSummaryActive = findViewById(R.id.tvStaffSummaryActive);
        tvSummaryPaid = findViewById(R.id.tvStaffSummaryPaid);

        tvEmpty = findViewById(R.id.tvStaffEmpty);
        tvEmpty.setText(t("अभी कोई स्टाफ नहीं जुड़ा है। शुरू करने के लिए '+ स्टाफ जोड़ें' दबाएं।",
                "No staff added yet. Tap '+ Add Staff' to create a profile."));

        lvStaff = findViewById(R.id.lvStaff);
        adapter = new StaffAdapter();
        lvStaff.setAdapter(adapter);
        lvStaff.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                Staff s = staffList.get(position);
                Intent i = new Intent(StaffListActivity.this, StaffDetailActivity.class);
                i.putExtra(StaffDetailActivity.EXTRA_STAFF_ID, s.getId());
                startActivity(i);
            }
        });

        updateFilterButtons();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!isFinishing()) {
            loadStaff();
            syncStaffFromWorker();
        }
    }

    private void syncStaffFromWorker() {
        WorkerApiClient.fetchStaff(new WorkerApiClient.StaffListCallback() {
            @Override
            public void onComplete(WorkerApiClient.StaffListResponse response) {
                if (isFinishing() || !response.success) return;
                remoteTotalMembers = response.totalMembers;
                remoteMaxMembers = response.maxMembers > 0 ? response.maxMembers : WorkerApiClient.MAX_STAFF_MEMBERS;
                repo.upsertSyncedStaff(response.staffList);
                loadStaff();
            }
        });
    }

    private void updateFilterButtons() {
        styleFilterBtn(btnFilterAll, "ALL".equals(statusFilter));
        styleFilterBtn(btnFilterActive, Staff.STATUS_ACTIVE.equals(statusFilter));
        styleFilterBtn(btnFilterInactive, Staff.STATUS_INACTIVE.equals(statusFilter));
    }

    private void styleFilterBtn(Button btn, boolean active) {
        btn.setBackgroundResource(active ? R.drawable.bg_primary_btn : R.drawable.bg_outline_btn);
        btn.setTextColor(getResources().getColor(active ? R.color.white : R.color.primary_teal));
    }

    private void loadStaff() {
        String q = etSearch.getText().toString().trim();
        List<Staff> allStaff = repo.getAllStaff("", "ALL");
        int activeCount = 0;
        double totalPaidAll = 0;
        for (int i = 0; i < allStaff.size(); i++) {
            Staff s = allStaff.get(i);
            if (s.isActive()) activeCount++;
            totalPaidAll += s.getTotalPaid();
        }
        int totalDisplay = remoteTotalMembers >= 0 ? Math.max(remoteTotalMembers, allStaff.size()) : allStaff.size();
        tvSummaryTotal.setText(totalDisplay + " / " + remoteMaxMembers);
        tvSummaryActive.setText(String.valueOf(activeCount));
        tvSummaryPaid.setText(FormatUtils.formatCurrency(appSettings.currencySymbol, totalPaidAll));

        staffList.clear();
        staffList.addAll(repo.getAllStaff(q, statusFilter));
        adapter.notifyDataSetChanged();

        if (staffList.isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
            lvStaff.setVisibility(View.GONE);
        } else {
            tvEmpty.setVisibility(View.GONE);
            lvStaff.setVisibility(View.VISIBLE);
        }
    }

    public static void dialStaff(BaseActivity activity, Staff staff) {
        if (staff == null || staff.getMobile().trim().length() == 0) {
            activity.showToast(activity.t("मोबाइल नंबर उपलब्ध नहीं है", "Mobile number is not available"));
            return;
        }
        Intent dial = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + staff.getMobile().trim()));
        try {
            activity.startActivity(dial);
        } catch (Exception e) {
            activity.showToast(activity.t("कॉल ऐप नहीं खुला", "Unable to open dialer"));
        }
    }

    public static void openWhatsAppForStaff(BaseActivity activity, Staff staff) {
        if (staff == null || staff.getMobile().trim().length() == 0) {
            activity.showToast(activity.t("WhatsApp के लिए मोबाइल नंबर आवश्यक है", "Mobile number is required for WhatsApp"));
            return;
        }
        boolean ok = WhatsAppHelper.openWhatsAppChat(activity, staff.getMobile());
        if (!ok) {
            activity.showToast(activity.t("WhatsApp चैट नहीं खुल सका", "Could not open WhatsApp chat"));
        }
    }

    public static void showStaffLimitReachedDialog(BaseActivity activity) {
        new AlertDialog.Builder(activity)
                .setTitle(activity.t("50 सदस्य सीमा पूर्ण", "50-Member Limit Reached"))
                .setMessage(activity.t(
                        "अधिकतम 50 स्टाफ सदस्यों की सीमा पूरी हो चुकी है। नया स्टाफ जोड़ने के लिए पहले किसी मौजूदा स्टाफ सदस्य को हटाएं।",
                        "Maximum 50 staff members limit reached. Remove an existing member before adding a new staff account."))
                .setPositiveButton(activity.t("ठीक है", "OK"), null)
                .show();
    }

    public static void showStaffFormDialog(final BaseActivity activity, final Staff existing, final Runnable onSaved) {
        if (existing == null && activity.repo.getStaffCount() >= WorkerApiClient.MAX_STAFF_MEMBERS) {
            showStaffLimitReachedDialog(activity);
            return;
        }
        View view = LayoutInflater.from(activity).inflate(R.layout.dialog_staff, null);

        ((TextView) view.findViewById(R.id.lblStaffDialogName)).setText(activity.t("पूरा नाम *", "Full Name *"));
        ((TextView) view.findViewById(R.id.lblStaffDialogMobile)).setText(activity.t("मोबाइल नंबर *", "Phone / Mobile *"));
        ((TextView) view.findViewById(R.id.lblStaffDialogEmail)).setText(activity.t("ईमेल (वैकल्पिक)", "Email (Optional)"));
        ((TextView) view.findViewById(R.id.lblStaffDialogLoginId)).setText(activity.t("लॉगिन ID (ईमेल या मोबाइल) *", "Login ID (Email or Phone) *"));
        ((TextView) view.findViewById(R.id.lblStaffDialogPassword)).setText(existing == null
                ? activity.t("पासवर्ड *", "Password *")
                : activity.t("नया पासवर्ड (बदलने के लिए, वरना खाली छोड़ें)", "New Password (Optional - leave blank to keep)"));
        ((TextView) view.findViewById(R.id.lblStaffDialogStatus)).setText(activity.t("स्थिति (Status)", "Status"));
        ((TextView) view.findViewById(R.id.lblStaffDialogNotes)).setText(activity.t("नोट (वैकल्पिक)", "Notes (Optional)"));

        final EditText etName = view.findViewById(R.id.etStaffDialogName);
        final EditText etMobile = view.findViewById(R.id.etStaffDialogMobile);
        final EditText etEmail = view.findViewById(R.id.etStaffDialogEmail);
        final EditText etLoginId = view.findViewById(R.id.etStaffDialogLoginId);
        final EditText etPassword = view.findViewById(R.id.etStaffDialogPassword);
        final RadioButton rbActive = view.findViewById(R.id.rbStaffStatusActive);
        final RadioButton rbInactive = view.findViewById(R.id.rbStaffStatusInactive);
        final EditText etNotes = view.findViewById(R.id.etStaffDialogNotes);

        etName.setHint(activity.t("स्टाफ का नाम लिखें *", "Enter staff name *"));
        etMobile.setHint(activity.t("मोबाइल नंबर *", "Phone number *"));
        etEmail.setHint(activity.t("ईमेल पता (वैकल्पिक)", "Email address (optional)"));
        etLoginId.setHint(activity.t("लॉगिन के लिए ईमेल या मोबाइल (खाली पर मोबाइल उपयोग होगा)", "Email or Phone (defaults to Phone)"));
        etPassword.setHint(existing == null
                ? activity.t("कम से कम 4 अक्षर का पासवर्ड *", "Min 4-character password *")
                : activity.t("पासवर्ड बदलें (वैकल्पिक)", "Change password (optional)"));
        etNotes.setHint(activity.t("पद / नोट (वैकल्पिक)", "Role / Notes (optional)"));
        rbActive.setText(activity.t("सक्रिय (Active)", "Active"));
        rbInactive.setText(activity.t("निष्क्रिय (Inactive)", "Inactive"));

        if (existing != null) {
            etName.setText(existing.getName());
            etMobile.setText(existing.getMobile());
            etEmail.setText(existing.getEmail());
            String preLogin = existing.getLoginId().length() > 0
                    ? existing.getLoginId()
                    : (existing.getMobile().length() > 0 ? existing.getMobile() : existing.getEmail());
            etLoginId.setText(preLogin);
            etNotes.setText(existing.getNotes());
            if (existing.isActive()) {
                rbActive.setChecked(true);
            } else {
                rbInactive.setChecked(true);
            }
        } else {
            rbActive.setChecked(true);
        }

        final AlertDialog dlg = new AlertDialog.Builder(activity)
                .setTitle(existing != null
                        ? activity.t("स्टाफ संपादित करें (" + existing.getStaffCode() + ")",
                        "Edit Staff (" + existing.getStaffCode() + ")")
                        : activity.t("नया स्टाफ जोड़ें", "Add New Staff"))
                .setView(view)
                .setPositiveButton(activity.t("सहेजें", "Save"), null)
                .setNegativeButton(activity.t("रद्द करें", "Cancel"), null)
                .create();
        dlg.show();

        final Button btnSave = dlg.getButton(DialogInterface.BUTTON_POSITIVE);
        btnSave.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String name = etName.getText().toString().trim();
                String mobile = etMobile.getText().toString().trim();
                String email = etEmail.getText().toString().trim();
                String loginId = etLoginId.getText().toString().trim();
                String password = etPassword.getText().toString();

                if (name.length() == 0) {
                    etName.setError(activity.t("स्टाफ का नाम आवश्यक है", "Staff name is required"));
                    etName.requestFocus();
                    return;
                }
                if (loginId.length() == 0) {
                    loginId = mobile.length() > 0 ? mobile : email;
                }
                if (mobile.length() == 0 && email.length() == 0 && loginId.length() == 0) {
                    etMobile.setError(activity.t("मोबाइल या ईमेल दर्ज करें", "Enter phone or email"));
                    etMobile.requestFocus();
                    return;
                }
                if (loginId.length() == 0) {
                    etLoginId.setError(activity.t("लॉगिन ID (ईमेल या मोबाइल) आवश्यक है", "Login ID (Email or Phone) required"));
                    etLoginId.requestFocus();
                    return;
                }
                if (existing == null && password.length() < 4) {
                    etPassword.setError(activity.t("कम से कम 4 अक्षर का पासवर्ड लिखें", "Enter at least 4 characters"));
                    etPassword.requestFocus();
                    return;
                }
                if (existing != null && password.length() > 0 && password.length() < 4) {
                    etPassword.setError(activity.t("कम से कम 4 अक्षर का पासवर्ड लिखें", "Enter at least 4 characters"));
                    etPassword.requestFocus();
                    return;
                }

                final Staff s = existing != null ? existing : new Staff();
                s.setName(name);
                s.setMobile(mobile);
                s.setEmail(email);
                s.setLoginId(loginId);
                s.setRole(AuthSession.ROLE_STAFF);
                s.setStatus(rbInactive.isChecked() ? Staff.STATUS_INACTIVE : Staff.STATUS_ACTIVE);
                s.setNotes(etNotes.getText().toString().trim());

                if (existing == null) {
                    btnSave.setEnabled(false);
                    WorkerApiClient.createStaff(s, password, new WorkerApiClient.ApiCallback() {
                        @Override
                        public void onComplete(WorkerApiClient.ApiResult result) {
                            btnSave.setEnabled(true);
                            if (result.success) {
                                if (result.json != null) {
                                    JSONObject st = result.json.optJSONObject("staff");
                                    if (st != null) {
                                        s.setRemoteId(st.optLong("id", 0));
                                    }
                                }
                                activity.repo.saveStaff(s);
                                dlg.dismiss();
                                if (onSaved != null) onSaved.run();
                                activity.showToast(activity.t("स्टाफ प्रोफ़ाइल सहेजी गई", "Staff profile saved"));
                            } else if (WorkerApiClient.CODE_LIMIT_50_REACHED.equals(result.errorCode)
                                    || (result.httpCode == 400 && result.errorMessage.toLowerCase().contains("limit"))) {
                                showStaffLimitReachedDialog(activity);
                            } else if (result.networkError) {
                                if (activity.repo.getStaffCount() >= WorkerApiClient.MAX_STAFF_MEMBERS) {
                                    showStaffLimitReachedDialog(activity);
                                    return;
                                }
                                activity.repo.saveStaff(s);
                                dlg.dismiss();
                                if (onSaved != null) onSaved.run();
                                activity.showToast(activity.t("ऑफ़लाइन सहेजा गया", "Staff saved locally (offline)"));
                            } else {
                                activity.showToast(result.errorMessage.length() > 0
                                        ? result.errorMessage
                                        : activity.t("स्टाफ जोड़ने में त्रुटि", "Failed to create staff"));
                            }
                        }
                    });
                } else if (s.getRemoteId() > 0) {
                    btnSave.setEnabled(false);
                    WorkerApiClient.updateStaff(s.getRemoteId(), s, password, new WorkerApiClient.ApiCallback() {
                        @Override
                        public void onComplete(WorkerApiClient.ApiResult result) {
                            btnSave.setEnabled(true);
                            if (result.success || result.networkError) {
                                activity.repo.saveStaff(s);
                                dlg.dismiss();
                                if (onSaved != null) onSaved.run();
                                activity.showToast(result.success
                                        ? activity.t("स्टाफ प्रोफ़ाइल अपडेट हुई", "Staff profile updated")
                                        : activity.t("ऑफ़लाइन अपडेट हुआ", "Staff updated locally (offline)"));
                            } else {
                                activity.showToast(result.errorMessage.length() > 0
                                        ? result.errorMessage
                                        : activity.t("स्टाफ अपडेट त्रुटि", "Failed to update staff"));
                            }
                        }
                    });
                } else {
                    activity.repo.saveStaff(s);
                    dlg.dismiss();
                    if (onSaved != null) onSaved.run();
                    activity.showToast(activity.t("स्टाफ प्रोफ़ाइल सहेजी गई", "Staff profile saved"));
                }
            }
        });
    }

    private class StaffAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return staffList.size();
        }

        @Override
        public Object getItem(int position) {
            return staffList.get(position);
        }

        @Override
        public long getItemId(int position) {
            return staffList.get(position).getId();
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(StaffListActivity.this)
                        .inflate(R.layout.item_staff_row, parent, false);
            }
            final Staff s = staffList.get(position);

            TextView tvName = convertView.findViewById(R.id.tvRowStaffName);
            TextView tvCode = convertView.findViewById(R.id.tvRowStaffCode);
            TextView tvMeta = convertView.findViewById(R.id.tvRowStaffMeta);
            TextView tvStatus = convertView.findViewById(R.id.tvRowStaffStatus);
            TextView tvPaid = convertView.findViewById(R.id.tvRowStaffPaid);

            tvName.setText(s.getName());
            tvCode.setText(s.getStaffCode().length() > 0 ? s.getStaffCode() : ("#" + s.getId()));

            StringBuilder meta = new StringBuilder();
            if (s.getMobile().length() > 0) meta.append(s.getMobile());
            if (s.getEmail().length() > 0) {
                if (meta.length() > 0) meta.append(" · ");
                meta.append(s.getEmail());
            }
            if (meta.length() == 0 && s.getNotes().length() > 0) {
                meta.append(s.getNotes());
            }
            tvMeta.setText(meta.length() > 0 ? meta.toString() : t("स्टाफ प्रोफ़ाइल", "Staff Profile"));

            boolean active = s.isActive();
            tvStatus.setText(active ? t("सक्रिय (Active)", "Active") : t("निष्क्रिय (Inactive)", "Inactive"));
            tvStatus.setBackgroundResource(active ? R.drawable.bg_badge_green : R.drawable.bg_badge_red);
            tvStatus.setTextColor(getResources().getColor(active ? R.color.jama_green : R.color.udhar_red));

            String sym = appSettings.currencySymbol;
            tvPaid.setText(t("भुगतान: ", "Paid: ") + FormatUtils.formatCurrency(sym, s.getTotalPaid())
                    + " (" + s.getPaymentCount() + ")");

            ((TextView) convertView.findViewById(R.id.tvRowStaffCallLbl)).setText(t("कॉल", "Call"));
            ((TextView) convertView.findViewById(R.id.tvRowStaffWaLbl)).setText("WhatsApp");
            ((TextView) convertView.findViewById(R.id.tvRowStaffEditLbl)).setText(t("बदलें", "Edit"));
            ((TextView) convertView.findViewById(R.id.tvRowStaffRemoveLbl)).setText(t("हटाएं", "Remove"));

            convertView.findViewById(R.id.btnRowStaffCall).setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dialStaff(StaffListActivity.this, s);
                }
            });

            convertView.findViewById(R.id.btnRowStaffWhatsApp).setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openWhatsAppForStaff(StaffListActivity.this, s);
                }
            });

            convertView.findViewById(R.id.btnRowStaffEdit).setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showStaffFormDialog(StaffListActivity.this, s, new Runnable() {
                        @Override
                        public void run() {
                            loadStaff();
                        }
                    });
                }
            });

            convertView.findViewById(R.id.btnRowStaffRemove).setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    confirmAction(
                            t("स्टाफ हटाएं?", "Remove Staff?"),
                            t("क्या आप " + s.getName() + " को और उनके भुगतान रिकॉर्ड को हटाना चाहते हैं?",
                                    "Are you sure you want to remove " + s.getName() + " and their payment entries?"),
                            new Runnable() {
                                @Override
                                public void run() {
                                    if (s.getRemoteId() > 0) {
                                        WorkerApiClient.deleteStaff(s.getRemoteId(), new WorkerApiClient.ApiCallback() {
                                            @Override
                                            public void onComplete(WorkerApiClient.ApiResult result) {
                                                if (result.success || result.networkError) {
                                                    repo.deleteStaff(s.getId());
                                                    if (remoteTotalMembers > 0) remoteTotalMembers--;
                                                    loadStaff();
                                                    showToast(t("स्टाफ हटाया गया", "Staff removed"));
                                                } else {
                                                    showToast(result.errorMessage.length() > 0
                                                            ? result.errorMessage
                                                            : t("स्टाफ हटाने में त्रुटि", "Failed to remove staff"));
                                                }
                                            }
                                        });
                                    } else {
                                        repo.deleteStaff(s.getId());
                                        loadStaff();
                                        showToast(t("स्टाफ हटाया गया", "Staff removed"));
                                    }
                                }
                            });
                }
            });

            return convertView;
        }
    }
}
