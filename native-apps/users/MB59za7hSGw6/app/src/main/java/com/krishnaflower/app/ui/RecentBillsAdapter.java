package com.krishnaflower.app.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.krishnaflower.app.R;
import com.krishnaflower.app.model.Bill;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class RecentBillsAdapter extends RecyclerView.Adapter<RecentBillsAdapter.ViewHolder> {

    public interface OnBillClickListener {
        void onBillClick(Bill bill);
    }

    private final List<Bill> bills;
    private final OnBillClickListener listener;
    private final SimpleDateFormat sdf = new SimpleDateFormat("dd MMM, hh:mm a", Locale.ENGLISH);

    public RecentBillsAdapter(List<Bill> bills, OnBillClickListener listener) {
        this.bills = bills;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_recent_bill, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        final Bill bill = bills.get(position);
        holder.tvCustomerName.setText(bill.getCustomerName());
        holder.tvBillMeta.setText(bill.getBillNumber() + " · " + sdf.format(new Date(bill.getBillDateMillis())));
        holder.tvGrandTotal.setText("₹ " + formatAmount(bill.getGrandTotal()));

        if (bill.getBalanceDue() > 0.01) {
            holder.tvStatus.setText(holder.itemView.getContext().getString(R.string.status_due_prefix) + " ₹" + formatAmount(bill.getBalanceDue()));
            holder.tvStatus.setBackgroundResource(R.drawable.bg_status_due);
            holder.tvStatus.setTextColor(holder.itemView.getContext().getResources().getColor(R.color.status_due_text));
        } else {
            holder.tvStatus.setText(R.string.status_paid);
            holder.tvStatus.setBackgroundResource(R.drawable.bg_status_paid);
            holder.tvStatus.setTextColor(holder.itemView.getContext().getResources().getColor(R.color.status_paid_text));
        }

        holder.itemView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) {
                    listener.onBillClick(bill);
                }
            }
        });
    }

    @Override
    public int getItemCount() {
        return bills.size();
    }

    private String formatAmount(double val) {
        if (Math.abs(val - Math.round(val)) < 0.01) {
            return String.format(Locale.US, "%d", Math.round(val));
        }
        return String.format(Locale.US, "%.2f", val);
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvCustomerName;
        final TextView tvBillMeta;
        final TextView tvGrandTotal;
        final TextView tvStatus;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvCustomerName = itemView.findViewById(R.id.tvBillCustomerName);
            tvBillMeta = itemView.findViewById(R.id.tvBillMeta);
            tvGrandTotal = itemView.findViewById(R.id.tvBillTotal);
            tvStatus = itemView.findViewById(R.id.tvBillStatus);
        }
    }
}
