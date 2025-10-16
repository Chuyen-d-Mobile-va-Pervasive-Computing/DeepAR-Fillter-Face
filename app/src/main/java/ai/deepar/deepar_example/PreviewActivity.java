package ai.deepar.deepar_example;

import static android.os.Environment.getExternalStoragePublicDirectory;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.text.format.DateFormat;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.channels.FileChannel;
import java.util.Date;

public class PreviewActivity extends AppCompatActivity {

    public static final String EXTRA_IMAGE_PATH = "image_path";
    private String tempImagePath;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_preview);

        ImageView previewImageView = findViewById(R.id.previewImageView);
        ImageButton cancelButton = findViewById(R.id.cancelButton);
        ImageButton saveButton = findViewById(R.id.saveButton);

        tempImagePath = getIntent().getStringExtra(EXTRA_IMAGE_PATH);
        if (tempImagePath != null) {
            File imageFile = new File(tempImagePath);
            previewImageView.setImageURI(Uri.fromFile(imageFile));
        }

        cancelButton.setOnClickListener(v -> {
            deleteTempFile();
            finish(); // Quay lại MainActivity
        });

        saveButton.setOnClickListener(v -> {
            saveImageToGallery();
            finish(); // Quay lại MainActivity
        });
    }

    private void saveImageToGallery() {
        try {
            File tempFile = new File(tempImagePath);

            // Tạo file đích trong thư mục Pictures của bộ nhớ công cộng
            CharSequence now = DateFormat.format("yyyy_MM_dd_hh_mm_ss", new Date());
            String fileName = "image_" + now + ".jpg";
            File destFile = new File(getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), fileName);

            // Copy file từ cache sang thư mục Pictures
            copyFile(tempFile, destFile);

            // Thông báo cho hệ thống biết có file mới để hiện trong gallery
            Intent mediaScanIntent = new Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE);
            Uri contentUri = Uri.fromFile(destFile);
            mediaScanIntent.setData(contentUri);
            this.sendBroadcast(mediaScanIntent);

            Toast.makeText(this, "Saved to " + destFile.getName(), Toast.LENGTH_SHORT).show();

            // Xóa file tạm sau khi đã lưu thành công
            tempFile.delete();

        } catch (IOException e) {
            e.printStackTrace();
            Toast.makeText(this, "Failed to save image", Toast.LENGTH_SHORT).show();
        }
    }

    private void deleteTempFile() {
        File tempFile = new File(tempImagePath);
        if (tempFile.exists()) {
            tempFile.delete();
        }
    }

    // Ghi đè nút Back của hệ thống để cũng xóa file tạm
    @Override
    public void onBackPressed() {
        super.onBackPressed();
        deleteTempFile();
    }

    // Hàm tiện ích để copy file
    private void copyFile(File sourceFile, File destFile) throws IOException {
        if (!destFile.getParentFile().exists())
            destFile.getParentFile().mkdirs();

        if (!destFile.exists()) {
            destFile.createNewFile();
        }

        FileChannel source = null;
        FileChannel destination = null;

        try {
            source = new FileInputStream(sourceFile).getChannel();
            destination = new FileOutputStream(destFile).getChannel();
            destination.transferFrom(source, 0, source.size());
        } finally {
            if (source != null) {
                source.close();
            }
            if (destination != null) {
                destination.close();
            }
        }
    }
}