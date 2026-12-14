package com.ios27.liquidkeyboard;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.widget.Toast;

import java.util.ArrayList;

public class VoiceInputActivity extends Activity {

    private static final int REQ_VOICE = 2026;
    private static final int REQ_MIC_PERM = 2027;
    private String lang = "fa-IR";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Intent in = getIntent();
        lang = in != null && in.getStringExtra("lang") != null ? in.getStringExtra("lang") : "fa-IR";
        String mode = in != null ? in.getStringExtra("mode") : "dialog_fallback";

        if ("request_permission".equals(mode)) {
            if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                IOS27InputMethodService.onMicPermissionGranted();
                finishQuietly();
            } else {
                requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_MIC_PERM);
            }
            return;
        }
        launchSystemVoiceDialog();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_MIC_PERM) {
            if (grantResults != null && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                IOS27InputMethodService.onMicPermissionGranted();
                finishQuietly();
            } else {
                launchSystemVoiceDialog();
            }
        }
    }

    private void launchSystemVoiceDialog() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, lang);
        intent.putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false);
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, lang.startsWith("fa") ? "حالا صحبت کنید..." : "Speak Now...");
        try {
            startActivityForResult(intent, REQ_VOICE);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "سرویس تایپ صوتی گوگل روی گوشی نصب یا فعال نیست", Toast.LENGTH_LONG).show();
            finishQuietly();
        } catch (Throwable t) {
            finishQuietly();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_VOICE && resultCode == RESULT_OK && data != null) {
            ArrayList<String> results = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (results != null && !results.isEmpty()) {
                String text = results.get(0);
                if (text != null && !text.trim().isEmpty()) {
                    IOS27InputMethodService.deliverVoiceResult(text.trim());
                }
            }
        }
        finishQuietly();
    }

    private void finishQuietly() {
        finish();
        overridePendingTransition(0, 0);
    }
}
