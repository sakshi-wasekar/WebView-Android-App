package com.trustsystems;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.ProgressDialog;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.location.LocationManager;
import android.net.Uri;
import android.net.http.SslError;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Log;
import android.view.View;
import android.webkit.GeolocationPermissions;
import android.webkit.PermissionRequest;
import android.webkit.SslErrorHandler;

import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.OutputStream;
import java.security.cert.X509Certificate;
import java.util.Arrays;
import java.util.List;

import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

public class MainActivity extends AppCompatActivity {
    ProgressDialog dialog;
    private static final int CAMERA_REQUEST_CODE = 100;
    private static final int FILE_REQUEST_CODE = 1;

    private ValueCallback<Uri[]> filePath_Callback;
    private Uri cameraPhotoUri, cameraVideoUri;
    private boolean pendingFileChooser = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        if (checkSelfPermission(android.Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED ||
                checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED ||
                checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.CAMERA, Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, CAMERA_REQUEST_CODE);
        } else {
            loadWebView();
        }
    }

    private void loadWebView() {
        dialog = new ProgressDialog(MainActivity.this);
        dialog.setMessage("Loading Please wait");
        dialog.setCancelable(false);
        dialog.setIndeterminate(false);
        dialog.show();

        LocationManager locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        if (!locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            Toast.makeText(this, "Enable GPS for location access", Toast.LENGTH_LONG).show();
        }

        WebView webView = findViewById(R.id.webView);
        WebSettings webSettings = webView.getSettings();
        webSettings.setJavaScriptEnabled(true);
        webSettings.setDomStorageEnabled(true);
        webSettings.setJavaScriptCanOpenWindowsAutomatically(true);
        webSettings.setGeolocationEnabled(true);
        webSettings.setMediaPlaybackRequiresUserGesture(false);
        webSettings.setAllowFileAccess(true);
        webSettings.setAllowContentAccess(true);
        webSettings.setAllowFileAccessFromFileURLs(true);
        webSettings.setAllowUniversalAccessFromFileURLs(true);
        webSettings.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        WebView.setWebContentsDebuggingEnabled(true);

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView webView, ValueCallback<Uri[]> filePathCallback, FileChooserParams fileChooserParams) {
                if (filePath_Callback != null) {
                    filePath_Callback.onReceiveValue(null);
                }
                filePath_Callback = filePathCallback;

                if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED ||
                        checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED ||
                        checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {

                    pendingFileChooser = true; // <-- Set this flag
                    requestPermissions(new String[]{
                            Manifest.permission.CAMERA,
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                    }, CAMERA_REQUEST_CODE);

                    return false; // Return false for now
                }

                launchFileChooser(); // If permissions are granted, proceed
                return true;
            }

            @Override
            public void onPermissionRequest(final PermissionRequest request) {
                List<String> allowedResources = Arrays.asList(
                        PermissionRequest.RESOURCE_VIDEO_CAPTURE,
                        PermissionRequest.RESOURCE_AUDIO_CAPTURE,
                        PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID
                );

                for (String resource : request.getResources()) {
                    if (allowedResources.contains(resource)) {
                        request.grant(request.getResources()); // grant all requested
                        return;
                    }
                }

                request.deny();
            }

            @Override
            public void onGeolocationPermissionsShowPrompt(String origin, GeolocationPermissions.Callback callback) {
                callback.invoke(origin, true, false);
            }
        });

        trustAllCertificates();
        webView.setWebViewClient(new SSLTolerentWebViewClient());
//        webView.loadUrl("https://4.247.173.231:8090"); //ONDC
//        webView.loadUrl("https://59.95.101.93:6161"); // Aradhnam
//        webView.loadUrl("https://192.168.0.16:6161"); // Aradhnam
//        webView.loadUrl("https://115.124.125.197:8085/"); //PMEGP - Loan Application (for Applicant)
//        webView.loadUrl("https://115.124.125.197:8086/"); //PMEGP - Physical Application (for Physical Verification)
        webView.loadUrl(BuildConfig.IP);
