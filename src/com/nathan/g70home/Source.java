package com.nathan.g70home;

public interface Source {
    String name();
    String services();
    void poll(Sample s, Calib cal);
    void close();
}
