package com.example.grabaciones;

import android.content.Context;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.RecyclerView;

import java.io.File;
import java.io.FileOutputStream;
import java.util.List;

public class RecordingsAdapter extends RecyclerView.Adapter<RecordingsAdapter.ViewHolder> {

    private List<AudioRecording> recordings;
    private Context context;
    private DatabaseHelper dbHelper;

    private MediaPlayer mediaPlayer;
    private AudioRecording currentPlaying;

    public RecordingsAdapter(Context context, List<AudioRecording> recordings, DatabaseHelper dbHelper) {
        this.context = context;
        this.recordings = recordings;
        this.dbHelper = dbHelper;
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context)
                .inflate(R.layout.item_grabacion, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {
        AudioRecording rec = recordings.get(position);

        holder.tvNombre.setText(rec.getName());
        holder.tvFecha.setText(rec.getDate());
        holder.tvDuracion.setText(formatDuration(rec.getDuration()));

        // Reproducir
        holder.btnPlay.setOnClickListener(v -> playRecording(rec));

        // -------- ELIMINAR (CORREGIDO PARA QUE NO CRASHEE) -------
        holder.btnDelete.setOnClickListener(v -> {
            dbHelper.deleteRecording(rec.getId());

            // Recargar desde BD
            recordings.clear();
            recordings.addAll(dbHelper.getAllRecordings());

            notifyDataSetChanged();

            Toast.makeText(context, "Grabación eliminada", Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    public int getItemCount() {
        return recordings.size();
    }

    public void updateList(List<AudioRecording> newList) {
        recordings.clear();
        recordings.addAll(newList);
        notifyDataSetChanged();
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvNombre, tvDuracion, tvFecha;
        ImageButton btnPlay, btnDelete;

        ViewHolder(View itemView) {
            super(itemView);
            tvNombre = itemView.findViewById(R.id.tvNombre);
            tvDuracion = itemView.findViewById(R.id.tvDuracion);
            tvFecha = itemView.findViewById(R.id.tvFecha);
            btnPlay = itemView.findViewById(R.id.btnPlay);
            btnDelete = itemView.findViewById(R.id.btnDelete);
        }
    }

    private String formatDuration(int secs) {
        int min = secs / 60;
        int sec = secs % 60;
        return String.format("%02d:%02d", min, sec);
    }

    private void playRecording(AudioRecording rec) {
        try {
            if (mediaPlayer != null) {
                mediaPlayer.stop();
                mediaPlayer.release();
                mediaPlayer = null;

                if (currentPlaying == rec) return;
            }

            // Guardar BLOB en archivo temporal
            File temp = new File(context.getCacheDir(), "play_temp.m4a");
            FileOutputStream fos = new FileOutputStream(temp);
            fos.write(rec.getData());
            fos.flush();
            fos.close();

            mediaPlayer = new MediaPlayer();
            mediaPlayer.setAudioStreamType(AudioManager.STREAM_MUSIC);
            mediaPlayer.setDataSource(temp.getAbsolutePath());
            mediaPlayer.prepare();
            mediaPlayer.start();

            currentPlaying = rec;

            Toast.makeText(context, "Reproduciendo...", Toast.LENGTH_SHORT).show();

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(context, "Error al reproducir", Toast.LENGTH_SHORT).show();
        }
    }
}
