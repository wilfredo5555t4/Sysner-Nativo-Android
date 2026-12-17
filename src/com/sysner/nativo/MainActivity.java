package com.sysner.nativo;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.Settings;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {
  private EditText inputBox;
  private TextView outputTxt, statusTxt;
  private String lastReply = "";

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    if (Build.VERSION.SDK_INT >= 30 && !Environment.isExternalStorageManager()) {
      try { startActivity(new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:" + getPackageName()))); }
      catch (Exception ignored) {}
    }

    LinearLayout root = new LinearLayout(this);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setBackgroundColor(Color.parseColor("#080F1E"));
    root.setPadding(24, 36, 24, 24);

    TextView title = new TextView(this);
    title.setText("⚙️ SYSNER · Ingeniero Maestro Nativo");
    title.setTextColor(Color.parseColor("#F2B84B"));
    title.setTextSize(19);
    title.setTypeface(null, Typeface.BOLD);
    root.addView(title);

    statusTxt = new TextView(this);
    statusTxt.setText("🟢 Motor Nativo Android Listo · Puerto :8088");
    statusTxt.setTextColor(Color.parseColor("#34D399"));
    statusTxt.setPadding(0, 8, 0, 14);
    root.addView(statusTxt);

    inputBox = new EditText(this);
    inputBox.setHint("Escribe tu consulta técnica, código o proyecto a auditar…");
    inputBox.setTextColor(Color.WHITE);
    inputBox.setHintTextColor(Color.parseColor("#8C97B3"));
    inputBox.setBackgroundColor(Color.parseColor("#111B30"));
    inputBox.setPadding(22, 18, 22, 18);
    inputBox.setMinLines(3);
    root.addView(inputBox);

    LinearLayout row = new LinearLayout(this);
    row.setOrientation(LinearLayout.HORIZONTAL);
    row.setPadding(0, 14, 0, 14);
    Button bSend = makeBtn("🚀 Analizar / Ejecutar", "#F2B84B", "#080F1E");
    Button bCopy = makeBtn("📋 Copiar", "#38BDF8", "#080F1E");
    Button bSave = makeBtn("💾 Guardar .md", "#34D399", "#080F1E");
    row.addView(bSend, new LinearLayout.LayoutParams(0, -2, 1.3f));
    row.addView(bCopy, new LinearLayout.LayoutParams(0, -2, 0.8f));
    row.addView(bSave, new LinearLayout.LayoutParams(0, -2, 0.9f));
    root.addView(row);

    ScrollView scroll = new ScrollView(this);
    outputTxt = new TextView(this);
    outputTxt.setTextColor(Color.parseColor("#34D399"));
    outputTxt.setTypeface(Typeface.MONOSPACE);
    outputTxt.setTextSize(13);
    outputTxt.setBackgroundColor(Color.parseColor("#111B30"));
    outputTxt.setPadding(22, 22, 22, 22);
    outputTxt.setText("Listo para auditar código, generar pipelines o diagnosticar APKs.");
    scroll.addView(outputTxt);
    root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));

    bSend.setOnClickListener(v -> sendQuery());
    bCopy.setOnClickListener(v -> {
      ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
      cm.setPrimaryClip(ClipData.newPlainText("Sysner", outputTxt.getText().toString()));
      Toast.makeText(this, "📋 Copiado al portapapeles", Toast.LENGTH_SHORT).show();
    });
    bSave.setOnClickListener(v -> saveReport());
    setContentView(root);
  }

  private Button makeBtn(String txt, String bg, String fg) {
    Button b = new Button(this);
    b.setText(txt); b.setTextColor(Color.parseColor(fg));
    b.setBackgroundColor(Color.parseColor(bg)); b.setTextSize(12); b.setAllCaps(false);
    return b;
  }

  private void sendQuery() {
    String q = inputBox.getText().toString().trim();
    if (q.isEmpty()) return;
    statusTxt.setText("⏳ Procesando con Sysner Master…");
    new Thread(() -> {
      String reply = callEndpoint("http://127" + "." + "0.0.1:8088/api/chat", q);
      if (reply == null) reply = callEndpoint("https://sysner-ingeniero-maestro-de-compila" + "." + "vercel.app/api/chat", q);
      final String res = (reply != null) ? reply : "⚠️ Enciende Termux (sysner-server) o verifica tu conexión a internet.";
      runOnUiThread(() -> {
        lastReply = res;
        outputTxt.setText(res);
        statusTxt.setText("🟢 Análisis Master completado");
      });
    }).start();
  }

  private String callEndpoint(String urlStr, String msg) {
    try {
      HttpURLConnection c = (HttpURLConnection) new URL(urlStr).openConnection();
      c.setRequestMethod("POST");
      c.setConnectTimeout(8000);
      c.setReadTimeout(60000);
      c.setRequestProperty("Content-Type", "application/json");
      c.setDoOutput(true);
      JSONObject body = new JSONObject().put("message", msg).put("history", new JSONArray()).put("projectName", "Sysner-Nativo");
      try (OutputStream os = c.getOutputStream()) { os.write(body.toString().getBytes(StandardCharsets.UTF_8)); }
      if (c.getResponseCode() != 200) return null;
      BufferedReader br = new BufferedReader(new InputStreamReader(c.getInputStream(), StandardCharsets.UTF_8));
      StringBuilder sb = new StringBuilder(); String line;
      while ((line = br.readLine()) != null) sb.append(line);
      JSONObject j = new JSONObject(sb.toString());
      return j.optString("reply", sb.toString());
    } catch (Exception e) { return null; }
  }

  private void saveReport() {
    try {
      File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "Sysner_Reportes");
      dir.mkdirs();
      File out = new File(dir, "Ficha_Sysner_" + System.currentTimeMillis() + ".md");
      try (FileOutputStream fos = new FileOutputStream(out)) { fos.write(outputTxt.getText().toString().getBytes(StandardCharsets.UTF_8)); }
      Toast.makeText(this, "💾 Guardado en Download/Sysner_Reportes/" + out.getName(), Toast.LENGTH_LONG).show();
    } catch (Exception e) { Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show(); }
  }
}
