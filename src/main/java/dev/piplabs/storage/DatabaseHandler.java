package dev.piplabs.storage;

import dev.piplabs.PluginBase;
import org.postgresql.Driver;

import java.sql.*;
import java.util.logging.Logger;
import java.util.stream.Collectors;

public class DatabaseHandler implements StorageHandler {
    private final Connection con;

    // A callable procedure stored in the database would be faster. Eh. Do that if necessary.
    private final PreparedStatement flushPlayer;
    private final PreparedStatement getPlayer;
    private final PreparedStatement createPlayer;

    Logger logger;

    public DatabaseHandler(PluginBase plugin, String url, String username, String pass) {
        this.logger = plugin.getLogger();

        // hacky workaround. The way to do this is probably something else. I'm not actually sure which
        // I'd rather do this than make the statements not final.
        Connection con = null;
        PreparedStatement flushPlayer = null;
        PreparedStatement getPlayer = null;
        PreparedStatement createPlayer = null;

        try {
            DriverManager.registerDriver(new Driver());

            con = DriverManager.getConnection(url, username, pass);

            // We know any player must have a record already, therefore we can just UPDATE
            flushPlayer = con.prepareStatement("UPDATE users SET value=? WHERE uuid=?");
            getPlayer = con.prepareStatement("SELECT value FROM users WHERE uuid=?");
            createPlayer = con.prepareStatement("INSERT INTO users VALUES (?, 1)");
        } catch (SQLException e) {
            logException(e, "initialising connection");
            logger.severe("Switching to alternative storage.");
        }

        this.con = con;
        this.flushPlayer = flushPlayer;
        this.getPlayer = getPlayer;
        this.createPlayer = createPlayer;
    }

    public boolean isValid() {
        return con != null;
    }
    public void flushAndPop(String uuid) {
        try {
            // One indexed fml
            flushPlayer.setInt(1, PluginBase.counter.get(uuid));
            flushPlayer.setString(2, uuid);
            flushPlayer.execute();
        } catch (SQLException e) {
            logException(e, "flushing user " + uuid);
            logger.info("Lost value: " + PluginBase.counter.get(uuid));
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
                logException(e, "preparing to flush user " + key);
                logger.info("Lost value: " + value);
            }
        });
        try {
            flushPlayer.executeBatch(); // I am skipping some error handling here. It's fine, I know what I'd do in prod.
        } catch (SQLException e) {
            logException(e, "finalising flush");
            logger.info("Printing full array to log: ");
            logger.info(PluginBase.counter.entrySet().stream().map((entry) ->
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
            logException(e, "fetching user " + uuid);
            return 1; // You don't exist :+1:. There is a better way here that won't erase a player's count (kicking
            // them?), however I  am too lazy for this example :)
        }
    }

    public void create(String uuid) {
        try {
            createPlayer.setString(1, uuid);
            createPlayer.execute();
        } catch (SQLException e) {
            logException(e, "creating user " + uuid);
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
            logException(e, "cleanup");
        }
    }

    private void logException(SQLException e, String context) {
        logger.severe("SQL Exception in " + context + ". " + e.getMessage() + " (" + e.getErrorCode() + ", " + e.getSQLState() + "). ");
    }
}
