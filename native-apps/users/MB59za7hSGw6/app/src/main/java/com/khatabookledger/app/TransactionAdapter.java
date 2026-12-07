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

public class TransactionAdapter extends BaseAdapter {

    private Context context;
    private List<Transaction> transactionList;
    private LayoutInflater inflater;

    public TransactionAdapter(Context context, List<Transaction> transactionList) {
        this.context = context;
        this.transactionList = transactionList;
        this.inflater = LayoutInflater.from(context);
    }

    @Override
    public int getCount() {
        return transactionList.size();
    }

    @Override
    public Object getItem(int position) {
        return transactionList.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.item_transaction, parent, false);
            holder = new ViewHolder();
            holder.tvDate = convertView.findViewById(R.id.tvTxDate);
            holder.tvNote = convertView.findViewById(R.id.tvTxNote);
            holder.tvGaveAmount = convertView.findViewById(R.id.tvGaveAmount);
            holder.tvGotAmount = convertView.findViewById(R.id.tvGotAmount);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        Transaction tx = transactionList.get(position);

        holder.tvDate.setText(tx.getDate());
        holder.tvNote.setText(tx.getNote().isEmpty() ? "No Remarks" : tx.getNote());

        if ("gave".equalsIgnoreCase(tx.getType())) {
            holder.tvGaveAmount.setText(String.format(Locale.US, "₹%.2f", tx.getAmount()));
            holder.tvGaveAmount.setVisibility(View.VISIBLE);
            holder.tvGotAmount.setText("");
            holder.tvGotAmount.setVisibility(View.INVISIBLE);
        } else {
            holder.tvGotAmount.setText(String.format(Locale.US, "₹%.2f", tx.getAmount()));
            holder.tvGotAmount.setVisibility(View.VISIBLE);
            holder.tvGaveAmount.setText("");
            holder.tvGaveAmount.setVisibility(View.INVISIBLE);
        }

        return convertView;
    }

    private static class ViewHolder {
        TextView tvDate;
        TextView tvNote;
        TextView tvGaveAmount;
        TextView tvGotAmount;
    }
}