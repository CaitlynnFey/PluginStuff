package dev.piplabs.storage;

import dev.piplabs.PluginBase;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.*;
import java.util.logging.Logger;

// JSON is a **hilariously** bad way to implement this, I am aware lol
// yes, this too uses the assumption we made with the database:
// because of our hashmap, read/write from/to persistent storage won't be overly frequent
// this exact implementation has the issue that every read/write needs to read the entire file
// (hence JSON being bad for this purpose).
// The good part about writing examples/for review is that I can just point out that I know the issues of my code
// Just connect to a file db. Or spin up postgres or whatever. don't *actually* use this.
// it's pretty good as a fall-back though. Much like the excrement that this is, this only smears, it doesn't break
public class FileHandler implements StorageHandler {

    private final Logger logger;
    private final File storage;

    public FileHandler(PluginBase plugin) {
        this.logger = plugin.getLogger();

        storage = new File(plugin.getDataFolder(), "storage.json");
        try {
            //noinspection ResultOfMethodCallIgnored
            if(storage.createNewFile())  // creates file if and only if it doesn't exist. exactly what we want!
                saveData(new JSONArray()); // :+1:

            } catch (IOException e) {
            logException(e, "initialisation");
            logger.severe("Unable to initialise local storage. Plugin will be disabled.");
            plugin.failGracefully();
        }
    }

    @Override
    public void flushAndPop(String uuid) {
        JSONArray data = new JSONArray(readFile());
        for (int i = 0; i < data.length(); i++) {
            if(uuid.equals(data.getJSONObject(i).getString("uuid")))
                data.getJSONObject(i).put("value", PluginBase.counter.get(uuid));
        }
        saveData(data);
        PluginBase.counter.remove(uuid);

    }

    @Override
    public void flushAll() {
        //I love n^2. Yes this is the "best" solution I could think of at this moment. JSON is not ideal for this lol.
        //why did I go with it again?
        JSONArray data = new JSONArray(readFile());
        PluginBase.counter.forEach((uuid, value) -> {
            // essentially just the flush and pop logic
            for (int i = 0; i < data.length(); i++) {
                if(uuid.equals(data.getJSONObject(i).getString("uuid"))) {
                    data.getJSONObject(i).put("value", value);
                }
            }
        });

        saveData(data);
    }

    @Override
    public int getOrCreate(String uuid) {
        JSONArray data = new JSONArray(readFile());
        for (int i = 0; i < data.length(); i++) {
            if(uuid.equals(data.getJSONObject(i).getString("uuid")))
                return data.getJSONObject(i).getInt("value");
        }
        data.put(new JSONObject().put("uuid", uuid).put("value", 1));
        saveData(data);
        return 1;
    }

    @Override
    public void cleanup() {
        // not needed
    }

    private String readFile() {
        try {
            BufferedReader reader = new BufferedReader(new FileReader(storage));
            StringBuilder sb = new StringBuilder();
            String line;
            String ls = System.lineSeparator();
            while ((line = reader.readLine()) != null) {
                sb.append(line);
                sb.append(ls);
            }
            reader.close();
            return sb.toString();
        } catch (IOException e) {
            logException(e, "reading data");
        }
        return "";
    }

    private void saveData(JSONArray a) {
        PrintWriter o;
        try {
            o = new PrintWriter(storage);
        } catch (FileNotFoundException e) {
            throw new RuntimeException(e); // this should never, ever happen.
        }
        o.print(a);
        o.close();
    }

    private void logException(IOException e, String context) {
        logger.severe("IOException in " + context + ". " + e.getMessage());
    }
}
