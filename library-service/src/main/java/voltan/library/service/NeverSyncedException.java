package voltan.library.service;

public class NeverSyncedException extends RuntimeException {
    NeverSyncedException() {
        super("The library has not been synced yet");
    }
}
