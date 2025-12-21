package org.insigni.server;

import org.mindrot.jbcrypt.BCrypt;

import java.sql.*;

public class UserChecker
{
    public static boolean Init()
    {
        try
        {
            Class.forName("org.h2.Driver");
            connection = DriverManager.getConnection("jdbc:h2:./GliSpeUsers", "sa", "");
        }
        catch (LinkageError | ClassNotFoundException | SQLException _)
        {
            return false;
        }

        try
        {
            statement = connection.createStatement();
        }
        catch (SQLException _)
        {
            try {connection.close();} catch (SQLException _) {}
            connection = null;
            return false;
        }

        try
        {
            statement.executeUpdate
            (
            "CREATE TABLE IF NOT EXISTS users\n" +
                "(\n" +
                "name VARCHAR(32) PRIMARY KEY,\n" +
                "pass_hash VARCHAR(128) NOT NULL\n" +
                ")"
            );
        }
        catch (SQLException _)
        {
            Release();
            return false;
        }
        inited = true;
        return true;
    }

    private static boolean inited = false;
    private static Connection connection;
    private static Statement statement;
    public static boolean CheckUser(String name, String password)
    {
        if (!inited)
            return false;
        //passwordHash()

        try
        {
            ResultSet findUser;
            findUser = statement.executeQuery("SELECT pass_hash FROM users WHERE name LIKE '" + name + '\'');
            if (findUser.next())
            {
                String p2 = findUser.getString(1);
                boolean r = BCrypt.checkpw(password, p2);
                return r;
            }

        }
        catch (SQLException e)
        {
            System.out.println(e.getMessage());
            return false;
        }

        try
        {
            String p2 = BCrypt.hashpw(password, BCrypt.gensalt());
            statement.executeUpdate("INSERT INTO users (name, pass_hash) VALUES ('" + name + "', '" + p2 + "')");
        }
        catch (SQLException _)
        {
            return false;
        }

        return true;
    }

    public static void Release()
    {
        try {statement.close();} catch (SQLException _) {}
        statement = null;
        try {connection.close();} catch (SQLException _) {}
        connection = null;
    }
}
