package ai.deepar.deepar_example;

import static android.os.Environment.getExternalStoragePublicDirectory;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.media.Image;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.text.format.DateFormat;
import android.util.DisplayMetrics;
import android.util.Size;
import android.view.MotionEvent;
import android.view.Surface;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.LifecycleOwner;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.common.util.concurrent.ListenableFuture;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.concurrent.ExecutionException;

import ai.deepar.ar.ARErrorType;
import ai.deepar.ar.AREventListener;
import ai.deepar.ar.ARTouchInfo;
import ai.deepar.ar.ARTouchType;
import ai.deepar.ar.CameraResolutionPreset;
import ai.deepar.ar.DeepAR;
import ai.deepar.ar.DeepARImageFormat;

public class MainActivity extends AppCompatActivity implements SurfaceHolder.Callback, AREventListener, FilterAdapter.OnFilterClickListener {

    private final int defaultLensFacing = CameraSelector.LENS_FACING_FRONT;
    private ARSurfaceProvider surfaceProvider = null;
    private int lensFacing = defaultLensFacing;
    private ListenableFuture<ProcessCameraProvider> cameraProviderFuture;
    private ByteBuffer[] buffers;
    private int currentBuffer = 0;
    private static final int NUMBER_OF_BUFFERS = 2;
    private static final boolean useExternalCameraTexture = false;

    private DeepAR deepAR;

    private int currentFilterIndex = 0;
    private int screenOrientation;
    private ArrayList<FilterItem> filterItems;

    private boolean recording = false;
    private boolean currentSwitchRecording = false;

    private int width = 0;
    private int height = 0;

