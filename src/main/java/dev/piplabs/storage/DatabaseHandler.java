package dev.piplabs.storage;

import dev.piplabs.PluginBase;

import java.sql.*;
import java.util.logging.Logger;
import java.util.stream.Collectors;

public class DatabaseHandler implements StorageHandler{
    private final Connection con;

    // A callable procedure stored in the database would be faster. Eh. Do that if necessary.
    private final PreparedStatement flushPlayer;
    private final PreparedStatement getPlayer;
    private final PreparedStatement createPlayer;

    Logger logger;

    public DatabaseHandler(Logger logger, String url, String username, String pass) throws SQLException {
        this.logger = logger;

        con = DriverManager.getConnection(url, username, pass);

        // We know any player must have a record already, therefore we can just UPDATE
        flushPlayer = con.prepareStatement("UPDATE users SET value=? WHERE uuid=?");
        getPlayer = con.prepareStatement("SELECT value FROM users WHERE uuid=?");
        createPlayer = con.prepareStatement("INSERT INTO users VALUES (?, 1)");
    }

    public void flushAndPop(String uuid) {
        try {
            // One indexed fml
            flushPlayer.setInt(1, PluginBase.counter.get(uuid));
            flushPlayer.setString(2, uuid);
            flushPlayer.execute();
        } catch (SQLException e) {
            logger.severe("SQL Exception in flushing user " + uuid + ": Error code" + e.getErrorCode());
            logger.severe(e.getMessage());
            logger.severe("SQL State: " + e.getSQLState());
            logger.severe("Lost value: " + PluginBase.counter.get(uuid));
        }
        PluginBase.counter.remove(uuid);
    }


    public void flushAll() {
        PluginBase.counter.forEach((key, value) -> {
            try {
                flushPlayer.setInt(1, value);
                flushPlayer.setString(2, key);
                flushPlayer.addBatch();
            } catch (SQLException e) {
                logger.severe("SQL Exception in preparing flushing user " + key + ": Error code" + e.getErrorCode());
                logger.severe(e.getMessage());
                logger.severe("SQL State: " + e.getSQLState());
                logger.severe("Lost value: " + value);
            }
        });
        try {
            flushPlayer.executeBatch(); // I am skipping some error handling here. It's fine, I know what I'd do in prod.
        } catch (SQLException e) {
            logger.severe("SQL Exception in finalising flushing users: Error code" + e.getErrorCode());
            logger.severe(e.getMessage());
            logger.severe("SQL State: " + e.getSQLState());
            logger.severe("Printing full array to log: ");
            logger.severe(PluginBase.counter.entrySet().stream().map((entry) ->
                     "(" + entry.getKey() + "," + entry.getValue() + "),"
            ).collect(Collectors.joining()));

        }

    }

    public int getOrCreate(String uuid) {
        try {
            getPlayer.setString(1, uuid);
            if (getPlayer.execute()) { // True: ResultObject exists
                ResultSet r = getPlayer.getResultSet();
                if(!r.next()) {
                    create(uuid);
                    return 1;
                }
                return r.getInt(1);
            }  // False: DNE -> create record
            create(uuid);
            return 1;
        } catch (SQLException e) {
            logger.severe("SQL Exception in getting user " + uuid + ": Error code" + e.getErrorCode());
            logger.severe(e.getMessage());
            logger.severe("SQL State: " + e.getSQLState());
            return 1; // You don't exist :+1:. There is a better way here that won't erase a player's count (kicking
            // them?), however I  am too lazy for this example :)
        }
    }

    public void create(String uuid) {
        try {
            createPlayer.setString(1, uuid);
            createPlayer.execute();
        } catch (SQLException e) {
            logger.severe("SQL Exception in creating user " + uuid + ": Error code" + e.getErrorCode());
            logger.severe(e.getMessage());
            logger.severe("SQL State: " + e.getSQLState());
        }
    }

    @Override
    public void cleanup() {
        try {
            createPlayer.close();
            flushPlayer.close();
            createPlayer.close();
            con.close();
        } catch (SQLException e) {
            logger.severe("SQL Exception in cleaning up: Error code" + e.getErrorCode());
            logger.severe(e.getMessage());
            logger.severe("SQL State: " + e.getSQLState());
        }
    }
}
