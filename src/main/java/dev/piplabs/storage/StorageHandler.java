package dev.piplabs.storage;

public interface StorageHandler {
    void flushAndPop(String uuid);
    void flushAll();
    int getOrCreate(String uuid);
    void cleanup();
}