    private File videoFileName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO}, 1);
        } else {
            initialize();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 1 && grantResults.length > 0) {
            for (int grantResult : grantResults) {
                if (grantResult != PackageManager.PERMISSION_GRANTED) {
                    return;
                }
            }
            initialize();
        }
    }

    private void initialize() {
        initializeDeepAR();
        initializeFilters();
        initalizeViews();
    }

    private void initializeFilters() {
        filterItems = new ArrayList<>();
        filterItems.add(new FilterItem("none", R.drawable.ic_no_filter));
        filterItems.add(new FilterItem("viking_helmet.deepar", R.drawable.viking_helmet_thumb));
        filterItems.add(new FilterItem("MakeupLook.deepar", R.drawable.makeup_look_thumb));
        filterItems.add(new FilterItem("Split_View_Look.deepar", R.drawable.split_view_look_thumb));
        filterItems.add(new FilterItem("Emotions_Exaggerator.deepar", R.drawable.emotions_exaggerator_thumb));
        filterItems.add(new FilterItem("Emotion_Meter.deepar", R.drawable.emotion_meter_thumb));
        filterItems.add(new FilterItem("Stallone.deepar", R.drawable.stallone_thumb));
        filterItems.add(new FilterItem("flower_face.deepar", R.drawable.flower_face_thumb));
        filterItems.add(new FilterItem("galaxy_background.deepar", R.drawable.galaxy_background_thumb));
        filterItems.add(new FilterItem("Humanoid.deepar", R.drawable.humanoid_thumb));
        filterItems.add(new FilterItem("Neon_Devil_Horns.deepar", R.drawable.neon_devil_horns_thumb));
        filterItems.add(new FilterItem("Ping_Pong.deepar", R.drawable.ping_pong_thumb));
        filterItems.add(new FilterItem("Pixel_Hearts.deepar", R.drawable.pixel_hearts_thumb));
        filterItems.add(new FilterItem("Snail.deepar", R.drawable.snail_thumb));
        filterItems.add(new FilterItem("Hope.deepar", R.drawable.hope_thumb));
        filterItems.add(new FilterItem("Vendetta_Mask.deepar", R.drawable.vendetta_mask_thumb));
        filterItems.add(new FilterItem("Fire_Effect.deepar", R.drawable.fire_effect_thumb));
        filterItems.add(new FilterItem("burning_effect.deepar", R.drawable.burning_effect_thumb));
        filterItems.add(new FilterItem("Elephant_Trunk.deepar", R.drawable.elephant_trunk_thumb));
    }

    @SuppressLint("ClickableViewAccessibility")
    private void initalizeViews() {
        SurfaceView arView = findViewById(R.id.surface);
        arView.getHolder().addCallback(this);

        arView.setOnTouchListener((view, motionEvent) -> {
            switch (motionEvent.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    deepAR.touchOccurred(new ARTouchInfo(motionEvent.getX(), motionEvent.getY(), ARTouchType.Start));
                    return true;
                case MotionEvent.ACTION_MOVE:
                    deepAR.touchOccurred(new ARTouchInfo(motionEvent.getX(), motionEvent.getY(), ARTouchType.Move));
                    return true;
                case MotionEvent.ACTION_UP:
                    deepAR.touchOccurred(new ARTouchInfo(motionEvent.getX(), motionEvent.getY(), ARTouchType.End));
                    return true;
            }
            return false;
        });

        arView.setVisibility(View.GONE);
        arView.setVisibility(View.VISIBLE);

        final ImageButton screenshotBtn = findViewById(R.id.recordButton);
        screenshotBtn.setOnClickListener(v -> deepAR.takeScreenshot());

        ImageButton switchCamera = findViewById(R.id.switchCamera);
        switchCamera.setOnClickListener(v -> {
            lensFacing = lensFacing == CameraSelector.LENS_FACING_FRONT ? CameraSelector.LENS_FACING_BACK : CameraSelector.LENS_FACING_FRONT;
            ProcessCameraProvider cameraProvider = null;
            try {
                cameraProvider = cameraProviderFuture.get();
                cameraProvider.unbindAll();
            } catch (ExecutionException | InterruptedException e) {
                e.printStackTrace();
            }
            setupCamera();
        });

        ImageButton openActivity = findViewById(R.id.openActivity);
        openActivity.setOnClickListener(v -> {
            Intent myIntent = new Intent(MainActivity.this, BasicActivity.class);
            MainActivity.this.startActivity(myIntent);
        });

        final TextView screenShotModeButton = findViewById(R.id.screenshotModeButton);
        final TextView recordModeBtn = findViewById(R.id.recordModeButton);

        recordModeBtn.getBackground().setAlpha(0x00);
        screenShotModeButton.getBackground().setAlpha(0xA0);

        screenShotModeButton.setOnClickListener(v -> {
            if (currentSwitchRecording) {
                if (recording) {
                    Toast.makeText(getApplicationContext(), "Cannot switch to screenshots while recording!", Toast.LENGTH_SHORT).show();
                    return;
                }
                recordModeBtn.getBackground().setAlpha(0x00);
                screenShotModeButton.getBackground().setAlpha(0xA0);
                screenshotBtn.setOnClickListener(v1 -> deepAR.takeScreenshot());
                currentSwitchRecording = !currentSwitchRecording;
            }
        });

        recordModeBtn.setOnClickListener(v -> {
            if (!currentSwitchRecording) {
                recordModeBtn.getBackground().setAlpha(0xA0);
                screenShotModeButton.getBackground().setAlpha(0x00);
                screenshotBtn.setOnClickListener(v12 -> {
                    if (recording) {
                        deepAR.stopVideoRecording();
                        Intent mediaScanIntent = new Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE);
                        Uri contentUri = Uri.fromFile(videoFileName);
                        mediaScanIntent.setData(contentUri);
                        sendBroadcast(mediaScanIntent);
                        Toast.makeText(getApplicationContext(), "Recording " + videoFileName.getName() + " saved.", Toast.LENGTH_LONG).show();
                    } else {
                        videoFileName = new File(getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), "video_" + new SimpleDateFormat("yyyy_MM_dd_HH_mm_ss").format(new Date()) + ".mp4");
                        deepAR.startVideoRecording(videoFileName.toString(), width / 2, height / 2);
                        Toast.makeText(getApplicationContext(), "Recording started.", Toast.LENGTH_SHORT).show();
                    }
                    recording = !recording;
                });
                currentSwitchRecording = !currentSwitchRecording;
            }
        });

        RecyclerView filtersRecyclerView = findViewById(R.id.filtersRecyclerView);
        LinearLayoutManager layoutManager = new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false);
        filtersRecyclerView.setLayoutManager(layoutManager);
        FilterAdapter filterAdapter = new FilterAdapter(filterItems, this);
        filtersRecyclerView.setAdapter(filterAdapter);
    }

    @Override
    public void onFilterClick(FilterItem filter) {
        currentFilterIndex = filterItems.indexOf(filter);
        deepAR.switchEffect("effect", getFilterPath(filter.getName()));
    }

    private int getScreenOrientation() {
        int rotation = getWindowManager().getDefaultDisplay().getRotation();
        DisplayMetrics dm = new DisplayMetrics();
        getWindowManager().getDefaultDisplay().getMetrics(dm);
        width = dm.widthPixels;
        height = dm.heightPixels;
        int orientation;
        if ((rotation == Surface.ROTATION_0 || rotation == Surface.ROTATION_180) && height > width || (rotation == Surface.ROTATION_90 || rotation == Surface.ROTATION_270) && width > height) {
            switch (rotation) {
                case Surface.ROTATION_90:
                    orientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE;
                    break;
                case Surface.ROTATION_180:
                    orientation = ActivityInfo.SCREEN_ORIENTATION_REVERSE_PORTRAIT;
                    break;
                case Surface.ROTATION_270:
                    orientation = ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE;
                    break;
                default:
                    orientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT;
                    break;
            }
        } else {
            switch (rotation) {
                case Surface.ROTATION_0:
                    orientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE;
                    break;
                case Surface.ROTATION_90:
                    orientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT;
                    break;
                case Surface.ROTATION_180:
                    orientation = ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE;
                    break;
                case Surface.ROTATION_270:
                    orientation = ActivityInfo.SCREEN_ORIENTATION_REVERSE_PORTRAIT;
                    break;
                default:
                    orientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE;
                    break;
            }
        }
        return orientation;
    }

    private void initializeDeepAR() {
        deepAR = new DeepAR(this);
        deepAR.setLicenseKey("043b36e3347f7ba3e47b9d319c093e7957d43369371c142d7b35a171ee7d30240fb6c3d9f3bc0af7");
        deepAR.initialize(this, this);
        setupCamera();
    }

    private void setupCamera() {
        cameraProviderFuture = ProcessCameraProvider.getInstance(this);
        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();
                bindImageAnalysis(cameraProvider);
            } catch (ExecutionException | InterruptedException e) {
                e.printStackTrace();
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void bindImageAnalysis(@NonNull ProcessCameraProvider cameraProvider) {
        CameraResolutionPreset cameraResolutionPreset = CameraResolutionPreset.P1920x1080;
        int width;
        int height;
        int orientation = getScreenOrientation();
        if (orientation == ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE || orientation == ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE) {
            width = cameraResolutionPreset.getWidth();
            height = cameraResolutionPreset.getHeight();
        } else {
            width = cameraResolutionPreset.getHeight();
            height = cameraResolutionPreset.getWidth();
        }
        Size cameraResolution = new Size(width, height);
        CameraSelector cameraSelector = new CameraSelector.Builder().requireLensFacing(lensFacing).build();
        if (useExternalCameraTexture) {
            Preview preview = new Preview.Builder().setTargetResolution(cameraResolution).build();
            cameraProvider.unbindAll();
            cameraProvider.bindToLifecycle((LifecycleOwner) this, cameraSelector, preview);
            if (surfaceProvider == null) {
                surfaceProvider = new ARSurfaceProvider(this, deepAR);
            }
            preview.setSurfaceProvider(surfaceProvider);
            surfaceProvider.setMirror(lensFacing == CameraSelector.LENS_FACING_FRONT);
        } else {
            buffers = new ByteBuffer[NUMBER_OF_BUFFERS];
            for (int i = 0; i < NUMBER_OF_BUFFERS; i++) {
                buffers[i] = ByteBuffer.allocateDirect(width * height * 4);
                buffers[i].order(ByteOrder.nativeOrder());
                buffers[i].position(0);
            }
            ImageAnalysis imageAnalysis = new ImageAnalysis.Builder()
                    .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                    .setTargetResolution(cameraResolution)
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build();
            imageAnalysis.setAnalyzer(ContextCompat.getMainExecutor(this), imageAnalyzer);
            cameraProvider.unbindAll();
            cameraProvider.bindToLifecycle((LifecycleOwner) this, cameraSelector, imageAnalysis);
        }
    }

    private final ImageAnalysis.Analyzer imageAnalyzer = new ImageAnalysis.Analyzer() {
        @Override
        public void analyze(@NonNull ImageProxy image) {
            ByteBuffer buffer = image.getPlanes()[0].getBuffer();
            buffer.rewind();
            buffers[currentBuffer].put(buffer);
            buffers[currentBuffer].position(0);
            if (deepAR != null) {
                deepAR.receiveFrame(buffers[currentBuffer],
                        image.getWidth(), image.getHeight(),
                        image.getImageInfo().getRotationDegrees(),
                        lensFacing == CameraSelector.LENS_FACING_FRONT,
                        DeepARImageFormat.RGBA_8888,
                        image.getPlanes()[0].getPixelStride()
                );
            }
            currentBuffer = (currentBuffer + 1) % NUMBER_OF_BUFFERS;
            image.close();
        }
    };

    private String getFilterPath(String filterName) {
        if (filterName.equals("none")) {
            return null;
        }
        return "file:///android_asset/" + filterName;
    }

    @Override
    protected void onStop() {
        super.onStop();
        recording = false;
        currentSwitchRecording = false;
        ProcessCameraProvider cameraProvider = null;
        try {
            cameraProvider = cameraProviderFuture.get();
            cameraProvider.unbindAll();
        } catch (ExecutionException | InterruptedException e) {
            e.printStackTrace();
        }
        if (surfaceProvider != null) {
            surfaceProvider.stop();
            surfaceProvider = null;
        }
        if (deepAR != null) {
            deepAR.release();
            deepAR = null;
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (surfaceProvider != null) {
            surfaceProvider.stop();
        }
        if (deepAR != null) {
            deepAR.setAREventListener(null);
            deepAR.release();
            deepAR = null;
        }
    }

    @Override
    public void surfaceCreated(@NonNull SurfaceHolder holder) {
    }

    @Override
    public void surfaceChanged(@NonNull SurfaceHolder holder, int format, int width, int height) {
        if(deepAR != null) {
            deepAR.setRenderSurface(holder.getSurface(), width, height);
        }
    }

    @Override
    public void surfaceDestroyed(@NonNull SurfaceHolder holder) {
        if (deepAR != null) {
            deepAR.setRenderSurface(null, 0, 0);
        }
    }

    @Override
    public void screenshotTaken(Bitmap bitmap) {
        try {
            // Tạo file tạm trong thư mục cache của ứng dụng
            String tempFileName = "screenshot_" + System.currentTimeMillis() + ".jpg";
            File tempFile = new File(getCacheDir(), tempFileName);

            // Ghi bitmap vào file tạm
            FileOutputStream outputStream = new FileOutputStream(tempFile);
            bitmap.compress(Bitmap.CompressFormat.JPEG, 100, outputStream);
            outputStream.flush();
            outputStream.close();

            // Khởi động PreviewActivity và gửi đường dẫn của file tạm
            Intent intent = new Intent(MainActivity.this, PreviewActivity.class);
            intent.putExtra(PreviewActivity.EXTRA_IMAGE_PATH, tempFile.getAbsolutePath());
            startActivity(intent);

        } catch (Throwable e) {
            e.printStackTrace();
            Toast.makeText(MainActivity.this, "Failed to take screenshot.", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void videoRecordingStarted() {
    }

    @Override
    public void videoRecordingFinished() {
    }

    @Override
    public void videoRecordingFailed() {
    }

    @Override
    public void videoRecordingPrepared() {
    }

    @Override
    public void shutdownFinished() {
    }

    @Override
    public void initialized() {
        deepAR.switchEffect("effect", getFilterPath(filterItems.get(currentFilterIndex).getName()));
    }

    @Override
    public void faceVisibilityChanged(boolean b) {
    }

    @Override
    public void imageVisibilityChanged(String s, boolean b) {
    }

    @Override
    public void frameAvailable(Image image) {
    }

    @Override
    public void error(ARErrorType arErrorType, String s) {
    }

    @Override
    public void effectSwitched(String s) {
    }
}