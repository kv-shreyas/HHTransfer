package android.os;

/**
 * Compile-time stand-in for the framework's android.os.UpdateEngine (a @SystemApi class, so it isn't
 * in the public SDK's android.jar). Only the signatures matter: the app is built against this and
 * the phone's own framework class is used at run time. Signatures follow Android 14 (API 34).
 * Nothing here is ever executed; OSUpdateEngine.jar is compile-only and isn't packaged in the APK.
 */
public class UpdateEngine {
    public UpdateEngine() { throw new RuntimeException("Stub"); }

    public boolean bind(UpdateEngineCallback callback, Handler handler) { throw new RuntimeException("Stub"); }

    public boolean bind(UpdateEngineCallback callback) { throw new RuntimeException("Stub"); }

    /** Applies the A/B payload at [url] ("file://..."), with the key=value lines of payload_properties.txt. */
    public void applyPayload(String url, long offset, long size, String[] headerKeyValuePairs) { throw new RuntimeException("Stub"); }

    public void cancel() { throw new RuntimeException("Stub"); }

    public void suspend() { throw new RuntimeException("Stub"); }

    public void resume() { throw new RuntimeException("Stub"); }

    public void resetStatus() { throw new RuntimeException("Stub"); }

    public boolean unbind() { throw new RuntimeException("Stub"); }

    /** update_engine's status values, as UpdateEngineCallback.onStatusUpdate reports them. */
    public static final class UpdateStatusConstants {
        private UpdateStatusConstants() {}
        public static final int IDLE = 0;
        public static final int CHECKING_FOR_UPDATE = 1;
        public static final int UPDATE_AVAILABLE = 2;
        public static final int DOWNLOADING = 3;
        public static final int VERIFYING = 4;
        public static final int FINALIZING = 5;
        public static final int UPDATED_NEED_REBOOT = 6;
        public static final int REPORTING_ERROR_EVENT = 7;
        public static final int ATTEMPTING_ROLLBACK = 8;
        public static final int DISABLED = 9;
    }

    /** update_engine's result codes, as onPayloadApplicationComplete reports them. */
    public static final class ErrorCodeConstants {
        private ErrorCodeConstants() {}
        public static final int SUCCESS = 0;
        public static final int ERROR = 1;
        public static final int FILESYSTEM_COPIER_ERROR = 4;
        public static final int POST_INSTALL_RUNNER_ERROR = 5;
        public static final int PAYLOAD_MISMATCHED_TYPE_ERROR = 6;
        public static final int INSTALL_DEVICE_OPEN_ERROR = 7;
        public static final int KERNEL_DEVICE_OPEN_ERROR = 8;
        public static final int DOWNLOAD_TRANSFER_ERROR = 9;
        public static final int PAYLOAD_HASH_MISMATCH_ERROR = 10;
        public static final int PAYLOAD_SIZE_MISMATCH_ERROR = 11;
        public static final int DOWNLOAD_PAYLOAD_VERIFICATION_ERROR = 12;
        public static final int PAYLOAD_TIMESTAMP_ERROR = 51;
        public static final int UPDATED_BUT_NOT_ACTIVE = 52;
        public static final int NOT_ENOUGH_SPACE = 60;
        public static final int DEVICE_CORRUPTED = 61;
    }
}
