package com.kiranadukanmanager.app;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class DataManager {
    private static final String FILE_INVENTORY = "inventory.json";
    private static final String FILE_CUSTOMERS = "customers.json";
    private static final String FILE_BILLS = "bills.json";
    private static final String FILE_KHATA = "khata_entries.json";

    private final Context context;

    public DataManager(Context context) {
        this.context = context.getApplicationContext();
        initDefaultInventoryIfEmpty();
    }

    private synchronized String readJsonFile(String fileName) {
        File file = new File(context.getFilesDir(), fileName);
        if (!file.exists()) return "[]";
        try {
            FileInputStream fis = new FileInputStream(file);
            byte[] size = new byte[fis.available()];
            fis.read(size);
            fis.close();
            return new String(size, StandardCharsets.UTF_8);
        } catch (Exception e) {
            e.printStackTrace();
            return "[]";
        }
    }

    private synchronized void writeJsonFile(String fileName, String jsonString) {
        try {
            File file = new File(context.getFilesDir(), fileName);
            FileOutputStream fos = new FileOutputStream(file);
            fos.write(jsonString.getBytes(StandardCharsets.UTF_8));
            fos.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void initDefaultInventoryIfEmpty() {
        List<KiranaItem> items = getInventory();
        if (items.isEmpty()) {
            items.add(new KiranaItem("itm_1", "Atta (Wheat Flour)", "Grains & Flour", 360.0, 25.0, "10kg Bag"));
            items.add(new KiranaItem("itm_2", "Sugar (Cheeni)", "Grains & Sugar", 44.0, 40.0, "kg"));
            items.add(new KiranaItem("itm_3", "Mustard Oil (Sarson Tel)", "Oils & Ghee", 155.0, 18.0, "1L Pkt"));
            items.add(new KiranaItem("itm_4", "Tata Salt", "Spices & Salt", 28.0, 50.0, "1kg Pkt"));
            items.add(new KiranaItem("itm_5", "Turmeric Powder (Haldi)", "Spices & Salt", 32.0, 15.0, "200g Pkt"));
            items.add(new KiranaItem("itm_6", "Basmati Rice", "Grains & Flour", 110.0, 30.0, "kg"));
            items.add(new KiranaItem("itm_7", "Toor Dal (Arhar)", "Pulses & Dal", 160.0, 20.0, "kg"));
            items.add(new KiranaItem("itm_8", "Tea Leaves (Chai Patti)", "Beverages", 120.0, 12.0, "250g Pkt"));
            items.add(new KiranaItem("itm_9", "Washing Powder", "Cleaning", 85.0, 3.0, "1kg Pkt"));
            items.add(new KiranaItem("itm_10", "Bathing Soap", "Personal Care", 35.0, 2.0, "Pcs"));
            saveInventory(items);
        }

        List<Customer> customers = getCustomers();
        if (customers.isEmpty()) {
            customers.add(new Customer("cust_1", "Ramesh Kumar", "9876543210", 450.0));
            customers.add(new Customer("cust_2", "Sunita Sharma", "9812345678", 0.0));
            customers.add(new Customer("cust_3", "Amit Verma", "9765432109", 1200.0));
            saveCustomers(customers);
        }
    }

    public List<KiranaItem> getInventory() {
        List<KiranaItem> list = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(readJsonFile(FILE_INVENTORY));
            for (int i = 0; i < arr.length(); i++) {
                list.add(KiranaItem.fromJsonObject(arr.getJSONObject(i)));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    public void saveInventory(List<KiranaItem> items) {
        try {
            JSONArray arr = new JSONArray();
            for (int i = 0; i < items.size(); i++) {
                arr.put(items.get(i).toJsonObject());
            }
            writeJsonFile(FILE_INVENTORY, arr.toString());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void addOrUpdateItem(KiranaItem item) {
        List<KiranaItem> list = getInventory();
        boolean found = false;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).getId().equals(item.getId())) {
                list.set(i, item);
                found = true;
                break;
            }
        }
        if (!found) {
            list.add(item);
        }
        saveInventory(list);
    }

    public void deleteItem(String itemId) {
        List<KiranaItem> list = getInventory();
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).getId().equals(itemId)) {
                list.remove(i);
                break;
            }
        }
        saveInventory(list);
    }

    public List<Customer> getCustomers() {
        List<Customer> list = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(readJsonFile(FILE_CUSTOMERS));
            for (int i = 0; i < arr.length(); i++) {
                list.add(Customer.fromJsonObject(arr.getJSONObject(i)));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    public void saveCustomers(List<Customer> customers) {
        try {
            JSONArray arr = new JSONArray();
            for (int i = 0; i < customers.size(); i++) {
                arr.put(customers.get(i).toJsonObject());
            }
            writeJsonFile(FILE_CUSTOMERS, arr.toString());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void addOrUpdateCustomer(Customer customer) {
        List<Customer> list = getCustomers();
        boolean found = false;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).getId().equals(customer.getId())) {
                list.set(i, customer);
                found = true;
                break;
            }
        }
        if (!found) {
            list.add(customer);
        }
        saveCustomers(list);
    }

    public Customer getCustomerById(String id) {
        List<Customer> list = getCustomers();
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).getId().equals(id)) {
                return list.get(i);
            }
        }
        return null;
    }

    public List<BillRecord> getBills() {
        List<BillRecord> list = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(readJsonFile(FILE_BILLS));
            for (int i = 0; i < arr.length(); i++) {
                list.add(BillRecord.fromJsonObject(arr.getJSONObject(i)));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    public void saveBill(BillRecord bill) {
        List<BillRecord> list = getBills();
        list.add(0, bill); // latest first
        try {
            JSONArray arr = new JSONArray();
            for (int i = 0; i < list.size(); i++) {
                arr.put(list.get(i).toJsonObject());
            }
            writeJsonFile(FILE_BILLS, arr.toString());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public List<KhataEntry> getKhataEntries() {
        List<KhataEntry> list = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(readJsonFile(FILE_KHATA));
            for (int i = 0; i < arr.length(); i++) {
                list.add(KhataEntry.fromJsonObject(arr.getJSONObject(i)));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    public List<KhataEntry> getKhataEntriesForCustomer(String customerId) {
        List<KhataEntry> all = getKhataEntries();
        List<KhataEntry> filtered = new ArrayList<>();
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getCustomerId().equals(customerId)) {
                filtered.add(all.get(i));
            }
        }
        return filtered;
    }

    public void saveKhataEntry(KhataEntry entry) {
        List<KhataEntry> list = getKhataEntries();
        list.add(0, entry);
        try {
            JSONArray arr = new JSONArray();
            for (int i = 0; i < list.size(); i++) {
                arr.put(list.get(i).toJsonObject());
            }
            writeJsonFile(FILE_KHATA, arr.toString());
        } catch (Exception e) {
            e.printStackTrace();
        }

        // Update Customer Total Udhar
        Customer cust = getCustomerById(entry.getCustomerId());
        if (cust != null) {
            double current = cust.getTotalUdhar();
            if ("UDHAR".equalsIgnoreCase(entry.getType())) {
                current += entry.getAmount();
            } else {
                current -= entry.getAmount();
                if (current < 0) current = 0;
            }
            cust.setTotalUdhar(current);
            addOrUpdateCustomer(cust);
        }
    }

    // Dashboard Calculations
    public double getTodaySalesTotal() {
        List<BillRecord> list = getBills();
        String today = new SimpleDateFormat("dd/MM/yyyy", Locale.US).format(new Date());
        double total = 0.0;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).getDate().startsWith(today)) {
                total += list.get(i).getNetAmount();
            }
        }
        return total;
    }

    public double getTotalUdharOutstanding() {
        List<Customer> customers = getCustomers();
        double sum = 0.0;
        for (int i = 0; i < customers.size(); i++) {
            sum += customers.get(i).getTotalUdhar();
        }
        return sum;
    }

    public int getLowStockCount() {
        List<KiranaItem> items = getInventory();
        int count = 0;
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).getStockQty() < 5.0) {
                count++;
            }
        }
        return count;
    }
}