//        webView.loadUrl("https://sameer0544-001-site1.ktempurl.com");
    }

    public void launchFileChooser() {
        cameraPhotoUri = createImageUri();
        cameraVideoUri = createMediaUri(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, "video/mp4");

        Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (takePictureIntent.resolveActivity(getPackageManager()) != null && cameraPhotoUri != null) {
            takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, cameraPhotoUri);
            takePictureIntent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        } else {
            takePictureIntent = null;
        }

        Intent recordVideoIntent = new Intent(MediaStore.ACTION_VIDEO_CAPTURE);
        if (recordVideoIntent.resolveActivity(getPackageManager()) != null && cameraVideoUri != null) {
            recordVideoIntent.putExtra(MediaStore.EXTRA_OUTPUT, cameraVideoUri);
            recordVideoIntent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        } else {
            recordVideoIntent = null;
        }

        Intent contentSelectionIntent = new Intent(Intent.ACTION_GET_CONTENT);
        contentSelectionIntent.addCategory(Intent.CATEGORY_OPENABLE);
        contentSelectionIntent.setType("*/*");
        contentSelectionIntent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"image/*", "video/*", "application/pdf"});

        Intent[] intentArray = (takePictureIntent != null || recordVideoIntent != null)
                ? new Intent[]{takePictureIntent, recordVideoIntent}
                : new Intent[]{};

        Intent chooserIntent = Intent.createChooser(contentSelectionIntent, "Choose file or capture");
        chooserIntent.putExtra(Intent.EXTRA_INITIAL_INTENTS, intentArray);
        startActivityForResult(chooserIntent, FILE_REQUEST_CODE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == FILE_REQUEST_CODE) {
            if (filePath_Callback == null) return;

            Uri[] results = null;
            if (resultCode == RESULT_OK) {
                if (data == null || data.getData() == null) {
                    if (cameraPhotoUri != null) {
                        results = new Uri[]{cameraPhotoUri};
                    } else if (cameraVideoUri != null) {
                        results = new Uri[]{cameraVideoUri};
                    }
                } else {
                    results = new Uri[]{data.getData()};
                }
            }
            filePath_Callback.onReceiveValue(results);
            filePath_Callback = null;
            cameraPhotoUri = null;
            cameraVideoUri = null;
        }
    }

    private Uri createMediaUri(Uri mediaStoreUri, String mimeType) {
        ContentValues values = new ContentValues();
        values.put(MediaStore.MediaColumns.DISPLAY_NAME, "temp_" + System.currentTimeMillis());
        values.put(MediaStore.MediaColumns.MIME_TYPE, mimeType);

        values.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/MyApp");

        return getContentResolver().insert(mediaStoreUri, values);
    }

    private Uri createImageUri() {
        File imageFile = new File(getExternalFilesDir(Environment.DIRECTORY_PICTURES), "temp_" + System.currentTimeMillis() + ".jpg");
        return FileProvider.getUriForFile(this, getPackageName() + ".provider", imageFile);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CAMERA_REQUEST_CODE) {
            if (grantResults.length >= 3 &&
                    grantResults[0] == PackageManager.PERMISSION_GRANTED &&
                    grantResults[1] == PackageManager.PERMISSION_GRANTED &&
                    grantResults[2] == PackageManager.PERMISSION_GRANTED) {

                if (pendingFileChooser && filePath_Callback != null) {
                    pendingFileChooser = false;
                    launchFileChooser(); // Retry
                } else {
                    loadWebView(); // Normal case
                }
            } else {
                Toast.makeText(this, "Camera & Location permissions denied", Toast.LENGTH_LONG).show();
                if (filePath_Callback != null) {
                    filePath_Callback.onReceiveValue(null);
                    filePath_Callback = null;
                }
            }
        }
    }

    private void trustAllCertificates() {
        try {
            HttpsURLConnection.setDefaultSSLSocketFactory(getSSLSocketFactory());
            HttpsURLConnection.setDefaultHostnameVerifier((hostname, session) -> true);
        } catch (Exception e) {
            Log.e("SSL_ERROR", "Failed to apply custom TrustManager", e);
        }
    }

    @Override
    public void onBackPressed() {
        WebView webView = findViewById(R.id.webView);
        if (webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed(); // exit the app
        }
    }


    private class SSLTolerentWebViewClient extends WebViewClient {
        @Override
        public void onReceivedSslError(WebView view, SslErrorHandler handler, SslError error) {
            Log.e("SSL_ERROR", "SSL Error: " + error.toString());
            handler.proceed();
        }

        @Override
        public void onPageStarted(WebView view, String url, Bitmap favicon) {
            super.onPageStarted(view, url, favicon);
            Log.d("WEBVIEW", "Page started loading: " + url);
        }

        @Override
        public void onPageFinished(WebView view, String url) {
            Log.d("WEBVIEW", "Page finished loading: " + url);
            dialog.dismiss();
        }

        @Override
        public void onReceivedError(WebView view, int errorCode, String description, String failingUrl) {
            Log.e("WEBVIEW_ERROR", "Error: " + description + " | Code: " + errorCode);
        }

        public boolean shouldOverrideUrlLoading(WebView view, String url) {
            if (url != null && (url.startsWith(("https://maps.google.com/?q=")) )) {
                view.getContext().startActivity (
                        new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                return true;
            } else {
                return false;
            }
        }
    }

    public static SSLSocketFactory getSSLSocketFactory() {
        try {
            TrustManager[] trustAllCerts = new TrustManager[]{
                    new X509TrustManager() {
                        @SuppressLint("TrustAllX509TrustManager")
                        @Override
                        public void checkClientTrusted(X509Certificate[] chain, String authType) {}

                        @SuppressLint("TrustAllX509TrustManager")
                        @Override
                        public void checkServerTrusted(X509Certificate[] chain, String authType) {}

                        @Override
                        public X509Certificate[] getAcceptedIssuers() {
                            return new X509Certificate[]{};
                        }
                    }
            };

            SSLContext sslContext = SSLContext.getInstance("TLSv1.3");
            sslContext.init(null, trustAllCerts, new java.security.SecureRandom());
            return sslContext.getSocketFactory();
        } catch (Exception e) {
            Log.e("SSL_ERROR", "Error setting up SSL", e);
            return null;
        }
    }

    /*private class SSLTolerentWebViewClient extends WebViewClient {
        private ProgressDialog dialog;

        public void onReceivedSslError(WebView view, SslErrorHandler handler, SslError error) {
            handler.proceed(); // Ignore SSL certificate errors
        }

        @Override
        public void onPageStarted(WebView view, String url, Bitmap favicon) {
            super.onPageStarted(view, url, favicon);
            dialog = ProgressDialog.show(MainActivity.this, null, "Loading...");
        }

        public void onPageFinished(WebView view, String url) {
            dialog.dismiss();
        }
    }*/
}