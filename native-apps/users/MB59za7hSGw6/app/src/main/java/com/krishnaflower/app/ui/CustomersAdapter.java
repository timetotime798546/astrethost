package com.krishnaflower.app.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.krishnaflower.app.R;
import com.krishnaflower.app.model.Customer;

import java.util.List;
import java.util.Locale;

public class CustomersAdapter extends RecyclerView.Adapter<CustomersAdapter.ViewHolder> {

    public interface CustomerActionListener {
        void onCustomerClick(Customer customer);
        void onEditCustomer(Customer customer);
        void onDeleteCustomer(Customer customer);
    }

    private final List<Customer> list;
    private final CustomerActionListener listener;

    public CustomersAdapter(List<Customer> list, CustomerActionListener listener) {
        this.list = list;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_customer, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        final Customer c = list.get(position);
        holder.tvName.setText(c.getName());

        StringBuilder sub = new StringBuilder();
        if (c.getPhone().length() > 0) sub.append(c.getPhone());
        if (c.getAddress().length() > 0) {
            if (sub.length() > 0) sub.append(" · ");
            sub.append(c.getAddress());
        }
        holder.tvMeta.setText(sub.length() > 0 ? sub.toString() : "-");

        if (c.getBalance() > 0.01) {
            holder.tvBalance.setText("₹ " + formatMoney(c.getBalance()));
            holder.tvBalance.setBackgroundResource(R.drawable.bg_status_due);
            holder.tvBalance.setTextColor(holder.itemView.getContext().getResources().getColor(R.color.status_due_text));
        } else {
            holder.tvBalance.setText("₹ 0");
            holder.tvBalance.setBackgroundResource(R.drawable.bg_status_paid);
            holder.tvBalance.setTextColor(holder.itemView.getContext().getResources().getColor(R.color.status_paid_text));
        }

        holder.itemView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onCustomerClick(c);
            }
        });
        holder.btnEdit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onEditCustomer(c);
            }
        });
        holder.btnDelete.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onDeleteCustomer(c);
            }
        });
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    private String formatMoney(double v) {
        if (Math.abs(v - Math.round(v)) < 0.01) {
            return String.format(Locale.US, "%d", Math.round(v));
        }
        return String.format(Locale.US, "%.2f", v);
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvName;
        final TextView tvMeta;
        final TextView tvBalance;
        final ImageButton btnEdit;
        final ImageButton btnDelete;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvCustomerName);
            tvMeta = itemView.findViewById(R.id.tvCustomerMeta);
            tvBalance = itemView.findViewById(R.id.tvCustomerBalance);
            btnEdit = itemView.findViewById(R.id.btnEditCustomer);
            btnDelete = itemView.findViewById(R.id.btnDeleteCustomer);
        }
    }
}
