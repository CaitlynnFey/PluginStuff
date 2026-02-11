package dev.piplabs.storage;

// A friend asked me why this isn't called IStorageHandler. I will spare you the quote from the kernel style guide but
// let it be known I agree with the notion that Hungarian notation isn't useful.
public interface StorageHandler {
    void flushAndPop(String uuid);
    void flushAll();
    int getOrCreate(String uuid);
    void cleanup();
}
