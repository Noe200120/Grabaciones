package com.example.grabaciones;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.Manifest;
import android.content.pm.PackageManager;
import android.media.MediaRecorder;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final int REQ_PERMISOS = 123;

    private EditText etNombre;
    private TextView tvTiempo;
    private Button btnGrabar, btnGuardar, btnCancelar;
    private RecyclerView rvGrabaciones;

    private DatabaseHelper dbHelper;
    private RecordingsAdapter adapter;
    private List<AudioRecording> listaGrabaciones = new ArrayList<>();

    private MediaRecorder mediaRecorder;
    private String rutaTemp;
    private long tiempoInicio = 0L;
    private int duracionSegundos = 0;

    private Handler handler = new Handler();
    private Runnable runnableTiempo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etNombre = findViewById(R.id.etNombreGrabacion);
        tvTiempo = findViewById(R.id.tvTiempo);
        btnGrabar = findViewById(R.id.btnGrabar);
        btnGuardar = findViewById(R.id.btnGuardar);
        btnCancelar = findViewById(R.id.btnCancelar);
        rvGrabaciones = findViewById(R.id.rvGrabaciones);

        dbHelper = new DatabaseHelper(this);

        rvGrabaciones.setLayoutManager(new LinearLayoutManager(this));
        adapter = new RecordingsAdapter(this, listaGrabaciones, dbHelper);
        rvGrabaciones.setAdapter(adapter);

        cargarGrabaciones();

        btnGrabar.setOnClickListener(v -> {
            if (!tienePermisos()) {
                pedirPermisos();
            } else {
                if (mediaRecorder == null) iniciarGrabacion();
                else detenerGrabacion();
            }
        });

        btnGuardar.setOnClickListener(v -> guardarGrabacion());
        btnCancelar.setOnClickListener(v -> cancelarGrabacion());
    }

    private boolean tienePermisos() {
        return ContextCompat.checkSelfPermission(this,
                Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
    }

    private void pedirPermisos() {
        ActivityCompat.requestPermissions(this,
                new String[]{Manifest.permission.RECORD_AUDIO},
                REQ_PERMISOS);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        if (requestCode == REQ_PERMISOS &&
                grantResults.length > 0 &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED) {

            Toast.makeText(this, "Permisos concedidos", Toast.LENGTH_SHORT).show();
        }
    }


    private void iniciarGrabacion() {
        try {
            File dir = getExternalFilesDir(Environment.DIRECTORY_MUSIC);
            if (!dir.exists()) dir.mkdirs();

            rutaTemp = new File(dir, "temp_record.m4a").getAbsolutePath();

            mediaRecorder = new MediaRecorder();
            mediaRecorder.setAudioSource(MediaRecorder.AudioSource.MIC);

            // FORMATO CORRECTO
            mediaRecorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            mediaRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            mediaRecorder.setAudioEncodingBitRate(128000);
            mediaRecorder.setAudioSamplingRate(44100);

            mediaRecorder.setOutputFile(rutaTemp);
            mediaRecorder.prepare();
            mediaRecorder.start();

            tiempoInicio = System.currentTimeMillis();
            iniciarCronometro();

            btnGrabar.setText("DETENER");
            btnGuardar.setEnabled(false);
            btnCancelar.setEnabled(true);

            Toast.makeText(this, "Grabando...", Toast.LENGTH_SHORT).show();

        } catch (Exception e) {
            Toast.makeText(this, "Error al grabar", Toast.LENGTH_SHORT).show();
        }
    }


    private void detenerGrabacion() {
        try { mediaRecorder.stop(); } catch (Exception ignored) {}
        mediaRecorder.release();
        mediaRecorder = null;

        detenerCronometro();

        btnGrabar.setText("GRABAR");
        btnGuardar.setEnabled(true);
        btnCancelar.setEnabled(true);
    }

    private void iniciarCronometro() {
        runnableTiempo = () -> {
            long ahora = System.currentTimeMillis();
            duracionSegundos = (int) ((ahora - tiempoInicio) / 1000);

            int min = duracionSegundos / 60;
            int seg = duracionSegundos % 60;

            tvTiempo.setText(String.format("%02d:%02d", min, seg));
            handler.postDelayed(runnableTiempo, 500);
        };
        handler.post(runnableTiempo);
    }

    private void detenerCronometro() {
        handler.removeCallbacks(runnableTiempo);
    }

    private void guardarGrabacion() {
        try {
            File file = new File(rutaTemp);
            FileInputStream fis = new FileInputStream(file);
            ByteArrayOutputStream bos = new ByteArrayOutputStream();

            byte[] buf = new byte[1024];
            int n;

            while ((n = fis.read(buf)) > 0) bos.write(buf, 0, n);

            byte[] data = bos.toByteArray();
            fis.close();

            String nombre = etNombre.getText().toString().trim();
            if (nombre.isEmpty()) nombre = "Grabación " + new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(new Date());

            String fecha = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(new Date());

            dbHelper.insertRecording(nombre, data, duracionSegundos, fecha);

            cargarGrabaciones();

            etNombre.setText("");
            tvTiempo.setText("00:00");
            btnGuardar.setEnabled(false);

            Toast.makeText(this, "Grabación guardada", Toast.LENGTH_SHORT).show();

        } catch (Exception e) {
            Toast.makeText(this, "Error al guardar", Toast.LENGTH_SHORT).show();
        }
    }

    private void cancelarGrabacion() {
        if (rutaTemp != null) {
            File f = new File(rutaTemp);
            if (f.exists()) f.delete();
        }

        tvTiempo.setText("00:00");
        btnGuardar.setEnabled(false);
        btnCancelar.setEnabled(false);
    }

    private void cargarGrabaciones() {
        listaGrabaciones = dbHelper.getAllRecordings();
        adapter.updateList(listaGrabaciones);
    }
}
