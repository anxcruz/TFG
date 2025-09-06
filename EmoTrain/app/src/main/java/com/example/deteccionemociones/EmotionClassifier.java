package com.example.deteccionemociones;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.graphics.Bitmap;
import android.graphics.Color;

import org.tensorflow.lite.Interpreter;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;

public class EmotionClassifier {

    private final Interpreter interpreter;
    private final int inputWidth;
    private final int inputHeight;
    private final int inputChannels; // 1 (gris) o 3 (RGB)
    private final List<String> labels;

    public EmotionClassifier(Context context) {
        try {
            MappedByteBuffer model = loadModelFile(context, "emotion_model.tflite");
            Interpreter.Options options = new Interpreter.Options();
            options.setNumThreads(4);
            interpreter = new Interpreter(model, options);

            int[] inShape = interpreter.getInputTensor(0).shape(); // [1,H,W,C]
            inputHeight   = inShape[1];
            inputWidth    = inShape[2];
            inputChannels = inShape[3];

            labels = loadLabels(context, "labels.txt");
        } catch (Exception e) {
            throw new RuntimeException("No se pudo iniciar el clasificador: " + e.getMessage(), e);
        }
    }

    public String classify(Bitmap bitmap) {
        Bitmap resized = Bitmap.createScaledBitmap(bitmap, inputWidth, inputHeight, true);

        long capLong = 4L * inputWidth * inputHeight * inputChannels; // float32 = 4 bytes
        if (capLong > Integer.MAX_VALUE) throw new IllegalStateException("Entrada demasiado grande");
        ByteBuffer inputBuffer = ByteBuffer.allocateDirect((int) capLong).order(ByteOrder.nativeOrder());

        if (inputChannels == 1) {
            for (int y = 0; y < inputHeight; y++) {
                for (int x = 0; x < inputWidth; x++) {
                    int px = resized.getPixel(x, y);
                    float r = Color.red(px), g = Color.green(px), b = Color.blue(px);
                    float gray = (0.299f * r + 0.587f * g + 0.114f * b) / 255f;
                    inputBuffer.putFloat(gray);
                }
            }
        } else {
            for (int y = 0; y < inputHeight; y++) {
                for (int x = 0; x < inputWidth; x++) {
                    int px = resized.getPixel(x, y);
                    inputBuffer.putFloat(Color.red(px) / 255f);
                    inputBuffer.putFloat(Color.green(px) / 255f);
                    inputBuffer.putFloat(Color.blue(px) / 255f);
                }
            }
        }

        int numClasses = interpreter.getOutputTensor(0).shape()[1];
        float[][] output = new float[1][numClasses];
        interpreter.run(inputBuffer, output);

        int bestIdx = 0;
        float bestScore = output[0][0];
        for (int i = 1; i < numClasses; i++) {
            if (output[0][i] > bestScore) { bestScore = output[0][i]; bestIdx = i; }
        }
        String label = (bestIdx >= 0 && bestIdx < labels.size()) ? labels.get(bestIdx) : "Desconocido";
        return label + String.format(" (%.2f)", bestScore);
    }

    private static MappedByteBuffer loadModelFile(Context context, String assetModelName) throws Exception {
        AssetFileDescriptor fd = context.getAssets().openFd(assetModelName);
        FileInputStream fis = new FileInputStream(fd.getFileDescriptor());
        FileChannel ch = fis.getChannel();
        return ch.map(FileChannel.MapMode.READ_ONLY, fd.getStartOffset(), fd.getDeclaredLength());
    }

    private static List<String> loadLabels(Context context, String assetLabels) {
        List<String> result = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(context.getAssets().open(assetLabels)))) {
            String line;
            while ((line = br.readLine()) != null) {
                String s = line.trim();
                if (!s.isEmpty()) result.add(s);
            }
        } catch (Exception ignore) {
            result.clear();
            result.add("angry"); result.add("disgust"); result.add("fear");
            result.add("happy"); result.add("neutral"); result.add("sad"); result.add("surprise");
        }
        return result;
    }
}
