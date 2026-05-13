package com.example.eduflow_soft_eng;

import android.content.Context;
import android.net.Uri;

import org.json.JSONObject;

import java.io.IOException;
import java.io.InputStream;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class CloudinaryHelper {

    private static final String CLOUD_NAME = "dgeklvgsl";
    private static final String UPLOAD_PRESET = "eduflow_upload";
    private static final String UPLOAD_URL = "https://api.cloudinary.com/v1_1/" + CLOUD_NAME + "/auto/upload";

    private static final OkHttpClient client = new OkHttpClient();

    public interface CloudinaryUploadListener {
        void onStart(String requestId);
        void onProgress(long bytes, long totalBytes);
        void onSuccess(String imageUrl);
        void onError(String error);
    }

    public static void uploadImage(Context context, Uri imageUri, String publicId, CloudinaryUploadListener listener) {
        uploadFile(context, imageUri, publicId, "file.jpg", listener);
    }

    public static void uploadFile(Context context, Uri fileUri, String publicId, String fileName, CloudinaryUploadListener listener) {
        if (listener != null) listener.onStart("cloudinary_upload");

        byte[] fileBytes = uriToBytes(context, fileUri);
        if (fileBytes == null) {
            if (listener != null) listener.onError("Failed to read file");
            return;
        }

        String mimeType = context.getContentResolver().getType(fileUri);
        if (mimeType == null) mimeType = "application/octet-stream";

        RequestBody fileBody = RequestBody.create(fileBytes, MediaType.parse(mimeType));

        MultipartBody requestBody = new MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("file", fileName, fileBody)
                .addFormDataPart("upload_preset", UPLOAD_PRESET)
                .addFormDataPart("public_id", publicId)
                .build();

        Request request = new Request.Builder()
                .url(UPLOAD_URL)
                .post(requestBody)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                if (listener != null) listener.onError("Network error: " + e.getMessage());
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                if (!response.isSuccessful()) {
                    String body = response.body() != null ? response.body().string() : "Unknown error";
                    if (listener != null) listener.onError("Upload failed: " + body);
                    return;
                }

                try {
                    String responseBody = response.body().string();
                    JSONObject json = new JSONObject(responseBody);
                    String secureUrl = json.getString("secure_url");
                    if (listener != null) {
                        listener.onProgress(fileBytes.length, fileBytes.length);
                        listener.onSuccess(secureUrl);
                    }
                } catch (Exception e) {
                    if (listener != null) listener.onError("Parse error: " + e.getMessage());
                }
            }
        });
    }

    private static byte[] uriToBytes(Context context, Uri uri) {
        try (InputStream inputStream = context.getContentResolver().openInputStream(uri)) {
            if (inputStream == null) return null;
            return readAllBytes(inputStream);
        } catch (Exception e) {
            return null;
        }
    }

    private static byte[] readAllBytes(InputStream inputStream) throws IOException {
        java.io.ByteArrayOutputStream buffer = new java.io.ByteArrayOutputStream();
        int nRead;
        byte[] data = new byte[16384];
        while ((nRead = inputStream.read(data, 0, data.length)) != -1) {
            buffer.write(data, 0, nRead);
        }
        return buffer.toByteArray();
    }
}
