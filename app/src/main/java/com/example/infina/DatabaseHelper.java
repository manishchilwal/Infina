package com.example.infina;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "users.db";
    private static final int DATABASE_VERSION = 1;

    private static final String TABLE_USERS = "users";
    private static final String COLUMN_USERNAME = "username";
    private static final String COLUMN_PHONE = "phone";
    private static final String COLUMN_EMAIL = "email";
    private static final String COLUMN_PASSWORD = "password";
    private static final String COLUMN_NAME = "name";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createTableQuery = "CREATE TABLE " + TABLE_USERS + "("
                + COLUMN_USERNAME + " TEXT PRIMARY KEY, "
                + COLUMN_PHONE + " TEXT, "
                + COLUMN_EMAIL + " TEXT, "
                + COLUMN_PASSWORD + " TEXT, "
                + COLUMN_NAME + " TEXT)";
        db.execSQL(createTableQuery);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < newVersion) {
            // Schema upgrade logic here, for example:
            // db.execSQL("ALTER TABLE " + TABLE_USERS + " ADD COLUMN new_column TEXT;");
        }
    }

    // Insert user data
    public void addUser(User user) {
        if (checkUsernameExists(user.username)) {
            // Handle duplicate username (e.g., show a Toast or throw an exception)
            return; // Prevent insertion
        }

        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_USERNAME, user.username);
        values.put(COLUMN_PHONE, user.phone);
        values.put(COLUMN_EMAIL, user.email);
        values.put(COLUMN_PASSWORD, user.password);
        values.put(COLUMN_NAME, user.name);
        db.insert(TABLE_USERS, null, values);
        db.close();
    }

    // Check if username exists
    public boolean checkUsernameExists(String username) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = null;
        try {
            cursor = db.query(TABLE_USERS, new String[]{COLUMN_USERNAME}, COLUMN_USERNAME + "=?",
                    new String[]{username}, null, null, null);
            return cursor != null && cursor.getCount() > 0;
        } finally {
            if (cursor != null) cursor.close();
            db.close();
        }
    }

    // Get user data by username and password
    public User getUser(String username, String password) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_USERS, null, COLUMN_USERNAME + "=? AND " + COLUMN_PASSWORD + "=?",
                new String[]{username, password}, null, null, null);
        if (cursor != null && cursor.moveToFirst()) {
            // Validate column indexes
            int usernameIndex = cursor.getColumnIndex(COLUMN_USERNAME);
            int phoneIndex = cursor.getColumnIndex(COLUMN_PHONE);
            int emailIndex = cursor.getColumnIndex(COLUMN_EMAIL);
            int passwordIndex = cursor.getColumnIndex(COLUMN_PASSWORD);
            int nameIndex = cursor.getColumnIndex(COLUMN_NAME);

            if (usernameIndex != -1 && phoneIndex != -1 && emailIndex != -1 && passwordIndex != -1 && nameIndex != -1) {
                User user = new User(
                        cursor.getString(usernameIndex),
                        cursor.getString(phoneIndex),
                        cursor.getString(emailIndex),
                        cursor.getString(passwordIndex),
                        cursor.getString(nameIndex)
                );
                cursor.close();
                db.close();
                return user;
            }
        }
        db.close();
        return null;  // Return null if user not found or column index error
    }

    // Get user's name by username
    public String getNameByUsername(String username) {
        SQLiteDatabase db = this.getReadableDatabase();
        String name = null;

        Cursor cursor = db.query(
                TABLE_USERS,             // Table name
                new String[]{COLUMN_NAME}, // Columns to return
                COLUMN_USERNAME + "=?",  // WHERE clause
                new String[]{username},  // WHERE arguments
                null,                    // Group by
                null,                    // Having
                null                     // Order by
        );

        if (cursor != null && cursor.moveToFirst()) {
            int nameIndex = cursor.getColumnIndex(COLUMN_NAME);
            if (nameIndex != -1) {
                name = cursor.getString(nameIndex); // Fetch the name
            }
            cursor.close();
        }
        db.close();
        return name; // Return name or null if not found
    }

}
