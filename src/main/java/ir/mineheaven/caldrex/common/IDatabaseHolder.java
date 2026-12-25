package ir.mineheaven.caldrex.common;

import java.sql.Connection;

public interface IDatabaseHolder {
    void configureHikari();

    void close();

    Connection getConnection();
}
