package com.mobappdev.spotfix;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.mobappdev.spotfix.data.AuthHelper;
import com.mobappdev.spotfix.data.DataCallback;
import com.mobappdev.spotfix.models.User;
import com.mobappdev.spotfix.utils.NavHelper;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        com.mobappdev.spotfix.utils.NotificationHelper.createNotificationChannels(this);
        AuthHelper.get().restoreSession(new DataCallback<User>() {
            @Override
            public void onSuccess(User user) {
                if (isFinishing() || isDestroyed()) return;
                NavHelper.openHomeFor(MainActivity.this, user);
            }

            @Override
            public void onError(int messageRes) {
                if (isFinishing() || isDestroyed()) return;
                NavHelper.openLogin(MainActivity.this);
            }
        });
    }
}
