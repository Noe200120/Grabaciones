package com.example.grabaciones;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.content.ContentValues;
import android.database.Cursor;

import java.util.ArrayList;
import java.util.List;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "audio_db.db";
    private static final int DB_VERSION = 1;

    public static final String TABLE_NAME = "AudioRecordings";
    public static final String COL_ID = "_id";
    public static final String COL_NAME = "audio_name";
    public static final String COL_DATA = "audio_data";
    public static final String COL_DURATION = "duration";
    public static final String COL_DATE = "record_date";

    private static final String CREATE_TABLE =
            "CREATE TABLE " + TABLE_NAME + " (" +
                    COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COL_NAME + " TEXT, " +
                    COL_DATA + " BLOB, " +
                    COL_DURATION + " INTEGER, " +
                    COL_DATE + " TEXT" +
                    ");";

    public DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(CREATE_TABLE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_NAME);
        onCreate(db);
    }


    public long insertRecording(String name, byte[] data, int duration, String date) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_NAME, name);
        values.put(COL_DATA, data);
        values.put(COL_DURATION, duration);
        values.put(COL_DATE, date);
        return db.insert(TABLE_NAME, null, values);
    }


    public List<AudioRecording> getAllRecordings() {
        List<AudioRecording> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.query(TABLE_NAME, null, null, null, null, null, COL_ID + " DESC");

        if (c != null) {
            while (c.moveToNext()) {
                long id = c.getLong(c.getColumnIndexOrThrow(COL_ID));
                String name = c.getString(c.getColumnIndexOrThrow(COL_NAME));
                byte[] data = c.getBlob(c.getColumnIndexOrThrow(COL_DATA));
                int duration = c.getInt(c.getColumnIndexOrThrow(COL_DURATION));
                String date = c.getString(c.getColumnIndexOrThrow(COL_DATE));

                list.add(new AudioRecording(id, name, data, duration, date));
            }
            c.close();
        }
        return list;
    }


    public void deleteRecording(long id) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE_NAME, COL_ID + "=?", new String[]{String.valueOf(id)});
    }
}