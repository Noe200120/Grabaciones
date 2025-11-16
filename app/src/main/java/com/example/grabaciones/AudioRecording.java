package com.example.grabaciones;

public class AudioRecording {
    private long id;
    private String name;
    private byte[] data;
    private int duration;
    private String date;

    public AudioRecording(long id, String name, byte[] data, int duration, String date) {
        this.id = id;
        this.name = name;
        this.data = data;
        this.duration = duration;
        this.date = date;
    }

    public long getId() { return id; }
    public String getName() { return name; }
    public byte[] getData() { return data; }
    public int getDuration() { return duration; }
    public String getDate() { return date; }
}
