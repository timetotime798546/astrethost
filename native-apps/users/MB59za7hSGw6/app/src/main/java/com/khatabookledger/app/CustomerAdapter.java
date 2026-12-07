package com.khatabookledger.app;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import java.util.List;
import java.util.Locale;

public class CustomerAdapter extends BaseAdapter {

    private Context context;
    private List<Customer> customerList;
    private LayoutInflater inflater;

    public CustomerAdapter(Context context, List<Customer> customerList) {
        this.context = context;
        this.customerList = customerList;
        this.inflater = LayoutInflater.from(context);
    }

    @Override
    public int getCount() {
        return customerList.size();
    }

    @Override
    public Object getItem(int position) {
        return customerList.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.item_customer, parent, false);
            holder = new ViewHolder();
            holder.tvInitial = convertView.findViewById(R.id.tvInitial);
            holder.tvCustomerName = convertView.findViewById(R.id.tvCustomerName);
            holder.tvCustomerPhone = convertView.findViewById(R.id.tvCustomerPhone);
            holder.tvBalanceLabel = convertView.findViewById(R.id.tvBalanceLabel);
            holder.tvBalanceAmount = convertView.findViewById(R.id.tvBalanceAmount);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        Customer customer = customerList.get(position);

        holder.tvCustomerName.setText(customer.getName());
        holder.tvCustomerPhone.setText(customer.getPhone().isEmpty() ? "No Phone" : customer.getPhone());

        String initial = customer.getName().isEmpty() ? "C" : String.valueOf(customer.getName().charAt(0)).toUpperCase(Locale.US);
        holder.tvInitial.setText(initial);

        double balance = customer.getNetBalance();
        if (balance > 0) { // Customer owes money -> You'll Get
            holder.tvBalanceLabel.setText("You'll Get");
            holder.tvBalanceLabel.setTextColor(Color.parseColor("#1B5E20")); // Dark Green
            holder.tvBalanceAmount.setText(String.format(Locale.US, "₹%.2f", balance));
            holder.tvBalanceAmount.setTextColor(Color.parseColor("#2E7D32"));
        } else if (balance < 0) { // You owe customer money -> You'll Give
            holder.tvBalanceLabel.setText("You'll Give");
            holder.tvBalanceLabel.setTextColor(Color.parseColor("#B71C1C")); // Dark Red
            holder.tvBalanceAmount.setText(String.format(Locale.US, "₹%.2f", Math.abs(balance)));
            holder.tvBalanceAmount.setTextColor(Color.parseColor("#C62828"));
        } else {
            holder.tvBalanceLabel.setText("Settled");
            holder.tvBalanceLabel.setTextColor(Color.parseColor("#757575"));
            holder.tvBalanceAmount.setText("₹0.00");
            holder.tvBalanceAmount.setTextColor(Color.parseColor("#757575"));
        }

        return convertView;
    }

    private static class ViewHolder {
        TextView tvInitial;
        TextView tvCustomerName;
        TextView tvCustomerPhone;
        TextView tvBalanceLabel;
        TextView tvBalanceAmount;
    }
}