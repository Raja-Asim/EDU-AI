
package com.edusmart.ai;

import android.app.Application;
import android.util.Log;

import com.google.firebase.FirebaseApp;
import com.google.firebase.appcheck.FirebaseAppCheck;
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory;
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory;

public class EduSmartApplication extends Application {

    private static final String TAG = "EduSmartApplication";

    @Override
    public void onCreate() {
        super.onCreate();

        FirebaseApp.initializeApp(this);

        FirebaseAppCheck firebaseAppCheck = FirebaseAppCheck.getInstance();

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Initializing Firebase App Check with DebugAppCheckProviderFactory.");
            Log.d(TAG, "Note: If you receive '403 App attestation failed' from AppCheck, look for the 'DebugAppCheckProvider' secret token in Logcat and register it in the Firebase Console under Security -> App Check -> Apps -> Manage debug tokens.");
            firebaseAppCheck.installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
            );
        } else {
            Log.d(TAG, "Initializing Firebase App Check with PlayIntegrityAppCheckProviderFactory.");
            firebaseAppCheck.installAppCheckProviderFactory(
                    PlayIntegrityAppCheckProviderFactory.getInstance()
            );
        }
    }
}
