package cl.sportcenter.dao;

import java.io.*;
import java.sql.*;
import java.util.*;

public final class DbConnection {
    private static final Properties P = new Properties();

    static {
        try (InputStream in = DbConnection.class.getResourceAsStream("/database.properties")) {
            if (in != null) P.load(in);
        } catch (Exception e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private DbConnection() {
    }

    public static Connection abrir() throws SQLException {
        return DriverManager.getConnection(P.getProperty("db.url"), P.getProperty("db.user"), P.getProperty("db.password"));
    }
}
