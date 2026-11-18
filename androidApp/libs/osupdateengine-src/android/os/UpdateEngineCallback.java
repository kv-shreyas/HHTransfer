package android.os;

/** Compile-time stand-in for the framework's android.os.UpdateEngineCallback (@SystemApi); see UpdateEngine. */
public abstract class UpdateEngineCallback {
    public abstract void onStatusUpdate(int status, float percent);

    public abstract void onPayloadApplicationComplete(int errorCode);
}
