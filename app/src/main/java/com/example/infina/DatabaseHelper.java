package com.example.infina;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/**
 * SQLite database helper for managing local user storage.
 * Handles creation, upgrades, and CRUD operations on the "users" table.
 * Used by LoginActivity and SignupActivity to persist and verify user credentials.
 */
public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "users.db";
    private static final int DATABASE_VERSION = 1;

    private static final String TABLE_USERS = "users";
    private static final String COLUMN_USERNAME = "username";
    private static final String COLUMN_PHONE = "phone";
    private static final String COLUMN_EMAIL = "email";
    private static final String COLUMN_PASSWORD = "password";
    private static final String COLUMN_NAME = "name";

    /**
     * Creates a new DatabaseHelper instance.
     *
     * @param context the application context used to open or create the database
     */
    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    /**
     * Called when the database is first created.
     * Creates the "users" table with columns for username (primary key), phone, email, password, and name.
     *
     * @param db the SQLite database instance
     */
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

    /**
     * Called when the database needs to be upgraded to a newer version.
     * Place ALTER TABLE or migration logic here as the schema evolves.
     *
     * @param db         the SQLite database instance
     * @param oldVersion the previous schema version
     * @param newVersion the new schema version
     */
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < newVersion) {
            // Schema upgrade logic here, for example:
            // db.execSQL("ALTER TABLE " + TABLE_USERS + " ADD COLUMN new_column TEXT;");
        }
    }

    /**
     * Inserts a new user record into the database.
     * Silently skips the insertion if the username already exists to prevent duplicates.
     *
     * @param user the {@link User} object containing all fields to be stored
     */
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

    /**
     * Checks whether a given username is already registered in the database.
     * Used during signup to prevent duplicate accounts.
     *
     * @param username the username to check
     * @return true if the username exists, false otherwise
     */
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

    /**
     * Looks up a user by username and password for login validation.
     *
     * @param username the entered username
     * @param password the entered password
     * @return the matching {@link User} object, or null if credentials are invalid
     */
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

    /**
     * Retrieves the display name for a given username.
     * Used by MainActivity to show a personalized welcome message.
     *
     * @param username the username whose name is to be fetched
     * @return the user's full name, or null if not found
     */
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
