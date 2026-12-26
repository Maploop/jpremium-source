package me.maploop.jpremium.common;

import java.sql.Connection;

public interface IDatabaseHolder {
    void configureHikari();

    void close();

    Connection getConnection();
}
