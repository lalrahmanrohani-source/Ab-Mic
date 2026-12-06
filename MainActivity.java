package com.lalrahman.lalmic;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.AudioTrack;
import android.media.MediaRecorder;
import android.media.audiofx.NoiseSuppressor;
import android.media.audiofx.AutomaticGainControl;
import android.os.Bundle;
import android.os.Build;
import android.os.Process;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.graphics.BitmapFactory;

public class MainActivity extends Activity {
    private static final int REQ_MIC = 41;
    private static final int SAMPLE_RATE = 48000;
    private AudioRecord recorder;
    private AudioTrack player;
    private Thread audioThread;
    private volatile boolean running = false;
    private volatile float outputVolume = 0.70f;
    private NoiseSuppressor noiseSuppressor;
    private AutomaticGainControl automaticGain;
    private TextView status;
    private Button startButton, stopButton;
    private SeekBar volumeBar;

    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().setStatusBarColor(Color.rgb(8,20,38));
        getWindow().setNavigationBarColor(Color.rgb(5,11,21));
        buildScreen();
    }

    private GradientDrawable bg(int color, int radius) {
        GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(radius); return d;
    }
    private TextView label(String text, int size, int color, boolean bold) {
        TextView t = new TextView(this); t.setText(text); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }
    private void buildScreen() {
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL); root.setPadding(26, 28, 26, 20);
        root.setBackgroundColor(Color.rgb(8,20,38));

        LinearLayout head = new LinearLayout(this); head.setGravity(Gravity.CENTER_VERTICAL);
        ImageView icon = new ImageView(this); icon.setImageResource(com.lalrahman.lalmic.R.drawable.lal_mic_photo);
        icon.setScaleType(ImageView.ScaleType.CENTER_CROP);
        head.addView(icon, new LinearLayout.LayoutParams(58,58));
        LinearLayout names = new LinearLayout(this); names.setOrientation(LinearLayout.VERTICAL); names.setPadding(14,0,0,0);
        names.addView(label("LAL MIC",21,Color.WHITE,true));
        names.addView(label("BLUETOOTH · NATIVE VERSION 1.1",10,0xFF91A9C6,true));
        head.addView(names, new LinearLayout.LayoutParams(0,-2,1)); root.addView(head);

        ImageView photo = new ImageView(this); photo.setImageResource(R.drawable.lal_mic_photo);
        photo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(174,174); pp.topMargin=34; pp.bottomMargin=18;
        photo.setBackground(bg(0xFF173B60,100)); photo.setClipToOutline(true); root.addView(photo,pp);

        root.addView(label("PHONE MICROPHONE",20,Color.WHITE,true));
        TextView explanation = label("Uses this phone’s built-in microphone. Bluetooth earbud microphone is not selected by this app.",13,0xFF9EB1CA,false);
        explanation.setGravity(Gravity.CENTER); explanation.setPadding(0,8,0,18); root.addView(explanation);
        status = label("READY · Connect Bluetooth earbuds in Android Settings first.",13,0xFFB9CBE0,false);
        status.setGravity(Gravity.CENTER); status.setPadding(12,12,12,12); status.setBackground(bg(0xFF102139,18)); root.addView(status);

        startButton = new Button(this); startButton.setText("START LISTENING"); startButton.setTextColor(Color.WHITE);
        startButton.setBackground(bg(0xFF287FE0,18)); LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,58); bp.topMargin=20; root.addView(startButton,bp);
        stopButton = new Button(this); stopButton.setText("STOP"); stopButton.setEnabled(false); stopButton.setTextColor(Color.WHITE);
        stopButton.setBackground(bg(0xFF26384E,18)); LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,54); sp.topMargin=8; root.addView(stopButton,sp);

        TextView volTitle=label("HEADPHONE VOLUME",12,0xFFB9CBE0,true); LinearLayout.LayoutParams vp=new LinearLayout.LayoutParams(-1,-2); vp.topMargin=22; root.addView(volTitle,vp);
        volumeBar=new SeekBar(this); volumeBar.setMax(100); volumeBar.setProgress(70); root.addView(volumeBar,new LinearLayout.LayoutParams(-1,-2));
        volumeBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar s,int p,boolean u){outputVolume=p/100f;if(player!=null)player.setVolume(outputVolume);}
            public void onStartTrackingTouch(SeekBar s){} public void onStopTrackingTouch(SeekBar s){}
        });
        TextView note=label("For best clarity, keep the phone microphone facing the speaker. Sound quality and delay depend on your phone and Bluetooth earbuds.",11,0xFF7F96B3,false);
        note.setGravity(Gravity.CENTER); note.setPadding(0,16,0,0); root.addView(note);
        setContentView(root);
        startButton.setOnClickListener(v -> { if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED) requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},REQ_MIC); else startAudio(); });
        stopButton.setOnClickListener(v -> stopAudio());
    }

    @Override public void onRequestPermissionsResult(int requestCode,String[] permissions,int[] results){
        super.onRequestPermissionsResult(requestCode,permissions,results);
        if(requestCode==REQ_MIC){ if(results.length>0 && results[0]==PackageManager.PERMISSION_GRANTED) startAudio(); else status.setText("Microphone permission is required. Allow it in Android Settings."); }
    }

    private void startAudio() {
        if(running) return;
        try {
            // Explicitly capture from the phone's built-in microphone (MIC source).
            // Do not enable Bluetooth SCO / communication mode; output remains normal media audio.
            android.media.AudioManager am=(android.media.AudioManager)getSystemService(AUDIO_SERVICE);
            am.setMode(android.media.AudioManager.MODE_NORMAL);
            if(Build.VERSION.SDK_INT < 31) am.setBluetoothScoOn(false);

            int minIn=AudioRecord.getMinBufferSize(SAMPLE_RATE,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT);
            int minOut=AudioTrack.getMinBufferSize(SAMPLE_RATE,AudioFormat.CHANNEL_OUT_MONO,AudioFormat.ENCODING_PCM_16BIT);
            if(minIn<=0 || minOut<=0) throw new IllegalStateException("Audio format is not supported on this device.");
            int buffer=Math.max(Math.max(minIn,minOut)*2, SAMPLE_RATE/5);
            recorder=new AudioRecord(MediaRecorder.AudioSource.MIC,SAMPLE_RATE,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT,buffer);
            AudioAttributes attrs=new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build();
            AudioFormat fmt=new AudioFormat.Builder().setSampleRate(SAMPLE_RATE).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build();
            player=new AudioTrack.Builder().setAudioAttributes(attrs).setAudioFormat(fmt).setBufferSizeInBytes(buffer).setTransferMode(AudioTrack.MODE_STREAM).build();
            if(recorder.getState()!=AudioRecord.STATE_INITIALIZED || player.getState()!=AudioTrack.STATE_INITIALIZED) throw new IllegalStateException("Could not initialize audio devices.");
            try { if(NoiseSuppressor.isAvailable()) noiseSuppressor=NoiseSuppressor.create(recorder.getAudioSessionId()); } catch(Exception ignored){}
            try { if(AutomaticGainControl.isAvailable()) automaticGain=AutomaticGainControl.create(recorder.getAudioSessionId()); } catch(Exception ignored){}
            if(noiseSuppressor!=null) noiseSuppressor.setEnabled(true);
            if(automaticGain!=null) automaticGain.setEnabled(true);
            player.setVolume(outputVolume);
            recorder.startRecording(); player.play(); running=true;
            startButton.setEnabled(false); stopButton.setEnabled(true);
            status.setText("LIVE · PHONE MIC ACTIVE · Bluetooth media output");
            audioThread=new Thread(() -> {
                Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO);
                short[] data=new short[buffer/2];
                while(running && !Thread.currentThread().isInterrupted()) {
                    int read=recorder.read(data,0,data.length,AudioRecord.READ_BLOCKING);
                    if(read>0 && running) player.write(data,0,read,AudioTrack.WRITE_BLOCKING);
                    else if(read<0) break;
                }
            },"LAL-MIC-Audio");
            audioThread.start();
        } catch(Exception e) {
            stopAudio(); status.setText("Could not start: " + e.getMessage());
        }
    }

    private void stopAudio() {
        running=false;
        try { if(recorder!=null) recorder.stop(); } catch(Exception ignored){}
        try { if(player!=null) player.pause(); } catch(Exception ignored){}
        if(audioThread!=null){ try{audioThread.join(300);}catch(InterruptedException ignored){} audioThread=null; }
        if(noiseSuppressor!=null){try{noiseSuppressor.release();}catch(Exception ignored){} noiseSuppressor=null;}
        if(automaticGain!=null){try{automaticGain.release();}catch(Exception ignored){} automaticGain=null;}
        if(recorder!=null){try{recorder.release();}catch(Exception ignored){} recorder=null;}
        if(player!=null){try{player.release();}catch(Exception ignored){} player=null;}
        if(startButton!=null) startButton.setEnabled(true);
        if(stopButton!=null) stopButton.setEnabled(false);
        if(status!=null) status.setText("STOPPED · No audio was recorded or uploaded.");
    }
    @Override protected void onDestroy(){stopAudio();super.onDestroy();}
}
