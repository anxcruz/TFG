package com.example.deteccionemociones;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageFormat;
import android.graphics.Matrix;
import android.graphics.Rect;
import android.graphics.YuvImage;

import androidx.camera.core.ImageProxy;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;

public class ImageUtils {

    /** Convierte YUV (ImageProxy) a Bitmap y aplica la rotación informada por CameraX. */
    public static Bitmap imageToBitmapRotated(ImageProxy image) {
        ImageProxy.PlaneProxy[] planes = image.getPlanes();
        ByteBuffer yBuffer = planes[0].getBuffer();
        ByteBuffer uBuffer = planes[1].getBuffer();
        ByteBuffer vBuffer = planes[2].getBuffer();

        int ySize = yBuffer.remaining();
        int uSize = uBuffer.remaining();
        int vSize = vBuffer.remaining();

        byte[] nv21 = new byte[ySize + uSize + vSize];
        yBuffer.get(nv21, 0, ySize);
        vBuffer.get(nv21, ySize, vSize);
        uBuffer.get(nv21, ySize + vSize, uSize);

        YuvImage yuvImage = new YuvImage(nv21, ImageFormat.NV21,
                image.getWidth(), image.getHeight(), null);

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        yuvImage.compressToJpeg(new Rect(0, 0, image.getWidth(), image.getHeight()), 90, out);
        byte[] bytes = out.toByteArray();

        Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);

        int rotationDegrees = image.getImageInfo().getRotationDegrees();
        if (rotationDegrees != 0) {
            Matrix m = new Matrix();
            m.postRotate(rotationDegrees);
            bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.getWidth(), bmp.getHeight(), m, true);
        }
        return bmp;
    }

    /** Recorta la cara (asegurando bordes) y espeja si es frontal; devuelve reescalado. */
    public static Bitmap cropFace(Bitmap src, Rect bbox, boolean mirror, int outW, int outH) {
        Rect safe = new Rect(
                Math.max(0, bbox.left),
                Math.max(0, bbox.top),
                Math.min(src.getWidth(), bbox.right),
                Math.min(src.getHeight(), bbox.bottom)
        );
        if (safe.width() <= 0 || safe.height() <= 0) return src;

        Bitmap face = Bitmap.createBitmap(src, safe.left, safe.top, safe.width(), safe.height());

        if (mirror) {
            Matrix mx = new Matrix();
            mx.preScale(-1f, 1f);
            face = Bitmap.createBitmap(face, 0, 0, face.getWidth(), face.getHeight(), mx, true);
        }

        return Bitmap.createScaledBitmap(face, outW, outH, true);
    }
}
