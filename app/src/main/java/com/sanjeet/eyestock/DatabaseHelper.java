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
        db.execSQL("CREATE TABLE bulk_catalog (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT UNIQUE)");

        db.execSQL("CREATE TABLE staff_users (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "name TEXT UNIQUE, " +
                "mobile TEXT, " +
                "pin TEXT, " +
                "role TEXT, " +
                "status TEXT)");

        db.execSQL("CREATE TABLE serial_items (" +
                "serial_no TEXT PRIMARY KEY, " +
                "model_name TEXT, " +
                "shop_name TEXT, " +
                "in_date TEXT, " +
                "status TEXT, " +
                "customer_name TEXT, " +
                "customer_mobile TEXT, " +
                "customer_address TEXT, " +
                "out_by TEXT, " +
                "out_date TEXT)");

        db.execSQL("CREATE TABLE bulk_items (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "item_name TEXT, " +
                "type TEXT, " +
                "qty INTEGER, " +
                "party_name TEXT, " +
                "party_mobile TEXT, " +
                "party_address TEXT, " +
                "staff_name TEXT, " +
                "date TEXT)");

        ContentValues owner = new ContentValues();
        owner.put("name", OWNER_NAME);
        owner.put("mobile", OWNER_MOBILE);
        owner.put("pin", "1234");
        owner.put("role", "OWNER");
        owner.put("status", "ACTIVE");
        db.insert("staff_users", null, owner);

        String[] defaults = {
                "BNC Connector", "DC Pin", "12V 2A Adapter",
                "USB Mouse", "HDMI Cable", "Power Cable", "DVR Battery (CMOS)"
        };
        for (String item : defaults) {
            ContentValues cv = new ContentValues();
            cv.put("name", item);
            db.insert("bulk_catalog", null, cv);
        }
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS shops");
        db.execSQL("DROP TABLE IF EXISTS prefix_models");
        db.execSQL("DROP TABLE IF EXISTS bulk_catalog");
        db.execSQL("DROP TABLE IF EXISTS staff_users");
        db.execSQL("DROP TABLE IF EXISTS serial_items");
        db.execSQL("DROP TABLE IF EXISTS bulk_items");
        onCreate(db);
    }

    public static String getCurrentDate() {
        return new SimpleDateFormat("dd-MM-yyyy hh:mm a", Locale.getDefault()).format(new Date());
    }

    public boolean addStaffMember(String name, String mobile, String pin, String role) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("name", name.trim());
        cv.put("mobile", mobile.trim());
        cv.put("pin", pin.trim());
        cv.put("role", role.trim().toUpperCase());
        cv.put("status", "ACTIVE");
        long res = db.insertWithOnConflict("staff_users", null, cv, SQLiteDatabase.CONFLICT_IGNORE);
        return res != -1;
    }

    public void setStaffStatus(String name, String status) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("status", status);
        db.update("staff_users", cv, "name = ? AND role != 'OWNER'", new String[]{name});
    }

    public String getStaffStatus(String name) {
        if (name == null || name.trim().isEmpty()) return "ACTIVE";
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT status FROM staff_users WHERE name = ?", new String[]{name.trim()});
        String st = "ACTIVE";
        if (c.moveToFirst()) {
            st = c.getString(0);
        }
        c.close();
        return st;
    }

    public String getStaffRole(String name) {
        if (name == null || name.trim().isEmpty()) return "STAFF";
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT role FROM staff_users WHERE name = ?", new String[]{name.trim()});
        String role = "STAFF";
        if (c.moveToFirst()) {
            role = c.getString(0);
        }
        c.close();
        return role;
    }

    public boolean verifyStaffPin(String name, String pin) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT pin FROM staff_users WHERE name = ?", new String[]{name.trim()});
        boolean ok = false;
        if (c.moveToFirst()) {
            String savedPin = c.getString(0);
            ok = savedPin == null || savedPin.isEmpty() || savedPin.equals(pin.trim());
        }
        c.close();
        return ok;
    }

    public List<String> getAllStaffNames() {
        List<String> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT name FROM staff_users ORDER BY id ASC", null);
        while (c.moveToNext()) {
            list.add(c.getString(0));
        }
        c.close();
        return list;
    }

    public String getStaffListFormatted() {
        StringBuilder sb = new StringBuilder();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT name, mobile, role, status FROM staff_users ORDER BY id ASC", null);
        while (c.moveToNext()) {
            sb.append("• ").append(c.getString(0))
              .append("  [").append(c.getString(2)).append("]")
              .append("  •  ").append(c.getString(3));
            String mob = c.getString(1);
            if (mob != null && !mob.isEmpty()) sb.append("  (").append(mob).append(")");
            sb.append("\n");
        }
        c.close();
        return sb.length() == 0 ? "No team members registered." : sb.toString();
    }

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

    public void markSerialStockOut(String serial, String custName, String custMobile, String custAddress, String staffName) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("status", "OUT");
        cv.put("customer_name", custName.trim());
        cv.put("customer_mobile", custMobile.trim());
        cv.put("customer_address", custAddress.trim());
        cv.put("out_by", staffName);
        cv.put("out_date", getCurrentDate());
        db.update("serial_items", cv, "serial_no = ?", new String[]{serial.trim()});
    }

    public void addBulkCatalogItem(String name) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("name", name.trim());
        db.insertWithOnConflict("bulk_catalog", null, cv, SQLiteDatabase.CONFLICT_IGNORE);
    }

    public List<String> getAllBulkItemNames() {
        List<String> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT name FROM bulk_catalog ORDER BY name ASC", null);
        while (c.moveToNext()) {
            list.add(c.getString(0));
        }
        c.close();
        return list;
    }

    public void addBulkEntry(String itemName, String type, int qty, String party, String mobile, String address, String staffName) {
        addBulkCatalogItem(itemName);
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("item_name", itemName.trim());
        cv.put("type", type);
        cv.put("qty", qty);
        cv.put("party_name", party);
        cv.put("party_mobile", mobile);
        cv.put("party_address", address);
        cv.put("staff_name", staffName);
        cv.put("date", getCurrentDate());
        db.insert("bulk_items", null, cv);
    }

    public String getFullStoreReport() {
        StringBuilder sb = new StringBuilder();
        SQLiteDatabase db = this.getReadableDatabase();

        sb.append("SERIALIZED EQUIPMENT (CAMERAS / DVR / NVR / HDD)\n");
        sb.append("--------------------------------------------------\n");
        Cursor c1 = db.rawQuery(
                "SELECT model_name, " +
                "COUNT(*) as total_in, " +
                "SUM(CASE WHEN status='OUT' THEN 1 ELSE 0 END) as total_out, " +
                "SUM(CASE WHEN status='IN_STOCK' THEN 1 ELSE 0 END) as avail " +
                "FROM serial_items GROUP BY model_name ORDER BY model_name ASC", null);

        if (c1.getCount() == 0) {
            sb.append("No serialized stock recorded.\n\n");
        } else {
            while (c1.moveToNext()) {
                sb.append(c1.getString(0)).append("\n")
                  .append("In: ").append(c1.getInt(1))
                  .append("   |   Out: ").append(c1.getInt(2))
                  .append("   |   In Stock: ").append(c1.getInt(3)).append(" units\n\n");
            }
        }
        c1.close();

        sb.append("ACCESSORIES & CONSUMABLES\n");
        sb.append("--------------------------------------------------\n");
        Cursor c2 = db.rawQuery(
                "SELECT item_name, " +
                "SUM(CASE WHEN type='IN' THEN qty ELSE 0 END) as total_in, " +
                "SUM(CASE WHEN type='OUT' THEN qty ELSE 0 END) as total_out " +
                "FROM bulk_items GROUP BY item_name ORDER BY item_name ASC", null);

        while (c2.moveToNext()) {
            int in = c2.getInt(1);
            int out = c2.getInt(2);
            sb.append(c2.getString(0)).append("\n")
              .append("In: ").append(in)
              .append("   |   Out: ").append(out)
              .append("   |   In Stock: ").append(in - out).append(" units\n\n");
        }
        c2.close();

        sb.append("STAFF DISPATCH LOGS\n");
        sb.append("--------------------------------------------------\n");
        boolean hasStaffOut = false;
        Cursor c3 = db.rawQuery(
                "SELECT COALESCE(out_by, 'Unassigned'), COUNT(*) FROM serial_items WHERE status='OUT' GROUP BY out_by", null);
        while (c3.moveToNext()) {
            hasStaffOut = true;
            sb.append("• ").append(c3.getString(0))
              .append("  —  ").append(c3.getInt(1)).append(" serialized units dispatched\n");
        }
        c3.close();

        Cursor c4 = db.rawQuery(
                "SELECT COALESCE(staff_name, 'Unassigned'), SUM(qty) FROM bulk_items WHERE type='OUT' AND qty > 0 GROUP BY staff_name", null);
        while (c4.moveToNext()) {
            hasStaffOut = true;
            sb.append("• ").append(c4.getString(0))
              .append("  —  ").append(c4.getInt(1)).append(" accessory units dispatched\n");
        }
        c4.close();

        if (!hasStaffOut) {
            sb.append("No dispatch entries recorded yet.\n");
        }

        return sb.toString();
    }

    public String searchBySerial(String serial) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM serial_items WHERE serial_no LIKE ?", new String[]{"%" + serial.trim() + "%"});
        if (!c.moveToFirst()) {
            c.close();
            return "No records found matching this serial number.";
        }
        StringBuilder sb = new StringBuilder();
        do {
            sb.append("Serial No: ").append(c.getString(0)).append("\n")
              .append("Model: ").append(c.getString(1)).append("\n")
              .append("Supplier / Shop: ").append(c.getString(2)).append("\n")
              .append("Received Date: ").append(c.getString(3)).append("\n")
              .append("Current Status: ").append(c.getString(4)).append("\n");
            if ("OUT".equals(c.getString(4))) {
                sb.append("Client: ").append(c.getString(5)).append(" (").append(c.getString(6)).append(")\n")
                  .append("Site Address: ").append(c.getString(7)).append("\n")
                  .append("Dispatched By: ").append(c.getString(8)).append("\n")
                  .append("Dispatch Date: ").append(c.getString(9)).append("\n");
            }
            sb.append("--------------------------------------------------\n");
        } while (c.moveToNext());
        c.close();
        return sb.toString();
    }

    public String searchByCustomer(String query) {
        SQLiteDatabase db = this.getReadableDatabase();
        String q = "%" + query.trim() + "%";
        StringBuilder sb = new StringBuilder();

        Cursor c = db.rawQuery("SELECT serial_no, model_name, customer_name, customer_mobile, customer_address, out_by, out_date " +
                "FROM serial_items WHERE status='OUT' AND (customer_name LIKE ? OR customer_mobile LIKE ?) ORDER BY out_date DESC",
                new String[]{q, q});

        if (c.getCount() > 0) {
            sb.append("SERIALIZED DISPATCHES\n");
            sb.append("--------------------------------------------------\n");
            while (c.moveToNext()) {
                sb.append("Client: ").append(c.getString(2)).append(" (").append(c.getString(3)).append(")\n")
                  .append("Address: ").append(c.getString(4)).append("\n")
                  .append("Equipment: ").append(c.getString(1)).append(" | S/N: ").append(c.getString(0)).append("\n")
                  .append("By: ").append(c.getString(5)).append(" | ").append(c.getString(6)).append("\n\n");
            }
        }
        c.close();

        Cursor c2 = db.rawQuery("SELECT item_name, qty, party_name, party_mobile, staff_name, date " +
                "FROM bulk_items WHERE type='OUT' AND qty > 0 AND (party_name LIKE ? OR party_mobile LIKE ?) ORDER BY date DESC",
                new String[]{q, q});

        if (c2.getCount() > 0) {
            sb.append("ACCESSORY DISPATCHES\n");
            sb.append("--------------------------------------------------\n");
            while (c2.moveToNext()) {
                sb.append("Client: ").append(c2.getString(2)).append(" (").append(c2.getString(3)).append(")\n")
                  .append("Item: ").append(c2.getString(0)).append(" × ").append(c2.getInt(1)).append(" units\n")
                  .append("By: ").append(c2.getString(4)).append(" | ").append(c2.getString(5)).append("\n\n");
            }
        }
        c2.close();

        if (sb.length() == 0) return "No dispatch history found for this client.";
        return sb.toString();
    }
}
