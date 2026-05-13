package com.example.eduflow_soft_eng;

import android.content.Context;
import android.net.Uri;
import android.util.Base64;
import android.util.Log;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class GoogleAppsScriptHelper {

    private static final String TAG = "GoogleAppsScriptHelper";
    
    // TODO: Replace with your deployed Google Apps Script Web App URL
    // Deploy the script as a web app and paste the URL here
    private static final String WEB_APP_URL = "https://script.google.com/macros/s/AKfycbzkYVClJ7Fwe4X46a5kyNXUe4eaARi9egot9wuuQDCMRWcXbdXmAlH1ta0j7x-tqkro/exec";
    
    public interface GASUploadListener {
        void onStart(String taskId);
        void onProgress(long bytesTransferred, long totalBytes);
        void onSuccess(String fileUrl);
        void onError(String error);
    }

    public static void uploadFile(Context context, Uri fileUri, String fileName, GASUploadListener listener) {
        new Thread(() -> {
            try {
                listener.onStart("upload_" + System.currentTimeMillis());
                
                // Create a temporary file from the Uri
                File tempFile = createTempFileFromUri(context, fileUri, fileName);
                if (tempFile == null) {
                    listener.onError("Failed to create temporary file");
                    return;
                }

                // Convert file to base64
                String base64Data = fileToBase64(tempFile);
                if (base64Data == null) {
                    listener.onError("Failed to convert file to base64");
                    tempFile.delete();
                    return;
                }

                HttpURLConnection connection = null;
                InputStream inputStream = null;
                OutputStream outputStream = null;

                try {
                    URL url = new URL(WEB_APP_URL);
                    connection = (HttpURLConnection) url.openConnection();
                    connection.setDoOutput(true);
                    connection.setDoInput(true);
                    connection.setUseCaches(false);
                    connection.setRequestMethod("POST");
                    connection.setRequestProperty("Content-Type", "application/json");
                    connection.setRequestProperty("Accept", "application/json");

                    // Create JSON payload
                    JSONObject jsonPayload = new JSONObject();
                    jsonPayload.put("fileName", fileName);
                    jsonPayload.put("fileData", base64Data);

                    outputStream = connection.getOutputStream();
                    OutputStreamWriter writer = new OutputStreamWriter(outputStream, StandardCharsets.UTF_8);
                    writer.write(jsonPayload.toString());
                    writer.flush();
                    writer.close();

                    // Get response
                    int responseCode = connection.getResponseCode();
                    if (responseCode == HttpURLConnection.HTTP_OK) {
                        inputStream = connection.getInputStream();
                        String response = readResponse(inputStream);
                        
                        // Parse JSON response to get fileUrl
                        JSONObject jsonResponse = new JSONObject(response);
                        String fileUrl = jsonResponse.optString("fileUrl", jsonResponse.optString("webViewLink", response));
                        listener.onSuccess(fileUrl);
                    } else {
                        inputStream = connection.getErrorStream();
                        String errorResponse = inputStream != null ? readResponse(inputStream) : "Unknown error";
                        listener.onError("Upload failed: " + responseCode + " - " + errorResponse);
                    }

                } finally {
                    if (outputStream != null) outputStream.close();
                    if (inputStream != null) inputStream.close();
                    if (connection != null) connection.disconnect();
                    tempFile.delete();
                }

            } catch (Exception e) {
                Log.e(TAG, "Upload error", e);
                listener.onError(e.getMessage());
            }
        }).start();
    }

    public static String getPublicUrl(String fileId) {
        // Google Drive file URL format
        return "https://drive.google.com/file/d/" + fileId + "/view";
    }

    private static String fileToBase64(File file) {
        try {
            FileInputStream fis = new FileInputStream(file);
            byte[] buffer = new byte[(int) file.length()];
            fis.read(buffer);
            fis.close();
            return Base64.encodeToString(buffer, Base64.NO_WRAP);
        } catch (Exception e) {
            Log.e(TAG, "Failed to convert file to base64", e);
            return null;
        }
    }

    private static File createTempFileFromUri(Context context, Uri uri, String fileName) {
        try {
            InputStream inputStream = context.getContentResolver().openInputStream(uri);
            File tempFile = new File(context.getCacheDir(), fileName);
            FileOutputStream outputStream = new FileOutputStream(tempFile);

            byte[] buffer = new byte[4096];
            int bytesRead;
            while ((bytesRead = inputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, bytesRead);
            }

            outputStream.close();
            inputStream.close();
            return tempFile;
        } catch (Exception e) {
            Log.e(TAG, "Failed to create temp file", e);
            return null;
        }
    }

    private static String readResponse(InputStream inputStream) throws IOException {
        BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8));
        StringBuilder response = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            response.append(line);
        }
        reader.close();
        return response.toString();
    }
}
