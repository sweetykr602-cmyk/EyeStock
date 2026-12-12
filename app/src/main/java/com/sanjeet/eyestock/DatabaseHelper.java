package com.sanjeet.eyestock;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "eyestock.db";
    private static final int DB_VERSION = 1;

    public static final String OWNER_NAME = "Sanjeet";
    public static final String OWNER_MOBILE = "9641709828";

    public DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE shops (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT UNIQUE)");
        db.execSQL("CREATE TABLE prefix_models (prefix TEXT PRIMARY KEY, model_name TEXT)");
        db.execSQL("CREATE TABLE serial_items (" +
                "serial_no TEXT PRIMARY KEY, " +
                "model_name TEXT, " +
                "shop_name TEXT, " +
                "in_date TEXT, " +
                "status TEXT, " +
                "customer_name TEXT, " +
                "customer_mobile TEXT, " +
                "customer_address TEXT, " +
                "out_date TEXT)");

        db.execSQL("CREATE TABLE bulk_items (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "item_name TEXT, " +
                "type TEXT, " + // IN or OUT
                "qty INTEGER, " +
                "party_name TEXT, " +
                "party_mobile TEXT, " +
                "party_address TEXT, " +
                "date TEXT)");

        // Default common non-barcode items
        String today = getCurrentDate();
        insertInitialBulkZero(db, "BNC Connector", today);
        insertInitialBulkZero(db, "DC Pin", today);
        insertInitialBulkZero(db, "12V 2A Adapter", today);
        insertInitialBulkZero(db, "USB Mouse", today);
        insertInitialBulkZero(db, "HDMI Cable", today);
        insertInitialBulkZero(db, "Power Cable", today);
        insertInitialBulkZero(db, "DVR Battery (CMOS)", today);
    }

    private void insertInitialBulkZero(SQLiteDatabase db, String name, String date) {
        ContentValues cv = new ContentValues();
        cv.put("item_name", name);
        cv.put("type", "IN");
        cv.put("qty", 0);
        cv.put("party_name", "Opening");
        cv.put("date", date);
        db.insert("bulk_items", null, cv);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS shops");
        db.execSQL("DROP TABLE IF EXISTS prefix_models");
        db.execSQL("DROP TABLE IF EXISTS serial_items");
        db.execSQL("DROP TABLE IF EXISTS bulk_items");
        onCreate(db);
    }

    public static String getCurrentDate() {
        return new SimpleDateFormat("dd-MM-yyyy hh:mm a", Locale.getDefault()).format(new Date());
    }

    // --- SHOPS ---
    public boolean addShop(String name) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("name", name.trim());
        long res = db.insertWithOnConflict("shops", null, cv, SQLiteDatabase.CONFLICT_IGNORE);
        return res != -1;
    }

    public List<String> getAllShops() {
        List<String> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT name FROM shops ORDER BY name ASC", null);
        while (c.moveToNext()) {
            list.add(c.getString(0));
        }
        c.close();
        return list;
    }

    // --- AUTO MODEL DETECTION (PER-BOX PREFIX MEMORY) ---
    public String extractPrefix(String serial) {
        String clean = serial.trim().toUpperCase();
        if (clean.length() >= 5) return clean.substring(0, 5);
        return clean;
    }

    public String detectModelBySerial(String serial) {
        String prefix = extractPrefix(serial);
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT model_name FROM prefix_models WHERE prefix = ?", new String[]{prefix});
        String model = null;
        if (c.moveToFirst()) {
            model = c.getString(0);
        }
        c.close();
        return model;
    }

    public void savePrefixModel(String serial, String modelName) {
        String prefix = extractPrefix(serial);
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("prefix", prefix);
        cv.put("model_name", modelName.trim());
        db.insertWithOnConflict("prefix_models", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    // --- SERIALIZED STOCK IN / OUT ---
    public boolean serialExists(String serial) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT 1 FROM serial_items WHERE serial_no = ?", new String[]{serial.trim()});
        boolean exists = c.moveToFirst();
        c.close();
        return exists;
    }

    public boolean insertSerialStockIn(String serial, String model, String shop) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("serial_no", serial.trim());
        cv.put("model_name", model.trim());
        cv.put("shop_name", shop.trim());
        cv.put("in_date", getCurrentDate());
        cv.put("status", "IN_STOCK");
        long res = db.insertWithOnConflict("serial_items", null, cv, SQLiteDatabase.CONFLICT_IGNORE);
        return res != -1;
    }

    public String getSerialStatusForOut(String serial) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT model_name, status FROM serial_items WHERE serial_no = ?", new String[]{serial.trim()});
        if (!c.moveToFirst()) {
            c.close();
            return "NOT_FOUND";
        }
        String model = c.getString(0);
        String status = c.getString(1);
        c.close();
        if (!"IN_STOCK".equals(status)) return "ALREADY_OUT";
        return model;
    }

    public void markSerialStockOut(String serial, String custName, String custMobile, String custAddress) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("status", "OUT");
        cv.put("customer_name", custName.trim());
        cv.put("customer_mobile", custMobile.trim());
        cv.put("customer_address", custAddress.trim());
        cv.put("out_date", getCurrentDate());
        db.update("serial_items", cv, "serial_no = ?", new String[]{serial.trim()});
    }

    // --- BULK / NON-BARCODE ITEMS ---
    public void addBulkEntry(String itemName, String type, int qty, String party, String mobile, String address) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("item_name", itemName.trim());
        cv.put("type", type);
        cv.put("qty", qty);
        cv.put("party_name", party);
        cv.put("party_mobile", mobile);
        cv.put("party_address", address);
        cv.put("date", getCurrentDate());
        db.insert("bulk_items", null, cv);
    }

    public List<String> getAllBulkItemNames() {
        List<String> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT DISTINCT item_name FROM bulk_items ORDER BY item_name ASC", null);
        while (c.moveToNext()) {
            list.add(c.getString(0));
        }
        c.close();
        return list;
    }

    // --- STORE SUMMARY ---
    public String getFullStoreReport() {
        StringBuilder sb = new StringBuilder();
        SQLiteDatabase db = this.getReadableDatabase();

        sb.append("=== BARCODE PRODUCTS (CAMERA / DVR / HDD) ===\n\n");
        Cursor c1 = db.rawQuery(
                "SELECT model_name, " +
                "COUNT(*) as total_in, " +
                "SUM(CASE WHEN status='OUT' THEN 1 ELSE 0 END) as total_out, " +
                "SUM(CASE WHEN status='IN_STOCK' THEN 1 ELSE 0 END) as avail " +
                "FROM serial_items GROUP BY model_name ORDER BY model_name ASC", null);

        if (c1.getCount() == 0) {
            sb.append("Abhi koi barcode stock nahi hai.\n");
        } else {
            while (c1.moveToNext()) {
                String model = c1.getString(0);
                int in = c1.getInt(1);
                int out = c1.getInt(2);
                int avail = c1.getInt(3);
                sb.append("• ").append(model).append("\n")
                  .append("   Total In: ").append(in)
                  .append(" | Out: ").append(out)
                  .append(" | Bacha Hua: ").append(avail).append(" Pcs\n\n");
            }
        }
        c1.close();

        sb.append("\n=== ACCESSORIES (BINA BARCODE WALE) ===\n\n");
        Cursor c2 = db.rawQuery(
                "SELECT item_name, " +
                "SUM(CASE WHEN type='IN' THEN qty ELSE 0 END) as total_in, " +
                "SUM(CASE WHEN type='OUT' THEN qty ELSE 0 END) as total_out " +
                "FROM bulk_items GROUP BY item_name ORDER BY item_name ASC", null);

        while (c2.moveToNext()) {
            String item = c2.getString(0);
            int in = c2.getInt(1);
            int out = c2.getInt(2);
            int avail = in - out;
            sb.append("• ").append(item).append("\n")
              .append("   Total In: ").append(in)
              .append(" | Out: ").append(out)
              .append(" | Bacha Hua: ").append(avail).append(" Pcs\n\n");
        }
        c2.close();
        return sb.toString();
    }

    // --- SEARCH BY SERIAL NUMBER ---
    public String searchBySerial(String serial) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM serial_items WHERE serial_no LIKE ?", new String[]{"%" + serial.trim() + "%"});
        if (!c.moveToFirst()) {
            c.close();
            return "Is Serial Number ka koi record nahi mila.";
        }
        StringBuilder sb = new StringBuilder();
        do {
            sb.append("Serial No: ").append(c.getString(0)).append("\n")
              .append("Product Model: ").append(c.getString(1)).append("\n")
              .append("Shop (In From): ").append(c.getString(2)).append("\n")
              .append("In Date: ").append(c.getString(3)).append("\n")
              .append("Status: ").append(c.getString(4)).append("\n");
            if ("OUT".equals(c.getString(4))) {
                sb.append("Customer: ").append(c.getString(5)).append(" (").append(c.getString(6)).append(")\n")
                  .append("Address: ").append(c.getString(7)).append("\n")
                  .append("Out Date: ").append(c.getString(8)).append("\n");
            }
            sb.append("--------------------------------\n");
        } while (c.moveToNext());
        c.close();
        return sb.toString();
    }

    // --- SEARCH BY CUSTOMER NAME / MOBILE ---
    public String searchByCustomer(String query) {
        SQLiteDatabase db = this.getReadableDatabase();
        String q = "%" + query.trim() + "%";
        StringBuilder sb = new StringBuilder();

        Cursor c = db.rawQuery("SELECT serial_no, model_name, customer_name, customer_mobile, customer_address, out_date " +
                "FROM serial_items WHERE status='OUT' AND (customer_name LIKE ? OR customer_mobile LIKE ?) ORDER BY out_date DESC",
                new String[]{q, q});

        if (c.getCount() > 0) {
            sb.append("=== SERIALIZED ITEMS ===\n\n");
            while (c.moveToNext()) {
                sb.append("Customer: ").append(c.getString(2)).append(" (").append(c.getString(3)).append(")\n")
                  .append("Address: ").append(c.getString(4)).append("\n")
                  .append("Product: ").append(c.getString(1)).append("\n")
                  .append("Serial No: ").append(c.getString(0)).append("\n")
                  .append("Date: ").append(c.getString(5)).append("\n\n");
            }
        }
        c.close();

        Cursor c2 = db.rawQuery("SELECT item_name, qty, party_name, party_mobile, date " +
                "FROM bulk_items WHERE type='OUT' AND (party_name LIKE ? OR party_mobile LIKE ?) ORDER BY date DESC",
                new String[]{q, q});

        if (c2.getCount() > 0) {
            sb.append("=== ACCESSORIES ===\n\n");
            while (c2.moveToNext()) {
                sb.append("Customer: ").append(c2.getString(2)).append(" (").append(c2.getString(3)).append(")\n")
                  .append("Item: ").append(c2.getString(0)).append(" x ").append(c2.getInt(1)).append(" Pcs\n")
                  .append("Date: ").append(c2.getString(4)).append("\n\n");
            }
        }
        c2.close();

        if (sb.length() == 0) return "Is customer ka koi record nahi mila.";
        return sb.toString();
    }
}
