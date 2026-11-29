package com.example.sensoractivity;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

public class MainActivity extends AppCompatActivity implements SensorEventListener {


    private NotificationManager notificationManager;
    private int NOTIFICATION = 1;
    private int NOTIFICATION_BAT = 2;
    private static final String CHANNEL_ID = "canal_capteurs";
    private SensorManager sensorManager;
    private Sensor lightSensor;
    private View rootLayout;
    private TextView textView;
    private TextView textBattery;
    private boolean dejaSombre = false;
    private boolean dejaBatterie = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        rootLayout = findViewById(R.id.main);
        textView = findViewById(R.id.textView);
        textBattery = findViewById(R.id.textBattery);

        notificationManager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel canal = new NotificationChannel(
                    CHANNEL_ID,
                    "Capteurs",
                    NotificationManager.IMPORTANCE_HIGH);
            notificationManager.createNotificationChannel(canal);
        }
        if (Build.VERSION.SDK_INT >= 33
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }

        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        lightSensor = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT);
    }

    private void envoyerNotification(int id, String titre, String texte) {
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this,
                0,
                new Intent(this, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE);
        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setTicker(titre).setWhen(System.currentTimeMillis()).setContentTitle(titre).setContentText(texte).setContentIntent(pendingIntent).setOngoing(false)
                .build();
        notificationManager.notify(id, notification);
    }
    @Override
    protected void onResume() {
        super.onResume();
        sensorManager.registerListener(this, lightSensor, SensorManager.SENSOR_DELAY_NORMAL);
        registerReceiver(batteryReceiver, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
    }
    @Override
    protected void onPause() {
        super.onPause();
        sensorManager.unregisterListener(this);
        unregisterReceiver(batteryReceiver);
    }
    @Override
    public void onSensorChanged(SensorEvent event) {
        float lux = event.values[0];
        textView.setText("Light: " + lux + " lux");

        if (lux < 10) {
            rootLayout.setBackgroundColor(Color.BLACK);
            textView.setTextColor(Color.WHITE);
            textBattery.setTextColor(Color.WHITE);
        }
        else {
            rootLayout.setBackgroundColor(Color.LTGRAY);
            textView.setTextColor(Color.BLACK);
            textBattery.setTextColor(Color.BLACK);
        }
        if (lux < 10 && !dejaSombre) {

            envoyerNotification(NOTIFICATION, "Il fait sombre", "Luminosité : " + lux + " lux");
            dejaSombre = true;
        }

        if (lux >= 10) {
            dejaSombre = false;

        }}

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }
    private BroadcastReceiver batteryReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
            int pourcentage = level * 100 / scale;

            textBattery.setText("Battery: " + pourcentage + "%");
            if (pourcentage <= 20 && !dejaBatterie) {
                envoyerNotification(NOTIFICATION_BAT, "Batterie faible", "Il reste " + pourcentage + "%");
                dejaBatterie = true;
            }
            if (pourcentage > 20) {
                dejaBatterie = false;
            }
        }};
}